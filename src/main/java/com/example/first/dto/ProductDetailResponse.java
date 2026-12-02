package com.example.first.dto;

import com.example.first.entity.Category;
import com.example.first.entity.Product;
import com.example.first.entity.ProductImage;
import com.example.first.entity.ProductVariant;
import java.time.Instant;
import java.util.List;

public record ProductDetailResponse(Long id, String slug, String name, CategoryRef category, String description,
    String metaTitle, String metaDescription, List<ImageResponse> images, List<VariantResponse> variants,
    Instant updatedAt) {

  public record CategoryRef(String slug, String name) {
    static CategoryRef from(Category c) { return new CategoryRef(c.getSlug(), c.getName()); }
  }

  public record ImageResponse(String url, String alt) {
    static ImageResponse from(ProductImage i) { return new ImageResponse(i.getUrl(), i.getAlt()); }
  }

  public record VariantResponse(Long id, String sku, String colorName, String colorHex, String storage,
      long price, Long compareAtPrice, int stock) {
    static VariantResponse from(ProductVariant v) {
      return new VariantResponse(v.getId(), v.getSku(), v.getColorName(), v.getColorHex(), v.getStorage(),
          v.getPrice(), v.getCompareAtPrice(), v.getStock());
    }
  }

  /** Only active variants are exposed. */
  public static ProductDetailResponse from(Product p) {
    return new ProductDetailResponse(p.getId(), p.getSlug(), p.getName(), CategoryRef.from(p.getCategory()),
        p.getDescription(), p.getMetaTitle(), p.getMetaDescription(),
        p.getImages().stream().map(ImageResponse::from).toList(),
        p.getVariants().stream().filter(ProductVariant::isActive).map(VariantResponse::from).toList(),
        p.getUpdatedAt());
  }
}
