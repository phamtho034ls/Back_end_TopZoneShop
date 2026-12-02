package com.example.first.service;

import com.example.first.dto.CategoryResponse;
import com.example.first.dto.PageResponse;
import com.example.first.dto.ProductDetailResponse;
import com.example.first.dto.ProductSummaryResponse;
import com.example.first.entity.ProductStatus;
import com.example.first.exception.NotFoundException;
import com.example.first.repository.CategoryRepository;
import com.example.first.repository.ProductRepository;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
public class CatalogService {
  private final CategoryRepository categories;
  private final ProductRepository products;

  public CatalogService(CategoryRepository categories, ProductRepository products) {
    this.categories = categories;
    this.products = products;
  }

  public List<CategoryResponse> categories() {
    return categories.findAllByOrderBySortOrderAscIdAsc().stream().map(CategoryResponse::from).toList();
  }

  public CategoryResponse category(String slug) {
    return categories.findBySlug(slug).map(CategoryResponse::from)
        .orElseThrow(() -> new NotFoundException("Không tìm thấy danh mục"));
  }

  public PageResponse<ProductSummaryResponse> products(String categorySlug, String sort, int page, int size) {
    Sort s = switch (sort == null ? "newest" : sort) {
      case "newest" -> Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"));
      case "price_asc" -> Sort.by(Sort.Order.asc("minPrice"), Sort.Order.asc("id"));
      case "price_desc" -> Sort.by(Sort.Order.desc("minPrice"), Sort.Order.asc("id"));
      default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "sort không hợp lệ");
    };
    var pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100), s);
    boolean filtered = categorySlug != null && !categorySlug.isBlank();
    if (filtered && !categories.existsBySlug(categorySlug)) {
      throw new NotFoundException("Không tìm thấy danh mục");
    }
    var result = filtered
        ? products.findByStatusAndCategory_Slug(ProductStatus.ACTIVE, categorySlug, pageable)
        : products.findByStatus(ProductStatus.ACTIVE, pageable);
    return PageResponse.from(result, ProductSummaryResponse::from);
  }

  public ProductDetailResponse product(String slug) {
    return products.findBySlugAndStatus(slug, ProductStatus.ACTIVE).map(ProductDetailResponse::from)
        .orElseThrow(() -> new NotFoundException("Không tìm thấy sản phẩm"));
  }
}
