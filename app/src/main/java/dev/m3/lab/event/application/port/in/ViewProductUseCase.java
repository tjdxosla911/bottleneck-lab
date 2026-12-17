package dev.m3.lab.event.application.port.in;

import dev.m3.lab.global.variant.VariantSpecific;

/** The product detail page every visitor keeps opening during the event. */
public interface ViewProductUseCase extends VariantSpecific {

    ProductView view(long productId);

    record ProductView(String name, int price, long stock) {
    }
}
