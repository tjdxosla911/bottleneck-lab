package dev.m3.lab.visit.adapter.in.web;

import dev.m3.lab.visit.application.port.in.RecordVisitUseCase;
import dev.m3.lab.visit.domain.Visit;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.util.regex.Pattern;

/**
 * Records page views that came from the internet: only requests through the Cloudflare Tunnel carry
 * CF-Connecting-IP, so local benchmarks and the demo runner never show up. Pages (HTML) and file downloads only;
 * the admin's own browsing is skipped.
 */
@Component
class VisitRecordingFilter extends OncePerRequestFilter {

    private static final Pattern SKIP = Pattern.compile("^/(admin|lab/|actuator|css/|js/|img/|favicon|error)");

    private final RecordVisitUseCase visits;

    VisitRecordingFilter(RecordVisitUseCase visits) {
        this.visits = visits;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        chain.doFilter(req, res);
        String ip = req.getHeader("CF-Connecting-IP");
        String path = req.getRequestURI();
        if (ip == null || !"GET".equals(req.getMethod()) || res.getStatus() != 200 || SKIP.matcher(path).find()) return;
        String type = res.getContentType();
        if (!path.startsWith("/files/") && (type == null || !type.startsWith("text/html"))) return;
        HttpSession session = req.getSession(false);
        if (session != null && session.getAttribute(AdminController.SESSION_KEY) != null) return;
        visits.record(Visit.of(Instant.now(), ip, req.getHeader("CF-IPCountry"), req.getHeader("cf-ipcity"), path,
                req.getHeader("Referer"), req.getHeader("User-Agent")));
    }
}
