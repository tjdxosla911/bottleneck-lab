package dev.m3.lab.excel.application.port.in;

import dev.m3.lab.excel.domain.ExportCondition;
import dev.m3.lab.global.variant.VariantSpecific;

import java.io.IOException;
import java.io.OutputStream;
import java.util.Optional;

/**
 * Two steps, so the caller can answer "busy, retry later" before it starts streaming bytes.
 */
public interface ExportTasksUseCase extends VariantSpecific {

    /** @return a job to run, or empty if the export cannot be admitted right now */
    Optional<ExportJob> prepare(ExportCondition condition) throws InterruptedException;

    @FunctionalInterface
    interface ExportJob {
        void writeTo(OutputStream out) throws IOException;
    }
}
