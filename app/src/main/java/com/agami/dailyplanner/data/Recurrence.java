package com.agami.dailyplanner.data;

import com.agami.dailyplanner.data.entity.Task;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;

/**
 * Pure recurrence logic for tasks. Uses {@link LocalDate} so it is unit-testable
 * on the JVM. All series are computed lazily — we never store unbounded future rows.
 */
public final class Recurrence {

    public static final int REPS_NONE = 0;
    public static final int REPS_DAILY = 1;
    public static final int REPS_WEEKLY = 2;   // repeatWeekdays = Sun..Sat bitmask
    public static final int REPS_WEEKDAYS = 3;  // repeatWeekdays = Mon..Sun bitmask
    public static final int REPS_MONTHLY = 4;   // repeatWeekdays = day-of-month 1..31
    public static final int REPS_YEARLY = 5;    // month = start month, day = repeatWeekdays
    public static final int REPS_CUSTOM_DAYS = 6; // repeatWeekdays = interval in days

    private Recurrence() {
    }

    /** Day-of-week 0=Sunday..6=Saturday for an epoch day. */
    public static int dowOf(long epochDay) {
        int v = (int) ((epochDay + 4) % 7);
        return v < 0 ? v + 7 : v;
    }

    /**
     * Does the recurring task have an occurrence on the given epoch day?
     *
     * @param epochDay    calendar day (epoch day)
     * @param monthDay    day of month 1..31 (for monthly/yearly matching)
     * @param month       month 1..12 (for yearly matching)
     * @param dow         day of week 0=Sun..6=Sat
     */
    public static boolean occursOn(Task task, long epochDay, int monthDay, int month, int dow) {
        if (task == null || task.repeats == REPS_NONE) {
            return false;
        }
        if (task.repeatUntilEpochDay != 0 && epochDay > task.repeatUntilEpochDay) {
            return false;
        }
        long start = seriesStartDay(task);
        if (epochDay < start) {
            return false;
        }
        switch (task.repeats) {
            case REPS_DAILY:
                return true;
            case REPS_WEEKLY:
                // repeatWeekdays = Sun..Sat, bit0 = Sunday
                return (task.repeatWeekdays & (1 << dow)) != 0;
            case REPS_WEEKDAYS:
                // repeatWeekdays = Mon..Sun, bit0 = Monday
                int bit = (dow == 0) ? 6 : (dow - 1);
                return (task.repeatWeekdays & (1 << bit)) != 0;
            case REPS_MONTHLY:
                return monthDay == task.repeatWeekdays;
            case REPS_YEARLY:
                return monthDay == task.repeatWeekdays && month == startMonth(task);
            case REPS_CUSTOM_DAYS: {
                int interval = Math.max(1, task.repeatWeekdays);
                return (epochDay - start) % interval == 0;
            }
            default:
                return false;
        }
    }

    /**
     * Next occurrence day &gt;= fromEpochDay (or fromEpochDay+1 when the series
     * ends exactly at fromEpochDay). Returns 0 when no future occurrence.
     */
    public static long nextOccurrence(Task task, long fromEpochDay) {
        if (task == null || task.repeats == REPS_NONE) {
            return 0;
        }
        long start = Math.max(seriesStartDay(task), fromEpochDay);
        long horizon = start + 400;
        for (long d = start; d <= horizon; d++) {
            LocalDate ld = LocalDate.ofEpochDay(d);
            if (occursOn(task, d, ld.getDayOfMonth(), ld.getMonthValue(), dowOf(d))) {
                return d;
            }
        }
        return 0;
    }

    private static long seriesStartDay(Task task) {
        if (task.startEpochMs != 0) {
            return epochDayOf(task.startEpochMs);
        }
        if (task.dueEpochMs != 0) {
            return epochDayOf(task.dueEpochMs);
        }
        return epochDayOf(task.createdAt);
    }

    private static int startMonth(Task task) {
        long ms = task.startEpochMs != 0 ? task.startEpochMs : task.dueEpochMs;
        if (ms == 0) {
            ms = task.createdAt;
        }
        return ZonedDateTime.ofInstant(java.time.Instant.ofEpochMilli(ms), ZoneId.systemDefault()).getMonthValue();
    }

    public static long epochDayOf(long epochMs) {
        return ZonedDateTime.ofInstant(java.time.Instant.ofEpochMilli(epochMs), ZoneId.systemDefault()).toLocalDate().toEpochDay();
    }
}
