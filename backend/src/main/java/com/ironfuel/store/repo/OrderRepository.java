package com.ironfuel.store.repo;

import com.ironfuel.store.model.OrderEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OrderRepository extends JpaRepository<OrderEntity, String> {
    List<OrderEntity> findAllByOrderByCreatedAtDesc();
    List<OrderEntity> findByPhone(String phone);
}
