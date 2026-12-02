package com.example.first.controller;

import com.example.first.dto.CategoryResponse;
import com.example.first.service.CatalogService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/categories")
public class CategoryController {
  private final CatalogService catalog;

  public CategoryController(CatalogService catalog) { this.catalog = catalog; }

  @GetMapping
  public List<CategoryResponse> list() { return catalog.categories(); }

  @GetMapping("/{slug}")
  public CategoryResponse get(@PathVariable String slug) { return catalog.category(slug); }
}
