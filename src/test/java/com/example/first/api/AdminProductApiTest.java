package com.example.first.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.example.first.TestcontainersConfig;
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
class AdminProductApiTest {
  @Autowired MockMvc mvc;
  @Autowired JwtEncoder jwtEncoder;
  @Autowired JdbcTemplate jdbc;

  ResultActions asAdmin(MockHttpServletRequestBuilder req) throws Exception {
    return mvc.perform(req.header("Authorization", "Bearer " + Tokens.mint(jwtEncoder, "ADMIN")));
  }

  ResultActions create(String json) throws Exception {
    return asAdmin(post("/api/v1/admin/products").contentType(MediaType.APPLICATION_JSON).content(json));
  }

  ResultActions update(long id, String json) throws Exception {
    return asAdmin(put("/api/v1/admin/products/" + id).contentType(MediaType.APPLICATION_JSON).content(json));
  }

  static String variant(String idPart, String sku, long price, int stock, boolean active) {
    return "{%s\"sku\":\"%s\",\"price\":%d,\"stock\":%d,\"active\":%s}".formatted(idPart, sku, price, stock, active);
  }

  static String product(String slugPart, String name, String variants) {
    return "{\"categoryId\":2,%s\"name\":\"%s\",\"status\":\"ACTIVE\",".formatted(slugPart, name)
        + "\"images\":[{\"url\":\"https://img/x.jpg\",\"alt\":\"x\"}],\"variants\":[" + variants + "]}";
  }

  @Test void requiresAdmin() throws Exception {
    mvc.perform(get("/api/v1/admin/products")).andExpect(status().isUnauthorized());
  }

  @Test void createDerivesSlug() throws Exception {
    create(product("", "Tai nghe AirPods Pro 2", variant("", "APP2-1", 6000000, 4, true)))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.slug").value("tai-nghe-airpods-pro-2"))
        .andExpect(jsonPath("$.minPrice").value(6000000))
        .andExpect(jsonPath("$.variants[0].id").isNumber())
        .andExpect(jsonPath("$.images[0].url").value("https://img/x.jpg"));
    mvc.perform(get("/api/v1/products/tai-nghe-airpods-pro-2")).andExpect(status().isOk());
  }

  @Test void emptySlug_badRequest() throws Exception {
    create(product("", "!!!", variant("", "S-1", 1000, 1, true)))
        .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.slug").isNotEmpty());
  }

  @Test void duplicateSlugOrSku_conflict() throws Exception {
    create(product("\"slug\":\"ip-a\",", "Khác", variant("", "NEW-1", 1000, 1, true))).andExpect(status().isConflict());
    create(product("", "Khác", variant("", "IPA-1", 1000, 1, true))).andExpect(status().isConflict());
    update(4, product("\"slug\":\"ip-a\",", "Loa X", variant("\"id\":5,", "LOAX-1", 5000000, 5, true)))
        .andExpect(status().isConflict());
  }

  @Test void removedVariantIsDeactivated() throws Exception {
    // ip-a has variants 1 (active) and 2 (inactive); make both active first, then drop variant 2.
    update(1, product("\"slug\":\"ip-a\",", "iPhone A",
        variant("\"id\":1,", "IPA-1", 20000000, 3, true) + "," + variant("\"id\":2,", "IPA-2", 15000000, 9, true)))
        .andExpect(status().isOk()).andExpect(jsonPath("$.minPrice").value(15000000));
    update(1, product("\"slug\":\"ip-a\",", "iPhone A", variant("\"id\":1,", "IPA-1", 20000000, 3, true)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.minPrice").value(20000000))
        .andExpect(jsonPath("$.images.length()").value(1))
        .andExpect(jsonPath("$.variants.length()").value(2))
        .andExpect(jsonPath("$.variants[?(@.id==2)].active").value(false));
    assertThat(jdbc.queryForObject("select active from product_variants where id = 2", Boolean.class)).isFalse();
  }

  @Test void archivedProductDisappearsFromPublic() throws Exception {
    mvc.perform(get("/api/v1/products/ip-a")).andExpect(status().isOk());
    asAdmin(delete("/api/v1/admin/products/1")).andExpect(status().isNoContent());
    mvc.perform(get("/api/v1/products/ip-a")).andExpect(status().isNotFound());
    asAdmin(get("/api/v1/admin/products/1")).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ARCHIVED"));
    asAdmin(get("/api/v1/admin/products/999")).andExpect(status().isNotFound());
  }

  @Test void minPriceDrivesPublicSort() throws Exception {
    mvc.perform(get("/api/v1/products?category=iphone&sort=price_asc"))
        .andExpect(jsonPath("$.items[0].slug").value("ip-b"));
    update(1, product("\"slug\":\"ip-a\",", "iPhone A", variant("\"id\":1,", "IPA-1", 5000000, 3, true))
        .replace("\"categoryId\":2", "\"categoryId\":1")) // keep ip-a in iphone
        .andExpect(status().isOk());
    mvc.perform(get("/api/v1/products?category=iphone&sort=price_asc"))
        .andExpect(jsonPath("$.items[0].slug").value("ip-a"));
  }

  @Test void listFilters() throws Exception {
    asAdmin(get("/api/v1/admin/products")).andExpect(status().isOk()).andExpect(jsonPath("$.totalItems").value(4));
    asAdmin(get("/api/v1/admin/products?status=DRAFT")).andExpect(jsonPath("$.totalItems").value(1));
    asAdmin(get("/api/v1/admin/products?category=iphone")).andExpect(jsonPath("$.totalItems").value(3));
    asAdmin(get("/api/v1/admin/products?q=loa")).andExpect(jsonPath("$.totalItems").value(1))
        .andExpect(jsonPath("$.items[0].slug").value("loa-x"));
  }
}
