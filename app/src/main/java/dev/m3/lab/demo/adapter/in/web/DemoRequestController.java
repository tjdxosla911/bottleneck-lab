package dev.m3.lab.demo.adapter.in.web;

import dev.m3.lab.demo.application.port.in.RequestDemoUseCase;
import dev.m3.lab.global.web.AdminSession;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Map;

/** The "ask for a demo token" form on /live. */
@Controller
class DemoRequestController {

    private final RequestDemoUseCase requests;

    DemoRequestController(RequestDemoUseCase requests) {
        this.requests = requests;
    }

    @PostMapping("/live/request")
    String submit(@RequestParam(defaultValue = "") String name, @RequestParam(defaultValue = "") String org,
                  @RequestParam(defaultValue = "") String contact, @RequestParam(defaultValue = "") String purpose,
                  @RequestParam(defaultValue = "") String website, HttpServletRequest req, RedirectAttributes flash) {
        // "website" is a field people never see: only form-filling bots put something in it.
        String problem = website.isBlank()
                ? requests.submit(name, org, contact, purpose, AdminSession.clientIp(req))
                : null;
        if (problem != null) {
            flash.addFlashAttribute("requestError", problem);
            flash.addFlashAttribute("form", Map.of("name", name, "org", org, "contact", contact, "purpose", purpose));
        } else {
            flash.addFlashAttribute("requested", true);
        }
        return "redirect:/live#request";
    }
}
