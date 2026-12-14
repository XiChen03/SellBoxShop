package com.sellbox.mod.util;

import java.util.Locale;

/** 统一货币显示：两位小数、千分位。 */
public final class MoneyFormat {
    private MoneyFormat() {
    }

    public static String format(int amount) {
        return String.format(Locale.ROOT, "%,d.00", amount);
    }

    public static String format(double amount) {
        return String.format(Locale.ROOT, "%,.2f", amount);
    }

    public static String formatCents(long cents) {
        long whole = cents / 100L;
        long fraction = Math.abs(cents % 100L);
        return String.format(Locale.ROOT, "%,d.%02d", whole, fraction);
    }
}
