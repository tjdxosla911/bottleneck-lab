package dev.m3.lab.event;

import org.springframework.data.jpa.repository.JpaRepository;

public interface EventOrderRepository extends JpaRepository<EventOrder, Long> {

    long countByProductIdAndVariant(Long productId, String variant);

    long deleteByProductId(Long productId);
}
