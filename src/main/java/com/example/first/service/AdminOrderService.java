package com.example.first.service;

import static com.example.first.entity.OrderStatus.*;

import com.example.first.dto.AdminOrderResponse;
import com.example.first.dto.PageResponse;
import com.example.first.entity.OrderItem;
import com.example.first.entity.OrderStatus;
import com.example.first.entity.ShopOrder;
import com.example.first.exception.ConflictException;
import com.example.first.exception.NotFoundException;
import com.example.first.repository.ProductVariantRepository;
import com.example.first.repository.ShopOrderRepository;
import java.util.Map;
import java.util.Set;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class AdminOrderService {
  private static final Map<OrderStatus, Set<OrderStatus>> TRANSITIONS = Map.of(
      PENDING, Set.of(CONFIRMED, CANCELLED),
      CONFIRMED, Set.of(SHIPPING, CANCELLED),
      SHIPPING, Set.of(COMPLETED));

  private final ShopOrderRepository orders;
  private final ProductVariantRepository variants;

  public AdminOrderService(ShopOrderRepository orders, ProductVariantRepository variants) {
    this.orders = orders;
    this.variants = variants;
  }

  @Transactional(readOnly = true)
  public PageResponse<AdminOrderResponse> search(OrderStatus status, String q, Pageable pageable) {
    String query = q == null || q.isBlank() ? null : q.strip();
    return PageResponse.from(orders.search(status, query, pageable), AdminOrderResponse::from);
  }

  public AdminOrderResponse changeStatus(String code, OrderStatus next) {
    ShopOrder o = orders.findByCodeForUpdate(code)
        .orElseThrow(() -> new NotFoundException("Không tìm thấy đơn hàng"));
    if (!TRANSITIONS.getOrDefault(o.getStatus(), Set.of()).contains(next)) {
      throw new ConflictException("Không thể chuyển đơn từ " + o.getStatus() + " sang " + next);
    }
    o.setStatus(next);
    orders.saveAndFlush(o);
    if (next == CANCELLED) {
      // Items with a null variantId (variant deleted) have nothing to restock.
      for (OrderItem i : o.getItems()) {
        if (i.getVariantId() != null) variants.incrementStock(i.getVariantId(), i.getQuantity());
      }
    }
    // incrementStock clears the persistence context, so re-read for the response.
    return AdminOrderResponse.from(orders.findByCode(code).orElseThrow());
  }
}
