package dev.m3.lab.demo.application.port.in;

import dev.m3.lab.demo.domain.DemoRequest;
import dev.m3.lab.demo.domain.DemoToken;

import java.util.List;

/** Back office: requests from visitors, issuing and revoking limited tokens. */
public interface ManageDemoAccessUseCase {

    /** token: shown to the admin once and never stored. */
    record Issued(DemoToken info, String token) { }

    Issued issue(String label, int hours, int runs, Long requestId);

    void revoke(long tokenId);

    void closeRequest(long requestId);

    List<DemoToken> tokens();

    List<DemoRequest> requests();

    long newRequests();
}
