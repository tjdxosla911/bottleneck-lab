package dev.m3.lab.dealer.application.port.out;

import dev.m3.lab.dealer.domain.DataSize;

public interface DealerDataPort {

    void reseed(int dealers, int years);

    DataSize size();

    long blocksRead(String sql, int dealerId);

    long count(String sql, int dealerId);
}
