package dev.m3.lab.event.application.service;

import dev.m3.lab.event.application.port.in.ViewProductUseCase;
import dev.m3.lab.event.application.port.out.LoadProductPort;
import dev.m3.lab.event.domain.EventProduct;
import dev.m3.lab.global.variant.Variant;
import org.springframework.stereotype.Service;

/** BEFORE: every page view is a DB query, competing for the same pool as the orders. */
@Service
public class DbProductViewService implements ViewProductUseCase {

    private final LoadProductPort loadProduct;

    public DbProductViewService(LoadProductPort loadProduct) {
        this.loadProduct = loadProduct;
    }

    @Override
    public Variant variant() {
        return Variant.BEFORE;
    }

    @Override
    public ProductView view(long productId) {
        EventProduct p = loadProduct.load(productId);
        return new ProductView(p.name(), p.price(), p.stock());
    }
}
