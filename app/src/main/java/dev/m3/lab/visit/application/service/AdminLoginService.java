package dev.m3.lab.visit.application.service;

import dev.m3.lab.visit.application.port.in.AdminLoginUseCase;
import dev.m3.lab.visit.application.port.out.AdminCredentialPort;
import dev.m3.lab.visit.domain.PasswordHash;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * One admin. The password is the stored hash once it has been changed on the page; until then the
 * ADMIN_PASSWORD environment variable (empty and nothing stored = back office off).
 */
@Service
public class AdminLoginService implements AdminLoginUseCase {

    static final int MAX_FAILURES = 5;
    static final Duration LOCKOUT = Duration.ofMinutes(15);

    private final byte[] initial;
    private final AdminCredentialPort credentials;
    private final ConcurrentHashMap<String, Failures> failures = new ConcurrentHashMap<>();

    private record Failures(int count, Instant last) { }

    public AdminLoginService(@Value("${lab.admin-password:}") String initial, AdminCredentialPort credentials) {
        this.initial = initial.getBytes(StandardCharsets.UTF_8);
        this.credentials = credentials;
    }

    @Override
    public Result login(String clientIp, String presented) {
        Optional<PasswordHash> stored = credentials.load();
        if (stored.isEmpty() && initial.length == 0) return Result.DISABLED;
        Instant now = Instant.now();
        if (locked(clientIp, now)) return Result.LOCKED;
        if (presented != null && matches(stored, presented)) {
            failures.remove(clientIp);
            return Result.OK;
        }
        failures.merge(clientIp, new Failures(1, now), (old, one) ->
                old.last().plus(LOCKOUT).isAfter(now) ? new Failures(old.count() + 1, now) : one);
        if (failures.size() > 10_000) failures.clear();
        return Result.WRONG;
    }

    @Override
    public String changePassword(String clientIp, String current, String next, String confirm) {
        switch (login(clientIp, current)) {
            case LOCKED -> { return "실패가 많아 15분 동안 잠겼습니다"; }
            case WRONG -> { return "현재 비밀번호가 맞지 않습니다"; }
            case DISABLED -> { return "관리자 비밀번호가 설정되지 않았습니다"; }
            case OK -> { }
        }
        String weak = PasswordHash.weakness(next);
        if (weak != null) return weak;
        if (!next.equals(confirm)) return "새 비밀번호 두 칸이 서로 다릅니다";
        if (next.equals(current)) return "지금과 다른 비밀번호를 입력해 주세요";
        credentials.save(PasswordHash.of(next));
        return null;
    }

    private boolean locked(String clientIp, Instant now) {
        Failures f = failures.get(clientIp);
        return f != null && f.count() >= MAX_FAILURES && f.last().plus(LOCKOUT).isAfter(now);
    }

    private boolean matches(Optional<PasswordHash> stored, String presented) {
        return stored.map(h -> h.matches(presented))
                .orElseGet(() -> MessageDigest.isEqual(initial, presented.getBytes(StandardCharsets.UTF_8)));
    }
}
