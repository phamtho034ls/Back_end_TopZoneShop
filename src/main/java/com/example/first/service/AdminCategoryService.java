package com.example.first.service;

import com.example.first.dto.AdminCategoryResponse;
import com.example.first.dto.CategoryUpsertRequest;
import com.example.first.entity.Category;
import com.example.first.exception.ConflictException;
import com.example.first.exception.NotFoundException;
import com.example.first.repository.CategoryRepository;
import com.example.first.repository.ProductRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class AdminCategoryService {
  private final CategoryRepository categories;
  private final ProductRepository products;

  public AdminCategoryService(CategoryRepository categories, ProductRepository products) {
    this.categories = categories;
    this.products = products;
  }

  // One count query per category; fine for the handful of categories a shop has.
  @Transactional(readOnly = true)
  public List<AdminCategoryResponse> list() {
    return categories.findAllByOrderBySortOrderAscIdAsc().stream().map(this::toResponse).toList();
  }

  public AdminCategoryResponse create(CategoryUpsertRequest req) {
    String slug = req.effectiveSlug();
    if (categories.existsBySlug(slug)) throw slugTaken();
    Category c = new Category();
    apply(c, req, slug);
    return toResponse(categories.saveAndFlush(c));
  }

  public AdminCategoryResponse update(long id, CategoryUpsertRequest req) {
    Category c = find(id);
    String slug = req.effectiveSlug();
    categories.findBySlug(slug).filter(other -> !other.getId().equals(id)).ifPresent(other -> { throw slugTaken(); });
    apply(c, req, slug);
    return toResponse(categories.saveAndFlush(c));
  }

  public void delete(long id) {
    Category c = find(id);
    if (products.countByCategory_Id(id) > 0) throw new ConflictException("Danh mục vẫn còn sản phẩm");
    categories.delete(c);
  }

  private Category find(long id) {
    return categories.findById(id).orElseThrow(() -> new NotFoundException("Không tìm thấy danh mục"));
  }

  private static void apply(Category c, CategoryUpsertRequest req, String slug) {
    c.setSlug(slug);
    c.setName(req.name().strip());
    c.setDescription(req.description());
    c.setImageUrl(req.imageUrl());
    c.setBannerUrl(req.bannerUrl());
    c.setSortOrder(req.sortOrder() == null ? 0 : req.sortOrder());
  }

  private AdminCategoryResponse toResponse(Category c) {
    return AdminCategoryResponse.from(c, products.countByCategory_Id(c.getId()));
  }

  private static ConflictException slugTaken() {
    return new ConflictException("Slug đã tồn tại");
  }
}
