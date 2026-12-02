package com.example.first.controller;

import com.example.first.dto.PageResponse;
import com.example.first.dto.ProductDetailResponse;
import com.example.first.dto.ProductSummaryResponse;
import com.example.first.service.CatalogService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/products")
public class ProductController {
  private final CatalogService catalog;

  public ProductController(CatalogService catalog) { this.catalog = catalog; }

  @GetMapping
  public PageResponse<ProductSummaryResponse> list(@RequestParam(required = false) String category,
      @RequestParam(defaultValue = "newest") String sort,
      @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
    return catalog.products(category, sort, page, size);
  }

  @GetMapping("/{slug}")
  public ProductDetailResponse get(@PathVariable String slug) { return catalog.product(slug); }
}
