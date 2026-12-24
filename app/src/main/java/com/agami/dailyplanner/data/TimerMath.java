package com.agami.dailyplanner.data;

/**
 * Focus-timer math. The timer computes remaining time from wall-clock timing
 * information rather than counting UI refresh events, so it survives minimize,
 * lock, and process restart. JVM-testable.
 */
public final class TimerMath {

    private TimerMath() {
    }

    /**
     * Remaining ms for a running session.
     *
     * @param startedAtMs     wall-clock start of this active stretch
     * @param accumulatedMs   active ms accumulated before this stretch
     * @param plannedMs       total planned duration
     * @param nowMs           current wall-clock
     * @return remaining ms, clamped to 0 when the session is complete
     */
    public static long remainingMs(long startedAtMs, long accumulatedMs, long plannedMs, long nowMs) {
        long activeThisStretch = nowMs - startedAtMs;
        long elapsed = accumulatedMs + Math.max(0, activeThisStretch);
        return Math.max(0, plannedMs - elapsed);
    }

    /** Active (non-paused) duration for a paused session at the pause moment. */
    public static long accumulatedOnPause(long startedAtMs, long accumulatedMs, long nowMs) {
        return accumulatedMs + Math.max(0, nowMs - startedAtMs);
    }

    /** Focus-progress fraction 0..100 (int percent). */
    public static int percent(long elapsedMs, long plannedMs) {
        if (plannedMs <= 0) {
            return 0;
        }
        long pct = (elapsedMs * 100) / plannedMs;
        return (int) Math.max(0, Math.min(pct, 100));
    }

    /** Format ms as m:ss or h:mm:ss. */
    public static String format(long ms) {
        long totalSec = Math.max(0, ms) / 1000;
        long h = totalSec / 3600;
        totalSec -= h * 3600;
        long m = totalSec / 60;
        long s = totalSec % 60;
        String out = String.format("%02d", s);
        if (h > 0) {
            return String.format("%d:%02d:%s", h, m, out);
        }
        return String.format("%02d:%s", m, out);
    }
}
