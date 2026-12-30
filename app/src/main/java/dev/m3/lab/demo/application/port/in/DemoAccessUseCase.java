package dev.m3.lab.demo.application.port.in;

/** Who may start a live run: the admin token always, an issued token while it has runs left. */
public interface DemoAccessUseCase {

    /** A started run, to give back if it never really ran (another demo was busy). */
    record Grant(Long tokenId) {
        public boolean admin() { return tokenId == null; }
    }

    /** Uses up one run of the token; throws AccessDenied with the reason. */
    Grant consume(String token);

    void refund(Grant grant);
}
