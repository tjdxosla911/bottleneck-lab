package dev.m3.lab.excel.adapter.in.web;

import dev.m3.lab.excel.application.port.in.ExportTasksUseCase;
import dev.m3.lab.excel.application.port.in.ExportTasksUseCase.ExportJob;
import dev.m3.lab.excel.domain.ExportCondition;
import dev.m3.lab.excel.domain.TaskStatus;
import dev.m3.lab.global.variant.Variant;
import dev.m3.lab.global.variant.VariantRegistry;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@RestController
public class ExcelExportController {

    private static final String XLSX = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    private final VariantRegistry<ExportTasksUseCase> exports;

    public ExcelExportController(List<ExportTasksUseCase> exports) {
        this.exports = new VariantRegistry<>(exports);
    }

    @GetMapping("/lab/excel/{variant}")
    public ResponseEntity<StreamingResponseBody> export(
            @PathVariable Variant variant,
            @RequestParam(defaultValue = "IT개발팀") String department,
            @RequestParam(defaultValue = "IN_PROGRESS") TaskStatus status,
            @RequestParam(required = false) String assignee,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endTo)
            throws InterruptedException {
        ExportCondition condition = new ExportCondition(department, status, assignee, endFrom, endTo);
        Optional<ExportJob> job = exports.get(variant).prepare(condition);
        if (job.isEmpty()) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).header(HttpHeaders.RETRY_AFTER, "10").build();
        }
        String disposition = ContentDisposition.attachment()
                .filename("tasks-" + variant.key() + ".xlsx", StandardCharsets.UTF_8).build().toString();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_TYPE, XLSX)
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition)
                .body(job.get()::writeTo);
    }
}
