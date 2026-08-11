package de.tradecyclefinder;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Locale;

public final class FinderConfigScreen extends Screen {
    private static final int ENCHANTMENTS_PER_PAGE = 12;

    private final Screen parent;
    private EditBox searchBox;
    private String searchQuery = "";
    private int page;

    public FinderConfigScreen(Screen parent) {
        super(Component.literal("TradeCycle Finder"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int center = width / 2;
        int searchY = 30;

        searchBox = new EditBox(
                font, center - 210, searchY, 245, 20,
                Component.literal("Search enchantments")
        );
        searchBox.setValue(searchQuery);
        searchBox.setHint(Component.literal("e.g. Mending, Protection, Unbreaking"));
        addRenderableWidget(searchBox);

        addRenderableWidget(Button.builder(Component.literal("Search"), button -> {
            searchQuery = searchBox.getValue().trim();
            page = 0;
            rebuildWidgets();
        }).bounds(center + 40, searchY, 80, 20).build());

        addRenderableWidget(Button.builder(Component.literal("All"), button -> {
            searchQuery = "";
            page = 0;
            rebuildWidgets();
        }).bounds(center + 125, searchY, 85, 20).build());

        List<TradeCycleFinderClient.Target> filtered = filteredTargets();
        int pageCount = Math.max(1, (filtered.size() + ENCHANTMENTS_PER_PAGE - 1)
                / ENCHANTMENTS_PER_PAGE);
        page = Math.min(page, pageCount - 1);

        int firstIndex = page * ENCHANTMENTS_PER_PAGE;
        int endIndex = Math.min(firstIndex + ENCHANTMENTS_PER_PAGE, filtered.size());
        int listWidth = Math.min(440, width - 20);
        int listGap = 10;
        int enchantmentButtonWidth = (listWidth - listGap) / 2;
        int listStartX = center - listWidth / 2;

        for (int index = firstIndex; index < endIndex; index++) {
            TradeCycleFinderClient.Target target = filtered.get(index);
            int localIndex = index - firstIndex;
            int column = localIndex % 2;
            int row = localIndex / 2;
            boolean selected = target.id().equals(TradeCycleFinderClient.selectedTarget().id());

            Button enchantmentButton = Button.builder(
                    Component.literal(selected ? "* " : "")
                            .append(target.displayName())
                            .append(Component.literal(" " + TradePriceGuide.romanLevel(target.maxLevel())
                                    + " | " + TradePriceGuide.range(target.id(), target.maxLevel()) + " E")),
                    button -> {
                        TradeCycleFinderClient.select(target.id());
                        rebuildWidgets();
                    }
            ).bounds(listStartX + column * (enchantmentButtonWidth + listGap),
                    62 + row * 22, enchantmentButtonWidth, 20).build();
            enchantmentButton.active = !selected;
            addRenderableWidget(enchantmentButton);
        }

        Button previousPage = Button.builder(Component.literal("< Previous"), button -> {
            page--;
            rebuildWidgets();
        }).bounds(center - 145, 202, 90, 20).build();
        previousPage.active = page > 0;
        addRenderableWidget(previousPage);

        Button nextPage = Button.builder(Component.literal("Next >"), button -> {
            page++;
            rebuildWidgets();
        }).bounds(center + 55, 202, 90, 20).build();
        nextPage.active = page + 1 < pageCount;
        addRenderableWidget(nextPage);

        int maxLevel = TradeCycleFinderClient.selectedTarget().maxLevel();
        int levelButtonWidth = 42;
        int totalLevelWidth = maxLevel * levelButtonWidth + (maxLevel - 1) * 4;
        int levelStartX = center - totalLevelWidth / 2;

        for (int level = 1; level <= maxLevel; level++) {
            int selectedLevel = level;
            Button levelButton = Button.builder(
                    Component.literal(Integer.toString(level)),
                    button -> {
                        TradeCycleFinderClient.selectLevel(selectedLevel);
                        rebuildWidgets();
                    }
            ).bounds(levelStartX + (level - 1) * (levelButtonWidth + 4), 257,
                    levelButtonWidth, 20).build();
            levelButton.active = level != TradeCycleFinderClient.targetLevel();
            addRenderableWidget(levelButton);
        }

        addRenderableWidget(Button.builder(Component.literal("Apply selection"), button -> onClose())
                .bounds(center - 90, 308, 180, 20).build());
    }

    private List<TradeCycleFinderClient.Target> filteredTargets() {
        String needle = searchQuery.toLowerCase(Locale.ROOT).replace('_', ' ').trim();
        if (needle.isEmpty()) {
            return TradeCycleFinderClient.TARGETS;
        }

        return TradeCycleFinderClient.TARGETS.stream()
                .filter(target -> target.displayName().getString().toLowerCase(Locale.ROOT)
                        .contains(needle)
                        || target.id().replace('_', ' ').contains(needle))
                .toList();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float deltaTicks) {
        // Avoid applying blur twice when another UI mod already handled this frame.
        graphics.fill(0, 0, width, height, 0xB0000000);

        int center = width / 2;
        List<TradeCycleFinderClient.Target> filtered = filteredTargets();
        int pageCount = Math.max(1, (filtered.size() + ENCHANTMENTS_PER_PAGE - 1)
                / ENCHANTMENTS_PER_PAGE);

        graphics.centeredText(font, title, center, 10, 0xFFFFFF);

        graphics.centeredText(
                font, Component.literal("Maximum-level base price ranges (emeralds)"),
                center, 52, 0xA0A0A0
        );

        if (filtered.isEmpty()) {
            graphics.centeredText(
                    font, Component.literal("No enchantment found"),
                    center, 115, 0xFF8080
            );
        }

        graphics.centeredText(
                font,
                Component.literal("Page " + (page + 1) + " / " + pageCount
                        + "  •  " + filtered.size() + " results"),
                center, 229, 0xA0A0A0
        );

        graphics.centeredText(
                font,
                Component.literal("Selected: ")
                        .append(TradeCycleFinderClient.selectedTarget().displayName())
                        .append(Component.literal(" - choose a level:")),
                center, 244, 0xFFE082
        );

        TradeCycleFinderClient.Target selected = TradeCycleFinderClient.selectedTarget();
        graphics.centeredText(
                font,
                Component.literal("Base price for selected level: ")
                        .append(selected.displayName())
                        .append(Component.literal(" " + TradePriceGuide.romanLevel(TradeCycleFinderClient.targetLevel())
                                + " = " + TradePriceGuide.range(selected.id(), TradeCycleFinderClient.targetLevel())
                                + " emeralds")),
                center, 278, 0x80E0A0
        );

        graphics.centeredText(
                font,
                Component.literal("Use your configured keys to start/stop or open settings"),
                center, 338, 0xA0A0A0
        );

        super.extractRenderState(graphics, mouseX, mouseY, deltaTicks);
    }

    @Override
    public void onClose() {
        if (minecraft == null) {
            return;
        }

        if (parent instanceof MerchantScreen merchantScreen
                && minecraft.level != null
                && minecraft.player != null
                && minecraft.player.containerMenu == merchantScreen.getMenu()) {
            minecraft.gui.setScreen(parent);
        } else {
            minecraft.gui.setScreen(null);
        }
    }
}
