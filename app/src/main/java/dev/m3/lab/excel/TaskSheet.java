package dev.m3.lab.excel;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;

/** Same columns for BEFORE and AFTER, so only the way the workbook is built differs. */
final class TaskSheet {

    static final String[] HEADERS = {"ID", "부서", "프로젝트", "WBS", "작업명", "담당자", "상태", "시작일", "종료일", "진척률"};

    private TaskSheet() {
    }

    static void header(Sheet sheet) {
        Row row = sheet.createRow(0);
        for (int i = 0; i < HEADERS.length; i++) {
            row.createCell(i).setCellValue(HEADERS[i]);
        }
    }

    static void row(Sheet sheet, int rowIndex, TaskRow t) {
        Row row = sheet.createRow(rowIndex);
        row.createCell(0).setCellValue(t.id());
        row.createCell(1).setCellValue(t.department());
        row.createCell(2).setCellValue(t.projectName());
        row.createCell(3).setCellValue(t.wbsCode());
        row.createCell(4).setCellValue(t.name());
        row.createCell(5).setCellValue(t.assignee());
        row.createCell(6).setCellValue(t.status().name());
        row.createCell(7).setCellValue(t.plannedStart().toString());
        row.createCell(8).setCellValue(t.plannedEnd().toString());
        row.createCell(9).setCellValue(t.progress());
    }
}
