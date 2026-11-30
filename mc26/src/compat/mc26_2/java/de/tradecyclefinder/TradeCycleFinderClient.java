package de.tradecyclefinder;

import com.mojang.blaze3d.platform.InputConstants;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.trading.MerchantOffer;

import java.util.List;
import java.util.Locale;

public final class TradeCycleFinderClient implements ClientModInitializer {
    public static final String MOD_ID = "tradecycle_finder";

    public enum PriceMode {
        ANY, EXACT, LESS_THAN, GREATER_THAN
    }

    public record Target(String id, int maxLevel) {
        public Component displayName() {
            return Component.translatable("enchantment.minecraft." + id);
        }
    }

    public static final List<Target> TARGETS = List.of(
            new Target("aqua_affinity", 1),
            new Target("bane_of_arthropods", 5),
            new Target("binding_curse", 1),
            new Target("blast_protection", 4),
            new Target("breach", 4),
            new Target("channeling", 1),
            new Target("density", 5),
            new Target("depth_strider", 3),
            new Target("efficiency", 5),
            new Target("feather_falling", 4),
            new Target("fire_aspect", 2),
            new Target("fire_protection", 4),
            new Target("flame", 1),
            new Target("fortune", 3),
            new Target("frost_walker", 2),
            new Target("impaling", 5),
            new Target("infinity", 1),
            new Target("knockback", 2),
            new Target("looting", 3),
            new Target("lunge", 3),
            new Target("loyalty", 3),
            new Target("luck_of_the_sea", 3),
            new Target("lure", 3),
            new Target("mending", 1),
            new Target("multishot", 1),
            new Target("piercing", 4),
            new Target("power", 5),
            new Target("projectile_protection", 4),
            new Target("protection", 4),
            new Target("punch", 2),
            new Target("quick_charge", 3),
            new Target("respiration", 3),
            new Target("riptide", 3),
            new Target("sharpness", 5),
            new Target("silk_touch", 1),
            new Target("smite", 5),
            new Target("sweeping_edge", 3),
            new Target("thorns", 3),
            new Target("unbreaking", 3),
            new Target("vanishing_curse", 1)
    );

    private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(
            Identifier.fromNamespaceAndPath(MOD_ID, "main")
    );

    public static KeyMapping toggleKey;
    public static KeyMapping configKey;

    private static int targetIndex = indexOf("mending");
    private static int targetLevel = 1;
    private static int targetEmeraldPrice;
    private static PriceMode priceMode = PriceMode.ANY;
    private static boolean running;
    private static boolean waitingForOffers;
    private static int waitTicks;
    private static int attempts;
    private static String lastFingerprint = "";
    private static long lastScreenKeyNanos;

    @Override
    public void onInitializeClient() {
        toggleKey = registerKey("key.tradecycle_finder.toggle", "key.keyboard.r");
        configKey = registerKey("key.tradecycle_finder.config", "key.keyboard.f8");

        ClientTickEvents.END_CLIENT_TICK.register(TradeCycleFinderClient::onClientTick);
    }

    private static KeyMapping registerKey(String name, String defaultKey) {
        InputConstants.Key key = InputConstants.getKey(defaultKey);
        return KeyMappingHelper.registerKeyMapping(new KeyMapping(name, key.getType(), key.getValue(), CATEGORY));
    }

    private static void onClientTick(Minecraft client) {
        while (configKey.consumeClick()) {
            if (client.gui.screen() == null && client.level != null && client.player != null) {
                running = false;
                client.gui.setScreen(new FinderConfigScreen(null));
            }
        }

        while (toggleKey.consumeClick()) {
            if (client.gui.screen() instanceof MerchantScreen) {
                continue;
            }
            message(client, "Open a librarian's trading screen first.");
        }

        if (!running) {
            return;
        }

        if (!(client.gui.screen() instanceof MerchantScreen merchantScreen)) {
            stop(client, "Search stopped: trading screen closed.");
            return;
        }

        MerchantMenu menu = merchantScreen.getMenu();
        TradeSearchSettings.Criterion match = findMatchingTarget(menu);
        if (match != null) {
            running = false;
            waitingForOffers = false;
            if (client.player != null) {
                client.player.playSound(SoundEvents.PLAYER_LEVELUP, 1.0F, 1.15F);
            }
            message(client, "Found: " + criterionDescription(match)
                    + " after " + attempts + " cycles.");
            return;
        }

        String fingerprint = fingerprint(menu);
        if (waitingForOffers) {
            waitTicks++;
            if (fingerprint.equals(lastFingerprint) && waitTicks < 6) {
                return;
            }
            waitingForOffers = false;
        }

        if (client.gameMode == null || client.player == null || menu.slots.size() <= 3) {
            stop(client, "Search stopped: trading inventory unavailable.");
            return;
        }

        lastFingerprint = fingerprint;
        waitTicks = 0;
        waitingForOffers = true;
        attempts++;

        // TradeCycle interprets SWAP_OFFHAND on a player inventory slot as a new cycle.
        client.gameMode.handleContainerInput(
                menu.containerId, 3, 40, ContainerInput.SWAP, client.player
        );
    }

    public static boolean handleMerchantKey(MerchantScreen screen, KeyEvent event) {
        long now = System.nanoTime();
        if (now - lastScreenKeyNanos < 180_000_000L) {
            return false;
        }

        if (configKey.matches(event)) {
            lastScreenKeyNanos = now;
            running = false;
            Minecraft client = Minecraft.getInstance();
            while (configKey.consumeClick()) {
                // Prevents the same config-key press from being handled again on the next client tick.
            }
            if (client.level != null && client.player != null
                    && client.player.containerMenu == screen.getMenu()) {
                client.gui.setScreen(new FinderConfigScreen(screen));
            }
            return true;
        }

        if (toggleKey.matches(event)) {
            lastScreenKeyNanos = now;
            while (toggleKey.consumeClick()) {
                // The merchant-screen hook exclusively handles this key press.
            }
            toggle(screen);
            return true;
        }

        return false;
    }

    public static void toggle(MerchantScreen screen) {
        Minecraft client = Minecraft.getInstance();
        if (running) {
            stop(client, "Search stopped manually.");
            return;
        }

        if (!isLibrarian(screen)) {
            message(client, "TradeCycle Finder only works with librarians.");
            return;
        }

        running = true;
        waitingForOffers = false;
        attempts = 0;
        lastFingerprint = "";
        if (TradeSearchSettings.criteria().isEmpty()) {
            running = false;
            message(client, "Add at least one target in the settings first.");
            return;
        }
        message(client, "Search started for " + TradeSearchSettings.criteria().size()
                + " target(s) (use the toggle key to stop)");
    }

    private static boolean isLibrarian(MerchantScreen screen) {
        String title = screen.getTitle().getString().toLowerCase(Locale.ROOT);
        String translated = Component.translatable("entity.minecraft.villager.librarian")
                .getString().toLowerCase(Locale.ROOT);
        return title.contains(translated) || title.contains("librarian") || title.contains("bibliothekar");
    }

    private static TradeSearchSettings.Criterion findMatchingTarget(MerchantMenu menu) {
        for (TradeSearchSettings.Criterion criterion : TradeSearchSettings.criteria()) {
            var targetId = Identifier.withDefaultNamespace(criterion.enchantmentId());
            for (MerchantOffer offer : menu.getOffers()) {
                ItemStack result = offer.getResult();
                ItemEnchantments enchantments = result.getOrDefault(
                        DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY
                );
                int emeralds = offer.getCostA().getCount();

                for (Object2IntMap.Entry<Holder<Enchantment>> entry : enchantments.entrySet()) {
                    if (entry.getKey().is(targetId)
                            && criterion.matches(criterion.enchantmentId(), entry.getIntValue(), emeralds)) {
                        return criterion;
                    }
                }
            }
        }
        return null;
    }

    private static String criterionDescription(TradeSearchSettings.Criterion criterion) {
        Target target = TARGETS.stream()
                .filter(value -> value.id().equals(criterion.enchantmentId()))
                .findFirst().orElse(new Target(criterion.enchantmentId(), criterion.level()));
        return target.displayName().getString() + " " + TradePriceGuide.romanLevel(criterion.level())
                + " (" + criterion.minimumEmeralds() + "-" + criterion.maximumEmeralds() + " emeralds)";
    }

    private static String fingerprint(MerchantMenu menu) {
        StringBuilder value = new StringBuilder();
        for (MerchantOffer offer : menu.getOffers()) {
            value.append(offer.getResult()).append('|');
        }
        return value.toString();
    }

    private static void stop(Minecraft client, String reason) {
        running = false;
        waitingForOffers = false;
        message(client, reason);
    }

    private static void message(Minecraft client, String text) {

        if (client.player != null) {
            client.player.sendSystemMessage(Component.literal("[TradeCycle Finder] " + text));
        }
    }

    public static Target selectedTarget() {
        return TARGETS.get(targetIndex);
    }

    public static String selectedName() {
        return selectedTarget().displayName().getString();
    }

    public static int targetLevel() {
        return targetLevel;
    }

    public static int targetEmeraldPrice() {
        return targetEmeraldPrice;
    }

    public static PriceMode priceMode() {
        return priceMode;
    }

    public static String priceModeSymbol() {
        return switch (priceMode) {
            case ANY -> "Any";
            case EXACT -> "=";
            case LESS_THAN -> "<";
            case GREATER_THAN -> ">";
        };
    }

    public static void selectEmeraldPrice(int emeralds) {
        targetEmeraldPrice = Math.max(0, Math.min(64, emeralds));
        if (targetEmeraldPrice == 0) {
            priceMode = PriceMode.ANY;
        } else if (priceMode == PriceMode.ANY) {
            priceMode = PriceMode.EXACT;
        }
    }

    public static void selectPriceMode(PriceMode mode) {
        priceMode = mode;
        if (mode == PriceMode.ANY) {
            targetEmeraldPrice = 0;
        } else if (targetEmeraldPrice == 0) {
            targetEmeraldPrice = 10;
        }
    }

    private static boolean matchesEmeraldPrice(MerchantOffer offer) {
        int emeralds = offer.getCostA().getCount();
        return switch (priceMode) {
            case ANY -> true;
            case EXACT -> emeralds == targetEmeraldPrice;
            case LESS_THAN -> emeralds < targetEmeraldPrice;
            case GREATER_THAN -> emeralds > targetEmeraldPrice;
        };
    }

    public static String priceDescription() {
        if (priceMode == PriceMode.ANY) {
            return " (any price)";
        }
        String operator = switch (priceMode) {
            case EXACT -> "=";
            case LESS_THAN -> "<";
            case GREATER_THAN -> ">";
            case ANY -> "";
        };
        return " (price " + operator + " " + targetEmeraldPrice + " emeralds)";
    }
    public static boolean isRunning() {
        return running;
    }

    public static void moveTarget(int amount) {
        targetIndex = Math.floorMod(targetIndex + amount, TARGETS.size());
        targetLevel = Math.min(targetLevel, selectedTarget().maxLevel());
    }

    public static void select(String id) {
        int index = indexOf(id);
        if (index >= 0) {
            targetIndex = index;
            targetLevel = Math.min(targetLevel, selectedTarget().maxLevel());
        }
    }

    public static void cycleLevel() {
        targetLevel = targetLevel % selectedTarget().maxLevel() + 1;
    }

    public static void selectLevel(int level) {
        targetLevel = Math.max(1, Math.min(level, selectedTarget().maxLevel()));
    }

    private static int indexOf(String id) {
        for (int i = 0; i < TARGETS.size(); i++) {
            if (TARGETS.get(i).id().equals(id)) {
                return i;
            }
        }
        return 0;
    }
}
