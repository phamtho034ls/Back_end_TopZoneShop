package com.example.first.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class SlugsTest {
  @Test void vietnamese() {
    assertThat(Slugs.toSlug("Tai nghe Bluetooth chụp tai Marshall Major IV")).isEqualTo("tai-nghe-bluetooth-chup-tai-marshall-major-iv");
    assertThat(Slugs.toSlug("Điện thoại  iPhone 15 Pro Max!")).isEqualTo("dien-thoai-iphone-15-pro-max");
    assertThat(Slugs.toSlug("  --Ốp lưng--  ")).isEqualTo("op-lung");
  }
}
