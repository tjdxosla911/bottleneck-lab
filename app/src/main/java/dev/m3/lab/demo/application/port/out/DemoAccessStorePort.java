package dev.m3.lab.demo.application.port.out;

import dev.m3.lab.demo.domain.DemoRequest;
import dev.m3.lab.demo.domain.DemoToken;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface DemoAccessStorePort {

    DemoToken insertToken(String tokenHash, String label, int maxRuns, Instant expiresAt, Long requestId);

    Optional<DemoToken> findToken(String tokenHash);

    /** One run used, atomically, only if the token is still usable at now; false when it was not. */
    boolean useRun(long tokenId, Instant now);

    void giveBackRun(long tokenId);

    void revoke(long tokenId);

    List<DemoToken> tokens();

    DemoRequest insertRequest(String name, String org, String contact, String purpose, String ip, Instant at);

    long requestsFrom(String ip, Instant since);

    void setRequestStatus(long requestId, String status);

    List<DemoRequest> requests();

    long countRequests(String status);
}
