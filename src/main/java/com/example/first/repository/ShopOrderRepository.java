package com.example.first.repository;

import com.example.first.entity.OrderStatus;
import com.example.first.entity.ShopOrder;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ShopOrderRepository extends JpaRepository<ShopOrder, Long> {
  Optional<ShopOrder> findByCode(String code);

  Optional<ShopOrder> findByCodeAndCustomerPhone(String code, String customerPhone);

  @Query("select o from ShopOrder o where (:status is null or o.status = :status)"
      + " and (:q is null or o.code = :q or o.customerPhone = :q)")
  Page<ShopOrder> search(@Param("status") OrderStatus status, @Param("q") String q, Pageable pageable);
}
