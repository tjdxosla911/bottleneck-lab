package dev.m3.lab.event.adapter.out.persistence;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "event_order")
class EventOrderJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long productId;
    private String userId;
    private String variant;
    private LocalDateTime createdAt;

    protected EventOrderJpaEntity() {
    }

    EventOrderJpaEntity(Long productId, String userId, String variant) {
        this.productId = productId;
        this.userId = userId;
        this.variant = variant;
        this.createdAt = LocalDateTime.now();
    }
}
