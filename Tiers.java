package dev.mcpvptiers;

import java.util.List;
import java.util.Locale;

/** Tier order from lowest (ST6) to highest (HT1). */
public final class Tiers {
    public static final List<String> ORDER = List.of(
            "ST6", "LT6", "MT6", "HT6",
            "LT5", "MT5", "HT5",
            "LT4", "MT4", "HT4",
            "LT3", "MT3", "HT3",
            "LT2", "MT2", "HT2",
            "LT1", "MT1", "HT1");

    private Tiers() {
    }

    /** Returns the upper-case tier code if valid, otherwise null. */
    public static String normalize(String s) {
        if (s == null) {
            return null;
        }
        String u = s.trim().toUpperCase(Locale.ROOT);
        return ORDER.contains(u) ? u : null;
    }

    /** Higher number = better tier. -1 if unknown. */
    public static int rank(String tier) {
        return tier == null ? -1 : ORDER.indexOf(tier);
    }
}
