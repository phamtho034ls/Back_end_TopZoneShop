package com.example.first.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "product_images")
public class ProductImage {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;
  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "product_id", nullable = false)
  private Product product;
  @Column(nullable = false, length = 500)
  private String url;
  private String alt;
  @Column(nullable = false)
  private int sortOrder;

  public Long getId() { return id; }
  public Product getProduct() { return product; }
  public void setProduct(Product product) { this.product = product; }
  public String getUrl() { return url; }
  public void setUrl(String url) { this.url = url; }
  public String getAlt() { return alt; }
  public void setAlt(String alt) { this.alt = alt; }
  public int getSortOrder() { return sortOrder; }
  public void setSortOrder(int sortOrder) { this.sortOrder = sortOrder; }
}
