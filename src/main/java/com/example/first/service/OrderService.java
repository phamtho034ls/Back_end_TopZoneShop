package com.example.first.service;

import com.example.first.dto.CreateOrderRequest;
import com.example.first.dto.OrderResponse;
import com.example.first.entity.OrderItem;
import com.example.first.entity.ProductStatus;
import com.example.first.entity.ProductVariant;
import com.example.first.entity.ShopOrder;
import com.example.first.exception.ConflictException;
import com.example.first.exception.NotFoundException;
import com.example.first.repository.ProductVariantRepository;
import com.example.first.repository.ShopOrderRepository;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {
  private final ProductVariantRepository variants;
  private final ShopOrderRepository orders;
  private final OrderCodeGenerator codes;

  public OrderService(ProductVariantRepository variants, ShopOrderRepository orders, OrderCodeGenerator codes) {
    this.variants = variants;
    this.orders = orders;
    this.codes = codes;
  }

  /** Prices come from the DB; any ConflictException rolls back every stock decrement. */
  @Transactional
  public OrderResponse place(CreateOrderRequest req) {
    ShopOrder order = new ShopOrder();
    long total = 0;
    // Ascending variantId (TreeMap) so concurrent orders lock rows in the same order: no deadlock.
    for (Map.Entry<Long, Integer> line : req.mergedQuantities().entrySet()) {
      long variantId = line.getKey();
      int qty = line.getValue();
      ProductVariant v = variants.findById(variantId).orElse(null);
      if (v == null || !v.isActive() || v.getProduct().getStatus() != ProductStatus.ACTIVE) {
        throw new ConflictException("Sản phẩm " + (v == null ? "#" + variantId : v.getProduct().getName()) + " không còn bán");
      }
      // Snapshot before decrementStock: it clears the persistence context, detaching v.
      OrderItem item = new OrderItem();
      item.setOrder(order);
      item.setVariantId(variantId);
      item.setProductName(v.getProduct().getName());
      item.setVariantLabel(v.label());
      item.setUnitPrice(v.getPrice());
      item.setQuantity(qty);
      item.setLineTotal(Math.multiplyExact(v.getPrice(), (long) qty));
      if (variants.decrementStock(variantId, qty) == 0) {
        throw new ConflictException(item.getProductName() + " chỉ còn " + v.getStock() + " sản phẩm");
      }
      order.getItems().add(item);
      total = Math.addExact(total, item.getLineTotal());
    }
    order.setCustomerName(req.customerName());
    order.setCustomerPhone(req.customerPhone());
    order.setCustomerEmail(req.customerEmail());
    order.setDeliveryMethod(req.deliveryMethod());
    order.setShippingAddress(req.shippingAddress());
    order.setNote(req.note());
    order.setTotal(total);
    // shortcut: no retry on order-code collision (32^6 per day), add retry if volume > 10k orders/day
    order.setCode(codes.next());
    return OrderResponse.from(orders.save(order));
  }

  @Transactional(readOnly = true)
  public OrderResponse lookup(String code, String phone) {
    return orders.findByCodeAndCustomerPhone(code, phone).map(OrderResponse::from)
        .orElseThrow(() -> new NotFoundException("Không tìm thấy đơn hàng"));
  }
}
