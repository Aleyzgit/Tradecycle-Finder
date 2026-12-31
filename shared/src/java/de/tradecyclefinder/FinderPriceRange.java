package de.tradecyclefinder;

import net.minecraft.network.chat.Component;

record FinderPriceRange(int minimum, int maximum) {
    static FinderPriceRange parse(String minimum, String maximum) {
        return new FinderPriceRange(parsePrice(minimum), parsePrice(maximum));
    }

    Component error() {
        if (minimum < 1 || minimum > 64) {
            return Component.translatable("tradecycle_finder.price.invalid_minimum");
        }
        if (maximum < 1 || maximum > 64) {
            return Component.translatable("tradecycle_finder.price.invalid_maximum");
        }
        if (minimum > maximum) {
            return Component.translatable("tradecycle_finder.price.reversed");
        }
        return null;
    }

    private static int parsePrice(String input) {
        return input.matches("[0-9]{1,2}") ? Integer.parseInt(input) : 0;
    }
}
