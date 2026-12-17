package dev.m3.lab.event.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface EventOrderJpaRepository extends JpaRepository<EventOrderJpaEntity, Long> {

    long countByProductIdAndVariant(Long productId, String variant);

    @Modifying
    @Query("delete from EventOrderJpaEntity o where o.productId = :productId")
    int deleteAllByProductId(@Param("productId") Long productId);
}
