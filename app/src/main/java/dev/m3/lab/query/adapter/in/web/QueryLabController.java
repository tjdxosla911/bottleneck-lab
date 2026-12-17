package dev.m3.lab.query.adapter.in.web;

import dev.m3.lab.global.web.AdminTokenGuard;
import dev.m3.lab.query.application.port.in.CompareQueryUseCase;
import dev.m3.lab.query.domain.Comparison;
import dev.m3.lab.query.domain.QueryCase;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.NoSuchElementException;

@RestController
@RequestMapping("/lab/query")
public class QueryLabController {

    private final CompareQueryUseCase compare;
    private final AdminTokenGuard guard;

    public QueryLabController(CompareQueryUseCase compare, AdminTokenGuard guard) {
        this.compare = compare;
        this.guard = guard;
    }

    @GetMapping("/cases")
    public List<QueryCase> cases() {
        return compare.cases();
    }

    /**
     * Token-protected: a BEFORE run may drop an index inside its (rolled-back) transaction,
     * which briefly locks the table for everyone else.
     */
    @GetMapping("/{caseId}")
    public ResponseEntity<Comparison> compare(@PathVariable String caseId,
                                              @RequestHeader(value = "X-Lab-Token", required = false) String token) {
        if (!guard.allows(token)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        try {
            return ResponseEntity.ok(compare.compare(caseId));
        } catch (NoSuchElementException e) {
            return ResponseEntity.notFound().build();
        }
    }
}
