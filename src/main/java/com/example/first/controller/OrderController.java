package com.example.first.controller;

import com.example.first.dto.CreateOrderRequest;
import com.example.first.dto.OrderResponse;
import com.example.first.service.OrderService;
import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderController {
  private final OrderService orders;

  public OrderController(OrderService orders) { this.orders = orders; }

  @PostMapping
  public ResponseEntity<OrderResponse> place(@Valid @RequestBody CreateOrderRequest req) {
    OrderResponse order = orders.place(req);
    return ResponseEntity.created(URI.create("/api/v1/orders/" + order.code())).body(order);
  }

  @GetMapping("/{code}")
  public OrderResponse lookup(@PathVariable String code, @RequestParam String phone) {
    return orders.lookup(code, phone);
  }
}
