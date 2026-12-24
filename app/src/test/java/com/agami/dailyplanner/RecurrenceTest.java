package com.agami.dailyplanner;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.agami.dailyplanner.data.Recurrence;
import com.agami.dailyplanner.data.entity.Task;

import org.junit.Test;

public class RecurrenceTest {

    /** Fixed epoch ms so series-start is deterministic on the JVM. */
    private static final long FIXED = 1_577_836_800_000L; // 2020-01-01 (local day 0)

    private Task daily() {
        Task t = new Task();
        t.repeats = Recurrence.REPS_DAILY;
        t.createdAt = FIXED;
        t.startEpochMs = 0;
        t.dueEpochMs = 0;
        return t;
    }

    @Test
    public void dailyOccursEveryDay() {
        Task t = daily();
        long start = Recurrence.epochDayOf(FIXED);
        assertTrue(Recurrence.occursOn(t, start, 0, 0, Recurrence.dowOf(start)));
        assertTrue(Recurrence.occursOn(t, start + 1, 0, 0, Recurrence.dowOf(start + 1)));
        assertTrue(Recurrence.occursOn(t, start + 7, 0, 0, Recurrence.dowOf(start + 7)));
    }

    @Test
    public void endDateStopsOccurrences() {
        Task t = daily();
        long start = Recurrence.epochDayOf(FIXED);
        t.repeatUntilEpochDay = start + 2;
        assertTrue(Recurrence.occursOn(t, start + 2, 0, 0, Recurrence.dowOf(start + 2)));
        assertFalse(Recurrence.occursOn(t, start + 3, 0, 0, Recurrence.dowOf(start + 3)));
    }

    @Test
    public void nonRecurringNeverOccurs() {
        Task t = daily();
        t.repeats = Recurrence.REPS_NONE;
        long start = Recurrence.epochDayOf(FIXED);
        assertFalse(Recurrence.occursOn(t, start, 0, 0, Recurrence.dowOf(start)));
    }

    @Test
    public void nextOccurrenceRespectsEndDate() {
        Task t = daily();
        long start = Recurrence.epochDayOf(FIXED);
        t.repeatUntilEpochDay = start + 2;
        // At-or-after start, the first valid occurrence is start itself.
        assertEquals(start, Recurrence.nextOccurrence(t, start));
        // After the end date there is no further occurrence.
        assertEquals(0, Recurrence.nextOccurrence(t, start + 3));
    }

    @Test
    public void dowOfIsStable() {
        // 2020-01-01 was a Wednesday (dow 3).
        assertEquals(3, Recurrence.dowOf(Recurrence.epochDayOf(FIXED)));
    }
}
