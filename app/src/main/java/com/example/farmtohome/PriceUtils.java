package com.example.farmtohome;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/**
 * Parses and formats product/order prices. Values in Firebase are plain numbers (no ₹ symbol).
 */
public final class PriceUtils {

    private static final DecimalFormat DISPLAY =
            new DecimalFormat("0.##", DecimalFormatSymbols.getInstance(Locale.US));

    private PriceUtils() {
    }

    /** Parses a stored price string (digits and at most one decimal point). */
    public static double parsePrice(String raw) {
        if (raw == null) {
            return 0;
        }
        String s = raw.replace("₹", "").replace(",", "").trim();
        if (s.isEmpty()) {
            return 0;
        }
        try {
            return Double.parseDouble(s);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** UI label with ₹ prefix; not for persisting to Firebase. */
    public static String formatRupee(double value) {
        return "₹" + DISPLAY.format(value);
    }

    /** Compact numeric string for Firebase (no currency symbol). */
    public static String formatForStorage(double value) {
        return DISPLAY.format(value);
    }
}
