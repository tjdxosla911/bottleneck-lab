package dev.m3.lab.dealer.adapter.in.web;

import dev.m3.lab.dealer.application.port.in.LoadDealerDashboardUseCase;
import dev.m3.lab.dealer.application.port.in.LoadDealerDashboardUseCase.Dashboard;
import dev.m3.lab.dealer.application.port.in.ManageDealerDataUseCase;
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
    private final ManageDealerDataUseCase data;
    private final AdminTokenGuard guard;

    public DealerLabController(LoadDealerDashboardUseCase dashboard, ManageDealerDataUseCase data, AdminTokenGuard guard) {
        this.dashboard = dashboard;
        this.data = data;
        this.guard = guard;
    }

    /** Public: the page's "run it" buttons. With the lab token (benchmark runner) the demo gates are skipped. */
    @GetMapping("/dashboard")
    public ResponseEntity<?> load(@RequestParam String variant, @RequestParam(defaultValue = "1") int dealer,
                                  @RequestHeader(value = "X-Lab-Token", required = false) String token) {
        DashboardVariant v;
        try {
            v = DashboardVariant.parse(variant);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        }
        try {
            Dashboard d = dashboard.load(v, dealer, guard.allows(token));
            return ResponseEntity.ok(d);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("message", "없는 대리점입니다"));
        } catch (DashboardBusy e) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body(Map.of("message", e.getMessage()));
        }
    }

    /** Token-protected: rebuilds millions of rows (bench/RunDealer.java calls this per data size). */
    @PostMapping("/seed")
    public ResponseEntity<?> seed(@RequestParam int dealers, @RequestParam int years,
                                  @RequestHeader(value = "X-Lab-Token", required = false) String token) {
        if (!guard.allows(token)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        try {
            return ResponseEntity.ok(data.reseed(dealers, years));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    @GetMapping("/size")
    public ResponseEntity<?> size(@RequestHeader(value = "X-Lab-Token", required = false) String token) {
        return guard.allows(token) ? ResponseEntity.ok(data.size()) : ResponseEntity.status(HttpStatus.FORBIDDEN).build();
    }

    /** Token-protected: runs the query for real and reports the session logical reads it caused. */
    @GetMapping("/blocks")
    public ResponseEntity<?> blocks(@RequestParam String variant, @RequestParam int dealer,
                                    @RequestHeader(value = "X-Lab-Token", required = false) String token) {
        if (!guard.allows(token)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        return ResponseEntity.ok(Map.of("blocks", data.blocksRead(DashboardVariant.parse(variant), dealer)));
    }

    /** Token-protected: how many rows the BEFORE join multiplies into for this dealer. */
    @GetMapping("/join-rows")
    public ResponseEntity<?> joinRows(@RequestParam int dealer,
                                      @RequestHeader(value = "X-Lab-Token", required = false) String token) {
        if (!guard.allows(token)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        return ResponseEntity.ok(Map.of("rows", data.beforeJoinRows(dealer)));
    }
}
