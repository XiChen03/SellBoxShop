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

    /** 以「元」为单位的 double 价格 → 以「分」为单位的长整型（四舍五入到分，避免截断丢失分）。 */
    public static long toCents(double amount) {
        if (!Double.isFinite(amount)) return 0L;
        return Math.round(amount * 100.0D);
    }

    /** 以「分」为单位的长整型 → 以「元」为单位的 double。 */
    public static double fromCents(long cents) {
        return cents / 100.0D;
    }

    /** 把任意 double 价格规整到分精度（两位小数）。 */
    public static double normalize(double amount) {
        return fromCents(toCents(amount));
    }
}
