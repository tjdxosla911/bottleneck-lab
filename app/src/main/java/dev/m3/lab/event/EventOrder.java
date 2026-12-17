package dev.m3.lab.event;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
public class EventOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long productId;
    private String userId;
    private String variant;
    private LocalDateTime createdAt;

    protected EventOrder() {
    }

    public EventOrder(Long productId, String userId, String variant) {
        this.productId = productId;
        this.userId = userId;
        this.variant = variant;
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
}
