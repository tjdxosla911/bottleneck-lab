package dev.m3.lab.event.application.port.out;

import dev.m3.lab.event.domain.Order;

/**
 * Atomically takes one unit from the stored stock and records the order.
 * @return false if the stock was already zero (nothing is written)
 */
public interface ConfirmOrderPort {
    boolean confirm(Order order);
}
