package dev.m3.lab.excel.adapter.out.spreadsheet;

import dev.m3.lab.excel.application.port.out.SpreadsheetPort;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;

import java.io.IOException;

/** Whole workbook in heap: every row and cell is an object until the file is written. */
@Component(SpreadsheetPort.IN_MEMORY)
class XssfSpreadsheetAdapter implements SpreadsheetPort {

    @Override
    public Sheet open(String sheetName) {
        return new PoiSheet(new XSSFWorkbook(), sheetName) {
            @Override
            public void close() {
                try {
                    workbook.close();
                } catch (IOException ignored) {
                    // nothing to release beyond heap
                }
            }
        };
    }
}
