package com.example.first.service;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import org.springframework.stereotype.Component;

/** "DH" + yyMMdd (Vietnam time) + "-" + 6 chars without look-alikes (0/O, 1/I). */
@Component
public class OrderCodeGenerator {
  private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
  private static final ZoneId VN = ZoneId.of("Asia/Ho_Chi_Minh");
  private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("yyMMdd");
  private final SecureRandom random = new SecureRandom();

  public String next() {
    StringBuilder sb = new StringBuilder("DH").append(LocalDate.now(VN).format(DAY)).append('-');
    for (int i = 0; i < 6; i++) sb.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
    return sb.toString();
  }
}
