package com.example.first.repository;

import com.example.first.entity.ProductVariant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductVariantRepository extends JpaRepository<ProductVariant, Long> {
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query("update ProductVariant v set v.stock = v.stock - :qty where v.id = :id and v.stock >= :qty")
  int decrementStock(@Param("id") Long id, @Param("qty") int qty);

  /** 0 rows when the variant is unknown or the result would go negative. */
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query("update ProductVariant v set v.stock = v.stock + :delta where v.id = :id and v.stock + :delta >= 0")
  int adjustStock(@Param("id") Long id, @Param("delta") int delta);

  boolean existsBySku(String sku);
}
