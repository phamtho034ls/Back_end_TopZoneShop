package com.example.first.dto;

import com.example.first.entity.Category;

public record AdminCategoryResponse(Long id, String slug, String name, String description, String imageUrl,
    String bannerUrl, int sortOrder, long productCount) {
  public static AdminCategoryResponse from(Category c, long productCount) {
    return new AdminCategoryResponse(c.getId(), c.getSlug(), c.getName(), c.getDescription(), c.getImageUrl(),
        c.getBannerUrl(), c.getSortOrder(), productCount);
  }
}
