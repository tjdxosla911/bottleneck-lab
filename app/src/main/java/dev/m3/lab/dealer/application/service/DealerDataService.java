package dev.m3.lab.dealer.application.service;

import dev.m3.lab.dealer.application.port.in.ManageDealerDataUseCase;
import dev.m3.lab.dealer.application.port.out.DealerDataPort;
import dev.m3.lab.dealer.domain.DashboardVariant;
import dev.m3.lab.dealer.domain.DataSize;
import org.springframework.stereotype.Service;

@Service
public class DealerDataService implements ManageDealerDataUseCase {

    /** 500 dealers x 5 years is about 5 GB; the home server has room, but nothing on the page needs more. */
    static final int MAX_DEALERS = 500;

    static final int MAX_YEARS = 10;

    private final DealerDataPort port;

    public DealerDataService(DealerDataPort port) {
        this.port = port;
    }

    @Override
    public DataSize reseed(int dealers, int years) {
        if (dealers < 1 || dealers > MAX_DEALERS) {
            throw new IllegalArgumentException("dealers must be 1.." + MAX_DEALERS);
        }
        if (years < 1 || years > MAX_YEARS) {
            throw new IllegalArgumentException("years must be 1.." + MAX_YEARS);
        }
        port.reseed(dealers, years);
        return port.size();
    }

    @Override
    public DataSize size() {
        return port.size();
    }

    @Override
    public long blocksRead(DashboardVariant variant, int dealerId) {
        return port.blocksRead(variant.sql(), dealerId);
    }

    @Override
    public long beforeJoinRows(int dealerId) {
        return port.count(DashboardVariant.BEFORE_JOIN_ROWS, dealerId);
    }
}
