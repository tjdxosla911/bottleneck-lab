package dev.m3.lab.pms.domain;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.MonthDay;
import java.util.Set;

/**
 * Weekdays minus fixed-date public holidays. Lunar holidays and substitute days are left out on purpose
 * (they need a yearly table); the rule is the same, only the list is longer.
 */
public final class BusinessCalendar {

    private static final Set<MonthDay> HOLIDAYS = Set.of(
            MonthDay.of(1, 1), MonthDay.of(3, 1), MonthDay.of(5, 5), MonthDay.of(6, 6),
            MonthDay.of(8, 15), MonthDay.of(10, 3), MonthDay.of(10, 9), MonthDay.of(12, 25));

    private BusinessCalendar() { }

    public static boolean isBusinessDay(LocalDate d) {
        return d.getDayOfWeek() != DayOfWeek.SATURDAY && d.getDayOfWeek() != DayOfWeek.SUNDAY
                && !HOLIDAYS.contains(MonthDay.from(d));
    }

    /** Business days in [from, to], both included; 0 if to is before from. */
    public static int count(LocalDate from, LocalDate to) {
        int n = 0;
        for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
            if (isBusinessDay(d)) n++;
        }
        return n;
    }

    /** The business day {@code n} business days away (negative goes back). */
    public static LocalDate shift(LocalDate from, int n) {
        LocalDate d = from;
        int step = n >= 0 ? 1 : -1;
        int left = Math.abs(n);
        while (left > 0) {
            d = d.plusDays(step);
            if (isBusinessDay(d)) left--;
        }
        while (!isBusinessDay(d)) d = d.plusDays(step == 0 ? 1 : step);
        return d;
    }
}
