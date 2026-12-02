package com.example.first.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.hibernate.annotations.BatchSize;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "products")
public class Product {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;
  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "category_id", nullable = false)
  private Category category;
  @Column(nullable = false, length = 200)
  private String slug;
  @Column(nullable = false)
  private String name;
  @JdbcTypeCode(SqlTypes.LONGVARCHAR)
  private String description;
  @Column(length = 70)
  private String metaTitle;
  @Column(length = 170)
  private String metaDescription;
  @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
  private ProductStatus status = ProductStatus.DRAFT;
  private Long minPrice;
  @CreationTimestamp @Column(nullable = false, updatable = false)
  private Instant createdAt;
  @UpdateTimestamp @Column(nullable = false)
  private Instant updatedAt;

  @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true)
  @OrderBy("sortOrder")
  @BatchSize(size = 50)
  private List<ProductImage> images = new ArrayList<>();

  @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true)
  @BatchSize(size = 50)
  private List<ProductVariant> variants = new ArrayList<>();

  /** minPrice = lowest price among active variants, null when there is none. */
  public void recomputeMinPrice() {
    minPrice = variants.stream().filter(ProductVariant::isActive)
        .map(ProductVariant::getPrice).min(Long::compare).orElse(null);
  }

  public Long getId() { return id; }
  public Category getCategory() { return category; }
  public void setCategory(Category category) { this.category = category; }
  public String getSlug() { return slug; }
  public void setSlug(String slug) { this.slug = slug; }
  public String getName() { return name; }
  public void setName(String name) { this.name = name; }
  public String getDescription() { return description; }
  public void setDescription(String description) { this.description = description; }
  public String getMetaTitle() { return metaTitle; }
  public void setMetaTitle(String metaTitle) { this.metaTitle = metaTitle; }
  public String getMetaDescription() { return metaDescription; }
  public void setMetaDescription(String metaDescription) { this.metaDescription = metaDescription; }
  public ProductStatus getStatus() { return status; }
  public void setStatus(ProductStatus status) { this.status = status; }
  public Long getMinPrice() { return minPrice; }
  public Instant getCreatedAt() { return createdAt; }
  public Instant getUpdatedAt() { return updatedAt; }
  public List<ProductImage> getImages() { return images; }
  public List<ProductVariant> getVariants() { return variants; }
}
