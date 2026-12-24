package com.agami.dailyplanner;

import static org.junit.Assert.assertEquals;

import com.agami.dailyplanner.data.TimerMath;

import org.junit.Test;

public class TimerMathTest {

    @Test
    public void remainingFromWallClock() {
        long planned = 10 * 60 * 1000;
        long start = 1_000_000L;
        long now = start + 2 * 60 * 1000;
        assertEquals(8 * 60 * 1000, TimerMath.remainingMs(start, 0, planned, now));
    }

    @Test
    public void accumulatedAcrossPause() {
        // 3 min active, pause, then 2 min active before this check.
        long planned = 10 * 60 * 1000;
        long acc = 3 * 60 * 1000;
        long start = 5_000_000L;
        long now = start + 2 * 60 * 1000;
        long rem = TimerMath.remainingMs(start, acc, planned, now);
        assertEquals(5 * 60 * 1000, rem);
    }

    @Test
    public void clampsToZero() {
        assertEquals(0, TimerMath.remainingMs(0, 0, 1000, 5000));
    }

    @Test
    public void percentBounds() {
        assertEquals(0, TimerMath.percent(0, 1000));
        assertEquals(50, TimerMath.percent(500, 1000));
        assertEquals(100, TimerMath.percent(2000, 1000));
    }

    @Test
    public void format() {
        assertEquals("04:59", TimerMath.format(299_000));
        assertEquals("1:00:00", TimerMath.format(3_600_000));
    }
}
