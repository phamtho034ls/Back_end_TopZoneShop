package com.example.first.controller;

import com.example.first.dto.AdminProductResponse;
import com.example.first.dto.PageResponse;
import com.example.first.dto.ProductUpsertRequest;
import com.example.first.entity.ProductStatus;
import com.example.first.service.AdminProductService;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/products")
public class AdminProductController {
  private final AdminProductService service;

  public AdminProductController(AdminProductService service) { this.service = service; }

  @GetMapping
  public PageResponse<AdminProductResponse> list(@RequestParam(required = false) ProductStatus status,
      @RequestParam(required = false) String category, @RequestParam(required = false) String q,
      @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
    var pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100), Sort.by(Sort.Direction.DESC, "id"));
    return service.search(status, category, q, pageable);
  }

  @GetMapping("/{id}")
  public AdminProductResponse get(@PathVariable Long id) { return service.get(id); }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public AdminProductResponse create(@Valid @RequestBody ProductUpsertRequest req) { return service.create(req); }

  @PutMapping("/{id}")
  public AdminProductResponse update(@PathVariable Long id, @Valid @RequestBody ProductUpsertRequest req) {
    return service.update(id, req);
  }

  @DeleteMapping("/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void archive(@PathVariable Long id) { service.archive(id); }
}
