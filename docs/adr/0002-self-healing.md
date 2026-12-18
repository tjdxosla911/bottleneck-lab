# ADR-0002: Self-healing with a visible recovery popup

- Status: accepted
- Date: 2026-12-18

## Context

The site is public (Cloudflare Tunnel to a home server). The live demo deliberately overloads a server:
a BEFORE run is meant to take it down. Two failure shapes matter:

1. **The process dies** (OutOfMemoryError). Docker's restart policy already handles this, but only if the
   JVM actually exits. By default a JVM that hits OOM keeps limping.
2. **The process lives but answers nobody** (GC thrash, every request waiting on a pool). Docker marks such
   a container `unhealthy` and never restarts it. This is the common shape in practice.

A visitor (or an interviewer) also needs to *see* what happened, instead of staring at a spinner.

## Decision

- `-XX:+ExitOnOutOfMemoryError` on the demo server: OOM becomes a clean exit, and the restart policy
  brings the container back.
- `SelfWatchdog` (in `global/support`): a platform daemon thread probes the app's own
  `/actuator/health/liveness` (no DB involved) every 2 s. After N seconds without an answer it calls
  `Runtime.halt`, turning case 2 into case 1. N = 15 s for the demo server, 60 s for the site.
- A popup (`popup.js`): *overload detected → safe restart → recovered*, with the elapsed downtime.
  - On every page, a quiet health check every 15 s; two misses in a row raise it.
  - On the live demo, 3 s of silence from the demo server raises it (one slow reading under load does not).
  - Recovery wording is honest: the demo server's uptime tells a real restart ("재시작 완료") from
    recovering on its own ("정상 복구"). The popup never claims a restart that did not happen.
- Public safety: from the internet (requests carrying `CF-Connecting-IP`), load endpoints need the admin
  token, and actuator endpoints other than `health` are hidden (`PublicExposureFilter`).

## Alternatives considered

- **autoheal container** (restarts containers Docker marks unhealthy): also covers a fully frozen process,
  but needs the Docker socket, which is root-equivalent on the host. Not worth it for this site.
- **Only Docker healthcheck**: reports, never restarts. Not enough by itself.

## Consequences

- A hung server comes back within about N + 10 seconds with no human involved.
- Limitation: if the whole process freezes (including the watchdog thread, e.g. SIGSTOP), nothing inside
  it can react. That is the case autoheal would cover.
- The site's 60 s threshold is deliberately patient so local benchmarks that stall the main app on purpose
  are not cut short.
