package com.example.first.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class JwtConfigTest {
  @Test void shortSecretIsRejected() {
    assertThatThrownBy(() -> JwtConfig.key("short"))
        .isInstanceOf(IllegalStateException.class)
        .hasMessage("JWT_SECRET must be at least 32 bytes");
    assertThatThrownBy(() -> JwtConfig.key(null)).isInstanceOf(IllegalStateException.class);
    assertThat(JwtConfig.key("x".repeat(32)).getAlgorithm()).isEqualTo("HmacSHA256");
  }
}
