package dev.m3.lab.global.variant;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Strategy lookup: picks the BEFORE or AFTER implementation of a port.
 * Fails fast at startup if a variant is missing or registered twice.
 */
public final class VariantRegistry<T extends VariantSpecific> {

    private final Map<Variant, T> byVariant = new EnumMap<>(Variant.class);

    public VariantRegistry(List<T> implementations) {
        for (T impl : implementations) {
            T previous = byVariant.put(impl.variant(), impl);
            if (previous != null) {
                throw new IllegalStateException("Two implementations for " + impl.variant()
                        + ": " + previous.getClass().getSimpleName() + ", " + impl.getClass().getSimpleName());
            }
        }
        for (Variant v : Variant.values()) {
            if (!byVariant.containsKey(v)) {
                throw new IllegalStateException("No implementation for " + v);
            }
        }
    }

    public T get(Variant variant) {
        return byVariant.get(variant);
    }
}
