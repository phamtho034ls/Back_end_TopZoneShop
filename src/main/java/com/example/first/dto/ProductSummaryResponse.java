package com.example.first.dto;

import com.example.first.entity.Product;
import com.example.first.entity.ProductImage;
import com.example.first.entity.ProductVariant;
import java.time.Instant;
import java.util.Comparator;

public record ProductSummaryResponse(Long id, String slug, String name, String categorySlug,
    String thumbnailUrl, String thumbnailAlt, Long price, Long compareAtPrice, boolean inStock, Instant updatedAt) {

  public static ProductSummaryResponse from(Product p) {
    ProductVariant cheapest = p.getVariants().stream().filter(ProductVariant::isActive)
        .min(Comparator.comparingLong(ProductVariant::getPrice)).orElse(null);
    ProductImage thumb = p.getImages().stream().min(Comparator.comparingInt(ProductImage::getSortOrder)).orElse(null);
    return new ProductSummaryResponse(p.getId(), p.getSlug(), p.getName(), p.getCategory().getSlug(),
        thumb == null ? null : thumb.getUrl(), thumb == null ? null : thumb.getAlt(),
        cheapest == null ? null : cheapest.getPrice(), cheapest == null ? null : cheapest.getCompareAtPrice(),
        p.getVariants().stream().anyMatch(v -> v.isActive() && v.getStock() > 0), p.getUpdatedAt());
  }
}
