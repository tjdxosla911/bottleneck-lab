package dev.m3.lab.excel;

import dev.m3.lab.pms.TaskRepository;
import dev.m3.lab.pms.TaskStatus;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryUsage;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

@RestController
@RequestMapping("/lab/excel")
public class ExcelLabController {

    private static final String XLSX = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    private final BeforeExcelExporter before;
    private final AfterExcelExporter after;
    private final ExportGate gate;
    private final TaskRepository taskRepository;

    public ExcelLabController(BeforeExcelExporter before, AfterExcelExporter after,
                              ExportGate gate, TaskRepository taskRepository) {
        this.before = before;
        this.after = after;
        this.gate = gate;
        this.taskRepository = taskRepository;
    }

    @GetMapping("/before")
    public void before(@RequestParam(defaultValue = "IT개발팀") String department,
                       @RequestParam(defaultValue = "IN_PROGRESS") TaskStatus status,
                       HttpServletResponse response) throws IOException {
        attachment(response, "before");
        before.export(new ExportCondition(department, status, null, null, null), response.getOutputStream());
    }

    @GetMapping("/after")
    public ResponseEntity<StreamingResponseBody> after(
            @RequestParam(defaultValue = "IT개발팀") String department,
            @RequestParam(defaultValue = "IN_PROGRESS") TaskStatus status,
            @RequestParam(required = false) String assignee,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endTo)
            throws InterruptedException {
        if (!gate.tryEnter()) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .header(HttpHeaders.RETRY_AFTER, "10")
                    .build();
        }
        ExportCondition c = new ExportCondition(department, status, assignee, endFrom, endTo);
        StreamingResponseBody body = out -> {
            try {
                after.export(c, out);
            } finally {
                gate.leave();
            }
        };
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_TYPE, XLSX)
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition("after"))
                .body(body);
    }

    /** Stands in for "any other screen" users open while exports run. */
    @GetMapping("/probe")
    public Map<String, Object> probe() {
        long projectId = ThreadLocalRandom.current().nextLong(1, 201);
        return Map.of("projectId", projectId,
                "inProgress", taskRepository.countByProjectIdAndStatus(projectId, TaskStatus.IN_PROGRESS));
    }

    /** Heap and GC numbers sampled by the load test. Exposes nothing about the host. */
    @GetMapping("/jvm")
    public Map<String, Object> jvm() {
        MemoryUsage heap = ManagementFactory.getMemoryMXBean().getHeapMemoryUsage();
        long gcCount = 0;
        long gcMillis = 0;
        for (GarbageCollectorMXBean gc : ManagementFactory.getGarbageCollectorMXBeans()) {
            gcCount += Math.max(gc.getCollectionCount(), 0);
            gcMillis += Math.max(gc.getCollectionTime(), 0);
        }
        return Map.of("heapUsedMb", heap.getUsed() >> 20, "heapMaxMb", heap.getMax() >> 20,
                "gcCount", gcCount, "gcMillis", gcMillis, "exportsWaiting", gate.waiting());
    }

    private static void attachment(HttpServletResponse response, String variant) {
        response.setContentType(XLSX);
        response.setHeader(HttpHeaders.CONTENT_DISPOSITION, disposition(variant));
    }

    private static String disposition(String variant) {
        return ContentDisposition.attachment()
                .filename("tasks-" + variant + ".xlsx", StandardCharsets.UTF_8)
                .build().toString();
    }
}
