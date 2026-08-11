package de.tradecyclefinder;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

public final class FinderConfigScreen extends Screen {
    private static final int ENCHANTMENTS_PER_PAGE = 12;

    private final Screen parent;
    private EditBox searchBox;
    private EditBox minimumPriceBox;
    private EditBox maximumPriceBox;
    private String searchQuery = "";
    private String editorKey = "";
    private int minimumPrice = 1;
    private int maximumPrice = 64;
    private int page;

    public FinderConfigScreen(Screen parent) {
        super(Component.literal("TradeCycle Finder"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int center = width / 2;
        syncEditor();

        searchBox = new EditBox(font, center - 210, 28, 245, 20,
                Component.literal("Search enchantments"));
        searchBox.setValue(searchQuery);
        searchBox.setHint(Component.literal("e.g. Mending, Protection, Unbreaking"));
        addRenderableWidget(searchBox);

        addRenderableWidget(Button.builder(Component.literal("Search"), button -> {
            searchQuery = searchBox.getValue().trim();
            page = 0;
            rebuildWidgets();
        }).bounds(center + 40, 28, 80, 20).build());
        addRenderableWidget(Button.builder(Component.literal("All"), button -> {
            searchQuery = "";
            page = 0;
            rebuildWidgets();
        }).bounds(center + 125, 28, 85, 20).build());

        List<TradeCycleFinderClient.Target> filtered = filteredTargets();
        int pageCount = Math.max(1, (filtered.size() + ENCHANTMENTS_PER_PAGE - 1) / ENCHANTMENTS_PER_PAGE);
        page = Math.min(page, pageCount - 1);
        int firstIndex = page * ENCHANTMENTS_PER_PAGE;
        int endIndex = Math.min(firstIndex + ENCHANTMENTS_PER_PAGE, filtered.size());
        int listWidth = Math.min(440, width - 20);
        int listGap = 10;
        int buttonWidth = (listWidth - listGap) / 2;
        int listStartX = center - listWidth / 2;

        for (int index = firstIndex; index < endIndex; index++) {
            TradeCycleFinderClient.Target target = filtered.get(index);
            int localIndex = index - firstIndex;
            int column = localIndex % 2;
            int row = localIndex / 2;
            boolean current = target.id().equals(TradeCycleFinderClient.selectedTarget().id());
            boolean saved = TradeSearchSettings.containsEnchantment(target.id());
            Component label = Component.literal(saved ? "[x] " : current ? "> " : "")
                    .append(target.displayName())
                    .append(Component.literal(" " + TradePriceGuide.romanLevel(target.maxLevel())
                            + " | " + TradePriceGuide.range(target.id(), target.maxLevel()) + " E"));
            addRenderableWidget(Button.builder(label, button -> {
                TradeCycleFinderClient.select(target.id());
                editorKey = "";
                rebuildWidgets();
            }).bounds(listStartX + column * (buttonWidth + listGap), 58 + row * 22, buttonWidth, 20).build());
        }

        Button previous = Button.builder(Component.literal("< Previous"), button -> {
            page--;
            rebuildWidgets();
        }).bounds(center - 145, 192, 90, 20).build();
        previous.active = page > 0;
        addRenderableWidget(previous);
        Button next = Button.builder(Component.literal("Next >"), button -> {
            page++;
            rebuildWidgets();
        }).bounds(center + 55, 192, 90, 20).build();
        next.active = page + 1 < pageCount;
        addRenderableWidget(next);

        int maxLevel = TradeCycleFinderClient.selectedTarget().maxLevel();
        int levelWidth = 42;
        int totalLevelWidth = maxLevel * levelWidth + (maxLevel - 1) * 4;
        int levelStartX = center - totalLevelWidth / 2;
        for (int level = 1; level <= maxLevel; level++) {
            int chosenLevel = level;
            Button levelButton = Button.builder(Component.literal(Integer.toString(level)), button -> {
                TradeCycleFinderClient.selectLevel(chosenLevel);
                editorKey = "";
                rebuildWidgets();
            }).bounds(levelStartX + (level - 1) * (levelWidth + 4), 238, levelWidth, 20).build();
            levelButton.active = level != TradeCycleFinderClient.targetLevel();
            addRenderableWidget(levelButton);
        }

        minimumPriceBox = priceBox(center - 70, minimumPrice, value -> minimumPrice = value);
        maximumPriceBox = priceBox(center - 15, maximumPrice, value -> maximumPrice = value);

        addRenderableWidget(Button.builder(Component.literal("Add / update"), button -> {
            TradeSearchSettings.addOrUpdate(TradeCycleFinderClient.selectedTarget().id(),
                    TradeCycleFinderClient.targetLevel(), minimumPrice, maximumPrice);
            syncEditor();
            rebuildWidgets();
        }).bounds(center + 40, 270, 90, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Remove"), button -> {
            TradeSearchSettings.remove(TradeCycleFinderClient.selectedTarget().id(),
                    TradeCycleFinderClient.targetLevel());
            editorKey = "";
            rebuildWidgets();
        }).bounds(center + 135, 270, 75, 20).build());

        addRenderableWidget(Button.builder(
                Component.literal("Villager rules: " + TradeSearchSettings.villagerRules().label()), button -> {
                    TradeSearchSettings.cycleVillagerRules();
                    editorKey = "";
                    rebuildWidgets();
                }).bounds(center - 210, 296, 205, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Clear targets"), button -> {
            TradeSearchSettings.clear();
            rebuildWidgets();
        }).bounds(center + 5, 296, 100, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Done"), button -> onClose())
                .bounds(center + 115, 296, 95, 20).build());
    }

    private EditBox priceBox(int x, int initialValue, java.util.function.IntConsumer responder) {
        EditBox box = new EditBox(font, x, 270, 45, 20, Component.literal("Emerald price"));
        box.setValue(Integer.toString(initialValue));
        box.setMaxLength(2);
        box.setResponder(value -> {
            if (!value.isBlank() && isValidPriceInput(value)) {
                responder.accept(Integer.parseInt(value));
            }
        });
        addRenderableWidget(box);
        return box;
    }

    private void syncEditor() {
        String key = TradeCycleFinderClient.selectedTarget().id() + ":" + TradeCycleFinderClient.targetLevel()
                + ":" + TradeSearchSettings.villagerRules();
        if (key.equals(editorKey)) return;
        editorKey = key;
        TradeSearchSettings.Criterion saved = TradeSearchSettings.find(
                TradeCycleFinderClient.selectedTarget().id(), TradeCycleFinderClient.targetLevel());
        if (saved == null) {
            minimumPrice = TradePriceGuide.minimum(TradeCycleFinderClient.selectedTarget().id(),
                    TradeCycleFinderClient.targetLevel());
            maximumPrice = TradePriceGuide.maximum(TradeCycleFinderClient.selectedTarget().id(),
                    TradeCycleFinderClient.targetLevel());
        } else {
            minimumPrice = saved.minimumEmeralds();
            maximumPrice = saved.maximumEmeralds();
        }
    }

    private static boolean isValidPriceInput(String value) {
        if (value.isEmpty()) return true;
        try {
            int price = Integer.parseInt(value);
            return price >= 1 && price <= 64;
        } catch (NumberFormatException ignored) {
            return false;
        }
    }

    private List<TradeCycleFinderClient.Target> filteredTargets() {
        String needle = searchQuery.toLowerCase(Locale.ROOT).replace('_', ' ').trim();
        if (needle.isEmpty()) return TradeCycleFinderClient.TARGETS;
        return TradeCycleFinderClient.TARGETS.stream()
                .filter(target -> target.displayName().getString().toLowerCase(Locale.ROOT).contains(needle)
                        || target.id().replace('_', ' ').contains(needle))
                .toList();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float deltaTicks) {
        graphics.fill(0, 0, width, height, 0xB0000000);
        int center = width / 2;
        List<TradeCycleFinderClient.Target> filtered = filteredTargets();
        int pageCount = Math.max(1, (filtered.size() + ENCHANTMENTS_PER_PAGE - 1) / ENCHANTMENTS_PER_PAGE);
        TradeCycleFinderClient.Target selected = TradeCycleFinderClient.selectedTarget();

        graphics.centeredText(font, title, center, 8, 0xFFFFFF);
        graphics.centeredText(font, Component.literal("[x] = saved target | prices shown for maximum level"),
                center, 49, 0xA0A0A0);
        graphics.centeredText(font, Component.literal("Page " + (page + 1) + " / " + pageCount),
                center, 216, 0xA0A0A0);
        graphics.centeredText(font, Component.literal("Selected: ").append(selected.displayName())
                        .append(Component.literal(" - choose a level")), center, 226, 0xFFE082);
        graphics.centeredText(font, Component.literal("Inclusive range:"), center - 150, 276, 0xFFE082);
        graphics.centeredText(font, Component.literal("to"), center - 24, 276, 0xA0A0A0);
        graphics.centeredText(font, Component.literal(targetSummary()), center, 322, 0x80E0A0);
        super.extractRenderState(graphics, mouseX, mouseY, deltaTicks);
    }

    private String targetSummary() {
        List<TradeSearchSettings.Criterion> targets = TradeSearchSettings.criteria();
        if (targets.isEmpty()) return "No saved targets";
        String summary = targets.stream().limit(2)
                .map(value -> value.enchantmentId().replace('_', ' ') + " "
                        + TradePriceGuide.romanLevel(value.level()) + " "
                        + value.minimumEmeralds() + "-" + value.maximumEmeralds())
                .collect(Collectors.joining("; "));
        if (targets.size() > 2) summary += "; +" + (targets.size() - 2) + " more";
        return "Stop on any of " + targets.size() + ": " + summary;
    }

    @Override
    public void onClose() {
        if (minecraft == null) return;
        if (parent instanceof MerchantScreen merchantScreen && minecraft.level != null
                && minecraft.player != null && minecraft.player.containerMenu == merchantScreen.getMenu()) {
            minecraft.gui.setScreen(parent);
        } else {
            minecraft.gui.setScreen(null);
        }
    }
}
