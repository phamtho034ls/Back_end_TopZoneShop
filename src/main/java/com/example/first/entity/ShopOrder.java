package com.example.first.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

@Entity
@Table(name = "orders")
public class ShopOrder {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;
  @Column(nullable = false, length = 20)
  private String code;
  @Column(nullable = false, length = 150)
  private String customerName;
  @Column(nullable = false, length = 15)
  private String customerPhone;
  private String customerEmail;
  @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
  private DeliveryMethod deliveryMethod;
  @Column(length = 500)
  private String shippingAddress;
  @Column(length = 1000)
  private String note;
  @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
  private OrderStatus status = OrderStatus.PENDING;
  @Column(nullable = false)
  private long total;
  @CreationTimestamp @Column(nullable = false, updatable = false)
  private Instant createdAt;
  @UpdateTimestamp @Column(nullable = false)
  private Instant updatedAt;

  // Ascending variantId: cancel-restock locks variants in the same order as checkout (no deadlock).
  @OneToMany(mappedBy = "order", cascade = CascadeType.ALL)
  @OrderBy("variantId")
  private List<OrderItem> items = new ArrayList<>();

  public Long getId() { return id; }
  public String getCode() { return code; }
  public void setCode(String code) { this.code = code; }
  public String getCustomerName() { return customerName; }
  public void setCustomerName(String customerName) { this.customerName = customerName; }
  public String getCustomerPhone() { return customerPhone; }
  public void setCustomerPhone(String customerPhone) { this.customerPhone = customerPhone; }
  public String getCustomerEmail() { return customerEmail; }
  public void setCustomerEmail(String customerEmail) { this.customerEmail = customerEmail; }
  public DeliveryMethod getDeliveryMethod() { return deliveryMethod; }
  public void setDeliveryMethod(DeliveryMethod deliveryMethod) { this.deliveryMethod = deliveryMethod; }
  public String getShippingAddress() { return shippingAddress; }
  public void setShippingAddress(String shippingAddress) { this.shippingAddress = shippingAddress; }
  public String getNote() { return note; }
  public void setNote(String note) { this.note = note; }
  public OrderStatus getStatus() { return status; }
  public void setStatus(OrderStatus status) { this.status = status; }
  public long getTotal() { return total; }
  public void setTotal(long total) { this.total = total; }
  public Instant getCreatedAt() { return createdAt; }
  public Instant getUpdatedAt() { return updatedAt; }
  public List<OrderItem> getItems() { return items; }
}
