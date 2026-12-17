package dev.m3.lab.excel.adapter.out.spreadsheet;

import dev.m3.lab.excel.application.port.out.SpreadsheetPort;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;
import org.springframework.stereotype.Component;

import java.io.IOException;

/** Sliding window: only ROW_WINDOW rows stay in heap, older rows are flushed to a compressed temp file. */
@Component(SpreadsheetPort.STREAMING)
class SxssfSpreadsheetAdapter implements SpreadsheetPort {

    static final int ROW_WINDOW = 100;

    @Override
    public Sheet open(String sheetName) {
        SXSSFWorkbook wb = new SXSSFWorkbook(ROW_WINDOW);
        wb.setCompressTempFiles(true);
        return new PoiSheet(wb, sheetName) {
            @Override
            public void close() {
                wb.dispose();
                try {
                    wb.close();
                } catch (IOException ignored) {
                    // temp files already disposed
                }
            }
        };
    }
}
