package com.agami.dailyplanner;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.agami.dailyplanner.data.PriceMath;
import com.agami.dailyplanner.data.entity.GroceryPurchase;

import org.junit.Test;

public class PriceMathTest {

    private GroceryPurchase p(int unit, int packSize, int packCount, long paise) {
        GroceryPurchase g = new GroceryPurchase();
        g.unit = unit;
        g.packSize = packSize;
        g.packCount = packCount;
        g.pricePaise = paise;
        return g;
    }

    /**
     * Spec example: 1 kg for ₹100 vs 500 g for ₹60.
     * Normalised to a comparable per-base-unit value, the 500 g purchase is a
     * 20 % increase — not "₹60 is cheaper than ₹100".
     *
     * normalisedUnitPricePaise returns (paise / base-unit) * NORM_SCALE:
     *   1 kg  @ ₹100 = 10000 paise / 1000 g -> 10000
     *   500 g @ ₹60  = 6000 paise  /  500 g -> 12000
     */
    @Test
    public void normalisedUnitPrice() {
        GroceryPurchase kg = p(GroceryPurchase.UNIT_KG, 1, 1, 10_000L);
        GroceryPurchase halfKg = p(GroceryPurchase.UNIT_GRAM, 500, 1, 6_000L);

        long perKg = PriceMath.normalisedUnitPricePaise(kg);
        long perHalfKg = PriceMath.normalisedUnitPricePaise(halfKg);

        assertEquals(10_000L, perKg);
        assertEquals(12_000L, perHalfKg);

        int pct = PriceMath.changePercent(perHalfKg, perKg);
        assertEquals(20, pct);
        assertTrue(pct > 0);
    }

    /** Weight and volume are never directly comparable. */
    @Test
    public void piecePricePositive() {
        GroceryPurchase piece = p(GroceryPurchase.UNIT_PIECE, 1, 12, 12_000L); // ₹120 for 12 -> ₹10 each
        long perUnit = PriceMath.normalisedUnitPricePaise(piece);
        // 1000 paise per piece * 1000 scale
        assertEquals(1_000_000L, perUnit);
    }

    /** No valid previous price -> -1. */
    @Test
    public void noPrevious() {
        assertEquals(-1, PriceMath.changePercent(500, 0));
        assertEquals(-1, PriceMath.changePercent(-1, 500));
    }

    /** Invalid quantity -> -1. */
    @Test
    public void invalidQuantity() {
        GroceryPurchase zero = p(GroceryPurchase.UNIT_PIECE, 0, 1, 1_000L);
        assertEquals(-1, PriceMath.normalisedUnitPricePaise(zero));
    }
}
