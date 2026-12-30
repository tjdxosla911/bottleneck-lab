package dev.m3.lab.demo.domain;

import java.time.Instant;

/** A visitor asking for a live-demo token. status: NEW, ISSUED, CLOSED. */
public record DemoRequest(long id, Instant createdAt, String name, String org, String contact, String purpose,
                          String ip, String status) {

    public static final int NAME_MAX = 50, ORG_MAX = 100, CONTACT_MAX = 120, PURPOSE_MAX = 500;

    /** Null when the form is fine, otherwise what to fix. */
    public static String problem(String name, String contact) {
        if (name == null || name.isBlank()) return "이름을 입력해 주세요";
        if (contact == null || contact.isBlank()) return "연락받을 이메일이나 연락처를 입력해 주세요";
        return null;
    }

    public static String cut(String s, int max) {
        if (s == null) return null;
        String t = s.strip();
        if (t.isEmpty()) return null;
        return t.length() <= max ? t : t.substring(0, max);
    }
}
