package com.example.first.service;

import java.text.Normalizer;

public final class Slugs {
  private Slugs() {}

  public static String toSlug(String s) {
    String t = Normalizer.normalize(s, Normalizer.Form.NFD)
        .replaceAll("\\p{M}", "").replace('đ', 'd').replace('Đ', 'd')
        .toLowerCase().replaceAll("[^a-z0-9]+", "-").replaceAll("^-+|-+$", "");
    if (t.length() > 200) t = t.substring(0, 200).replaceAll("-+$", "");
    return t;
  }
}
