package dev.m3.lab.event;

import jakarta.persistence.*;

@Entity
public class EventProduct {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;
    private Integer price;
    private Integer stock;

    protected EventProduct() {
    }

    /** Read-check-write in memory: correct alone, a lost update under concurrency. */
    public void decrease() {
        if (stock <= 0) {
            throw new SoldOutException();
        }
        stock--;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public Integer getPrice() { return price; }
    public Integer getStock() { return stock; }
}
