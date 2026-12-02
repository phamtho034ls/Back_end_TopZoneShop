package com.example.first.dto;

import com.example.first.entity.DeliveryMethod;
import com.example.first.entity.OrderItem;
import com.example.first.entity.OrderStatus;
import com.example.first.entity.ShopOrder;
import java.time.Instant;
import java.util.List;

public record OrderResponse(String code, OrderStatus status, String customerName, String customerPhone,
    DeliveryMethod deliveryMethod, String shippingAddress, List<ItemResponse> items, long total, Instant createdAt) {

  public record ItemResponse(String productName, String variantLabel, long unitPrice, int quantity, long lineTotal) {
    static ItemResponse from(OrderItem i) {
      return new ItemResponse(i.getProductName(), i.getVariantLabel(), i.getUnitPrice(), i.getQuantity(), i.getLineTotal());
    }
  }

  public static OrderResponse from(ShopOrder o) {
    return new OrderResponse(o.getCode(), o.getStatus(), o.getCustomerName(), o.getCustomerPhone(),
        o.getDeliveryMethod(), o.getShippingAddress(), o.getItems().stream().map(ItemResponse::from).toList(),
        o.getTotal(), o.getCreatedAt());
  }
}
