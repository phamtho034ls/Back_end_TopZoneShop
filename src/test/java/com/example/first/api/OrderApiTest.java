package com.example.first.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.example.first.TestcontainersConfig;
import com.jayway.jsonpath.JsonPath;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

// Not @Transactional: every request must commit on its own (stock checks, concurrency test).
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfig.class)
@Sql("/fixtures/catalog.sql")
@Sql(scripts = "/fixtures/cleanup.sql", executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD)
class OrderApiTest {
  static final String CODE_REGEX = "^DH\\d{6}-[A-HJ-NP-Z2-9]{6}$";

  @Autowired MockMvc mvc;
  @Autowired JdbcTemplate jdbc;

  static String body(String deliveryMethod, String address, String phone, String items) {
    return """
        {"customerName":"Nguyễn Văn A","customerPhone":"%s","customerEmail":null,
         "deliveryMethod":"%s","shippingAddress":%s,"note":null,"items":%s}"""
        .formatted(phone, deliveryMethod, address == null ? "null" : "\"" + address + "\"", items);
  }

  static String body(String items) { return body("DELIVERY", "12 Lê Lợi, Q.1, TP.HCM", "0912345678", items); }

  ResultActions place(String json) throws Exception {
    return mvc.perform(post("/api/v1/orders").contentType(MediaType.APPLICATION_JSON).content(json));
  }

  int stock(long variantId) {
    return jdbc.queryForObject("select stock from product_variants where id = ?", Integer.class, variantId);
  }

  @Test void placesOrder_totalFromDb_stockDecremented() throws Exception {
    String res = place(body("[{\"variantId\":1,\"quantity\":2}]"))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.total").value(40000000))
        .andExpect(jsonPath("$.status").value("PENDING"))
        .andExpect(jsonPath("$.code").value(matchesPattern(CODE_REGEX)))
        .andExpect(jsonPath("$.createdAt").value(matchesPattern("^\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}(\\.\\d+)?Z$")))
        .andExpect(jsonPath("$.items[0].productName").value("iPhone A"))
        .andExpect(jsonPath("$.items[0].variantLabel").value("Đen · 256GB"))
        .andExpect(jsonPath("$.items[0].unitPrice").value(20000000))
        .andExpect(jsonPath("$.items[0].lineTotal").value(40000000))
        .andReturn().getResponse().getContentAsString();
    String code = JsonPath.read(res, "$.code");
    mvc.perform(get("/api/v1/orders/" + code + "?phone=0912345678")).andExpect(status().isOk());
    assertThat(stock(1)).isEqualTo(1);
  }

  @Test void clientPriceIsIgnored() throws Exception {
    String json = body("[{\"variantId\":1,\"quantity\":1,\"price\":1}]").replaceFirst("\\{", "{\"total\":1,");
    place(json).andExpect(status().isCreated()).andExpect(jsonPath("$.total").value(20000000));
  }

  @Test void insufficientStock_conflict_noPartialDecrement() throws Exception {
    place(body("[{\"variantId\":1,\"quantity\":1},{\"variantId\":5,\"quantity\":6}]"))
        .andExpect(status().isConflict())
        .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
        .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("Loa X")));
    assertThat(stock(1)).isEqualTo(3);
    assertThat(stock(5)).isEqualTo(5);
    assertThat(jdbc.queryForObject("select count(*) from orders", Integer.class)).isZero();
  }

  @Test void duplicateLinesAreMerged() throws Exception {
    place(body("[{\"variantId\":1,\"quantity\":1},{\"variantId\":1,\"quantity\":2}]"))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.items.length()").value(1))
        .andExpect(jsonPath("$.items[0].quantity").value(3));
  }

  @Test void mergedQuantityOver10_badRequest() throws Exception {
    place(body("[{\"variantId\":5,\"quantity\":6},{\"variantId\":5,\"quantity\":5}]"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors.items").isNotEmpty());
    assertThat(stock(5)).isEqualTo(5);
  }

  @Test void deliveryRequiresAddress() throws Exception {
    place(body("DELIVERY", null, "0912345678", "[{\"variantId\":1,\"quantity\":1}]"))
        .andExpect(status().isBadRequest())
        .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
        .andExpect(jsonPath("$.errors.shippingAddress").isNotEmpty());
    place(body("PICKUP", null, "0912345678", "[{\"variantId\":1,\"quantity\":1}]"))
        .andExpect(status().isCreated());
  }

  @Test void unknownEnumValue_badRequestWithField() throws Exception {
    place(body("FOO", null, "0912345678", "[{\"variantId\":1,\"quantity\":1}]"))
        .andExpect(status().isBadRequest())
        .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
        .andExpect(jsonPath("$.errors.deliveryMethod").isNotEmpty());
    place(body("[{\"variantId\":1,\"quantity\":\"abc\"}]"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors['items[0].quantity']").isNotEmpty());
  }

  @Test void invalidPhone() throws Exception {
    place(body("DELIVERY", "12 Lê Lợi, Q.1", "12345", "[{\"variantId\":1,\"quantity\":1}]"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors.customerPhone").isNotEmpty());
  }

  @Test void variantOfDraftProduct_conflict() throws Exception {
    place(body("[{\"variantId\":4,\"quantity\":1}]")).andExpect(status().isConflict());
    assertThat(stock(4)).isEqualTo(9);
  }

  @Test void inactiveVariant_conflict() throws Exception {
    place(body("[{\"variantId\":2,\"quantity\":1}]")).andExpect(status().isConflict());
    assertThat(stock(2)).isEqualTo(9);
  }

  @Test void unknownVariant_conflict() throws Exception {
    place(body("[{\"variantId\":999,\"quantity\":1}]")).andExpect(status().isConflict());
  }

  @Test void lookup_requiresMatchingPhone() throws Exception {
    String res = place(body("[{\"variantId\":1,\"quantity\":1}]"))
        .andExpect(status().isCreated())
        .andReturn().getResponse().getContentAsString();
    String code = JsonPath.read(res, "$.code");
    mvc.perform(get("/api/v1/orders/" + code + "?phone=0987654321")).andExpect(status().isNotFound());
    mvc.perform(get("/api/v1/orders/DH000000-AAAAAA?phone=0912345678")).andExpect(status().isNotFound());
    mvc.perform(get("/api/v1/orders/" + code + "?phone=0912345678"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value(code))
        .andExpect(jsonPath("$.total").value(20000000))
        .andExpect(jsonPath("$.items[0].quantity").value(1));
  }

  @Test void createdHasLocationHeader() throws Exception {
    var response = place(body("[{\"variantId\":1,\"quantity\":1}]"))
        .andExpect(status().isCreated()).andReturn().getResponse();
    String code = JsonPath.read(response.getContentAsString(), "$.code");
    assertThat(response.getHeader("Location")).isEqualTo("/api/v1/orders/" + code);
  }

  @Test void concurrentOrdersForLastUnit_onlyOneSucceeds() throws Exception {
    jdbc.update("update product_variants set stock = 1 where id = 1");
    String json = body("[{\"variantId\":1,\"quantity\":1}]");
    CountDownLatch start = new CountDownLatch(1);
    ExecutorService pool = Executors.newFixedThreadPool(2);
    try {
      List<Future<Integer>> futures = new ArrayList<>();
      for (int i = 0; i < 2; i++) {
        futures.add(pool.submit(() -> {
          start.await();
          return place(json).andReturn().getResponse().getStatus();
        }));
      }
      start.countDown();
      List<Integer> statuses = new ArrayList<>();
      for (Future<Integer> f : futures) statuses.add(f.get(30, TimeUnit.SECONDS));
      statuses.sort(null);
      assertThat(statuses).containsExactly(201, 409);
    } finally {
      pool.shutdownNow();
    }
    assertThat(stock(1)).isZero();
    assertThat(jdbc.queryForObject("select count(*) from orders", Integer.class)).isEqualTo(1);
  }

  @Test void blankEmailStoredAsNull() throws Exception {
    for (String email : new String[] {"\"\"", "\"   \""}) {
      place(body("[{\"variantId\":5,\"quantity\":1}]").replace("\"customerEmail\":null", "\"customerEmail\":" + email))
          .andExpect(status().isCreated());
    }
    assertThat(jdbc.queryForObject("select count(*) from orders where customer_email is null", Integer.class)).isEqualTo(2);
  }
}
