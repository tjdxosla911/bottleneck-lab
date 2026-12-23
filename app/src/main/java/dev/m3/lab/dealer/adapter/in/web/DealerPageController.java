package dev.m3.lab.dealer.adapter.in.web;

import dev.m3.lab.dealer.domain.DashboardVariant;
import dev.m3.lab.site.BenchResults;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.function.Function;
import java.util.Map;

@Controller
public class DealerPageController {

    private final BenchResults benchResults;

    public DealerPageController(BenchResults benchResults) {
        this.benchResults = benchResults;
    }

    /** The recorded run (bench/run-dealer.py) plus the SQL the live buttons execute. */
    @GetMapping("/labs/dealer-dashboard")
    public String page(Model model) {
        Map<String, Object> run = benchResults.loadSingle("dealer-dashboard");
        model.addAttribute("run", run);
        model.addAttribute("main", run.get("scale") instanceof List<?> scale ? scale.stream()
                .filter(s -> s instanceof Map<?, ?> m && Integer.valueOf(100).equals(m.get("dealers")))
                .findFirst().orElse(null) : null);
        model.addAttribute("scale", index(run.get("scale"), m -> String.valueOf(m.get("dealers"))));
        model.addAttribute("rush", index(run.get("rush"), m -> m.get("variant") + "-" + m.get("users")));
        model.addAttribute("sqlBefore", DashboardVariant.BEFORE.sql());
        model.addAttribute("sqlAfter", DashboardVariant.AFTER.sql());
        return "lab-dealer";
    }

    /** JSON list of objects to a map by key, so the template can look rows up without SpEL selections. */
    private static Map<String, Map<?, ?>> index(Object list, Function<Map<?, ?>, String> key) {
        Map<String, Map<?, ?>> out = new LinkedHashMap<>();
        if (list instanceof List<?> l) {
            l.forEach(o -> { if (o instanceof Map<?, ?> m) out.put(key.apply(m), m); });
        }
        return out;
    }
}
