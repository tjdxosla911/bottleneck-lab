package dev.m3.lab.dealer.adapter.in.web;

import dev.m3.lab.dealer.application.port.in.LoadDealerDashboardUseCase;
import dev.m3.lab.dealer.application.port.in.LoadDealerDashboardUseCase.Dashboard;
import dev.m3.lab.dealer.domain.DashboardBusy;
import dev.m3.lab.dealer.domain.DashboardVariant;
import dev.m3.lab.global.web.AdminTokenGuard;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/lab/dealer")
public class DealerLabController {

    private final LoadDealerDashboardUseCase dashboard;
    private final AdminTokenGuard guard;

    public DealerLabController(LoadDealerDashboardUseCase dashboard, AdminTokenGuard guard) {
        this.dashboard = dashboard;
        this.guard = guard;
    }

    /** Public: the page's "run it" buttons. With the lab token (benchmark runner) the demo gates are skipped. */
    @GetMapping("/dashboard")
    public ResponseEntity<?> load(@RequestParam String variant,
                                  @RequestHeader(value = "X-Lab-Token", required = false) String token) {
        DashboardVariant v;
        try {
            v = DashboardVariant.parse(variant);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        }
        try {
            Dashboard d = dashboard.load(v, guard.allows(token));
            return ResponseEntity.ok(d);
        } catch (DashboardBusy e) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body(Map.of("message", e.getMessage()));
        }
    }
}
