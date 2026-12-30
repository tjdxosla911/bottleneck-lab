package dev.m3.lab.demo.application.service;

import dev.m3.lab.demo.application.port.in.DemoAccessUseCase;
import dev.m3.lab.demo.application.port.in.ManageDemoAccessUseCase;
import dev.m3.lab.demo.application.port.in.RequestDemoUseCase;
import dev.m3.lab.demo.application.port.out.DemoAccessStorePort;
import dev.m3.lab.demo.domain.AccessDenied;
import dev.m3.lab.demo.domain.DemoRequest;
import dev.m3.lab.demo.domain.DemoToken;
import dev.m3.lab.global.web.AdminTokenGuard;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;

@Service
public class DemoAccessService implements DemoAccessUseCase, ManageDemoAccessUseCase, RequestDemoUseCase {

    static final int MAX_HOURS = 24 * 30, MAX_RUNS = 50;
    /** A visitor may leave at most this many requests a day. */
    static final int REQUESTS_PER_DAY = 3;

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String ALPHABET = "abcdefghjkmnpqrstuvwxyz23456789";

    private final DemoAccessStorePort store;
    private final AdminTokenGuard admin;

    public DemoAccessService(DemoAccessStorePort store, AdminTokenGuard admin) {
        this.store = store;
        this.admin = admin;
    }

    static String hash(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(token.strip().getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    @Override
    public Grant consume(String token) {
        if (token == null || token.isBlank()) throw new AccessDenied("시연 토큰을 입력하세요.");
        if (admin.allows(token.strip())) return new Grant(null);
        Instant now = Instant.now();
        DemoToken t = store.findToken(hash(token)).orElseThrow(() -> new AccessDenied("토큰이 맞지 않습니다."));
        if (!t.usable(now) || !store.useRun(t.id(), now)) {
            throw new AccessDenied(switch (t.status(now)) {
                case "만료" -> "토큰 사용 기간이 끝났습니다.";
                case "소진" -> "이 토큰의 실행 횟수(" + t.maxRuns() + "회)를 모두 썼습니다.";
                case "회수됨" -> "사용이 중지된 토큰입니다.";
                default -> "지금은 이 토큰으로 실행할 수 없습니다.";
            });
        }
        return new Grant(t.id());
    }

    @Override
    public void refund(Grant grant) {
        if (!grant.admin()) store.giveBackRun(grant.tokenId());
    }

    @Override
    public Issued issue(String label, int hours, int runs, Long requestId) {
        if (label == null || label.isBlank()) throw new IllegalArgumentException("받는 사람(라벨)을 입력해 주세요");
        if (hours < 1 || hours > MAX_HOURS) throw new IllegalArgumentException("유효 시간은 1~" + MAX_HOURS + "시간");
        if (runs < 1 || runs > MAX_RUNS) throw new IllegalArgumentException("실행 횟수는 1~" + MAX_RUNS + "회");
        StringBuilder sb = new StringBuilder("demo-");
        for (int i = 0; i < 20; i++) sb.append(ALPHABET.charAt(RANDOM.nextInt(ALPHABET.length())));
        String token = sb.toString();
        DemoToken info = store.insertToken(hash(token), DemoRequest.cut(label, 100), runs,
                Instant.now().plus(Duration.ofHours(hours)), requestId);
        if (requestId != null) store.setRequestStatus(requestId, "ISSUED");
        return new Issued(info, token);
    }

    @Override
    public void revoke(long tokenId) {
        store.revoke(tokenId);
    }

    @Override
    public void closeRequest(long requestId) {
        store.setRequestStatus(requestId, "CLOSED");
    }

    @Override
    public List<DemoToken> tokens() {
        return store.tokens();
    }

    @Override
    public List<DemoRequest> requests() {
        return store.requests();
    }

    @Override
    public long newRequests() {
        return store.countRequests("NEW");
    }

    @Override
    public String submit(String name, String org, String contact, String purpose, String ip) {
        String problem = DemoRequest.problem(name, contact);
        if (problem != null) return problem;
        Instant now = Instant.now();
        if (store.requestsFrom(ip, now.minus(Duration.ofDays(1))) >= REQUESTS_PER_DAY) {
            return "오늘은 요청을 더 받을 수 없습니다. 이메일로 연락해 주세요";
        }
        store.insertRequest(DemoRequest.cut(name, DemoRequest.NAME_MAX), DemoRequest.cut(org, DemoRequest.ORG_MAX),
                DemoRequest.cut(contact, DemoRequest.CONTACT_MAX), DemoRequest.cut(purpose, DemoRequest.PURPOSE_MAX), ip, now);
        return null;
    }
}
