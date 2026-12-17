package dev.m3.lab.excel.application.service;

import dev.m3.lab.excel.application.port.in.ExportTasksUseCase;
import dev.m3.lab.excel.application.port.out.SpreadsheetPort;
import dev.m3.lab.excel.application.port.out.SpreadsheetPort.Sheet;
import dev.m3.lab.excel.application.port.out.StreamTaskRowsPort;
import dev.m3.lab.excel.domain.ExportCondition;
import dev.m3.lab.global.variant.Variant;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.Optional;

/**
 * AFTER: rows flow from the DB cursor straight into a streaming sheet, so memory per export is flat,
 * and the {@link ExportThrottle} caps how many run at once so other screens keep their resources.
 */
@Service
public class StreamingExportService implements ExportTasksUseCase {

    private final StreamTaskRowsPort streamRows;
    private final SpreadsheetPort spreadsheet;
    private final ExportThrottle throttle;

    public StreamingExportService(StreamTaskRowsPort streamRows,
                                  @Qualifier(SpreadsheetPort.STREAMING) SpreadsheetPort spreadsheet,
                                  ExportThrottle throttle) {
        this.streamRows = streamRows;
        this.spreadsheet = spreadsheet;
        this.throttle = throttle;
    }

    @Override
    public Variant variant() {
        return Variant.AFTER;
    }

    @Override
    public Optional<ExportJob> prepare(ExportCondition condition) throws InterruptedException {
        if (!throttle.tryEnter()) {
            return Optional.empty();
        }
        return Optional.of(out -> {
            try (Sheet sheet = spreadsheet.open(TaskExportFormat.SHEET_NAME)) {
                TaskExportFormat.header(sheet);
                streamRows.forEach(condition, r -> TaskExportFormat.row(sheet, r));
                sheet.writeTo(out);
            } finally {
                throttle.leave();
            }
        });
    }
}
