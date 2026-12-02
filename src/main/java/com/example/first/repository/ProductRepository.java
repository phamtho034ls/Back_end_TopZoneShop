package com.example.first.repository;

import com.example.first.entity.Product;
import com.example.first.entity.ProductStatus;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductRepository extends JpaRepository<Product, Long> {
  Optional<Product> findBySlugAndStatus(String slug, ProductStatus status);

  Page<Product> findByStatusAndCategory_Slug(ProductStatus status, String categorySlug, Pageable pageable);

  Page<Product> findByStatus(ProductStatus status, Pageable pageable);

  /** All nullable; {@code namePattern} is a lower-case LIKE pattern. */
  @Query("select p from Product p where (:status is null or p.status = :status)"
      + " and (:categorySlug is null or p.category.slug = :categorySlug)"
      + " and (:namePattern is null or lower(p.name) like :namePattern)")
  Page<Product> searchAdmin(@Param("status") ProductStatus status, @Param("categorySlug") String categorySlug,
      @Param("namePattern") String namePattern, Pageable pageable);

  boolean existsBySlug(String slug);

  long countByCategory_Id(Long categoryId);
}
