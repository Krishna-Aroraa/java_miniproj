package com.krishna.miniproj.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import org.junit.Test;

public class MoneyTest {

    @Test
    public void parsesWholeAndDecimalRupees() {
        assertEquals(12500L, Money.parse("125"));
        assertEquals(12550L, Money.parse("125.5"));
        assertEquals(125075L, Money.parse("1250.75"));
    }

    @Test
    public void parsesSymbolsSpacesAndCommas() {
        assertEquals(125075L, Money.parse("  \u20B91,250.75 "));
        assertEquals(10L, Money.parse("0.1"));
    }

    @Test
    public void rejectsBadInput() {
        assertThrows(IllegalArgumentException.class, () -> Money.parse(""));
        assertThrows(IllegalArgumentException.class, () -> Money.parse(null));
        assertThrows(IllegalArgumentException.class, () -> Money.parse("abc"));
        assertThrows(IllegalArgumentException.class, () -> Money.parse("12.345"));
        assertThrows(IllegalArgumentException.class, () -> Money.parse("-50"));
    }

    @Test
    public void formatsRupeesWithGrouping() {
        assertEquals("\u20B91,234.50", Money.format(123450));
        assertEquals("\u20B90.05", Money.format(5));
        assertEquals("-\u20B91,000.00", Money.format(-100000));
        assertEquals("1,234.50", Money.formatPlain(123450));
    }

    @Test
    public void convertsFromDoubleWithoutFloatDrift() {
        assertEquals(30L, Money.ofRupees(0.1 + 0.2));
        assertEquals(12550L, Money.ofRupees(125.5));
    }

    @Test
    public void roundTripsThroughRupees() {
        long paise = Money.parse("1999.99");
        assertEquals("1999.99", plain(Money.toRupees(paise)));
    }

    private static String plain(double rupees) {
        return String.format(java.util.Locale.US, "%.2f", rupees);
    }
}
