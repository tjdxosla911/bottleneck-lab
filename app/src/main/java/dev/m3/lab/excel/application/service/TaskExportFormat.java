package dev.m3.lab.excel.application.service;

import dev.m3.lab.excel.application.port.out.SpreadsheetPort.Sheet;
import dev.m3.lab.excel.domain.TaskRow;

/** The export layout, shared by both strategies so only the way of building it differs. */
final class TaskExportFormat {

    static final String SHEET_NAME = "tasks";

    private TaskExportFormat() {
    }

    static void header(Sheet sheet) {
        sheet.appendRow("ID", "부서", "프로젝트", "WBS", "작업명", "담당자", "상태", "시작일", "종료일", "진척률");
    }

    static void row(Sheet sheet, TaskRow t) {
        sheet.appendRow(t.id(), t.department(), t.projectName(), t.wbsCode(), t.name(), t.assignee(),
                t.status().name(), t.plannedStart().toString(), t.plannedEnd().toString(), t.progress());
    }
}
