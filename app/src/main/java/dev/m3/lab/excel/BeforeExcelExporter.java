package dev.m3.lab.excel;

import dev.m3.lab.pms.Task;
import dev.m3.lab.pms.TaskRepository;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.OutputStream;
import java.util.List;

/**
 * BEFORE: the export as it is commonly written in legacy systems.
 * 1) every matching entity is loaded into a List (and kept in the persistence context),
 * 2) the lazy project is touched per row (N+1 per distinct project),
 * 3) the whole workbook is built in heap with XSSF before the first byte is sent.
 * Memory grows with rows x concurrent users.
 */
@Service
public class BeforeExcelExporter {

    private final TaskRepository taskRepository;

    public BeforeExcelExporter(TaskRepository taskRepository) {
        this.taskRepository = taskRepository;
    }

    @Transactional(readOnly = true)
    public void export(ExportCondition c, OutputStream out) throws IOException {
        List<Task> tasks = taskRepository.findByProjectDepartmentAndStatus(c.department(), c.status());
        try (XSSFWorkbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("tasks");
            TaskSheet.header(sheet);
            int r = 1;
            for (Task t : tasks) {
                TaskSheet.row(sheet, r++, new TaskRow(
                        t.getId(), t.getProject().getDepartment(), t.getProject().getName(),
                        t.getWbsCode(), t.getName(), t.getAssignee(), t.getStatus(),
                        t.getPlannedStart(), t.getPlannedEnd(), t.getProgress()));
            }
            workbook.write(out);
        }
    }
}
