package dev.m3.lab.global.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.regex.Pattern;

/**
 * The site is public through a Cloudflare Tunnel. Requests from the internet carry CF-Connecting-IP;
 * local benchmarks (k6) and the demo runner do not. From the internet, endpoints that create real load
 * (the BEFORE variants exist to take the server down) need the admin token, and metrics stay private.
 */
@Component
public class PublicExposureFilter extends OncePerRequestFilter {

    private static final Pattern LOAD = Pattern.compile(
            "^/lab/event/[^/]+/order$|^/lab/excel/(before|after)$");
    private static final Pattern PRIVATE = Pattern.compile("^/actuator/(?!health$).*");

    private final AdminTokenGuard guard;

    public PublicExposureFilter(AdminTokenGuard guard) {
        this.guard = guard;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        if (req.getHeader("CF-Connecting-IP") != null) {
            String path = req.getRequestURI();
            if (PRIVATE.matcher(path).find()) {
                res.sendError(HttpServletResponse.SC_NOT_FOUND);
                return;
            }
            if (LOAD.matcher(path).find() && !guard.allows(req.getHeader("X-Lab-Token"))) {
                res.sendError(HttpServletResponse.SC_FORBIDDEN,
                        "load endpoints are disabled on the public site; see the recorded runs on the page");
                return;
            }
        }
        chain.doFilter(req, res);
    }
}
