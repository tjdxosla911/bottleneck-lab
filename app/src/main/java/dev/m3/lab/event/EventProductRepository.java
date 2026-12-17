package dev.m3.lab.event;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EventProductRepository extends JpaRepository<EventProduct, Long> {

    /** Atomic in the database: the row lock is held only for this single statement. */
    @Modifying
    @Query("update EventProduct p set p.stock = p.stock - 1 where p.id = :id and p.stock > 0")
    int decreaseIfAvailable(@Param("id") Long id);

    @Modifying
    @Query("update EventProduct p set p.stock = :stock where p.id = :id")
    int resetStock(@Param("id") Long id, @Param("stock") int stock);
}
