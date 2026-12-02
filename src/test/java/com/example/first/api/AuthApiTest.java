package com.example.first.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.example.first.TestcontainersConfig;
import com.example.first.config.AdminBootstrap;
import com.example.first.config.AppProperties;
import com.example.first.entity.AppUser;
import com.example.first.repository.AppUserRepository;
import com.jayway.jsonpath.JsonPath;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfig.class)
@Sql(scripts = "/fixtures/cleanup.sql", executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD)
class AuthApiTest {
  static final String ADMIN = "admin@test.local";
  static final String PASSWORD = "correct-horse-1";

  @Autowired MockMvc mvc;
  @Autowired JdbcTemplate jdbc;
  @Autowired AdminBootstrap bootstrap;
  @Autowired AppUserRepository users;
  @Autowired PasswordEncoder passwordEncoder;
  @Autowired JwtEncoder jwtEncoder;

  // Other test classes wipe the users table, so re-seed the admin (bootstrap is idempotent).
  @BeforeEach void seedAdmin() throws Exception { bootstrap.run(null); }

  ResultActions login(String email, String password) throws Exception {
    return mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
        .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password)));
  }

  @Test void bootstrapHashesPassword() throws Exception {
    String hash = jdbc.queryForObject("select password_hash from users where email = ?", String.class, ADMIN);
    assertThat(hash).startsWith("$2").doesNotContain(PASSWORD);
    bootstrap.run(null);
    assertThat(jdbc.queryForObject("select count(*) from users", Integer.class)).isEqualTo(1);
  }

  @Test void loginSuccess() throws Exception {
    String res = login(ADMIN, PASSWORD)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.accessToken").isNotEmpty())
        .andExpect(jsonPath("$.expiresAt").isNotEmpty())
        .andReturn().getResponse().getContentAsString();
    String token = JsonPath.read(res, "$.accessToken");
    mvc.perform(get("/api/v1/admin/categories").header("Authorization", "Bearer " + token))
        .andExpect(status().isOk());
  }

  @Test void wrongPasswordOrEmail_sameUnauthorized() throws Exception {
    String a = login(ADMIN, "wrong-password-1").andExpect(status().isUnauthorized())
        .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
        .andReturn().getResponse().getContentAsString();
    String b = login("nobody@test.local", PASSWORD).andExpect(status().isUnauthorized())
        .andReturn().getResponse().getContentAsString();
    assertThat((String) JsonPath.read(a, "$.detail")).isNotBlank().isEqualTo(JsonPath.read(b, "$.detail"));
    login(ADMIN, "é".repeat(72)).andExpect(status().isUnauthorized()); // > 72 UTF-8 bytes must not become 500
    login(ADMIN, PASSWORD).andExpect(status().isOk()); // resets the admin's failure counter
  }

  @Test void lockedAfterFiveFailures() throws Exception {
    // A dedicated user so the in-memory lock never leaks into other tests (ruling R3).
    AppUser u = new AppUser();
    u.setEmail("locked@test.local");
    u.setFullName("Locked");
    u.setPasswordHash(passwordEncoder.encode(PASSWORD));
    users.save(u);
    for (int i = 0; i < 5; i++) login("locked@test.local", "wrong-password").andExpect(status().isUnauthorized());
    login("locked@test.local", PASSWORD).andExpect(status().isTooManyRequests());
    login("LOCKED@test.local", PASSWORD).andExpect(status().isTooManyRequests()); // case variants share the lock
  }

  @Test void lockIsSharedByAccentAndCaseVariants() throws Exception {
    // The users.email collation is accent- and case-insensitive: all of these resolve to one account.
    // Own user, so its lock cannot touch lockedAfterFiveFailures or the admin (ruling R3).
    AppUser u = new AppUser();
    u.setEmail("variant@test.local");
    u.setFullName("Variant");
    u.setPasswordHash(passwordEncoder.encode(PASSWORD));
    users.save(u);
    for (String variant : new String[] {"váriánt@test.local", "VARIANT@test.local", "variànt@test.local",
        "vâriant@tést.local", "Väriant@test.local"}) {
      login(variant, "wrong-password").andExpect(status().isUnauthorized());
    }
    login("variant@test.local", PASSWORD).andExpect(status().isTooManyRequests());
  }

  @Test void foreignOrExpiredToken_unauthorized() throws Exception {
    mvc.perform(get("/api/v1/admin/categories")
            .header("Authorization", "Bearer " + Tokens.mint(Tokens.foreignEncoder(), "ADMIN")))
        .andExpect(status().isUnauthorized());
    mvc.perform(get("/api/v1/admin/categories")
            .header("Authorization", "Bearer " + Tokens.mint(jwtEncoder, Instant.now().minusSeconds(3600), "ADMIN")))
        .andExpect(status().isUnauthorized());
  }

  @Test void staleBearerIgnoredOutsideAdmin() throws Exception {
    String expired = Tokens.mint(jwtEncoder, Instant.now().minusSeconds(3600), "ADMIN");
    for (String token : new String[] {"garbage", expired}) {
      mvc.perform(post("/api/v1/auth/login").header("Authorization", "Bearer " + token)
              .contentType(MediaType.APPLICATION_JSON)
              .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(ADMIN, PASSWORD)))
          .andExpect(status().isOk());
      mvc.perform(get("/api/v1/categories").header("Authorization", "Bearer " + token)).andExpect(status().isOk());
      mvc.perform(get("/api/v1/admin/categories").header("Authorization", "Bearer " + token))
          .andExpect(status().isUnauthorized());
    }
  }

  @Test void resetPasswordFlagRotatesExistingAdmin() throws Exception {
    var props = new AppProperties(null, null, new AppProperties.Admin(ADMIN, "brand-new-pass-2", true));
    new AdminBootstrap(props, users, passwordEncoder).run(null);
    login(ADMIN, PASSWORD).andExpect(status().isUnauthorized());
    login(ADMIN, "brand-new-pass-2").andExpect(status().isOk());
    assertThat(jdbc.queryForObject("select count(*) from users", Integer.class)).isEqualTo(1);
  }

  @Test void corsPreflight() throws Exception {
    mvc.perform(options("/api/v1/orders").header("Origin", "http://localhost:3000")
            .header("Access-Control-Request-Method", "POST"))
        .andExpect(status().isOk())
        .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:3000"));
    mvc.perform(options("/api/v1/orders").header("Origin", "https://evil.test")
            .header("Access-Control-Request-Method", "POST"))
        .andExpect(status().isForbidden())
        .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
  }
}
