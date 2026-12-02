package com.example.first.dto;

import com.example.first.service.Slugs;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CategoryUpsertRequest(
    @Size(max = 100) String slug,
    @NotBlank @Size(max = 150) String name,
    @Size(max = 10000) String description,
    @Size(max = 500) String imageUrl,
    @Size(max = 500) String bannerUrl,
    Integer sortOrder) {

  /** The given slug, or one derived from the name, normalized by {@link Slugs#toSlug}. */
  public String effectiveSlug() {
    String source = slug != null && !slug.isBlank() ? slug : name;
    return source == null ? "" : Slugs.toSlug(source);
  }

  // Reported as "slug" via ApiExceptionHandler.FIELD_ALIASES.
  @AssertTrue(message = "Slug không hợp lệ")
  public boolean isSlugValid() {
    String s = effectiveSlug();
    return !s.isEmpty() && s.length() <= 100;
  }
}
