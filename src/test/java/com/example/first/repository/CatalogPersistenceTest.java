package com.example.first.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase.Replace.NONE;

import com.example.first.TestcontainersConfig;
import com.example.first.entity.Category;
import com.example.first.entity.Product;
import com.example.first.entity.ProductStatus;
import com.example.first.entity.ProductVariant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.context.annotation.Import;

@DataJpaTest
@AutoConfigureTestDatabase(replace = NONE)
@Import(TestcontainersConfig.class)
class CatalogPersistenceTest {
  @Autowired TestEntityManager em;
  @Autowired CategoryRepository categories;
  @Autowired ProductVariantRepository variants;

  private Category category(String slug, String name) {
    Category c = new Category();
    c.setSlug(slug);
    c.setName(name);
    return em.persist(c);
  }

  private Product product(Category c, String slug) {
    Product p = new Product();
    p.setCategory(c);
    p.setSlug(slug);
    p.setName(slug);
    p.setStatus(ProductStatus.ACTIVE);
    return p;
  }

  private ProductVariant variant(Product p, String sku, long price, int stock, boolean active) {
    ProductVariant v = new ProductVariant();
    v.setProduct(p);
    v.setSku(sku);
    v.setPrice(price);
    v.setStock(stock);
    v.setActive(active);
    p.getVariants().add(v);
    return v;
  }

  @Test void persistsVietnameseAndEmoji() {
    category("dien-thoai", "Điện thoại 📱");
    em.flush();
    em.clear();
    assertThat(categories.findBySlug("dien-thoai").orElseThrow().getName()).isEqualTo("Điện thoại 📱");
  }

  @Test void decrementStockIsConditional() {
    Product p = product(category("c1", "C1"), "p1");
    ProductVariant v = variant(p, "SKU-1", 1000, 1, true);
    em.persist(p);
    em.flush();
    em.clear();
    Long id = v.getId();

    assertThat(variants.decrementStock(id, 2)).isZero();
    em.flush();
    em.clear();
    assertThat(em.find(ProductVariant.class, id).getStock()).isEqualTo(1);

    assertThat(variants.decrementStock(id, 1)).isEqualTo(1);
    em.flush();
    em.clear();
    assertThat(em.find(ProductVariant.class, id).getStock()).isZero();
  }

  @Test void recomputeMinPriceIgnoresInactive() {
    Product p = product(category("c2", "C2"), "p2");
    variant(p, "SKU-A", 30_000_000L, 1, true);
    variant(p, "SKU-B", 20_000_000L, 1, false);
    p.recomputeMinPrice();
    assertThat(p.getMinPrice()).isEqualTo(30_000_000L);
  }

  @Test void variantLabel() {
    ProductVariant v = new ProductVariant();
    v.setColorName("Titan xanh");
    v.setStorage("256GB");
    assertThat(v.label()).isEqualTo("Titan xanh · 256GB");
    v.setColorName(null);
    assertThat(v.label()).isEqualTo("256GB");
    v.setStorage(null);
    assertThat(v.label()).isNull();
  }
}
