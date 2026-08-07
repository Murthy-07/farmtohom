package com.example.farmtohome;

import java.util.Locale;

/**
 * Product catalog categories stored in Firebase under each {@code products} child node
 * as the {@code category} field.
 */
public final class ProductCategory {

    public static final String VEGETABLES = "Vegetables";
    public static final String FRUITS = "Fruits";
    public static final String SEEDS = "Seeds";

    private ProductCategory() {
    }

    public static String[] all() {
        return new String[]{VEGETABLES, FRUITS, SEEDS};
    }

    /** Default for legacy products missing {@code category}. */
    public static String normalize(String category) {
        if (category == null || category.trim().isEmpty()) {
            return VEGETABLES;
        }
        String c = category.trim();
        for (String canonical : all()) {
            if (canonical.equalsIgnoreCase(c)) {
                return canonical;
            }
        }
        String lower = c.toLowerCase(Locale.US);
        if (lower.contains("fruit")) {
            return FRUITS;
        }
        if (lower.contains("seed")) {
            return SEEDS;
        }
        if (lower.contains("veg")) {
            return VEGETABLES;
        }
        return c;
    }

    public static boolean matchesFilter(String productCategory, String filter) {
        if (filter == null || filter.isEmpty() || "All".equalsIgnoreCase(filter)) {
            return true;
        }
        return normalize(productCategory).equalsIgnoreCase(filter.trim());
    }
}
