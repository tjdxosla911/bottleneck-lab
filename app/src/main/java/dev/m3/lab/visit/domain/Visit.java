package dev.m3.lab.visit.domain;

import java.net.URI;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * One page view, or one demo try (kind ACTION, with what was tried and how it went), from the internet.
 * country/city come from Cloudflare's visitor headers and may be null.
 */
public record Visit(Instant at, String ip, String country, String city, String path, String referrer,
                    String userAgent, boolean bot, Kind kind, String action, String result) {

    public enum Kind { PAGE, ACTION }

    public static final ZoneId KST = ZoneId.of("Asia/Seoul");

    private static final Pattern BOT = Pattern.compile(
            "bot|crawl|spider|slurp|facebookexternalhit|preview|curl|wget|python|java/|go-http|okhttp|headless|scan|monitor|uptime",
            Pattern.CASE_INSENSITIVE);

    public static Visit of(Instant at, String ip, String country, String city, String path, String referrer, String userAgent) {
        return new Visit(at, ip, blankToNull(country), blankToNull(city), cut(path, 300), cut(blankToNull(referrer), 500),
                cut(blankToNull(userAgent), 400), userAgent == null || userAgent.isBlank() || BOT.matcher(userAgent).find(),
                Kind.PAGE, null, null);
    }

    /** A demo try: action says what was tried ("Lab 5 · After · 대리점 025"), result how it went. */
    public static Visit action(Instant at, String ip, String country, String city, String path, String referrer,
                               String userAgent, String action, String result) {
        Visit v = of(at, ip, country, city, path, referrer, userAgent);
        return new Visit(v.at, v.ip, v.country, v.city, v.path, v.referrer, v.userAgent, v.bot, Kind.ACTION,
                cut(action, 200), cut(result, 120));
    }

    public LocalDate day() {
        return at.atZone(KST).toLocalDate();
    }

    /** The public site itself: a referrer from here is a move between its own pages, not an inflow. */
    public static final String SITE_HOST = "bn.bestrealinfo.com";

    /** "google.com" from "https://www.google.com/search?q=…"; null when there is no referrer or it is this site. */
    public String referrerHost() {
        if (referrer == null) return null;
        try {
            String host = URI.create(referrer).getHost();
            if (host == null || SITE_HOST.equals(host)) return null;
            return cut(host.startsWith("www.") ? host.substring(4) : host, 200);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    public boolean fromThisSite() {
        return referrer != null && referrer.startsWith("https://" + SITE_HOST + "/");
    }

    /** "Chrome · Windows": enough to tell visitors apart on the admin page, not a full user-agent parser. */
    public String agentLabel() {
        if (userAgent == null) return "-";
        String ua = userAgent;
        String browser = ua.contains("Edg/") ? "Edge" : ua.contains("Whale/") ? "Whale" : ua.contains("SamsungBrowser") ? "Samsung"
                : ua.contains("KAKAOTALK") ? "KakaoTalk" : ua.contains("NAVER") ? "Naver" : ua.contains("Chrome/") ? "Chrome"
                : ua.contains("Firefox/") ? "Firefox" : ua.contains("Safari/") ? "Safari" : null;
        String os = ua.contains("Windows") ? "Windows" : ua.contains("Android") ? "Android"
                : ua.contains("iPhone") || ua.contains("iPad") ? "iOS" : ua.contains("Mac OS") ? "Mac" : ua.contains("Linux") ? "Linux" : null;
        if (browser == null) return cut(ua, 40);
        return os == null ? browser : browser + " · " + os;
    }

    /** "대한민국 (KR)". */
    public static String countryName(String code) {
        if (code == null || code.length() != 2 || "XX".equals(code) || "T1".equals(code)) return code == null ? "-" : code;
        String name = Locale.of("", code).getDisplayCountry(Locale.KOREAN);
        return name.isBlank() || name.equals(code) ? code : name + " (" + code + ")";
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.strip();
    }

    private static String cut(String s, int max) {
        return s == null || s.length() <= max ? s : s.substring(0, max);
    }
}
