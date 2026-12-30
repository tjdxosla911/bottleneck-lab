package dev.m3.lab.global.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

/** The signed-in admin, shared by every back-office page (visit log, demo tokens). */
public final class AdminSession {

    private static final String KEY = "admin";
    private static final int EIGHT_HOURS = 60 * 60 * 8;

    private AdminSession() { }

    public static boolean signedIn(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        return session != null && session.getAttribute(KEY) != null;
    }

    /** A fresh session id on every sign-in (no session fixation). */
    public static void signIn(HttpServletRequest req) {
        HttpSession old = req.getSession(false);
        if (old != null) old.invalidate();
        HttpSession session = req.getSession(true);
        session.setAttribute(KEY, Boolean.TRUE);
        session.setMaxInactiveInterval(EIGHT_HOURS);
    }

    /** The visitor's address: Cloudflare's header when the request came through the tunnel. */
    public static String clientIp(HttpServletRequest req) {
        String cf = req.getHeader("CF-Connecting-IP");
        return cf != null ? cf : req.getRemoteAddr();
    }
}
