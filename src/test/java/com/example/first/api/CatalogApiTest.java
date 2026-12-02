package com.example.first.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.example.first.TestcontainersConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfig.class)
@Sql("/fixtures/catalog.sql")
@Sql(scripts = "/fixtures/cleanup.sql", executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD)
class CatalogApiTest {
  @Autowired MockMvc mvc;

  @Test void listByCategoryReturnsOnlyActive() throws Exception {
    mvc.perform(get("/api/v1/products?category=iphone"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.totalItems").value(2))
        .andExpect(jsonPath("$.items[*].slug").value(org.hamcrest.Matchers.containsInAnyOrder("ip-a", "ip-b")));
  }

  @Test void sortPriceAsc() throws Exception {
    mvc.perform(get("/api/v1/products?category=iphone&sort=price_asc"))
        .andExpect(jsonPath("$.items[0].slug").value("ip-b"))
        .andExpect(jsonPath("$.items[0].price").value(10000000));
  }

  @Test void invalidSort_badRequest() throws Exception {
    mvc.perform(get("/api/v1/products?sort=foo"))
        .andExpect(status().isBadRequest())
        .andExpect(content().contentTypeCompatibleWith("application/problem+json"));
  }

  @Test void sizeIsClamped() throws Exception {
    mvc.perform(get("/api/v1/products?size=1000")).andExpect(jsonPath("$.size").value(100));
  }

  @Test void draftProductIsHidden() throws Exception {
    mvc.perform(get("/api/v1/products/ip-draft"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.title").value("Not Found"));
  }

  @Test void unknownCategory_notFound() throws Exception {
    mvc.perform(get("/api/v1/categories/nope")).andExpect(status().isNotFound());
    mvc.perform(get("/api/v1/products?category=nope")).andExpect(status().isNotFound());
  }

  @Test void categoriesSortedBySortOrder() throws Exception {
    mvc.perform(get("/api/v1/categories"))
        .andExpect(jsonPath("$[0].slug").value("iphone"))
        .andExpect(jsonPath("$[1].slug").value("am-thanh"));
  }

  @Test void detailHasOnlyActiveVariants() throws Exception {
    mvc.perform(get("/api/v1/products/ip-a"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.variants.length()").value(1))
        .andExpect(jsonPath("$.category.slug").value("iphone"))
        .andExpect(jsonPath("$.images[0].url").isNotEmpty());
  }

  @Test void summaryFields() throws Exception {
    mvc.perform(get("/api/v1/products?category=iphone&sort=newest"))
        .andExpect(jsonPath("$.items[0].slug").value("ip-a"))
        .andExpect(jsonPath("$.items[0].price").value(20000000))
        .andExpect(jsonPath("$.items[0].compareAtPrice").value(25000000))
        .andExpect(jsonPath("$.items[0].inStock").value(true))
        .andExpect(jsonPath("$.items[0].thumbnailUrl").value("https://img/ip-a-1.jpg"))
        .andExpect(jsonPath("$.items[1].inStock").value(false));
  }
}
