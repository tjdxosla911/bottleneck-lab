package dev.m3.lab.excel.application.service;

import dev.m3.lab.excel.application.port.in.ExportTasksUseCase;
import dev.m3.lab.excel.application.port.out.LoadTaskRowsPort;
import dev.m3.lab.excel.application.port.out.SpreadsheetPort;
import dev.m3.lab.excel.application.port.out.SpreadsheetPort.Sheet;
import dev.m3.lab.excel.domain.ExportCondition;
import dev.m3.lab.excel.domain.TaskRow;
import dev.m3.lab.global.variant.Variant;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * BEFORE: load everything, build the whole workbook in heap, then send it.
 * No admission control, so a 9 AM burst multiplies the peak memory by the number of users.
 */
@Service
public class InMemoryExportService implements ExportTasksUseCase {

    private final LoadTaskRowsPort loadRows;
    private final SpreadsheetPort spreadsheet;

    public InMemoryExportService(LoadTaskRowsPort loadRows,
                                 @Qualifier(SpreadsheetPort.IN_MEMORY) SpreadsheetPort spreadsheet) {
        this.loadRows = loadRows;
        this.spreadsheet = spreadsheet;
    }

    @Override
    public Variant variant() {
        return Variant.BEFORE;
    }

    @Override
    public Optional<ExportJob> prepare(ExportCondition condition) {
        return Optional.of(out -> {
            List<TaskRow> rows = loadRows.loadAll(condition);
            try (Sheet sheet = spreadsheet.open(TaskExportFormat.SHEET_NAME)) {
                TaskExportFormat.header(sheet);
                rows.forEach(r -> TaskExportFormat.row(sheet, r));
                sheet.writeTo(out);
            }
        });
    }
}
