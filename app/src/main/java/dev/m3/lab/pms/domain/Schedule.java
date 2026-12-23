package dev.m3.lab.pms.domain;

import java.time.LocalDate;

/**
 * Planned progress from the schedule: business days elapsed in the planned period, today included.
 * Lag converts the gap between plan and actual back into business days of this task.
 */
public record Schedule(LocalDate start, LocalDate end) {

    public int businessDays() {
        return Math.max(1, BusinessCalendar.count(start, end));
    }

    public double plannedPercent(LocalDate today) {
        if (today.isBefore(start)) return 0;
        if (today.isAfter(end)) return 100;
        return 100.0 * BusinessCalendar.count(start, today) / businessDays();
    }

    public int lagDays(double planned, double actual) {
        return planned <= actual ? 0 : (int) Math.round((planned - actual) / 100.0 * businessDays());
    }
}
