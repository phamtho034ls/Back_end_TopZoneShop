package com.example.first.service;

import com.example.first.dto.AdminProductResponse;
import com.example.first.dto.PageResponse;
import com.example.first.dto.ProductUpsertRequest;
import com.example.first.dto.StockResponse;
import com.example.first.entity.Product;
import com.example.first.entity.ProductImage;
import com.example.first.entity.ProductStatus;
import com.example.first.entity.ProductVariant;
import com.example.first.exception.ConflictException;
import com.example.first.exception.NotFoundException;
import com.example.first.repository.CategoryRepository;
import com.example.first.repository.ProductRepository;
import com.example.first.repository.ProductVariantRepository;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class AdminProductService {
  private final ProductRepository products;
  private final CategoryRepository categories;
  private final ProductVariantRepository variants;

  public AdminProductService(ProductRepository products, CategoryRepository categories,
      ProductVariantRepository variants) {
    this.products = products;
    this.categories = categories;
    this.variants = variants;
  }

  // Slug/SKU uniqueness is enforced by the DB; the violation surfaces as 409 via ApiExceptionHandler.
  public AdminProductResponse create(ProductUpsertRequest req) {
    Product p = new Product();
    apply(p, req);
    return AdminProductResponse.from(products.saveAndFlush(p));
  }

  public AdminProductResponse update(Long id, ProductUpsertRequest req) {
    Product p = find(id);
    apply(p, req);
    return AdminProductResponse.from(products.saveAndFlush(p));
  }

  /** Atomic relative change, so concurrent orders/cancels are never overwritten. */
  public StockResponse adjustStock(Long variantId, int delta) {
    if (variants.adjustStock(variantId, delta) == 0) {
      if (!variants.existsById(variantId)) throw new NotFoundException("Không tìm thấy biến thể");
      throw new ConflictException("Tồn kho không đủ để giảm " + -delta);
    }
    return new StockResponse(variantId, variants.findById(variantId).orElseThrow().getStock());
  }

  public void archive(Long id) {
    find(id).setStatus(ProductStatus.ARCHIVED);
  }

  @Transactional(readOnly = true)
  public AdminProductResponse get(Long id) {
    return AdminProductResponse.from(find(id));
  }

  @Transactional(readOnly = true)
  public PageResponse<AdminProductResponse> search(ProductStatus status, String categorySlug, String q, Pageable pageable) {
    String cat = categorySlug == null || categorySlug.isBlank() ? null : categorySlug;
    String pattern = q == null || q.isBlank() ? null : "%" + q.strip().toLowerCase() + "%";
    return PageResponse.from(products.searchAdmin(status, cat, pattern, pageable), AdminProductResponse::from);
  }

  private Product find(Long id) {
    return products.findById(id).orElseThrow(() -> new NotFoundException("Không tìm thấy sản phẩm"));
  }

  private void apply(Product p, ProductUpsertRequest req) {
    p.setCategory(categories.findById(req.categoryId())
        .orElseThrow(() -> new NotFoundException("Không tìm thấy danh mục")));
    p.setSlug(req.effectiveSlug());
    p.setName(req.name().strip());
    p.setDescription(req.description());
    p.setMetaTitle(req.metaTitle());
    p.setMetaDescription(req.metaDescription());
    p.setStatus(req.status());

    p.getImages().clear();
    int order = 0;
    for (var in : req.images()) {
      ProductImage img = new ProductImage();
      img.setProduct(p);
      img.setUrl(in.url());
      img.setAlt(in.alt());
      img.setSortOrder(order++);
      p.getImages().add(img);
    }

    Map<Long, ProductVariant> existing = p.getVariants().stream()
        .collect(Collectors.toMap(ProductVariant::getId, Function.identity()));
    Set<Long> kept = new HashSet<>();
    for (var in : req.variants()) {
      ProductVariant v;
      if (in.id() == null) {
        v = new ProductVariant();
        v.setProduct(p);
        v.setStock(in.stock());
        p.getVariants().add(v);
      } else {
        v = existing.get(in.id());
        if (v == null) throw new NotFoundException("Không tìm thấy biến thể " + in.id());
        kept.add(in.id());
      }
      v.setSku(in.sku().strip());
      v.setColorName(in.colorName());
      v.setColorHex(in.colorHex());
      v.setStorage(in.storage());
      v.setPrice(in.price());
      v.setCompareAtPrice(in.compareAtPrice());
      v.setActive(in.active());
    }
    // Never deleted: order items keep pointing at them.
    existing.values().stream().filter(v -> !kept.contains(v.getId())).forEach(v -> v.setActive(false));
    p.recomputeMinPrice();
  }
}
