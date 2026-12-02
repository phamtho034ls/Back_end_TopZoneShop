package com.example.first.controller;

import com.example.first.dto.AdminOrderResponse;
import com.example.first.dto.OrderStatusRequest;
import com.example.first.dto.PageResponse;
import com.example.first.entity.OrderStatus;
import com.example.first.service.AdminOrderService;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/orders")
public class AdminOrderController {
  private final AdminOrderService service;

  public AdminOrderController(AdminOrderService service) { this.service = service; }

  @GetMapping
  public PageResponse<AdminOrderResponse> list(@RequestParam(required = false) OrderStatus status,
      @RequestParam(required = false) String q,
      @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
    var pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100),
        Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id")));
    return service.search(status, q, pageable);
  }

  @PatchMapping("/{code}/status")
  public AdminOrderResponse changeStatus(@PathVariable String code, @Valid @RequestBody OrderStatusRequest req) {
    return service.changeStatus(code, req.status());
  }
}
