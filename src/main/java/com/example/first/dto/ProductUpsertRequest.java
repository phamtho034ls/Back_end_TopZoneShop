package com.example.first.dto;

import com.example.first.entity.ProductStatus;
import com.example.first.service.Slugs;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.util.List;

public record ProductUpsertRequest(
    @NotNull Long categoryId,
    @Size(max = 200) String slug,
    @NotBlank @Size(max = 255) String name,
    @Size(max = 20000) String description,
    @Size(max = 70) String metaTitle,
    @Size(max = 170) String metaDescription,
    @NotNull ProductStatus status,
    @NotNull @Valid List<ImageInput> images,
    @NotNull @Valid List<VariantInput> variants) {

  public record ImageInput(@NotBlank @Size(max = 500) String url, @Size(max = 255) String alt) {}

  public record VariantInput(
      Long id,
      @NotBlank @Size(max = 64) String sku,
      @Size(max = 50) String colorName,
      @Pattern(regexp = "#[0-9A-Fa-f]{6}") String colorHex,
      @Size(max = 20) String storage,
      @NotNull @PositiveOrZero Long price,
      @PositiveOrZero Long compareAtPrice,
      // Applied only when creating the variant (id == null); existing stock changes via stock-adjustments.
      @PositiveOrZero Integer stock,
      @NotNull Boolean active) {

    // Reported as "variants[i].stock" via ApiExceptionHandler.FIELD_ALIASES.
    @AssertTrue(message = "Cần nhập tồn kho cho biến thể mới")
    public boolean isStockValid() {
      return id != null || stock != null;
    }
  }

  /** The given slug, or one derived from the name, normalized by {@link Slugs#toSlug}. */
  public String effectiveSlug() {
    String source = slug != null && !slug.isBlank() ? slug : name;
    return source == null ? "" : Slugs.toSlug(source);
  }

  // Reported as "slug" via ApiExceptionHandler.FIELD_ALIASES.
  @AssertTrue(message = "Slug không hợp lệ")
  public boolean isSlugValid() {
    String s = effectiveSlug();
    return !s.isEmpty() && s.length() <= 200;
  }
}
