package dev.m3.lab.excel;

import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.util.Iterator;
import java.util.stream.Stream;

/**
 * AFTER: constant memory per download.
 * 1) DTO projection streamed with a JDBC fetch size (no entities, no persistence context),
 * 2) SXSSF keeps only a small window of rows in heap and flushes the rest to a temp file,
 * 3) the concurrency limit lives in {@link ExportGate}.
 */
@Service
public class AfterExcelExporter {

    private static final int ROW_WINDOW = 100;

    private final TaskExportQuery exportQuery;
    private final TransactionTemplate readOnlyTx;

    public AfterExcelExporter(TaskExportQuery exportQuery, PlatformTransactionManager txManager) {
        this.exportQuery = exportQuery;
        this.readOnlyTx = new TransactionTemplate(txManager);
        this.readOnlyTx.setReadOnly(true);
    }

    public void export(ExportCondition c, OutputStream out) {
        SXSSFWorkbook workbook = new SXSSFWorkbook(ROW_WINDOW);
        workbook.setCompressTempFiles(true);
        try {
            Sheet sheet = workbook.createSheet("tasks");
            TaskSheet.header(sheet);
            readOnlyTx.executeWithoutResult(status -> {
                try (Stream<TaskRow> rows = exportQuery.stream(c)) {
                    int r = 1;
                    for (Iterator<TaskRow> it = rows.iterator(); it.hasNext(); ) {
                        TaskSheet.row(sheet, r++, it.next());
                    }
                }
            });
            workbook.write(out);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } finally {
            workbook.dispose();
            try {
                workbook.close();
            } catch (IOException ignored) {
                // temp files are already disposed
            }
        }
    }
}
