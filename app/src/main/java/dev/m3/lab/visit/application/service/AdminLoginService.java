package dev.m3.lab.visit.application.service;

import dev.m3.lab.visit.application.port.in.AdminLoginUseCase;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;

/** One shared admin password from the environment (ADMIN_PASSWORD); empty means the back office is off. */
@Service
public class AdminLoginService implements AdminLoginUseCase {

    static final int MAX_FAILURES = 5;
    static final Duration LOCKOUT = Duration.ofMinutes(15);

    private final byte[] password;
    private final ConcurrentHashMap<String, Failures> failures = new ConcurrentHashMap<>();

    private record Failures(int count, Instant last) { }

    public AdminLoginService(@Value("${lab.admin-password:}") String password) {
        this.password = password.getBytes(StandardCharsets.UTF_8);
    }

    @Override
    public Result login(String clientIp, String presented) {
        if (password.length == 0) return Result.DISABLED;
        Instant now = Instant.now();
        Failures f = failures.get(clientIp);
        if (f != null && f.count() >= MAX_FAILURES && f.last().plus(LOCKOUT).isAfter(now)) return Result.LOCKED;
        if (presented != null && MessageDigest.isEqual(password, presented.getBytes(StandardCharsets.UTF_8))) {
            failures.remove(clientIp);
            return Result.OK;
        }
        failures.merge(clientIp, new Failures(1, now), (old, one) ->
                old.last().plus(LOCKOUT).isAfter(now) ? new Failures(old.count() + 1, now) : one);
        if (failures.size() > 10_000) failures.clear();
        return Result.WRONG;
    }
}
