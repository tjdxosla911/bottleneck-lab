package dev.m3.lab.dealer.application.service;

import dev.m3.lab.dealer.application.port.in.ManageDealerDataUseCase;
import dev.m3.lab.dealer.application.port.out.DealerDataPort;
import dev.m3.lab.dealer.domain.DashboardVariant;
import dev.m3.lab.dealer.domain.DataSize;
import org.springframework.stereotype.Service;

@Service
public class DealerDataService implements ManageDealerDataUseCase {

    /** 500 dealers is about 5 GB; the home server has room, but nothing on the page needs more. */
    static final int MAX_DEALERS = 500;

    private final DealerDataPort port;

    public DealerDataService(DealerDataPort port) {
        this.port = port;
    }

    @Override
    public DataSize reseed(int dealers) {
        if (dealers < 1 || dealers > MAX_DEALERS) {
            throw new IllegalArgumentException("dealers must be 1.." + MAX_DEALERS);
        }
        port.reseed(dealers);
        return port.size();
    }

    @Override
    public DataSize size() {
        return port.size();
    }

    @Override
    public long blocksRead(DashboardVariant variant) {
        return port.blocksRead(variant.sql());
    }
}
