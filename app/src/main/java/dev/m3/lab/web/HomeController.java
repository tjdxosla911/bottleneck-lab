package dev.m3.lab.web;

import dev.m3.lab.bench.BenchResults;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

    private final BenchResults benchResults;

    public HomeController(BenchResults benchResults) {
        this.benchResults = benchResults;
    }

    @GetMapping("/")
    public String home() {
        return "home";
    }

    @GetMapping("/labs/excel-rush")
    public String excelRush(Model model) {
        model.addAttribute("results", benchResults.load("excel-rush"));
        return "lab-excel";
    }
}
