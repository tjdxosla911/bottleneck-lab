package dev.m3.lab.excel.application.port.out;

import dev.m3.lab.excel.domain.ExportCondition;
import dev.m3.lab.excel.domain.TaskRow;

import java.util.List;

/** Returns every matching row at once. Memory grows with the result size. */
public interface LoadTaskRowsPort {
    List<TaskRow> loadAll(ExportCondition condition);
}
