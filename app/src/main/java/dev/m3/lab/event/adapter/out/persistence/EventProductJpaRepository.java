package dev.m3.lab.event.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface EventProductJpaRepository extends JpaRepository<EventProductJpaEntity, Long> {

    /** Atomic in the database: the row lock lasts for this one statement only. */
    @Modifying
    @Query("update EventProductJpaEntity p set p.stock = p.stock - 1 where p.id = :id and p.stock > 0")
    int decreaseIfAvailable(@Param("id") Long id);

    /** Blind overwrite with a value computed elsewhere. */
    @Modifying
    @Query("update EventProductJpaEntity p set p.stock = :stock where p.id = :id")
    int overwriteStock(@Param("id") Long id, @Param("stock") int stock);
}
