package com.agami.dailyplanner;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.agami.dailyplanner.data.OccasionMath;
import com.agami.dailyplanner.data.entity.Occasion;

import org.junit.Test;

import java.time.LocalDate;

public class OccasionMathTest {

    private Occasion birthday(int month, int day, int year) {
        Occasion o = new Occasion();
        o.month = month;
        o.day = day;
        o.originalYear = year;
        o.annuallyRecurring = true;
        o.type = Occasion.TYPE_BIRTHDAY;
        return o;
    }

    @Test
    public void nextOccurrenceYearEndTransition() {
        Occasion o = birthday(12, 25, 1990);
        // Today Jan 1 2027 -> next Dec 25 is in 2027 (this year's already passed).
        LocalDate today = LocalDate.of(2027, 1, 1);
        assertEquals(LocalDate.of(2027, 12, 25), OccasionMath.nextOccurrence(o, today));
        assertTrue(OccasionMath.daysRemaining(o, today) > 0);
    }

    @Test
    public void todayGivesZero() {
        Occasion o = birthday(3, 14, 1990);
        LocalDate today = LocalDate.of(2027, 3, 14);
        assertEquals(0, OccasionMath.daysRemaining(o, today));
    }

    @Test
    public void ageKnown() {
        Occasion o = birthday(7, 4, 1990);
        LocalDate next = OccasionMath.nextOccurrence(o, LocalDate.of(2027, 1, 1));
        assertEquals(37, OccasionMath.ageOrAnniversary(o, next));
    }

    @Test
    public void unknownYearNoAge() {
        Occasion o = birthday(7, 4, 0);
        LocalDate next = OccasionMath.nextOccurrence(o, LocalDate.of(2027, 1, 1));
        assertEquals(-1, OccasionMath.ageOrAnniversary(o, next));
    }

    @Test
    public void feb29Leaps() {
        Occasion o = birthday(2, 29, 2000);
        o.februaryRule = Occasion.FEB29_USE_FEB28;
        // 2027 is not a leap year -> falls back to Feb 28.
        assertEquals(LocalDate.of(2027, 2, 28), OccasionMath.resolveDay(o, 2027));
        // 2028 is a leap year -> real Feb 29.
        assertEquals(LocalDate.of(2028, 2, 29), OccasionMath.resolveDay(o, 2028));
    }

    @Test
    public void isLeap() {
        assertTrue(OccasionMath.isLeap(2024));
        assertFalse(OccasionMath.isLeap(1900));
        assertTrue(OccasionMath.isLeap(2000));
        assertFalse(OccasionMath.isLeap(2027));
    }

    @Test
    public void nonRecurringFixedDate() {
        Occasion o = birthday(5, 1, 1980);
        o.annuallyRecurring = false;
        LocalDate next = OccasionMath.nextOccurrence(o, LocalDate.of(2027, 1, 1));
        assertEquals(LocalDate.of(1980, 5, 1), next);
    }
}
