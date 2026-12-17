package dev.m3.lab.event.adapter.in.web;

import dev.m3.lab.event.application.port.in.ManageEventUseCase;
import dev.m3.lab.event.application.port.in.ManageEventUseCase.EventStats;
import dev.m3.lab.global.application.port.in.PoolStatusQuery;
import dev.m3.lab.global.application.port.in.PoolStatusQuery.PoolStatus;
import dev.m3.lab.global.web.AdminTokenGuard;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/lab/event")
public class EventMaintenanceController {

    private final ManageEventUseCase manage;
    private final PoolStatusQuery poolStatus;
    private final AdminTokenGuard guard;

    public EventMaintenanceController(ManageEventUseCase manage, PoolStatusQuery poolStatus, AdminTokenGuard guard) {
        this.manage = manage;
        this.poolStatus = poolStatus;
        this.guard = guard;
    }

    @PostMapping("/reset")
    public ResponseEntity<Map<String, Integer>> reset(@RequestHeader(value = "X-Lab-Token", required = false) String token,
                                                      @RequestParam(defaultValue = "100") int stock) {
        if (!guard.allows(token)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        manage.reset(EventOrderController.PRODUCT_ID, stock);
        return ResponseEntity.ok(Map.of("stock", stock));
    }

    @GetMapping("/stats")
    public EventStats stats() {
        return manage.stats(EventOrderController.PRODUCT_ID);
    }

    /** Answers even while the pool is exhausted: it never asks the DB. */
    @GetMapping("/pool")
    public Map<String, Integer> pool() {
        PoolStatus s = poolStatus.poolStatus();
        return Map.of("dbActive", s.active(), "dbWaiting", s.waiting());
    }
}
