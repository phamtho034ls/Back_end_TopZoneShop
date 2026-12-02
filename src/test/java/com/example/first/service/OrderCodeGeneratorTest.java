package com.example.first.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class OrderCodeGeneratorTest {
  @Test void codesMatchFormatAndAvoidAmbiguousChars() {
    OrderCodeGenerator gen = new OrderCodeGenerator();
    for (int i = 0; i < 1000; i++) {
      String code = gen.next();
      assertThat(code).matches("^DH\\d{6}-[A-HJ-NP-Z2-9]{6}$");
      assertThat(code.substring(9)).doesNotContain("0", "O", "1", "I");
    }
  }
}
