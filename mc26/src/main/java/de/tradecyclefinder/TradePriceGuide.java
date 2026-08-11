package de.tradecyclefinder;

import java.util.Set;

public final class TradePriceGuide {
    private static final Set<String> DOUBLE_PRICE_ENCHANTMENTS = Set.of(
            "binding_curse",
            "frost_walker",
            "mending",
            "vanishing_curse"
    );

    private TradePriceGuide() {
    }

    public static int minimum(String enchantmentId, int level) {
        return clampEmeralds(applyMultiplier(enchantmentId, 2 + 3 * level));
    }

    public static int maximum(String enchantmentId, int level) {
        return clampEmeralds(applyMultiplier(enchantmentId, 6 + 13 * level));
    }

    public static String range(String enchantmentId, int level) {
        return minimum(enchantmentId, level) + "-" + maximum(enchantmentId, level);
    }

    public static String romanLevel(int level) {
        return switch (level) {
            case 1 -> "I";
            case 2 -> "II";
            case 3 -> "III";
            case 4 -> "IV";
            case 5 -> "V";
            default -> Integer.toString(level);
        };
    }

    private static int applyMultiplier(String enchantmentId, int price) {
        return DOUBLE_PRICE_ENCHANTMENTS.contains(enchantmentId) ? price * 2 : price;
    }

    private static int clampEmeralds(int price) {
        return Math.max(1, Math.min(64, price));
    }
}
