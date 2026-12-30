package dev.m3.lab.dealer.application.port.in;

import dev.m3.lab.dealer.domain.DashboardVariant;
import dev.m3.lab.dealer.domain.DataSize;

/** Benchmark support: rebuild the fake data at a given size, and count the blocks a variant reads. */
public interface ManageDealerDataUseCase {

    DataSize reseed(int dealers, int years);

    DataSize size();

    /** Oracle session logical reads during one run of the variant's figures query for this dealer. */
    long blocksRead(DashboardVariant variant, int dealerId);

    /** Rows BEFORE's join builds for this dealer before aggregating. */
    long beforeJoinRows(int dealerId);
}
