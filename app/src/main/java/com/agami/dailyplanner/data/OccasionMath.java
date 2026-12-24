package com.agami.dailyplanner.data;

import com.agami.dailyplanner.data.entity.Occasion;

import java.time.LocalDate;

/**
 * Occasion date logic. The next occurrence is always computed relative to a
 * reference "today", so a recurring birthday never shows a negative countdown.
 * JVM-testable.
 */
public final class OccasionMath {

    private OccasionMath() {
    }

    /**
     * Resolve the calendar day for an occasion occurrence on a given year.
     * Returns {@code null} when the occasion does not occur that year (a
     * Feb-29 birthday whose rule is "skip in non-leap years").
     */
    public static LocalDate resolveDay(Occasion o, int year) {
        // Feb 29 handling in non-leap years.
        if (o.month == 2 && o.day == 29) {
            if (isLeap(year)) {
                return LocalDate.of(year, 2, 29);
            }
            switch (o.februaryRule) {
                case Occasion.FEB29_USE_MAR1:
                    return LocalDate.of(year, 3, 1);
                case Occasion.FEB29_NONE:
                    return null; // skip in non-leap years
                default:
                    return LocalDate.of(year, 2, 28);
            }
        }
        // Clamp day to the month length to avoid Feb 30 style overflows.
        int day = Math.min(o.day, LocalDate.of(year, o.month, 1).lengthOfMonth());
        return LocalDate.of(year, o.month, day);
    }

    /**
     * Next occurrence date at or after today (inclusive). If today is the
     * occasion's day, today is returned and {@code daysRemaining} is 0.
     * Skips years in which a Feb-29 "skip" rule makes the day not exist.
     */
    public static LocalDate nextOccurrence(Occasion o, LocalDate today) {
        if (!o.annuallyRecurring) {
            return LocalDate.of(o.originalYear, o.month, o.day);
        }
        int startYear = today.getYear();
        // A Feb-29 "skip" rule only fires on leap years, which can be up to
        // 8 apart (century boundary), so scan enough years to reach one.
        for (int y = startYear; y <= startYear + 8; y++) {
            LocalDate candidate = resolveDay(o, y);
            if (candidate != null && !candidate.isBefore(today)) {
                return candidate;
            }
        }
        return resolveDay(o, startYear + 8);
    }

    /** Days from today (exclusive) to the next occurrence. */
    public static long daysRemaining(Occasion o, LocalDate today) {
        return java.time.temporal.ChronoUnit.DAYS.between(today, nextOccurrence(o, today));
    }

    /** Age at next birthday, or anniversary year; -1 when original year unknown. */
    public static int ageOrAnniversary(Occasion o, LocalDate next) {
        if (o.originalYear <= 0) {
            return -1;
        }
        return next.getYear() - o.originalYear;
    }

    public static boolean isLeap(int year) {
        return year % 4 == 0 && (year % 100 != 0 || year % 400 == 0);
    }

    /** True when a day-of-month + month is the occasion anniversary this week/month. */
    public static boolean isUpcoming(Occasion o, LocalDate today, int daysWindow) {
        if (!o.annuallyRecurring) {
            long d = java.time.temporal.ChronoUnit.DAYS.between(today, LocalDate.of(o.originalYear, o.month, o.day));
            return d >= 0 && d <= daysWindow;
        }
        return daysRemaining(o, today) <= daysWindow;
    }
}
