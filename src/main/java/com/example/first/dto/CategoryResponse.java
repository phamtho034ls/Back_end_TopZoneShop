package com.example.first.dto;

import com.example.first.entity.Category;

public record CategoryResponse(String slug, String name, String description, String imageUrl, String bannerUrl) {
  public static CategoryResponse from(Category c) {
    return new CategoryResponse(c.getSlug(), c.getName(), c.getDescription(), c.getImageUrl(), c.getBannerUrl());
  }
}
