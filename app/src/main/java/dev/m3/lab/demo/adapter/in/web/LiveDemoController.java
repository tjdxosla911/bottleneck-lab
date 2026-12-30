package dev.m3.lab.demo.adapter.in.web;

import dev.m3.lab.demo.application.port.in.DemoAccessUseCase;
import dev.m3.lab.demo.application.port.in.DemoAccessUseCase.Grant;
import dev.m3.lab.demo.domain.AccessDenied;
import dev.m3.lab.demo.application.port.in.RunDemoUseCase;
import dev.m3.lab.demo.application.port.in.RunDemoUseCase.DemoBusyException;
import dev.m3.lab.demo.domain.DemoScenario;
import dev.m3.lab.global.variant.Variant;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.Map;

/**
 * Streams a live run as Server-Sent Events. Token-protected: a BEFORE run really takes the demo server down.
 * The admin token always works; a token issued on /admin/demo works while it has runs left.
 * Called with fetch() (not EventSource) so the token can go in a header.
 */
@RestController
@RequestMapping("/live")
public class LiveDemoController {

    private final RunDemoUseCase demo;
    private final DemoAccessUseCase access;

    public LiveDemoController(RunDemoUseCase demo, DemoAccessUseCase access) {
        this.demo = demo;
        this.access = access;
    }

    @PostMapping(value = "/{scenario}/{variant}", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public ResponseEntity<?> run(@PathVariable String scenario, @PathVariable Variant variant,
                                 @RequestHeader(value = "X-Lab-Token", required = false) String token) {
        DemoScenario s = DemoScenario.from(scenario);
        Grant grant;
        try {
            grant = access.consume(token);
        } catch (AccessDenied e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("message", e.getMessage()));
        }
        SseEmitter emitter = new SseEmitter(180_000L);
        Thread.ofVirtual().start(() -> {
            try {
                demo.run(s, variant, sample -> {
                    try {
                        emitter.send(SseEmitter.event().name("sample").data(sample, MediaType.APPLICATION_JSON));
                    } catch (IOException e) {
                        throw new IllegalStateException("viewer left", e);
                    }
                });
                emitter.send(SseEmitter.event().name("done").data(Map.of("ok", true), MediaType.APPLICATION_JSON));
                emitter.complete();
            } catch (DemoBusyException e) {
                access.refund(grant);
                sendQuietly(emitter, "busy");
            } catch (Exception e) {
                emitter.completeWithError(e);
            }
        });
        return ResponseEntity.ok().header("X-Accel-Buffering", "no").body(emitter);
    }

    /** Polled by the page while the demo server restarts. Cheap and public: one small request. */
    @GetMapping("/target-health")
    public RunDemoUseCase.TargetStatus targetHealth() {
        return demo.targetStatus();
    }

    private static void sendQuietly(SseEmitter emitter, String event) {
        try {
            emitter.send(SseEmitter.event().name(event).data(Map.of("ok", false), MediaType.APPLICATION_JSON));
            emitter.complete();
        } catch (IOException ignored) {
            emitter.complete();
        }
    }
}
