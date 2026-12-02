package com.example.first.repository;

import com.example.first.entity.Product;
import com.example.first.entity.ProductStatus;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductRepository extends JpaRepository<Product, Long> {
  Optional<Product> findBySlugAndStatus(String slug, ProductStatus status);

  Page<Product> findByStatusAndCategory_Slug(ProductStatus status, String categorySlug, Pageable pageable);

  Page<Product> findByStatus(ProductStatus status, Pageable pageable);

  boolean existsBySlug(String slug);

  long countByCategory_Id(Long categoryId);
}
