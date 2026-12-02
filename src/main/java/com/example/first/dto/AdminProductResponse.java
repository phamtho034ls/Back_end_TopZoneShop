package com.example.first.dto;

import com.example.first.entity.Product;
import com.example.first.entity.ProductStatus;
import java.time.Instant;
import java.util.List;

public record AdminProductResponse(Long id, Long categoryId, String categorySlug, String slug, String name,
    String description, String metaTitle, String metaDescription, ProductStatus status, Long minPrice,
    List<ImageResponse> images, List<VariantResponse> variants, Instant createdAt, Instant updatedAt) {

  public record ImageResponse(String url, String alt) {}

  public record VariantResponse(Long id, String sku, String colorName, String colorHex, String storage,
      long price, Long compareAtPrice, int stock, boolean active) {}

  /** Unlike the public response, includes inactive variants. */
  public static AdminProductResponse from(Product p) {
    return new AdminProductResponse(p.getId(), p.getCategory().getId(), p.getCategory().getSlug(), p.getSlug(),
        p.getName(), p.getDescription(), p.getMetaTitle(), p.getMetaDescription(), p.getStatus(), p.getMinPrice(),
        p.getImages().stream().map(i -> new ImageResponse(i.getUrl(), i.getAlt())).toList(),
        p.getVariants().stream().map(v -> new VariantResponse(v.getId(), v.getSku(), v.getColorName(),
            v.getColorHex(), v.getStorage(), v.getPrice(), v.getCompareAtPrice(), v.getStock(), v.isActive())).toList(),
        p.getCreatedAt(), p.getUpdatedAt());
  }
}
