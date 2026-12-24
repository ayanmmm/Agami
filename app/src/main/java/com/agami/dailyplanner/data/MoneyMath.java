package com.agami.dailyplanner.data;

import com.agami.dailyplanner.data.entity.Transaction;

import java.util.List;
import java.util.Locale;

/**
 * All financial math in integer paise to avoid floating point drift.
 * JVM-testable: no Android dependencies.
 */
public final class MoneyMath {

    public static final long P_PER_RUPEE = 100L;

    private MoneyMath() {
    }

    /** Total income for a range (inclusive from, exclusive to). */
    public static long incomePaise(List<Transaction> txns, long from, long to) {
        return sumType(txns, from, to, Transaction.TYPE_INCOME);
    }

    /** Net expenses: expenses minus refunds (refunds reduce net expenses). */
    public static long netExpensePaise(List<Transaction> txns, long from, long to) {
        long exp = sumType(txns, from, to, Transaction.TYPE_EXPENSE);
        long refunds = sumType(txns, from, to, Transaction.TYPE_REFUND);
        return Math.max(0, exp - refunds);
    }

    /** Net savings: contributions minus withdrawals. */
    public static long netSavingsPaise(List<Transaction> txns, long from, long to) {
        long in = sumType(txns, from, to, Transaction.TYPE_SAVINGS_IN);
        long out = sumType(txns, from, to, Transaction.TYPE_SAVINGS_OUT);
        return Math.max(0, in - out);
    }

    /**
     * Actual remaining = income - net expenses - net savings contributions.
     * Can be negative when overspending.
     */
    public static long remainingAvailablePaise(List<Transaction> txns, long from, long to) {
        return incomePaise(txns, from, to) - netExpensePaise(txns, from, to) - netSavingsPaise(txns, from, to);
    }

    /** Remaining planned spending; -1 = not planned. */
    public static long remainingPlannedPaise(List<Transaction> txns, long from, long to, long plannedSpendingPaise, long plannedIncomePaise, long plannedSavingsPaise) {
        if (plannedSpendingPaise <= 0 && plannedIncomePaise <= 0) {
            return -1L;
        }
        long planned = plannedIncomePaise - plannedSpendingPaise - plannedSavingsPaise;
        long actual = incomePaise(txns, from, to) - netExpensePaise(txns, from, to) - netSavingsPaise(txns, from, to);
        return planned - actual;
    }

    /** Category utilization percent, -1 when no planned amount (avoids divide by zero). */
    public static int utilizationPercent(long actualPaise, long plannedPaise) {
        if (plannedPaise <= 0) {
            return -1;
        }
        long pct = (actualPaise * 100) / plannedPaise;
        return (int) Math.min(pct, 10_000L);
    }

    private static long sumType(List<Transaction> txns, long from, long to, int type) {
        long sum = 0;
        for (Transaction t : txns) {
            if (t.type == type && t.dayEpochDay >= from && t.dayEpochDay < to) {
                sum += t.amountPaise;
            }
        }
        return sum;
    }

    /** Format paise as INR with Indian grouping, e.g. "₹1,23,456.78". */
    public static String formatInr(long paise) {
        boolean neg = paise < 0;
        long abs = Math.abs(paise);
        long rupees = abs / P_PER_RUPEE;
        long pais = abs % P_PER_RUPEE;
        String formatted = indianGrouping(rupees);
        String s = "₹" + formatted;
        if (pais != 0 || !String.valueOf(rupees).equals(formatted + "")) {
            s += "." + (pais < 10 ? "0" : "") + pais;
        }
        return (neg ? "-" : "") + s;
    }

    /** Indian digit grouping: 1234567 -> 12,34,567 ; 100000 -> 1,00,000. */
    public static String indianGrouping(long value) {
        String s = Long.toString(value);
        if (s.length() <= 3) {
            return s;
        }
        String last3 = s.substring(s.length() - 3);
        String rest = s.substring(0, s.length() - 3);
        int firstLen = rest.length() % 2 == 0 ? 2 : 1;
        StringBuilder sb = new StringBuilder();
        int i = 0;
        while (i < rest.length()) {
            int chunkLen = (i == 0) ? firstLen : 2;
            if (i > 0) {
                sb.append(',');
            }
            sb.append(rest, i, i + chunkLen);
            i += chunkLen;
        }
        return sb + "," + last3;
    }

    /** Parse user money input "1,234.56" into paise; -1 on invalid. */
    public static long parseToPaise(String input) {
        if (input == null) {
            return -1;
        }
        String s = input.replace(",", "").trim();
        if (s.isEmpty()) {
            return -1;
        }
        try {
            java.math.BigDecimal v = new java.math.BigDecimal(s);
            if (v.signum() < 0) {
                return -1;
            }
            java.math.BigDecimal paise = v.multiply(java.math.BigDecimal.valueOf(P_PER_RUPEE)).setScale(0, java.math.RoundingMode.HALF_UP);
            if (paise.compareTo(java.math.BigDecimal.valueOf(Long.MAX_VALUE)) > 0) {
                return -1;
            }
            return paise.longValue();
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}
