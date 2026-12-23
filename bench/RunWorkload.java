// Lab 4 scale run: 100k tasks, each with linked work items. Single-file Java, no dependencies, HTTP only:
//
//   docker run --rm --network host -u $(id -u):$(id -g) -v $PWD:/repo -w /repo eclipse-temurin:25-jdk \
//       java bench/RunWorkload.java [--quick]
//
// Measures, all on this machine:
//   before.batch   full recalculation (GROUP BY per level), median of 3
//   after.save     one work-item save, median of 7 after 2 warm-ups
//   ops            add / deactivate / delete / clear, then compare with a fresh full recalculation
//   throughput     saves per second stepped up (random items, row locks on the path)
//   contention     saves packed into one group of tasks, with and without the path locks
//   scale          10 / 50 / 100 items per task: batch vs single save
// Load is generated here at a constant arrival rate (one virtual thread per request, like k6's
// constant-arrival-rate): a slow server does not slow the senders down.
// Writes bench/results/workload-scale.json (--quick: bench/results/quick/workload-scale.json).

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.LockSupport;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

static final String BASE = "http://localhost:8081/lab/progress/workload";
static final HttpClient HTTP = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1)
        .connectTimeout(Duration.ofSeconds(5)).build();
static final int[] STEPS = {0, 10, 30, 50, 70, 90, 100};
static final int MAX_IN_FLIGHT = 2000;
static final long HOT_GROUP = 200001;
static String token;

static String call(String method, String path) throws Exception {
    HttpRequest req = HttpRequest.newBuilder(URI.create(BASE + path)).timeout(Duration.ofMinutes(10))
            .header("X-Lab-Token", token).method(method, HttpRequest.BodyPublishers.noBody()).build();
    HttpResponse<String> r = HTTP.send(req, HttpResponse.BodyHandlers.ofString());
    if (r.statusCode() != 200) throw new IllegalStateException(method + " " + path + " -> HTTP " + r.statusCode());
    return r.body();
}

/** One numeric field of a flat JSON object: enough for what the endpoints return. */
static double num(String json, String field) {
    Matcher m = Pattern.compile("\"" + field + "\":(-?[0-9.Ee+-]+)").matcher(json);
    if (!m.find()) throw new IllegalStateException("no " + field + " in " + json);
    return Double.parseDouble(m.group(1));
}

static List<Long> ids(String json) {
    String list = json.substring(json.indexOf('[') + 1, json.indexOf(']'));
    return list.isBlank() ? List.of() : Arrays.stream(list.split(",")).map(String::trim).map(Long::parseLong).toList();
}

static double median(List<Double> xs) {
    List<Double> s = new ArrayList<>(xs);
    Collections.sort(s);
    return s.get(s.size() / 2);
}

static double round(double x, int digits) {
    double f = Math.pow(10, digits);
    return Math.round(x * f) / f;
}

record Seed(long workItems, double seconds) { }

static Seed seed(int min, int max) throws Exception {
    long t0 = System.nanoTime();
    String r = call("POST", "/seed?min=" + min + "&max=" + max);
    return new Seed((long) num(r, "workItems"), round((System.nanoTime() - t0) / 1e9, 1));
}

static Map<String, Object> batchMedian() throws Exception {
    List<String> runs = new ArrayList<>();
    for (int i = 0; i < 3; i++) runs.add(call("POST", "/batch"));
    Map<String, Object> m = new LinkedHashMap<>();
    m.put("ms", Math.round(median(runs.stream().map(r -> num(r, "ms")).toList())));
    m.put("itemsRead", (long) num(runs.getFirst(), "itemsRead"));
    m.put("rowsWritten", (long) num(runs.getFirst(), "rowsWritten"));
    return m;
}

static Map<String, Object> saveMedian(long maxId) throws Exception {
    Random rnd = new Random(7);
    for (int i = 0; i < 2; i++) call("POST", "/items/" + (1 + rnd.nextLong(maxId)) + "?progress=50");
    int[] choices = {0, 30, 70, 100};
    List<String> runs = new ArrayList<>();
    for (int i = 0; i < 7; i++) {
        runs.add(call("POST", "/items/" + (1 + rnd.nextLong(maxId)) + "?progress=" + choices[rnd.nextInt(choices.length)]));
    }
    Map<String, Object> m = new LinkedHashMap<>();
    m.put("ms", round(median(runs.stream().map(r -> num(r, "ms")).toList()), 2));
    m.put("itemsRead", Math.round(median(runs.stream().map(r -> num(r, "itemsRead")).toList())));
    m.put("nodesRead", (long) num(runs.getFirst(), "nodesRead"));
    m.put("rowsWritten", (long) num(runs.getFirst(), "rowsWritten"));
    return m;
}

static long freshCheck() throws Exception {
    call("POST", "/batch");
    return (long) num(call("GET", "/mismatches"), "mismatches");
}

/** Constant arrival rate per stage; a request that finds MAX_IN_FLIGHT already open is dropped, as k6 would. */
static Map<String, Object> load(String mode, String lock, int[] rates, int stageSec, long maxId, List<Long> hot) throws Exception {
    List<Map<String, Object>> stages = new ArrayList<>();
    Random rnd = new Random(11);
    try (var pool = Executors.newVirtualThreadPerTaskExecutor()) {
        for (int s = 0; s < rates.length; s++) {
            if (s > 0) Thread.sleep(3000);
            int rate = rates[s];
            Queue<Double> durations = new ConcurrentLinkedQueue<>();
            AtomicInteger errors = new AtomicInteger(), inFlight = new AtomicInteger();
            java.util.concurrent.atomic.AtomicLong lastDone = new java.util.concurrent.atomic.AtomicLong();
            int sent = 0, dropped = 0;
            List<Future<?>> fs = new ArrayList<>();
            long start = System.nanoTime(), n = (long) rate * stageSec;
            for (long i = 0; i < n; i++) {
                long due = start + i * 1_000_000_000L / rate;
                long wait = due - System.nanoTime();
                if (wait > 0) LockSupport.parkNanos(wait);
                if (inFlight.get() >= MAX_IN_FLIGHT) { dropped++; continue; }
                long id = "hot".equals(mode) ? hot.get(rnd.nextInt(hot.size())) : 1 + rnd.nextLong(maxId);
                int p = STEPS[rnd.nextInt(STEPS.length)];
                HttpRequest req = HttpRequest.newBuilder(URI.create(BASE + "/items/" + id + "?progress=" + p + "&lock=" + lock))
                        .timeout(Duration.ofSeconds(30)).header("X-Lab-Token", token)
                        .POST(HttpRequest.BodyPublishers.noBody()).build();
                inFlight.incrementAndGet();
                sent++;
                fs.add(pool.submit(() -> {
                    long t0 = System.nanoTime();
                    try {
                        if (HTTP.send(req, HttpResponse.BodyHandlers.discarding()).statusCode() != 200) errors.incrementAndGet();
                    } catch (Exception e) {
                        errors.incrementAndGet();
                    } finally {
                        long done = System.nanoTime();
                        durations.add((done - t0) / 1e6);
                        lastDone.accumulateAndGet(done, Math::max);
                        inFlight.decrementAndGet();
                    }
                }));
            }
            for (Future<?> f : fs) f.get();
            List<Double> d = durations.stream().sorted().toList();
            Map<String, Object> st = new LinkedHashMap<>();
            st.put("targetRps", rate);
            st.put("sent", sent);
            // processedRps: answered requests over the time from the first send to the last answer. Sending keeps
            // pace even when the server falls behind, so this, not the send rate, is what the server handled.
            double span = Math.max(stageSec, (lastDone.get() - start) / 1e9);
            st.put("sentRps", Math.round((double) sent / stageSec));
            st.put("processedRps", Math.round((sent - errors.get()) / span));
            st.put("drainSec", round(span - stageSec, 1));
            st.put("dropped", dropped);
            st.put("errors", errors.get());
            st.put("p50Ms", pct(d, 0.50));
            st.put("p95Ms", pct(d, 0.95));
            st.put("p99Ms", pct(d, 0.99));
            stages.add(st);
            System.out.println("  " + mode + "/" + lock + " " + st);
        }
    }
    Map<String, Object> m = new LinkedHashMap<>();
    m.put("mode", mode);
    m.put("lock", lock);
    m.put("stageSec", stageSec);
    m.put("stages", stages);
    return m;
}

static long pct(List<Double> sorted, double p) {
    return sorted.isEmpty() ? 0 : Math.round(sorted.get(Math.min(sorted.size() - 1, (int) (p * sorted.size()))));
}

/** Minimal JSON writer for maps, lists, strings and numbers. */
static String json(Object o, String indent) {
    if (o instanceof Map<?, ?> m) {
        String in = indent + "  ";
        return m.entrySet().stream().map(e -> in + "\"" + e.getKey() + "\": " + json(e.getValue(), in))
                .collect(Collectors.joining(",\n", "{\n", "\n" + indent + "}"));
    }
    if (o instanceof List<?> l) return l.stream().map(x -> json(x, indent)).collect(Collectors.joining(", ", "[", "]"));
    if (o instanceof String s) return "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
    return String.valueOf(o);
}

void main(String[] args) throws Exception {
    boolean quick = List.of(args).contains("--quick");
    token = Files.readAllLines(Path.of(".env")).stream().filter(l -> l.startsWith("LAB_ADMIN_TOKEN="))
            .map(l -> l.substring(l.indexOf('=') + 1).trim()).findFirst().orElseThrow();
    Map<String, Object> res = new LinkedHashMap<>();
    res.put("lab", "workload-scale");
    res.put("at", OffsetDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ssZ")));
    res.put("host", Runtime.getRuntime().availableProcessors() + " cores, Java load generator (bench/RunWorkload.java) on the same machine");
    res.put("runner", "bench/RunWorkload.java");

    Seed seed = seed(10, 100);
    res.put("tasks", (long) num(call("GET", "/size"), "tasks"));
    res.put("condition", Map.of("itemsPerTask", "10~100", "workItems", seed.workItems(), "seedSec", seed.seconds()));
    res.put("before", Map.of("batch", batchMedian()));
    call("POST", "/start");
    Map<String, Object> after = new LinkedHashMap<>();
    after.put("save", saveMedian(seed.workItems()));
    System.out.println("before/after: " + res.get("before") + " " + after);

    // Every kind of change, then compare with a fresh full recalculation.
    long task = (long) num(call("GET", "/items/1/task"), "taskId");
    double addMs = num(call("POST", "/tasks/" + task + "/items?progress=40"), "ms");
    long newId = ids(call("GET", "/tasks/" + task + "/items")).getLast();
    Map<String, Object> ops = new LinkedHashMap<>();
    ops.put("add", addMs);
    ops.put("deactivate", num(call("POST", "/items/2/deactivate"), "ms"));
    ops.put("delete", num(call("DELETE", "/items/" + newId), "ms"));
    ops.put("clear", num(call("POST", "/items/3"), "ms"));
    ops.put("mismatches", freshCheck());
    after.put("ops", ops);
    res.put("after", after);
    System.out.println("ops: " + ops);

    // Throughput: random items, path locks on.
    call("POST", "/start");
    Map<String, Object> tp = load("random", "path", quick ? new int[]{50, 100, 200} : new int[]{50, 100, 200, 400, 800},
            15, seed.workItems(), List.of());
    tp.put("mismatches", freshCheck());
    res.put("throughput", tp);

    // Contention: one group of 20 tasks, about 1,100 items, everyone saving into it at once.
    List<Long> hot = ids(call("GET", "/groups/" + HOT_GROUP + "/items"));
    Map<String, Object> contention = new LinkedHashMap<>();
    for (String lock : List.of("path", "none")) {
        call("POST", "/start");
        Map<String, Object> r = load("hot", lock, new int[]{200}, 15, seed.workItems(), hot);
        r.put("mismatches", freshCheck());
        contention.put(lock, r);
    }
    res.put("contention", contention);

    // Scale: the same tree with 10, 50, 100 items per task.
    List<Map<String, Object>> scale = new ArrayList<>();
    for (int n : quick ? new int[]{10, 100} : new int[]{10, 50, 100}) {
        Seed s = seed(n, n);
        Map<String, Object> b = batchMedian();
        call("POST", "/start");
        Map<String, Object> sv = saveMedian(s.workItems());
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("itemsPerTask", n);
        row.put("workItems", s.workItems());
        row.put("batchMs", b.get("ms"));
        row.put("saveMs", sv.get("ms"));
        row.put("saveItemsRead", sv.get("itemsRead"));
        scale.add(row);
        System.out.println("scale: " + row);
    }
    res.put("scale", scale);

    // Leave the demo data as the page describes it.
    seed(10, 100);
    call("POST", "/batch");
    call("POST", "/start");

    Path out = quick ? Path.of("bench/results/quick/workload-scale.json") : Path.of("bench/results/workload-scale.json");
    Files.createDirectories(out.getParent());
    Files.writeString(out, json(res, "") + "\n");
}
