package dev.m3.lab.demo.adapter.in.web;

import dev.m3.lab.demo.application.port.in.ManageDemoAccessUseCase;
import dev.m3.lab.demo.application.port.in.ManageDemoAccessUseCase.Issued;
import dev.m3.lab.global.web.AdminSession;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/** Back office: visitors' demo requests, and the limited tokens issued to them. */
@Controller
class AdminDemoController {

    private final ManageDemoAccessUseCase access;

    AdminDemoController(ManageDemoAccessUseCase access) {
        this.access = access;
    }

    @GetMapping("/admin/demo")
    String page(HttpServletRequest req, Model model) {
        if (!AdminSession.signedIn(req)) return "redirect:/admin/login";
        model.addAttribute("requests", access.requests());
        model.addAttribute("tokens", access.tokens());
        model.addAttribute("now", Instant.now());
        model.addAttribute("time", DateTimeFormatter.ofPattern("MM-dd HH:mm").withZone(ZoneId.of("Asia/Seoul")));
        return "admin-demo";
    }

    @PostMapping("/admin/demo/issue")
    String issue(@RequestParam String label, @RequestParam(defaultValue = "24") int hours,
                 @RequestParam(defaultValue = "5") int runs, @RequestParam(required = false) Long requestId,
                 HttpServletRequest req, RedirectAttributes flash) {
        if (!AdminSession.signedIn(req)) return "redirect:/admin/login";
        try {
            Issued issued = access.issue(label, hours, runs, requestId);
            flash.addFlashAttribute("issued", issued);
        } catch (IllegalArgumentException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/demo";
    }

    @PostMapping("/admin/demo/tokens/{id}/revoke")
    String revoke(@PathVariable long id, HttpServletRequest req) {
        if (!AdminSession.signedIn(req)) return "redirect:/admin/login";
        access.revoke(id);
        return "redirect:/admin/demo";
    }

    @PostMapping("/admin/demo/requests/{id}/close")
    String close(@PathVariable long id, HttpServletRequest req) {
        if (!AdminSession.signedIn(req)) return "redirect:/admin/login";
        access.closeRequest(id);
        return "redirect:/admin/demo";
    }
}
