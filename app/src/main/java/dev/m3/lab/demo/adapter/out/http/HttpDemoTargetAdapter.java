package dev.m3.lab.demo.adapter.out.http;

import dev.m3.lab.demo.application.port.out.DemoTargetPort;
import dev.m3.lab.global.variant.Variant;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Optional;

/** Real HTTP against the isolated demo container (same image, own heap and CPU limits). */
@Component
class HttpDemoTargetAdapter implements DemoTargetPort {

    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(2))
            .executor(java.util.concurrent.Executors.newVirtualThreadPerTaskExecutor())
            .build();
    private final String base;
    private final String adminToken;
    private final ObjectMapper mapper;

    HttpDemoTargetAdapter(@Value("${lab.demo.target-url:http://lab-demo:8080}") String base,
                          @Value("${lab.admin-token:}") String adminToken, ObjectMapper mapper) {
        this.base = base;
        this.adminToken = adminToken;
        this.mapper = mapper;
    }

    @Override
    public void resetEvent(int stock) {
        send(HttpRequest.newBuilder(uri("/lab/event/reset?stock=" + stock))
                .header("X-Lab-Token", adminToken)
                .POST(HttpRequest.BodyPublishers.noBody()).timeout(Duration.ofSeconds(10)).build());
    }

    @Override
    public OrderOutcome order(Variant variant, String userId) {
        int status = send(HttpRequest.newBuilder(uri("/lab/event/" + variant.key() + "/order?userId=" + userId))
                .POST(HttpRequest.BodyPublishers.noBody()).timeout(Duration.ofSeconds(60)).build());
        return status == 200 ? OrderOutcome.ORDERED : status == 409 ? OrderOutcome.SOLD_OUT : OrderOutcome.ERROR;
    }

    @Override
    public boolean download(Variant variant) {
        return send(HttpRequest.newBuilder(uri("/lab/excel/" + variant.key()))
                .GET().timeout(Duration.ofSeconds(120)).build()) == 200;
    }

    @Override
    public boolean screen(String path) {
        return send(HttpRequest.newBuilder(uri(path)).GET().timeout(Duration.ofSeconds(30)).build()) == 200;
    }

    @Override
    public Optional<Gauges> gauges() {
        try {
            HttpResponse<String> r = http.send(HttpRequest.newBuilder(uri("/lab/excel/jvm"))
                    .GET().timeout(Duration.ofMillis(1_500)).build(), HttpResponse.BodyHandlers.ofString());
            if (r.statusCode() != 200) return Optional.empty();
            JsonNode j = mapper.readTree(r.body());
            return Optional.of(new Gauges(j.path("heapUsedMb").asLong(), j.path("dbWaiting").asInt(), j.path("uptimeMs").asLong()));
        } catch (Exception e) {
            if (e instanceof InterruptedException) Thread.currentThread().interrupt();
            return Optional.empty();
        }
    }

    /** @return HTTP status, or -1 when there was no answer (timeout, connection refused, server dead) */
    private int send(HttpRequest request) {
        try {
            return http.send(request, HttpResponse.BodyHandlers.discarding()).statusCode();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return -1;
        } catch (Exception e) {
            return -1;
        }
    }

    private URI uri(String path) {
        return URI.create(base + path);
    }
}
