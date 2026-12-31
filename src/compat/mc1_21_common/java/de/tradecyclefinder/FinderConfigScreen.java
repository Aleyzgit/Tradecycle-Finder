package de.tradecyclefinder;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

public final class FinderConfigScreen extends Screen {
    private final Screen parent;
    private EditBox searchBox;
    private String searchQuery = "";
    private String editorKey = "";
    private String minimumPrice = "1";
    private String maximumPrice = "64";
    private Component priceError;
    private int page;

    public FinderConfigScreen(Screen parent) {
        super(Component.literal("TradeCycle Finder"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        FinderLayout layout = FinderLayout.forScreen(width, height);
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
            }).bounds(listStartX + column * (buttonWidth + listGap), 58 + row * FinderLayout.ROW_HEIGHT, buttonWidth, 20).build());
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

        EditBox minimumBox = priceBox(layout, -70, minimumPrice, "tradecycle_finder.price.minimum");
        EditBox maximumBox = priceBox(layout, -15, maximumPrice, "tradecycle_finder.price.maximum");

        Button save = Button.builder(Component.literal("Save"), button -> {
            if (!button.active) return;
            FinderPriceRange range = FinderPriceRange.parse(minimumPrice, maximumPrice);
            TradeSearchSettings.addOrUpdate(TradeCycleFinderClient.selectedTarget().id(),
                    TradeCycleFinderClient.targetLevel(), range.minimum(), range.maximum());
            editorKey = "";
            rebuildWidgets();
        }).bounds(layout.x(40), controlsY + 78, layout.span(40, 90), 20).build();
        addRenderableWidget(save);
        minimumBox.setResponder(value -> {
            minimumPrice = value;
            updatePriceValidation(save);
        });
        maximumBox.setResponder(value -> {
            maximumPrice = value;
            updatePriceValidation(save);
        });
        updatePriceValidation(save);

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

    private EditBox priceBox(FinderLayout layout, int offset, String input, String label) {
        EditBox box = new EditBox(font, layout.x(offset), layout.controlsY() + 78, layout.span(offset, 45), 20,
                Component.translatable(label));
        box.setValue(input);
        addRenderableWidget(box);
        return box;
    }

    private void updatePriceValidation(Button save) {
        priceError = FinderPriceRange.parse(minimumPrice, maximumPrice).error();
        save.active = priceError == null;
    }

    private void syncEditor() {
        String key = TradeCycleFinderClient.selectedTarget().id() + ":" + TradeCycleFinderClient.targetLevel()
                + ":" + TradeSearchSettings.villagerRules();
        if (key.equals(editorKey)) return;
        editorKey = key;
        TradeSearchSettings.Criterion saved = TradeSearchSettings.find(
                TradeCycleFinderClient.selectedTarget().id(), TradeCycleFinderClient.targetLevel());
        if (saved == null) {
            minimumPrice = Integer.toString(TradePriceGuide.minimum(TradeCycleFinderClient.selectedTarget().id(),
                    TradeCycleFinderClient.targetLevel()));
            maximumPrice = Integer.toString(TradePriceGuide.maximum(TradeCycleFinderClient.selectedTarget().id(),
                    TradeCycleFinderClient.targetLevel()));
        } else {
            minimumPrice = Integer.toString(saved.minimumEmeralds());
            maximumPrice = Integer.toString(saved.maximumEmeralds());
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
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float deltaTicks) {
        graphics.fill(0, 0, width, height, 0xB0000000);
        FinderLayout layout = FinderLayout.forScreen(width, height);
        int center = layout.center();
        int controlsY = layout.controlsY();
        List<TradeCycleFinderClient.Target> filtered = filteredTargets();
        int pageCount = layout.pageCount(filtered.size());
        TradeCycleFinderClient.Target selected = TradeCycleFinderClient.selectedTarget();

        graphics.drawCenteredString(font, title, center, 8, 0xFFFFFFFF);
        graphics.drawCenteredString(font, Component.literal("[x] = saved target | prices shown for maximum level"),
                center, 49, 0xFFA0A0A0);
        if (filtered.isEmpty()) {
            graphics.drawCenteredString(font, Component.literal("No enchantments match your search"), center, 64, 0xFFFFE082);
        }
        graphics.drawCenteredString(font, Component.literal("Page " + (page + 1) + " / " + pageCount),
                center, controlsY + 24, 0xFFA0A0A0);
        graphics.drawCenteredString(font, Component.literal("Selected: ").append(selected.displayName())
                        .append(Component.literal(" - choose a level")), center, controlsY + 34, 0xFFFFE082);
        if (priceError != null) {
            graphics.drawCenteredString(font, priceError, center, controlsY + 68, 0xFFFF9999);
        }
        graphics.drawCenteredString(font, Component.literal("Inclusive range:"), layout.x(-150), controlsY + 84, 0xFFFFE082);
        graphics.drawCenteredString(font, Component.literal("-"), layout.x(-20), controlsY + 84, 0xFFA0A0A0);
        String summary = targetSummary();
        if (font.width(summary) > layout.width()) {
            summary = font.plainSubstrByWidth(summary, layout.width() - font.width("…")) + "…";
        }
        graphics.drawCenteredString(font, Component.literal(summary), center, controlsY + 126, 0xFF80E0A0);
        super.render(graphics, mouseX, mouseY, deltaTicks);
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
            minecraft.setScreen(parent);
        } else {
            minecraft.setScreen(null);
        }
    }
}
