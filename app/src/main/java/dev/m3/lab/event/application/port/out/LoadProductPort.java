package dev.m3.lab.event.application.port.out;

import dev.m3.lab.event.domain.EventProduct;

public interface LoadProductPort {
    EventProduct load(long productId);
}
