package com.example.first.dto;

import com.example.first.entity.DeliveryMethod;
import com.example.first.entity.OrderStatus;
import com.example.first.entity.ShopOrder;
import java.time.Instant;
import java.util.List;

/** {@link OrderResponse} plus id, customerEmail, note, updatedAt. */
public record AdminOrderResponse(Long id, String code, OrderStatus status, String customerName,
    String customerPhone, String customerEmail, DeliveryMethod deliveryMethod, String shippingAddress, String note,
    List<OrderResponse.ItemResponse> items, long total, Instant createdAt, Instant updatedAt) {

  public static AdminOrderResponse from(ShopOrder o) {
    OrderResponse r = OrderResponse.from(o);
    return new AdminOrderResponse(o.getId(), r.code(), r.status(), r.customerName(), r.customerPhone(),
        o.getCustomerEmail(), r.deliveryMethod(), r.shippingAddress(), o.getNote(), r.items(), r.total(),
        r.createdAt(), o.getUpdatedAt());
  }
}
