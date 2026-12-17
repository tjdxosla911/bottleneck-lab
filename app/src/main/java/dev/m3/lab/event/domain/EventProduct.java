package dev.m3.lab.event.domain;

/** A limited-stock event product. Immutable: a stock change yields a new value. */
public record EventProduct(long id, String name, int price, int stock) {

    public EventProduct {
        if (stock < 0) {
            throw new IllegalArgumentException("stock must not be negative: " + stock);
        }
    }

    public boolean soldOut() {
        return stock == 0;
    }

    /** The business rule: you cannot sell below zero. */
    public EventProduct decreased() {
        if (soldOut()) {
            throw new SoldOutException();
        }
        return new EventProduct(id, name, price, stock - 1);
    }
}
