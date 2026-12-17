package dev.m3.lab.event.adapter.out.persistence;

import jakarta.persistence.*;

@Entity
@Table(name = "event_product")
class EventProductJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;
    private Integer price;
    private Integer stock;

    protected EventProductJpaEntity() {
    }

    Long getId() { return id; }
    String getName() { return name; }
    Integer getPrice() { return price; }
    Integer getStock() { return stock; }
}
