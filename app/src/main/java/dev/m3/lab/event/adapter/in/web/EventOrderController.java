package dev.m3.lab.event.adapter.in.web;

import dev.m3.lab.event.application.port.in.PlaceOrderUseCase;
import dev.m3.lab.event.application.port.in.ViewProductUseCase;
import dev.m3.lab.event.application.port.in.ViewProductUseCase.ProductView;
import dev.m3.lab.event.domain.DuplicateOrderException;
import dev.m3.lab.event.domain.SoldOutException;
import dev.m3.lab.global.variant.Variant;
import dev.m3.lab.global.variant.VariantRegistry;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** Driving adapter. Knows HTTP, not how an order is processed: the variant picks the strategy. */
@RestController
@RequestMapping("/lab/event/{variant}")
public class EventOrderController {

    static final long PRODUCT_ID = 1L;

    private final VariantRegistry<PlaceOrderUseCase> placeOrder;
    private final VariantRegistry<ViewProductUseCase> viewProduct;

    public EventOrderController(List<PlaceOrderUseCase> placeOrder, List<ViewProductUseCase> viewProduct) {
        this.placeOrder = new VariantRegistry<>(placeOrder);
        this.viewProduct = new VariantRegistry<>(viewProduct);
    }

    @PostMapping("/order")
    public Map<String, String> order(@PathVariable Variant variant, @RequestParam String userId) {
        placeOrder.get(variant).placeOrder(PRODUCT_ID, userId);
        return Map.of("result", "ORDERED");
    }

    @GetMapping("/product")
    public ProductView product(@PathVariable Variant variant) {
        return viewProduct.get(variant).view(PRODUCT_ID);
    }

    @ExceptionHandler(SoldOutException.class)
    ResponseEntity<Map<String, String>> soldOut() {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("result", "SOLD_OUT"));
    }

    @ExceptionHandler(DuplicateOrderException.class)
    ResponseEntity<Map<String, String>> duplicate() {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("result", "DUPLICATE"));
    }
}
