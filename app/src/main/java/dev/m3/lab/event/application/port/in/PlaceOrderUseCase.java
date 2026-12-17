package dev.m3.lab.event.application.port.in;

import dev.m3.lab.global.variant.VariantSpecific;

/**
 * Place one order for a limited event product.
 * Throws {@code SoldOutException} or {@code DuplicateOrderException} for business rejections.
 */
public interface PlaceOrderUseCase extends VariantSpecific {
    void placeOrder(long productId, String userId);
}
