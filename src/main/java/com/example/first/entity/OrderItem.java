package com.example.first.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "order_items")
public class OrderItem {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;
  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "order_id", nullable = false)
  private ShopOrder order;
  // Plain id (not a relation): the FK is ON DELETE SET NULL and items are price snapshots.
  @Column(name = "variant_id")
  private Long variantId;
  @Column(nullable = false)
  private String productName;
  @Column(length = 100)
  private String variantLabel;
  @Column(nullable = false)
  private long unitPrice;
  @Column(nullable = false)
  private int quantity;
  @Column(nullable = false)
  private long lineTotal;

  public Long getId() { return id; }
  public ShopOrder getOrder() { return order; }
  public void setOrder(ShopOrder order) { this.order = order; }
  public Long getVariantId() { return variantId; }
  public void setVariantId(Long variantId) { this.variantId = variantId; }
  public String getProductName() { return productName; }
  public void setProductName(String productName) { this.productName = productName; }
  public String getVariantLabel() { return variantLabel; }
  public void setVariantLabel(String variantLabel) { this.variantLabel = variantLabel; }
  public long getUnitPrice() { return unitPrice; }
  public void setUnitPrice(long unitPrice) { this.unitPrice = unitPrice; }
  public int getQuantity() { return quantity; }
  public void setQuantity(int quantity) { this.quantity = quantity; }
  public long getLineTotal() { return lineTotal; }
  public void setLineTotal(long lineTotal) { this.lineTotal = lineTotal; }
}
