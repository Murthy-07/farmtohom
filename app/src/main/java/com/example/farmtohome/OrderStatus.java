package com.example.farmtohome;

import java.util.Locale;

/**
 * Canonical order status strings in Firebase (capitalized).
 */
public final class OrderStatus {

    public static final String PENDING = "Pending";
    public static final String DELIVERED = "Delivered";
    public static final String REJECTED = "Rejected";
    public static final String CANCELLED = "Cancelled";

    private OrderStatus() {
    }

    /** Maps legacy lowercase values to the canonical form for display and logic. */
    public static String normalize(String status) {
        if (status == null || status.isEmpty()) {
            return PENDING;
        }
        String s = status.trim();
        switch (s.toLowerCase(Locale.US)) {
            case "pending":
                return PENDING;
            case "delivered":
            case "complete":
                return DELIVERED;
            case "rejected":
                return REJECTED;
            case "cancelled":
            case "canceled":
                return CANCELLED;
            case "processing":
                return "Processing";
            default:
                return s;
        }
    }

    public static boolean isActionableForFarmer(String status) {
        String n = normalize(status);
        return PENDING.equals(n) || "Processing".equals(n);
    }

    /** Customer may cancel only while the order is still pending. */
    public static boolean isCancellableByCustomer(String status) {
        return PENDING.equals(normalize(status));
    }
}
