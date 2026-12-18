package dev.m3.lab.demo.application.service;

import dev.m3.lab.demo.application.port.in.RunDemoUseCase;
import dev.m3.lab.demo.application.port.out.DemoTargetPort;
import dev.m3.lab.demo.application.port.out.DemoTargetPort.Gauges;
import dev.m3.lab.demo.application.port.out.DemoTargetPort.OrderOutcome;
import dev.m3.lab.demo.domain.DemoSample;
import dev.m3.lab.demo.domain.DemoScenario;
import dev.m3.lab.global.variant.Variant;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;

/**
 * A small load generator (what k6 does in the benchmarks), run on virtual threads:
 * a burst of users after a short calm baseline, steady traffic on an ordinary screen,
 * and a sampler that reads the demo server's gauges every SAMPLE_MS.
 */
@Service
public class DemoRunner implements RunDemoUseCase {

    static final long SAMPLE_MS = 200;
    static final long BASELINE_MS = 3_000;
    static final int EVENT_STOCK = 100;

    private final DemoTargetPort target;
    private final AtomicBoolean running = new AtomicBoolean();

    public DemoRunner(DemoTargetPort target) {
        this.target = target;
    }

    @Override
    public void run(DemoScenario scenario, Variant variant, Consumer<DemoSample> samples) {
        if (!running.compareAndSet(false, true)) {
            throw new DemoBusyException();
        }
        try {
            new Run(scenario, variant).execute(samples);
        } finally {
            running.set(false);
        }
    }

    @Override
    public TargetStatus targetStatus() {
        return target.gauges().map(g -> new TargetStatus(true, g.uptimeMs())).orElse(new TargetStatus(false, 0));
    }

    private final class Run {
        private final DemoScenario scenario;
        private final Variant variant;
        private final long start = System.nanoTime();
        private final AtomicBoolean stop = new AtomicBoolean();
        private final Map<Long, Long> screensInFlight = new ConcurrentHashMap<>();
        private final AtomicLong screenIds = new AtomicLong();
        private final AtomicLong slowestFinishedMs = new AtomicLong();
        private final AtomicInteger screenFail = new AtomicInteger();
        private final AtomicInteger ordered = new AtomicInteger();
        private final AtomicInteger soldOut = new AtomicInteger();
        private final AtomicInteger errors = new AtomicInteger();
        private final AtomicInteger downloadOk = new AtomicInteger();
        private final AtomicInteger downloadFail = new AtomicInteger();
        private final AtomicInteger rushDone = new AtomicInteger();

        Run(DemoScenario scenario, Variant variant) {
            this.scenario = scenario;
            this.variant = variant;
        }

        void execute(Consumer<DemoSample> samples) {
            if (scenario == DemoScenario.EVENT_OPEN) {
                target.resetEvent(EVENT_STOCK);
            }
            // not try-with-resources: close() would wait for stuck requests; they end on their own HTTP timeouts
            ExecutorService pool = Executors.newVirtualThreadPerTaskExecutor();
            try {
                pool.submit(this::screenTraffic);
                pool.submit(() -> {
                    sleep(BASELINE_MS);
                    for (int i = 0; i < scenario.rushUsers(); i++) {
                        String user = "demo-" + i;
                        pool.submit(() -> rush(user));
                    }
                });
                long end = scenario.length().toMillis();
                while (millis() < end) {
                    samples.accept(sample());
                    // finish early once the burst is over and things have settled
                    if (rushDone.get() == scenario.rushUsers() && millis() > BASELINE_MS + 17_000
                            && screensInFlight.isEmpty()) {
                        sleep(3_000);
                        samples.accept(sample());
                        break;
                    }
                    sleep(SAMPLE_MS);
                }
            } finally {
                stop.set(true);
                pool.shutdownNow();
            }
        }

        private void rush(String user) {
            try {
                if (scenario == DemoScenario.EVENT_OPEN) {
                    OrderOutcome o = target.order(variant, user);
                    (o == OrderOutcome.ORDERED ? ordered : o == OrderOutcome.SOLD_OUT ? soldOut : errors).incrementAndGet();
                } else {
                    (target.download(variant) ? downloadOk : downloadFail).incrementAndGet();
                }
            } finally {
                rushDone.incrementAndGet();
            }
        }

        private void screenTraffic() {
            long every = 1_000 / scenario.screenPerSecond();
            String path = scenario == DemoScenario.EVENT_OPEN
                    ? "/lab/event/" + variant.key() + "/product"
                    : "/lab/excel/probe";
            ExecutorService pool = Executors.newVirtualThreadPerTaskExecutor();
            try {
                while (!stop.get()) {
                    pool.submit(() -> {
                        long id = screenIds.incrementAndGet();
                        long t0 = System.nanoTime();
                        screensInFlight.put(id, t0);
                        boolean ok = target.screen(path);
                        screensInFlight.remove(id);
                        long ms = (System.nanoTime() - t0) / 1_000_000;
                        slowestFinishedMs.accumulateAndGet(ms, Math::max);
                        if (!ok) screenFail.incrementAndGet();
                    });
                    sleep(every);
                }
            } finally {
                pool.shutdownNow();
            }
        }

        private DemoSample sample() {
            Optional<Gauges> g = target.gauges();
            long now = System.nanoTime();
            long oldestWaitMs = screensInFlight.values().stream()
                    .mapToLong(t0 -> (now - t0) / 1_000_000).max().orElse(0);
            long finished = slowestFinishedMs.getAndSet(0);
            return new DemoSample(
                    millis() / 1000.0,
                    g.isPresent(),
                    g.map(Gauges::heapMb).orElse(null),
                    g.map(Gauges::dbWaiting).orElse(null),
                    Math.max(oldestWaitMs, finished),
                    screenFail.get(), ordered.get(), soldOut.get(), errors.get(),
                    downloadOk.get(), downloadFail.get());
        }

        private long millis() {
            return (System.nanoTime() - start) / 1_000_000;
        }
    }

    private static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
