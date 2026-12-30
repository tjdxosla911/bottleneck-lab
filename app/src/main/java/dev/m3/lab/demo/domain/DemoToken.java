package dev.m3.lab.demo.domain;

import java.time.Instant;

/** A limited live-demo token as the admin sees it (never the token itself). */
public record DemoToken(long id, String label, int maxRuns, int usedRuns, Instant expiresAt, boolean revoked,
                        Instant createdAt, Instant lastUsedAt, Long requestId) {

    public String status(Instant now) {
        if (revoked) return "회수됨";
        if (!expiresAt.isAfter(now)) return "만료";
        if (usedRuns >= maxRuns) return "소진";
        return "사용 가능";
    }

    public boolean usable(Instant now) {
        return "사용 가능".equals(status(now));
    }
}
