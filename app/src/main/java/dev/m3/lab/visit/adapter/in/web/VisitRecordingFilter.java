package dev.m3.lab.visit.adapter.in.web;

import dev.m3.lab.global.web.AdminSession;
import dev.m3.lab.visit.application.port.in.CountTrafficUseCase;
import dev.m3.lab.visit.application.port.in.RecordVisitUseCase;
import dev.m3.lab.visit.domain.Visit;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.FlashMap;
import org.springframework.web.servlet.support.RequestContextUtils;

import java.io.IOException;
import java.time.Instant;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Records page views and demo tries that came from the internet: only requests through the Cloudflare Tunnel carry
 * CF-Connecting-IP, so local benchmarks and the demo runner never show up. Pages (HTML), file downloads, the Lab 5
 * run buttons and PMS moves; the admin's own browsing is skipped.
 */
@Component
class VisitRecordingFilter extends OncePerRequestFilter {

    private static final Pattern LIVE_RUN = Pattern.compile("^/live/(event-open|excel-rush)/(before|after)$");

    private static final Pattern PMS_MOVE = Pattern.compile("^/pms/items/(\\d+)/moves$");

    private static final Pattern SKIP = Pattern.compile("^/(admin|lab/|actuator|css/|js/|img/|favicon|error)");

    private final RecordVisitUseCase visits;
    private final CountTrafficUseCase traffic;

    VisitRecordingFilter(RecordVisitUseCase visits, CountTrafficUseCase traffic) {
        this.visits = visits;
        this.traffic = traffic;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        long t0 = System.nanoTime();
        chain.doFilter(req, res);
        String ip = req.getHeader("CF-Connecting-IP");
        if (ip == null) return;
        String path = req.getRequestURI();
        long millis = (System.nanoTime() - t0) / 1_000_000;
        if (AdminSession.signedIn(req)) return; // the admin's own browsing is not traffic either
        if (!path.startsWith("/admin")) traffic.count(isPage(req, res, path), res.getStatus(), millis);
        Instant now = Instant.now();
        Tried tried = tried(req, res, path, (System.nanoTime() - t0) / 1e9);
        if (tried != null) {
            visits.record(Visit.action(now, ip, req.getHeader("CF-IPCountry"), req.getHeader("cf-ipcity"), path,
                    req.getHeader("Referer"), req.getHeader("User-Agent"), tried.action(), tried.result()));
            return;
        }
        if (!isPage(req, res, path)) return;
        visits.record(Visit.of(now, ip, req.getHeader("CF-IPCountry"), req.getHeader("cf-ipcity"), path,
                req.getHeader("Referer"), req.getHeader("User-Agent")));
    }

    /** A page view: a successful GET of an HTML page or a file download, outside the APIs and static assets. */
    private static boolean isPage(HttpServletRequest req, HttpServletResponse res, String path) {
        if (!"GET".equals(req.getMethod()) || res.getStatus() != 200 || SKIP.matcher(path).find()) return false;
        String type = res.getContentType();
        return path.startsWith("/files/") || (type != null && type.startsWith("text/html"));
    }

    private record Tried(String action, String result) { }

    /** What a demo request tried and how it went, or null when the request is not a demo try. */
    private static Tried tried(HttpServletRequest req, HttpServletResponse res, String path, double seconds) {
        if ("GET".equals(req.getMethod()) && "/lab/dealer/dashboard".equals(path)) {
            String variant = "after".equalsIgnoreCase(req.getParameter("variant")) ? "After" : "Before";
            String result = switch (res.getStatus()) {
                case 200 -> String.format(Locale.ROOT, "성공 %.2f초", seconds);
                case 429 -> "대기 (다른 사람 실행 중)";
                case 400 -> "잘못된 요청";
                default -> "HTTP " + res.getStatus();
            };
            return new Tried("Lab 5 · " + variant + " 실행", "대리점 " + req.getParameter("dealer") + " · " + result);
        }
        Matcher live = LIVE_RUN.matcher(path);
        if ("POST".equals(req.getMethod()) && live.matches()) {
            String lab = live.group(1).equals("event-open") ? "Lab 1" : "Lab 2";
            String variant = live.group(2).equals("after") ? "After" : "Before";
            return new Tried("라이브 시연 · " + lab + " " + variant,
                    res.getStatus() == 200 ? "시작" : res.getStatus() == 403 ? "토큰 거부" : "HTTP " + res.getStatus());
        }
        if ("POST".equals(req.getMethod()) && "/live/request".equals(path)) {
            return new Tried("시연 토큰 요청", "보냄");
        }
        Matcher m = PMS_MOVE.matcher(path);
        if ("POST".equals(req.getMethod()) && m.matches()) {
            FlashMap flash = RequestContextUtils.getOutputFlashMap(req);
            Object denied = flash == null ? null : flash.get("denied");
            boolean ok = flash != null && flash.get("ok") != null;
            String outcome = denied != null ? "거부: " + denied : ok ? "반영" : "HTTP " + res.getStatus();
            return new Tried("PMS · 업무 상태 변경", req.getParameter("as") + " · 업무 #" + m.group(1) + " · "
                    + req.getParameter("transition") + " → " + outcome);
        }
        return null;
    }
}
