package dev.m3.lab.visit.application.service;

import dev.m3.lab.visit.application.port.in.CountTrafficUseCase;
import dev.m3.lab.visit.application.port.in.TrafficQuery;
import dev.m3.lab.visit.application.port.out.TrafficStorePort;
import dev.m3.lab.visit.domain.TrafficMinute;
import dev.m3.lab.visit.domain.TrafficSeries;
import dev.m3.lab.visit.domain.TrafficSeries.Point;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class TrafficService implements CountTrafficUseCase, TrafficQuery {

    /** Range in hours -> bucket in minutes: about 60 to 170 points whatever the range. */
    private static final Map<Integer, Integer> BUCKETS = Map.of(1, 1, 6, 5, 24, 15, 168, 60);

    /** Response times kept per minute for the p95; past this the minute's p95 uses the first samples. */
    private static final int MAX_SAMPLES = 5000;

    private final TrafficStorePort store;
    private final ConcurrentHashMap<Instant, Bucket> open = new ConcurrentHashMap<>();

    public TrafficService(TrafficStorePort store) {
        this.store = store;
    }

    private static final class Bucket {
        int requests, pages, errors, n;
        long max;
        final long[] millis = new long[MAX_SAMPLES];

        synchronized void add(boolean page, int status, long ms) {
            requests++;
            if (page) pages++;
            if (status >= 500) errors++;
            if (n < MAX_SAMPLES) millis[n++] = ms;
            max = Math.max(max, ms);
        }

        synchronized TrafficMinute close(Instant minute) {
            long[] s = Arrays.copyOf(millis, n);
            Arrays.sort(s);
            long p95 = n == 0 ? 0 : s[Math.min(n - 1, (int) Math.ceil(n * 0.95) - 1)];
            return new TrafficMinute(minute, requests, pages, errors, (int) p95, (int) max);
        }
    }

    @Override
    public void count(boolean page, int status, long millis) {
        open.computeIfAbsent(Instant.now().truncatedTo(ChronoUnit.MINUTES), k -> new Bucket()).add(page, status, millis);
    }

    @Override
    public void flush() {
        Instant current = Instant.now().truncatedTo(ChronoUnit.MINUTES);
        for (Instant minute : List.copyOf(open.keySet())) {
            if (minute.isBefore(current)) {
                Bucket b = open.remove(minute);
                if (b != null) store.save(b.close(minute));
            }
        }
    }

    @Override
    public TrafficSeries series(int hours) {
        int h = BUCKETS.containsKey(hours) ? hours : 1;
        int size = BUCKETS.get(h);
        Instant to = Instant.now().truncatedTo(ChronoUnit.MINUTES);
        Instant from = to.minus(h, ChronoUnit.HOURS);
        Map<Instant, TrafficMinute> byMinute = new HashMap<>();
        store.between(from, to).forEach(m -> byMinute.put(m.minute(), m));
        List<Point> points = new ArrayList<>();
        long requests = 0, errors = 0;
        double peak = 0;
        Instant peakAt = null;
        for (Instant start = from; start.isBefore(to); start = start.plus(size, ChronoUnit.MINUTES)) {
            long req = 0, pages = 0, err = 0;
            int p95 = 0, max = 0;
            for (int i = 0; i < size; i++) {
                TrafficMinute m = byMinute.get(start.plus(i, ChronoUnit.MINUTES));
                if (m == null) continue;      // no request that minute: zero
                req += m.requests();
                pages += m.pages();
                err += m.errors();
                p95 = Math.max(p95, m.p95Ms());
                max = Math.max(max, m.maxMs());
                if (m.requests() > peak) {
                    peak = m.requests();
                    peakAt = m.minute();
                }
            }
            requests += req;
            errors += err;
            points.add(new Point(start, (double) req / size, (double) pages / size, err, p95, max));
        }
        return new TrafficSeries(h, size, points, requests, errors, peak, peakAt);
    }
}
