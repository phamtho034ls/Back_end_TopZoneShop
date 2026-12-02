package com.example.first.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.example.first.TestcontainersConfig;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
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
class AdminCategoryApiTest {
  @Autowired MockMvc mvc;
  @Autowired JwtEncoder jwtEncoder;

  ResultActions asAdmin(MockHttpServletRequestBuilder req) throws Exception {
    return mvc.perform(req.header("Authorization", "Bearer " + Tokens.mint(jwtEncoder, "ADMIN")));
  }

  ResultActions create(String json) throws Exception {
    return asAdmin(post("/api/v1/admin/categories").contentType(MediaType.APPLICATION_JSON).content(json));
  }

  ResultActions update(long id, String json) throws Exception {
    return asAdmin(put("/api/v1/admin/categories/" + id).contentType(MediaType.APPLICATION_JSON).content(json));
  }

  @Test void requiresAdmin() throws Exception {
    mvc.perform(get("/api/v1/admin/categories"))
        .andExpect(status().isUnauthorized())
        .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
        .andExpect(jsonPath("$.status").value(401));
    mvc.perform(get("/api/v1/admin/categories").header("Authorization", "Bearer " + Tokens.mint(jwtEncoder, "USER")))
        .andExpect(status().isForbidden()) // not 500 from the catch-all handler
        .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
        .andExpect(jsonPath("$.status").value(403));
    asAdmin(get("/api/v1/admin/categories"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].id").value(1))
        .andExpect(jsonPath("$[0].slug").value("iphone"))
        .andExpect(jsonPath("$[0].sortOrder").value(1))
        .andExpect(jsonPath("$[0].productCount").value(3))
        .andExpect(jsonPath("$[1].productCount").value(1));
  }

  @Test void createWithoutSlug() throws Exception {
    create("{\"name\":\"Phụ kiện\",\"sortOrder\":5}")
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.slug").value("phu-kien"))
        .andExpect(jsonPath("$.name").value("Phụ kiện"))
        .andExpect(jsonPath("$.sortOrder").value(5))
        .andExpect(jsonPath("$.productCount").value(0));
    create("{\"name\":\"Phụ kiện\"}").andExpect(status().isConflict());
    create("{\"slug\":\"iphone\",\"name\":\"Khác\"}").andExpect(status().isConflict());
  }

  @Test void emptySlug_badRequest() throws Exception {
    create("{\"name\":\"!!!\"}").andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.slug").isNotEmpty());
    create("{\"slug\":\"???\",\"name\":\"Ok\"}").andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors.slug").isNotEmpty());
    create("{\"name\":\"  \"}").andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.name").isNotEmpty());
    update(2, "{\"name\":\"!!!\"}").andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.slug").isNotEmpty());
  }

  @Test void update() throws Exception {
    update(2, "{\"slug\":\"loa\",\"name\":\"Loa\",\"sortOrder\":9}")
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(2))
        .andExpect(jsonPath("$.slug").value("loa"))
        .andExpect(jsonPath("$.sortOrder").value(9))
        .andExpect(jsonPath("$.productCount").value(1));
    update(2, "{\"slug\":\"loa\",\"name\":\"Loa 2\"}").andExpect(status().isOk()); // own slug is no conflict
    update(2, "{\"slug\":\"iphone\",\"name\":\"Loa\"}").andExpect(status().isConflict());
    update(999, "{\"name\":\"X\"}").andExpect(status().isNotFound());
  }

  @Test void deleteNonEmpty_conflict() throws Exception {
    asAdmin(delete("/api/v1/admin/categories/1")).andExpect(status().isConflict());
    String res = create("{\"name\":\"Rỗng\"}").andReturn().getResponse().getContentAsString();
    int id = JsonPath.read(res, "$.id");
    asAdmin(delete("/api/v1/admin/categories/" + id)).andExpect(status().isNoContent());
    asAdmin(delete("/api/v1/admin/categories/" + id)).andExpect(status().isNotFound());
  }
}
