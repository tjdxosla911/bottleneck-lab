package dev.m3.lab.site;


import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.ResponseBody;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.ToIntFunction;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class SiteController {

    private final BenchResults benchResults;

    public SiteController(BenchResults benchResults) {
        this.benchResults = benchResults;
    }

    @GetMapping("/")
    public String home(Model model) {
        model.addAttribute("excel", pair(benchResults.load("excel-rush"), BenchRun::variant, 20, BenchRun::users));
        model.addAttribute("event", pair(
                benchResults.load("event-open", EventRun.class, EventRun::lab, EventRun::users, EventRun::variant),
                EventRun::variant, 1000, EventRun::users));
        return "home";
    }

    /** The BEFORE/AFTER runs for one user count, for the headline numbers on the cards. */
    private static <T> Map<String, T> pair(List<T> runs, Function<T, String> variant, int users, ToIntFunction<T> usersOf) {
        Map<String, T> m = new HashMap<>();
        runs.stream().filter(r -> usersOf.applyAsInt(r) == users).forEach(r -> m.put(variant.apply(r), r));
        return m;
    }

    @GetMapping("/labs/excel-rush")
    public String excelRush(Model model) {
        model.addAttribute("results", benchResults.load("excel-rush"));
        return "lab-excel";
    }

    @GetMapping(value = "/labs/series/{name}.json", produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public ResponseEntity<byte[]> series(@PathVariable String name) {
        byte[] json = benchResults.series(name);
        return json == null ? ResponseEntity.notFound().build() : ResponseEntity.ok(json);
    }

    @GetMapping("/labs/index-misuse")
    public String indexMisuse(Model model) {
        model.addAttribute("run", benchResults.loadSingle("query-cases"));
        return "lab-query";
    }

    @GetMapping("/live")
    public String live() {
        return "live";
    }

    @GetMapping("/about")
    public String about() {
        return "about";
    }

    @GetMapping("/architecture")
    public String architecture() {
        return "architecture";
    }

    @GetMapping("/labs/event-open")
    public String eventOpen(Model model) {
        model.addAttribute("results",
                benchResults.load("event-open", EventRun.class, EventRun::lab, EventRun::users, EventRun::variant));
        return "lab-event";
    }
}
