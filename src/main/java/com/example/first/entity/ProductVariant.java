package com.example.first.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

// Only changed columns are written, so a product save never rewrites stock that orders changed meanwhile.
@Entity
@DynamicUpdate
@Table(name = "product_variants")
public class ProductVariant {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;
  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "product_id", nullable = false)
  private Product product;
  @Column(nullable = false, length = 64)
  private String sku;
  @Column(length = 50)
  private String colorName;
  @JdbcTypeCode(SqlTypes.CHAR) @Column(length = 7)
  private String colorHex;
  @Column(length = 20)
  private String storage;
  @Column(nullable = false)
  private long price;
  private Long compareAtPrice;
  @Column(nullable = false)
  private int stock;
  @Column(nullable = false)
  private boolean active = true;
  @CreationTimestamp @Column(nullable = false, updatable = false)
  private Instant createdAt;
  @UpdateTimestamp @Column(nullable = false)
  private Instant updatedAt;

  /** e.g. "Titan xanh · 256GB"; null when neither colour nor storage is set. */
  public String label() {
    String s = Stream.of(colorName, storage).filter(x -> x != null).collect(Collectors.joining(" · "));
    return s.isEmpty() ? null : s;
  }

  public Long getId() { return id; }
  public Product getProduct() { return product; }
  public void setProduct(Product product) { this.product = product; }
  public String getSku() { return sku; }
  public void setSku(String sku) { this.sku = sku; }
  public String getColorName() { return colorName; }
  public void setColorName(String colorName) { this.colorName = colorName; }
  public String getColorHex() { return colorHex; }
  public void setColorHex(String colorHex) { this.colorHex = colorHex; }
  public String getStorage() { return storage; }
  public void setStorage(String storage) { this.storage = storage; }
  public long getPrice() { return price; }
  public void setPrice(long price) { this.price = price; }
  public Long getCompareAtPrice() { return compareAtPrice; }
  public void setCompareAtPrice(Long compareAtPrice) { this.compareAtPrice = compareAtPrice; }
  public int getStock() { return stock; }
  public void setStock(int stock) { this.stock = stock; }
  public boolean isActive() { return active; }
  public void setActive(boolean active) { this.active = active; }
  public Instant getCreatedAt() { return createdAt; }
  public Instant getUpdatedAt() { return updatedAt; }
}
