package dev.m3.lab.progress.application.port.out;

import dev.m3.lab.progress.domain.WorkItemRollup.Item;

import java.math.BigDecimal;
import java.util.List;

public interface WorkItemPort {

    /** Each returns the task the item belongs to. */
    long setProgress(long itemId, BigDecimal progress);

    long deactivate(long itemId);

    long add(long taskId, BigDecimal progress);

    long delete(long itemId);

    List<Item> itemsOf(long taskId);
}
