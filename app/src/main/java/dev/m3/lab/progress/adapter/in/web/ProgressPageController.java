package dev.m3.lab.progress.adapter.in.web;

import dev.m3.lab.progress.application.port.in.ExplainProgressUseCase;
import dev.m3.lab.site.BenchResults;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/** Project 1 is the small demo WBS: shown under the hardcoded code and under every published policy. */
@Controller
public class ProgressPageController {

    private static final long DEMO_PROJECT = 1;

    private final ExplainProgressUseCase explain;
    private final BenchResults benchResults;

    public ProgressPageController(ExplainProgressUseCase explain, BenchResults benchResults) {
        this.explain = explain;
        this.benchResults = benchResults;
    }

    @GetMapping("/labs/progress")
    public String page(Model model) {
        model.addAttribute("report", explain.explain(DEMO_PROJECT));
        model.addAttribute("bench", benchResults.loadSingle("progress-recalc"));
        return "lab-progress";
    }
}
