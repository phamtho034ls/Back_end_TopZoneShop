package com.example.first.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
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
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfig.class)
@Sql("/fixtures/catalog.sql")
@Sql(scripts = "/fixtures/cleanup.sql", executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD)
class AdminOrderApiTest {
  @Autowired MockMvc mvc;
  @Autowired JwtEncoder jwtEncoder;
  @Autowired JdbcTemplate jdbc;

  ResultActions asAdmin(MockHttpServletRequestBuilder req) throws Exception {
    return mvc.perform(req.header("Authorization", "Bearer " + Tokens.mint(jwtEncoder, "ADMIN")));
  }

  String place(String phone, long variantId, int qty) throws Exception {
    String json = OrderApiTest.body("DELIVERY", "12 Lê Lợi", phone,
        "[{\"variantId\":%d,\"quantity\":%d}]".formatted(variantId, qty));
    String res = mvc.perform(post("/api/v1/orders").contentType(MediaType.APPLICATION_JSON).content(json))
        .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
    return JsonPath.read(res, "$.code");
  }

  ResultActions setStatus(String code, String status) throws Exception {
    return asAdmin(patch("/api/v1/admin/orders/" + code + "/status")
        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"" + status + "\"}"));
  }

  int stock(long variantId) {
    return jdbc.queryForObject("select stock from product_variants where id = ?", Integer.class, variantId);
  }

  @Test void requiresAdmin() throws Exception {
    mvc.perform(get("/api/v1/admin/orders")).andExpect(status().isUnauthorized());
  }

  @Test void invalidTransition_conflict() throws Exception {
    String code = place("0912345678", 1, 1);
    setStatus(code, "SHIPPING").andExpect(status().isConflict());
    setStatus(code, "PENDING").andExpect(status().isConflict());
    setStatus("DH000000-AAAAAA", "CONFIRMED").andExpect(status().isNotFound());
  }

  @Test void validTransition() throws Exception {
    String code = place("0912345678", 1, 1);
    setStatus(code, "CONFIRMED").andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("CONFIRMED"))
        .andExpect(jsonPath("$.code").value(code))
        .andExpect(jsonPath("$.id").isNumber())
        .andExpect(jsonPath("$.items[0].quantity").value(1));
    setStatus(code, "SHIPPING").andExpect(status().isOk());
    setStatus(code, "COMPLETED").andExpect(status().isOk());
    setStatus(code, "CANCELLED").andExpect(status().isConflict());
  }

  @Test void cancelRestoresStock() throws Exception {
    String code = place("0912345678", 1, 2);
    assertThat(stock(1)).isEqualTo(1);
    setStatus(code, "CANCELLED").andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CANCELLED"));
    assertThat(stock(1)).isEqualTo(3);
    setStatus(code, "CANCELLED").andExpect(status().isConflict()); // no double restock
    assertThat(stock(1)).isEqualTo(3);
  }

  @Test void concurrentCancel_restocksOnce() throws Exception {
    String code = place("0912345678", 1, 2);
    CountDownLatch start = new CountDownLatch(1);
    ExecutorService pool = Executors.newFixedThreadPool(2);
    try {
      List<Future<Integer>> futures = new ArrayList<>();
      for (int i = 0; i < 2; i++) {
        futures.add(pool.submit(() -> {
          start.await();
          return setStatus(code, "CANCELLED").andReturn().getResponse().getStatus();
        }));
      }
      start.countDown();
      List<Integer> statuses = new ArrayList<>();
      for (Future<Integer> f : futures) statuses.add(f.get(30, TimeUnit.SECONDS));
      statuses.sort(null);
      assertThat(statuses).containsExactly(200, 409);
    } finally {
      pool.shutdownNow();
    }
    assertThat(stock(1)).isEqualTo(3);
  }

  @Test void searchByPhone() throws Exception {
    place("0912345678", 1, 1);
    place("0987654321", 5, 1);
    asAdmin(get("/api/v1/admin/orders?q=0912345678")).andExpect(status().isOk())
        .andExpect(jsonPath("$.totalItems").value(1))
        .andExpect(jsonPath("$.items[0].customerPhone").value("0912345678"));
  }

  @Test void searchByCode() throws Exception {
    String code = place("0912345678", 1, 1);
    place("0987654321", 5, 1);
    asAdmin(get("/api/v1/admin/orders?q=" + code)).andExpect(jsonPath("$.totalItems").value(1))
        .andExpect(jsonPath("$.items[0].code").value(code));
  }

  @Test void searchByStatus_andUnfiltered() throws Exception {
    String a = place("0912345678", 1, 1);
    place("0987654321", 5, 1);
    setStatus(a, "CONFIRMED").andExpect(status().isOk());
    asAdmin(get("/api/v1/admin/orders?status=CONFIRMED")).andExpect(jsonPath("$.totalItems").value(1))
        .andExpect(jsonPath("$.items[0].code").value(a));
    asAdmin(get("/api/v1/admin/orders?status=PENDING")).andExpect(jsonPath("$.totalItems").value(1));
    asAdmin(get("/api/v1/admin/orders")).andExpect(jsonPath("$.totalItems").value(2));
  }
}
