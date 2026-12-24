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

abstract class FinderConfigScreenBase extends Screen {
    private static final int MAX_ROWS = 6;
    private static final int ROW_HEIGHT = 22;

    private final Screen parent;
    private EditBox searchBox;
    private EditBox minimumPriceBox;
    private EditBox maximumPriceBox;
    private String searchQuery = "";
    private String editorKey = "";
    private int minimumPrice = 1;
    private int maximumPrice = 64;
    private int page;

    FinderConfigScreenBase(Screen parent) {
        super(Component.literal("TradeCycle Finder"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        Layout layout = layout();
        int center = layout.center();
        int controlsY = layout.controlsY();
        syncEditor();

        searchBox = new EditBox(font, layout.x(-210), 28, layout.span(-210, 245), 20,
                Component.literal("Search enchantments"));
        searchBox.setValue(searchQuery);
        searchBox.setHint(Component.literal("e.g. Mending"));
        addRenderableWidget(searchBox);

        addRenderableWidget(Button.builder(Component.literal("Search"), button -> {
            searchQuery = searchBox.getValue().trim();
            page = 0;
            rebuildWidgets();
        }).bounds(layout.x(40), 28, layout.span(40, 80), 20).build());
        addRenderableWidget(Button.builder(Component.literal("All"), button -> {
            searchQuery = "";
            page = 0;
            rebuildWidgets();
        }).bounds(layout.x(125), 28, layout.span(125, 85), 20).build());

        List<TradeCycleFinderClient.Target> filtered = filteredTargets();
        int pageCount = layout.pageCount(filtered.size());
        page = Math.min(page, pageCount - 1);
        int firstIndex = page * layout.pageSize();
        int endIndex = Math.min(firstIndex + layout.pageSize(), filtered.size());
        int listWidth = Math.min(440, width - 20);
        int listGap = 10;
        int buttonWidth = (listWidth - (layout.columns() - 1) * listGap) / layout.columns();
        int listStartX = center - listWidth / 2;

        for (int index = firstIndex; index < endIndex; index++) {
            TradeCycleFinderClient.Target target = filtered.get(index);
            int localIndex = index - firstIndex;
            int column = localIndex % layout.columns();
            int row = localIndex / layout.columns();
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
            }).bounds(listStartX + column * (buttonWidth + listGap), 58 + row * ROW_HEIGHT, buttonWidth, 20).build());
        }

        Button previous = Button.builder(Component.literal("< Previous"), button -> {
            page--;
            rebuildWidgets();
        }).bounds(layout.x(-145), controlsY, layout.span(-145, 90), 20).build();
        previous.active = page > 0;
        addRenderableWidget(previous);
        Button next = Button.builder(Component.literal("Next >"), button -> {
            page++;
            rebuildWidgets();
        }).bounds(layout.x(55), controlsY, layout.span(55, 90), 20).build();
        next.active = page + 1 < pageCount;
        addRenderableWidget(next);

        int maxLevel = TradeCycleFinderClient.selectedTarget().maxLevel();
        int levelWidth = Math.min(42, (layout.width() - (maxLevel - 1) * 4) / maxLevel);
        int totalLevelWidth = maxLevel * levelWidth + (maxLevel - 1) * 4;
        int levelStartX = center - totalLevelWidth / 2;
        for (int level = 1; level <= maxLevel; level++) {
            int chosenLevel = level;
            Button levelButton = Button.builder(Component.literal(Integer.toString(level)), button -> {
                TradeCycleFinderClient.selectLevel(chosenLevel);
                editorKey = "";
                rebuildWidgets();
            }).bounds(levelStartX + (level - 1) * (levelWidth + 4), controlsY + 46, levelWidth, 20).build();
            levelButton.active = level != TradeCycleFinderClient.targetLevel();
            addRenderableWidget(levelButton);
        }

        minimumPriceBox = priceBox(layout, -70, minimumPrice, value -> minimumPrice = value);
        maximumPriceBox = priceBox(layout, -15, maximumPrice, value -> maximumPrice = value);

        addRenderableWidget(Button.builder(Component.literal("Save"), button -> {
            TradeSearchSettings.addOrUpdate(TradeCycleFinderClient.selectedTarget().id(),
                    TradeCycleFinderClient.targetLevel(), minimumPrice, maximumPrice);
            syncEditor();
            rebuildWidgets();
        }).bounds(layout.x(40), controlsY + 78, layout.span(40, 90), 20).build());
        addRenderableWidget(Button.builder(Component.literal("Remove"), button -> {
            TradeSearchSettings.remove(TradeCycleFinderClient.selectedTarget().id(),
                    TradeCycleFinderClient.targetLevel());
            editorKey = "";
            rebuildWidgets();
        }).bounds(layout.x(135), controlsY + 78, layout.span(135, 75), 20).build());

        addRenderableWidget(Button.builder(
                Component.literal("Villager rules: " + TradeSearchSettings.villagerRules().label()), button -> {
                    TradeSearchSettings.cycleVillagerRules();
                    editorKey = "";
                    rebuildWidgets();
                }).bounds(layout.x(-210), controlsY + 104, layout.span(-210, 205), 20).build());
        addRenderableWidget(Button.builder(Component.literal("Clear all"), button -> {
            TradeSearchSettings.clear();
            rebuildWidgets();
        }).bounds(layout.x(5), controlsY + 104, layout.span(5, 100), 20).build());
        addRenderableWidget(Button.builder(Component.literal("Done"), button -> onClose())
                .bounds(layout.x(115), controlsY + 104, layout.span(115, 95), 20).build());
    }

    private EditBox priceBox(Layout layout, int offset, int initialValue, java.util.function.IntConsumer responder) {
        EditBox box = new EditBox(font, layout.x(offset), layout.controlsY() + 78, layout.span(offset, 45), 20,
                Component.literal("Emerald price"));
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

    protected final void extractFinderContents(GuiGraphicsExtractor graphics) {
        graphics.fill(0, 0, width, height, 0xB0000000);
        Layout layout = layout();
        int center = layout.center();
        int controlsY = layout.controlsY();
        List<TradeCycleFinderClient.Target> filtered = filteredTargets();
        int pageCount = layout.pageCount(filtered.size());
        TradeCycleFinderClient.Target selected = TradeCycleFinderClient.selectedTarget();

        graphics.centeredText(font, title, center, 8, 0xFFFFFFFF);
        graphics.centeredText(font, Component.literal("[x] = saved target | prices shown for maximum level"),
                center, 49, 0xFFA0A0A0);
        if (filtered.isEmpty()) {
            graphics.centeredText(font, Component.literal("No enchantments match your search"), center, 64, 0xFFFFE082);
        }
        graphics.centeredText(font, Component.literal("Page " + (page + 1) + " / " + pageCount),
                center, controlsY + 24, 0xFFA0A0A0);
        graphics.centeredText(font, Component.literal("Selected: ").append(selected.displayName())
                        .append(Component.literal(" - choose a level")), center, controlsY + 34, 0xFFFFE082);
        graphics.centeredText(font, Component.literal("Inclusive range:"), layout.x(-150), controlsY + 84, 0xFFFFE082);
        graphics.centeredText(font, Component.literal("-"), layout.x(-20), controlsY + 84, 0xFFA0A0A0);
        String summary = targetSummary();
        if (font.width(summary) > layout.width()) {
            summary = font.plainSubstrByWidth(summary, layout.width() - font.width("…")) + "…";
        }
        graphics.centeredText(font, Component.literal(summary), center, controlsY + 126, 0xFF80E0A0);
    }

    private Layout layout() {
        int rows = Math.max(1, Math.min(MAX_ROWS, (height - 194) / ROW_HEIGHT));
        int columns = width < 360 ? 1 : 2;
        return new Layout(width / 2, Math.min(420, width - 20), 60 + rows * ROW_HEIGHT, columns, rows * columns);
    }

    private record Layout(int center, int width, int controlsY, int columns, int pageSize) {
        int x(int offset) { return center + Math.round(offset * width / 420.0f); }
        int span(int offset, int size) { return x(offset + size) - x(offset); }
        int pageCount(int items) { return Math.max(1, (items + pageSize - 1) / pageSize); }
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
