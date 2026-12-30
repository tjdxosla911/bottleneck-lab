package dev.m3.lab.demo.adapter.out.persistence;

import dev.m3.lab.demo.adapter.out.persistence.DemoAccessEntities.DemoRequestJpa;
import dev.m3.lab.demo.adapter.out.persistence.DemoAccessEntities.DemoTokenJpa;
import dev.m3.lab.demo.application.port.out.DemoAccessStorePort;
import dev.m3.lab.demo.domain.DemoRequest;
import dev.m3.lab.demo.domain.DemoToken;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Component
class DemoAccessPersistenceAdapter implements DemoAccessStorePort {

    private final DemoTokenRepository tokens;
    private final DemoRequestRepository requests;

    DemoAccessPersistenceAdapter(DemoTokenRepository tokens, DemoRequestRepository requests) {
        this.tokens = tokens;
        this.requests = requests;
    }

    private static DemoToken token(DemoTokenJpa j) {
        return new DemoToken(j.id, j.label, j.maxRuns, j.usedRuns, j.expiresAt, j.revoked, j.createdAt, j.lastUsedAt,
                j.requestId);
    }

    private static DemoRequest request(DemoRequestJpa j) {
        return new DemoRequest(j.id, j.createdAt, j.name, j.org, j.contact, j.purpose, j.ip, j.status);
    }

    @Override
    public DemoToken insertToken(String tokenHash, String label, int maxRuns, Instant expiresAt, Long requestId) {
        return token(tokens.save(new DemoTokenJpa(tokenHash, label, maxRuns, expiresAt, requestId)));
    }

    @Override
    public Optional<DemoToken> findToken(String tokenHash) {
        return tokens.findByTokenHash(tokenHash).map(DemoAccessPersistenceAdapter::token);
    }

    @Override
    public boolean useRun(long tokenId, Instant now) {
        return tokens.useRun(tokenId, now) == 1;
    }

    @Override
    public void giveBackRun(long tokenId) {
        tokens.giveBackRun(tokenId);
    }

    @Override
    public void revoke(long tokenId) {
        tokens.revoke(tokenId);
    }

    @Override
    public List<DemoToken> tokens() {
        return tokens.findAllByOrderByCreatedAtDesc().stream().map(DemoAccessPersistenceAdapter::token).toList();
    }

    @Override
    public DemoRequest insertRequest(String name, String org, String contact, String purpose, String ip, Instant at) {
        return request(requests.save(new DemoRequestJpa(name, org, contact, purpose, ip, at)));
    }

    @Override
    public long requestsFrom(String ip, Instant since) {
        return requests.countByIpAndCreatedAtAfter(ip, since);
    }

    @Override
    public void setRequestStatus(long requestId, String status) {
        requests.setStatus(requestId, status);
    }

    @Override
    public List<DemoRequest> requests() {
        return requests.findTop100ByOrderByCreatedAtDesc().stream().map(DemoAccessPersistenceAdapter::request).toList();
    }

    @Override
    public long countRequests(String status) {
        return requests.countByStatus(status);
    }
}
