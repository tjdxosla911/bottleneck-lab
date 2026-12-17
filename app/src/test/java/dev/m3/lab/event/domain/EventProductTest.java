package dev.m3.lab.event.domain;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EventProductTest {

    @Test
    void decreasing_returns_a_new_value_with_one_less() {
        EventProduct p = new EventProduct(1, "shoes", 99_000, 2);

        assertThat(p.decreased().stock()).isEqualTo(1);
        assertThat(p.stock()).isEqualTo(2);
    }

    @Test
    void cannot_sell_below_zero() {
        EventProduct p = new EventProduct(1, "shoes", 99_000, 0);

        assertThat(p.soldOut()).isTrue();
        assertThatThrownBy(p::decreased).isInstanceOf(SoldOutException.class);
    }

    @Test
    void negative_stock_is_rejected() {
        assertThatThrownBy(() -> new EventProduct(1, "shoes", 99_000, -1))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
