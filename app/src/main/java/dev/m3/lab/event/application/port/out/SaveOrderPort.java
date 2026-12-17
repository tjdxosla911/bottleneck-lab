package dev.m3.lab.event.application.port.out;

import dev.m3.lab.event.domain.Order;

public interface SaveOrderPort {
    void save(Order order);
}
