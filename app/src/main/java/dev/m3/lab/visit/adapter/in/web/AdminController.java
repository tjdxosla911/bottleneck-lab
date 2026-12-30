package dev.m3.lab.visit.adapter.in.web;

import dev.m3.lab.visit.application.port.in.AdminLoginUseCase;
import dev.m3.lab.visit.application.port.in.AdminLoginUseCase.Result;
import dev.m3.lab.visit.application.port.in.TrafficQuery;
import dev.m3.lab.visit.application.port.in.VisitReportQuery;
import dev.m3.lab.visit.domain.Visit;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.format.DateTimeFormatter;
import java.util.function.Function;

/** Back office: who visited the public site, from where. Behind one admin password (ADMIN_PASSWORD). */
@Controller
class AdminController {

    static final String SESSION_KEY = "admin";

    private final AdminLoginUseCase login;
    private final VisitReportQuery report;
    private final TrafficQuery traffic;

    AdminController(AdminLoginUseCase login, VisitReportQuery report, TrafficQuery traffic) {
        this.login = login;
        this.report = report;
        this.traffic = traffic;
    }

    private static boolean signedIn(HttpSession session) {
        return session != null && session.getAttribute(SESSION_KEY) != null;
    }

    private static String clientIp(HttpServletRequest req) {
        String cf = req.getHeader("CF-Connecting-IP");
        return cf != null ? cf : req.getRemoteAddr();
    }

    @GetMapping("/admin")
    String home() {
        return "redirect:/admin/visits";
    }

    @GetMapping("/admin/login")
    String loginForm() {
        return "admin-login";
    }

    @PostMapping("/admin/login")
    String signIn(@RequestParam String password, HttpServletRequest req, Model model) {
        Result r = login.login(clientIp(req), password);
        if (r == Result.OK) {
            HttpSession old = req.getSession(false);
            if (old != null) old.invalidate();
            HttpSession session = req.getSession(true);
            session.setAttribute(SESSION_KEY, Boolean.TRUE);
            session.setMaxInactiveInterval(60 * 60 * 8);
            return "redirect:/admin/visits";
        }
        model.addAttribute("error", switch (r) {
            case LOCKED -> "실패가 많아 15분 동안 잠겼습니다";
            case DISABLED -> "관리자 비밀번호가 설정되지 않았습니다 (.env의 ADMIN_PASSWORD)";
            default -> "비밀번호가 맞지 않습니다";
        });
        return "admin-login";
    }

    @PostMapping("/admin/logout")
    String signOut(HttpSession session) {
        session.invalidate();
        return "redirect:/admin/login";
    }

    @GetMapping("/admin/password")
    String passwordForm(HttpServletRequest req) {
        return signedIn(req.getSession(false)) ? "admin-password" : "redirect:/admin/login";
    }

    @PostMapping("/admin/password")
    String changePassword(@RequestParam String current, @RequestParam String next, @RequestParam String confirm,
                          HttpServletRequest req, Model model) {
        if (!signedIn(req.getSession(false))) return "redirect:/admin/login";
        String problem = login.changePassword(clientIp(req), current, next, confirm);
        if (problem != null) {
            model.addAttribute("error", problem);
            return "admin-password";
        }
        req.getSession(false).invalidate();
        HttpSession session = req.getSession(true);
        session.setAttribute(SESSION_KEY, Boolean.TRUE);
        session.setMaxInactiveInterval(60 * 60 * 8);
        model.addAttribute("done", true);
        return "admin-password";
    }

    @GetMapping("/admin/visits")
    String visits(@RequestParam(defaultValue = "7") int days, @RequestParam(defaultValue = "false") boolean bots,
                  @RequestParam(defaultValue = "1") int h, HttpServletRequest req, Model model) {
        if (!signedIn(req.getSession(false))) return "redirect:/admin/login";
        model.addAttribute("r", report.report(days, bots));
        model.addAttribute("t", traffic.series(h));
        model.addAttribute("country", (Function<String, String>) Visit::countryName);
        model.addAttribute("time", DateTimeFormatter.ofPattern("MM-dd HH:mm:ss").withZone(Visit.KST));
        return "admin-visits";
    }
}
