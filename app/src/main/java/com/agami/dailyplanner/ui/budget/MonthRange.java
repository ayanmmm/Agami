package com.agami.dailyplanner.ui.budget;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;

/**
 * A navigable month anchor for the budget screen: a {@link YearMonth} plus
 * the half-open [fromDay, toDay) epoch-day window that {@code transactionsIn}
 * uses, so the UI never mixes up inclusive/exclusive day bounds.
 */
public final class MonthRange {

    public final YearMonth ym;
    /** First day of the month as an epoch day. */
    public final long fromDay;
    /** First day of the next month as an epoch day (exclusive end). */
    public final long toDay;

    private static final DateTimeFormatter LABEL =
            DateTimeFormatter.ofPattern("MMM yyyy", java.util.Locale.ENGLISH);

    public MonthRange(YearMonth ym) {
        this.ym = ym;
        this.fromDay = ym.atDay(1).toEpochDay();
        this.toDay = ym.plusMonths(1).atDay(1).toEpochDay();
    }

    public static MonthRange current() {
        return new MonthRange(YearMonth.now());
    }

    public MonthRange previous() {
        return new MonthRange(ym.minusMonths(1));
    }

    public MonthRange next() {
        return new MonthRange(ym.plusMonths(1));
    }

    public boolean isCurrent() {
        return ym.equals(YearMonth.now());
    }

    /** "Mmm YYYY" for the header. */
    public String label() {
        return ym.format(LABEL);
    }

    /** "MM-dd" style day label for transaction rows. */
    public static String dayLabel(long epochDay) {
        return LocalDate.ofEpochDay(epochDay)
                .format(DateTimeFormatter.ofPattern("d MMM", java.util.Locale.ENGLISH));
    }
}
