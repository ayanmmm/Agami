package com.agami.dailyplanner.data;

import com.agami.dailyplanner.data.entity.GroceryPurchase;

import java.util.List;

/**
 * Normalised grocery price math. Weight (gram/kg) and volume (ml/litre) units
 * are normalised to a common base so "latest vs previous" price changes compare
 * like-for-like. All prices stay in integer paise; the normalised unit price
 * is expressed in paise-per-base-unit (scaled to an integer).
 */
public final class PriceMath {

    /** Scale for normalised unit price: paise per base unit * 1000 (3 decimals). */
    public static final long NORM_SCALE = 1000L;

    private PriceMath() {
    }

    /** Base grams: gram=1, kilogram=1000, kilogram-based. */
    private static final int[] GRAMS_PER = {1, 1000, 0, 0, 0, 0};
    /** Base ml: ml=1, litre=1000. */
    private static final int[] ML_PER = {0, 0, 1, 1000, 0, 0};

    /** Total quantity in the item's own unit. */
    public static int totalQuantity(GroceryPurchase p) {
        return p.packSize * p.packCount;
    }

    /**
     * Normalised unit price in paise-per-base-unit, scaled by {@link #NORM_SCALE}.
     * For piece/pack units, returns paise-per-unit (no normalisation).
     *
     * @return normalised price, or -1 if inputs are invalid
     */
    public static long normalisedUnitPricePaise(GroceryPurchase p) {
        int qty = totalQuantity(p);
        if (qty <= 0 || p.pricePaise < 0) {
            return -1;
        }
        int grams = GRAMS_PER[p.unit];
        int ml = ML_PER[p.unit];
        if (grams > 0) {
            long totalGrams = (long) qty * grams;
            return p.pricePaise * NORM_SCALE / totalGrams;
        }
        if (ml > 0) {
            long totalMl = (long) qty * ml;
            return p.pricePaise * NORM_SCALE / totalMl;
        }
        // piece / pack: paise per unit
        return p.pricePaise * NORM_SCALE / qty;
    }

    /**
     * Price change percent between latest and previous normalised unit prices.
     * Positive = increase, negative = decrease. Returns -1 when no valid previous.
     */
    public static int changePercent(long latest, long previous) {
        if (previous <= 0 || latest < 0) {
            return -1;
        }
        long diff = latest - previous;
        return (int) (diff * 100 / previous);
    }

    /**
     * Given a list of purchases for one item (sorted newest-first), returns the
     * latest normalised unit price.
     */
    public static long latestNormalised(List<GroceryPurchase> newestFirst) {
        for (GroceryPurchase p : newestFirst) {
            long v = normalisedUnitPricePaise(p);
            if (v >= 0) {
                return v;
            }
        }
        return -1;
    }
}
