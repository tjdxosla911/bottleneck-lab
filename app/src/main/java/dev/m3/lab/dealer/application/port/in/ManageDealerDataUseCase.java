package dev.m3.lab.dealer.application.port.in;

import dev.m3.lab.dealer.domain.DashboardVariant;
import dev.m3.lab.dealer.domain.DataSize;

/** Benchmark support: rebuild the fake data at a given size, and count the blocks a variant reads. */
public interface ManageDealerDataUseCase {

    DataSize reseed(int dealers);

    DataSize size();

    /** Shared blocks (hit + read) the whole statement touched, from EXPLAIN (ANALYZE, BUFFERS). */
    long blocksRead(DashboardVariant variant);
}
