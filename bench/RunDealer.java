// Lab 5 run: the dealer main screen, BEFORE (scalar subquery per figure per dealer) vs AFTER (aggregate once, join).
// Single-file Java, no dependencies, talks to the app only over HTTP:
//
//   docker run --rm --network host -u $(id -u):$(id -g) -v $PWD:/repo -w /repo eclipse-temurin:25-jdk \
//       java bench/RunDealer.java [--quick]
//
//   scale  30 / 100 / 50 dealers (reseeded each time, 50 last so the live demo runs on it):
//          server-side time, median of 3 after 1 warm-up; both variants must return identical rows;
//          blocks read = Oracle session logical reads during the query
//   rush   at 50 dealers: N dealers open the main screen at the same moment (one request each)
// Writes bench/results/dealer-dashboard.json (--quick: bench/results/quick/dealer-dashboard.json).

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

static final String BASE = "http://localhost:8081/lab/dealer";
static final HttpClient HTTP = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1)
        .connectTimeout(Duration.ofSeconds(5)).build();
static String token;
/** The real case: 50-odd dealers. The demo and the rush run on this size. */
static final int RUSH_DEALERS = 50;

record Response(int status, String body, double ms) { }

static Response call(String method, String path) throws Exception {
    HttpRequest req = HttpRequest.newBuilder(URI.create(BASE + path)).timeout(Duration.ofMinutes(10))
            .header("X-Lab-Token", token).method(method, HttpRequest.BodyPublishers.noBody()).build();
    long t0 = System.nanoTime();
    HttpResponse<String> r = HTTP.send(req, HttpResponse.BodyHandlers.ofString());
    double ms = (System.nanoTime() - t0) / 1e6;
    if (r.statusCode() != 200) throw new IllegalStateException(path + " -> HTTP " + r.statusCode());
    return new Response(r.statusCode(), r.body(), ms);
}

/** Pulls one numeric field out of a flat JSON object: enough for the few fields this runner reads. */
static double num(String json, String field) {
    Matcher m = Pattern.compile("\"" + field + "\":(-?[0-9.Ee+-]+)").matcher(json);
    if (!m.find()) throw new IllegalStateException("no " + field + " in " + json);
    return Double.parseDouble(m.group(1));
}

static String rowsOf(String json) {
    return json.substring(json.indexOf("\"rows\":"));
}

static double median(List<Double> xs) {
    List<Double> s = new ArrayList<>(xs);
    Collections.sort(s);
    return s.get(s.size() / 2);
}

static double r1(double x) {
    return Math.round(x * 10) / 10.0;
}

static String measure(int dealers, boolean quick) throws Exception {
    long t0 = System.nanoTime();
    String size = call("POST", "/seed?dealers=" + dealers).body();
    double seedSeconds = r1((System.nanoTime() - t0) / 1e9);
    StringBuilder out = new StringBuilder("{\"dealers\":" + dealers + ",\"seedSeconds\":" + seedSeconds);
    for (String f : List.of("jobs", "assignments", "payments", "paymentsThisMonth")) {
        out.append(",\"").append(f).append("\":").append((long) num(size, f));
    }
    Map<String, String> rows = new HashMap<>();
    for (String v : List.of("before", "after")) {
        rows.put(v, rowsOf(call("GET", "/dashboard?variant=" + v).body()));   // warm-up
        List<Double> ms = new ArrayList<>();
        for (int i = 0; i < (quick ? 1 : 3); i++) ms.add(num(call("GET", "/dashboard?variant=" + v).body(), "elapsedMs"));
        out.append(",\"").append(v).append("Ms\":").append(r1(median(ms)));
        out.append(",\"").append(v).append("Blocks\":").append((long) num(call("GET", "/blocks?variant=" + v).body(), "blocks"));
    }
    out.append(",\"sameRows\":").append(rows.get("before").equals(rows.get("after"))).append("}");
    System.out.println(out);
    return out.toString();
}

static String rush(String variant, int users) throws Exception {
    CyclicBarrier start = new CyclicBarrier(users);
    List<Double> ok = new ArrayList<>();
    int errors = 0;
    try (var pool = Executors.newVirtualThreadPerTaskExecutor()) {
        List<Future<Double>> fs = new ArrayList<>();
        for (int i = 0; i < users; i++) {
            fs.add(pool.submit(() -> {
                start.await();
                return call("GET", "/dashboard?variant=" + variant).ms();
            }));
        }
        for (Future<Double> f : fs) {
            try { ok.add(f.get()); } catch (Exception e) { errors++; }
        }
    }
    Collections.sort(ok);
    String q50 = ok.isEmpty() ? "null" : String.valueOf(r1(ok.get(Math.min(ok.size() - 1, (int) (0.5 * ok.size())))));
    String q95 = ok.isEmpty() ? "null" : String.valueOf(r1(ok.get(Math.min(ok.size() - 1, (int) (0.95 * ok.size())))));
    String max = ok.isEmpty() ? "null" : String.valueOf(r1(ok.getLast()));
    String out = "{\"variant\":\"" + variant + "\",\"users\":" + users + ",\"ok\":" + ok.size() + ",\"errors\":" + errors
            + ",\"p50Ms\":" + q50 + ",\"p95Ms\":" + q95 + ",\"maxMs\":" + max + "}";
    System.out.println(out);
    return out;
}

void main(String[] args) throws Exception {
    boolean quick = List.of(args).contains("--quick");
    token = Files.readAllLines(Path.of(".env")).stream().filter(l -> l.startsWith("LAB_ADMIN_TOKEN="))
            .map(l -> l.substring(l.indexOf('=') + 1).trim()).findFirst().orElseThrow();
    List<String> scale = new ArrayList<>();
    for (int n : quick ? List.of(RUSH_DEALERS) : List.of(30, 100, RUSH_DEALERS)) scale.add(measure(n, quick));
    List<Integer> users = quick ? List.of(1, 5) : List.of(1, 5, 10, 20, 50);
    List<String> rush = new ArrayList<>();
    for (String v : List.of("before", "after")) {
        List<Integer> us = new ArrayList<>(users);
        for (int u : us) {
            rush.add(rush(v, u));
            Thread.sleep(2000);
        }
    }
    String json = "{\"lab\":\"dealer-dashboard\",\"at\":\"" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
            + "\",\"runner\":\"bench/RunDealer.java\",\"db\":\"Oracle Database Free 23ai\",\"pool\":10,\"rushDealers\":" + RUSH_DEALERS + ",\n\"scale\":[\n" + String.join(",\n", scale)
            + "\n],\n\"rush\":[\n" + String.join(",\n", rush) + "\n]}\n";
    Path out = quick ? Path.of("bench/results/quick/dealer-dashboard.json") : Path.of("bench/results/dealer-dashboard.json");
    Files.createDirectories(out.getParent());
    Files.writeString(out, json);
}
