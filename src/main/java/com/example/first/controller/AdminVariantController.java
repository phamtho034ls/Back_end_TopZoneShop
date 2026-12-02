package com.example.first.controller;

import com.example.first.dto.StockAdjustmentRequest;
import com.example.first.dto.StockResponse;
import com.example.first.service.AdminProductService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/variants")
public class AdminVariantController {
  private final AdminProductService service;

  public AdminVariantController(AdminProductService service) { this.service = service; }

  @PostMapping("/{id}/stock-adjustments")
  public StockResponse adjustStock(@PathVariable Long id, @Valid @RequestBody StockAdjustmentRequest req) {
    return service.adjustStock(id, req.delta());
  }
}
