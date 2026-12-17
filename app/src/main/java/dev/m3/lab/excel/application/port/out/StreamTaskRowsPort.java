package dev.m3.lab.excel.application.port.out;

import dev.m3.lab.excel.domain.ExportCondition;
import dev.m3.lab.excel.domain.TaskRow;

import java.util.function.Consumer;

/** Pushes matching rows one by one. Memory stays flat whatever the result size. */
public interface StreamTaskRowsPort {
    void forEach(ExportCondition condition, Consumer<TaskRow> consumer);
}
