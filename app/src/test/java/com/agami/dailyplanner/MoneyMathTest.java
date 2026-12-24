package com.agami.dailyplanner;

import static org.junit.Assert.assertEquals;

import com.agami.dailyplanner.data.MoneyMath;
import com.agami.dailyplanner.data.entity.Transaction;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

public class MoneyMathTest {

    private Transaction t(int type, long paise) {
        Transaction x = new Transaction();
        x.type = type;
        x.amountPaise = paise;
        x.dayEpochDay = 20;
        return x;
    }

    /** Spec example: income 50000, expenses 20000, savings 10000 -> remaining 20000. */
    @Test
    public void specExampleRemaining() {
        List<Transaction> l = new ArrayList<>();
        l.add(t(Transaction.TYPE_INCOME, 5_000_000L));
        l.add(t(Transaction.TYPE_EXPENSE, 2_000_000L));
        l.add(t(Transaction.TYPE_SAVINGS_IN, 1_000_000L));
        long rem = MoneyMath.remainingAvailablePaise(l, 0, 40);
        assertEquals(2_000_000L, rem);
    }

    /** Refunds reduce net expenses. */
    @Test
    public void refundsReduceExpenses() {
        List<Transaction> l = new ArrayList<>();
        l.add(t(Transaction.TYPE_EXPENSE, 1_000_000L));
        l.add(t(Transaction.TYPE_REFUND, 300_000L));
        assertEquals(700_000L, MoneyMath.netExpensePaise(l, 0, 40));
    }

    /** Savings withdrawals reduce net savings. */
    @Test
    public void withdrawalsReduceSavings() {
        List<Transaction> l = new ArrayList<>();
        l.add(t(Transaction.TYPE_SAVINGS_IN, 500_000L));
        l.add(t(Transaction.TYPE_SAVINGS_OUT, 200_000L));
        assertEquals(300_000L, MoneyMath.netSavingsPaise(l, 0, 40));
    }

    /** Zero planned -> Not Planned sentinel (-1). */
    @Test
    public void zeroPlanSentinel() {
        assertEquals(-1, MoneyMath.utilizationPercent(100, 0));
    }

    /** Utilization percent with a plan. */
    @Test
    public void utilization() {
        assertEquals(150, MoneyMath.utilizationPercent(1_500_000L, 1_000_000L));
    }

    /** Parse to paise. */
    @Test
    public void parsePaise() {
        assertEquals(123456L, MoneyMath.parseToPaise("1,234.56"));
        assertEquals(-1, MoneyMath.parseToPaise("-5"));
        assertEquals(-1, MoneyMath.parseToPaise("abc"));
        assertEquals(0L, MoneyMath.parseToPaise("0"));
    }

    /** Indian grouping. */
    @Test
    public void grouping() {
        assertEquals("12,34,567", MoneyMath.indianGrouping(1234567L));
        assertEquals("1,00,000", MoneyMath.indianGrouping(100000L));
    }
}
