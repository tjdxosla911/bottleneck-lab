package dev.m3.lab.excel.adapter.out.spreadsheet;

import dev.m3.lab.excel.application.port.out.SpreadsheetPort;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;

import java.io.IOException;
import java.io.OutputStream;

/** Shared POI row writing. Subclasses decide how the workbook holds its rows. */
abstract class PoiSheet implements SpreadsheetPort.Sheet {

    protected final Workbook workbook;
    private final Sheet sheet;
    private int next;

    PoiSheet(Workbook workbook, String name) {
        this.workbook = workbook;
        this.sheet = workbook.createSheet(name);
    }

    @Override
    public void appendRow(Object... values) {
        Row row = sheet.createRow(next++);
        for (int i = 0; i < values.length; i++) {
            Object v = values[i];
            if (v instanceof Number n) row.createCell(i).setCellValue(n.doubleValue());
            else row.createCell(i).setCellValue(v == null ? "" : v.toString());
        }
    }

    @Override
    public void writeTo(OutputStream out) throws IOException {
        workbook.write(out);
    }
}
