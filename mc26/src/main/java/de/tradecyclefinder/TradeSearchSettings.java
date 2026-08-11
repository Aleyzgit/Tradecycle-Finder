package de.tradecyclefinder;

import java.util.ArrayList;
import java.util.List;

public final class TradeSearchSettings {
    public enum VillagerRules {
        LEGACY("Up to 26.1"),
        V26_2("26.2+");

        private final String label;

        VillagerRules(String label) {
            this.label = label;
        }

        public String label() {
            return label;
        }
    }

    public record Criterion(String enchantmentId, int level, int minimumEmeralds, int maximumEmeralds) {
        public Criterion {
            level = Math.max(1, level);
            int low = Math.max(1, Math.min(64, Math.min(minimumEmeralds, maximumEmeralds)));
            int high = Math.max(1, Math.min(64, Math.max(minimumEmeralds, maximumEmeralds)));
            minimumEmeralds = low;
            maximumEmeralds = high;
        }

        public boolean matches(String id, int enchantmentLevel, int emeralds) {
            return enchantmentId.equals(id) && level == enchantmentLevel
                    && emeralds >= minimumEmeralds && emeralds <= maximumEmeralds;
        }
    }

    private static final List<Criterion> CRITERIA = new ArrayList<>();
    private static VillagerRules villagerRules = VillagerRules.LEGACY;

    static {
        CRITERIA.add(new Criterion("mending", 1, 10, 38));
    }

    private TradeSearchSettings() {
    }

    public static List<Criterion> criteria() {
        return List.copyOf(CRITERIA);
    }

    public static Criterion find(String enchantmentId, int level) {
        return CRITERIA.stream()
                .filter(value -> value.enchantmentId().equals(enchantmentId) && value.level() == level)
                .findFirst().orElse(null);
    }

    public static boolean containsEnchantment(String enchantmentId) {
        return CRITERIA.stream().anyMatch(value -> value.enchantmentId().equals(enchantmentId));
    }

    public static void addOrUpdate(String enchantmentId, int level, int minimumEmeralds, int maximumEmeralds) {
        remove(enchantmentId, level);
        CRITERIA.add(new Criterion(enchantmentId, level, minimumEmeralds, maximumEmeralds));
    }

    public static void remove(String enchantmentId, int level) {
        CRITERIA.removeIf(value -> value.enchantmentId().equals(enchantmentId) && value.level() == level);
    }

    public static void clear() {
        CRITERIA.clear();
    }

    public static VillagerRules villagerRules() {
        return villagerRules;
    }

    public static void cycleVillagerRules() {
        villagerRules = villagerRules == VillagerRules.LEGACY ? VillagerRules.V26_2 : VillagerRules.LEGACY;
    }
}
