package dev.m3.lab.event.domain;

import dev.m3.lab.global.variant.Variant;

import java.util.Objects;

/** One accepted order. {@code variant} records which implementation took it. */
public record Order(long productId, String userId, Variant variant) {

    public Order {
        Objects.requireNonNull(userId, "userId");
        Objects.requireNonNull(variant, "variant");
        if (userId.isBlank()) {
            throw new IllegalArgumentException("userId must not be blank");
        }
    }
}
