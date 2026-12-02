package com.example.first.entity;

import jakarta.persistence.*;
import java.time.Instant;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "categories")
public class Category {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;
  @Column(nullable = false, length = 100)
  private String slug;
  @Column(nullable = false, length = 150)
  private String name;
  @JdbcTypeCode(SqlTypes.LONGVARCHAR)
  private String description;
  @Column(length = 500)
  private String imageUrl;
  @Column(length = 500)
  private String bannerUrl;
  @Column(nullable = false)
  private int sortOrder;
  @CreationTimestamp @Column(nullable = false, updatable = false)
  private Instant createdAt;
  @UpdateTimestamp @Column(nullable = false)
  private Instant updatedAt;

  public Long getId() { return id; }
  public String getSlug() { return slug; }
  public void setSlug(String slug) { this.slug = slug; }
  public String getName() { return name; }
  public void setName(String name) { this.name = name; }
  public String getDescription() { return description; }
  public void setDescription(String description) { this.description = description; }
  public String getImageUrl() { return imageUrl; }
  public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
  public String getBannerUrl() { return bannerUrl; }
  public void setBannerUrl(String bannerUrl) { this.bannerUrl = bannerUrl; }
  public int getSortOrder() { return sortOrder; }
  public void setSortOrder(int sortOrder) { this.sortOrder = sortOrder; }
  public Instant getCreatedAt() { return createdAt; }
  public Instant getUpdatedAt() { return updatedAt; }
}
