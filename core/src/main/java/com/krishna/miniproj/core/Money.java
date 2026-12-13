package com.krishna.miniproj.core;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;

/**
 * All money in the app is stored as a whole number of paise (1 rupee = 100 paise).
 * Using {@code long} paise avoids the rounding errors that show up when doubles are
 * used for currency.
 */
public final class Money {

    private Money() {
    }

    /** Rupees to paise, rounding half up. */
    public static long ofRupees(double rupees) {
        return BigDecimal.valueOf(rupees)
                .setScale(2, RoundingMode.HALF_UP)
                .movePointRight(2)
                .longValueExact();
    }

    /** Paise to rupees. Only use for display maths, never for accumulation. */
    public static double toRupees(long paise) {
        return BigDecimal.valueOf(paise).movePointLeft(2).doubleValue();
    }

    /**
     * Parses user input such as "125", "125.5", "₹1,250.75" into paise.
     *
     * @throws IllegalArgumentException when the text is empty or not a valid amount
     */
    public static long parse(String text) {
        if (text == null || text.trim().isEmpty()) {
            throw new IllegalArgumentException("Enter an amount");
        }
        String cleaned = text.trim()
                .replace("\u20B9", "")
                .replace(",", "")
                .replace(" ", "");
        if (!cleaned.matches("\\d+(\\.\\d{1,2})?")) {
            throw new IllegalArgumentException("Enter a valid amount like 125.50");
        }
        return new BigDecimal(cleaned).movePointRight(2).longValueExact();
    }

    /** "₹1,234.50" for positive values and "-₹1,234.50" for negative ones. */
    public static String format(long paise) {
        String sign = paise < 0 ? "-" : "";
        long abs = Math.abs(paise);
        return String.format(Locale.US, "%s\u20B9%,d.%02d", sign, abs / 100, abs % 100);
    }

    /** "1,234.50" without the currency symbol. */
    public static String formatPlain(long paise) {
        String sign = paise < 0 ? "-" : "";
        long abs = Math.abs(paise);
        return String.format(Locale.US, "%s%,d.%02d", sign, abs / 100, abs % 100);
    }
}
