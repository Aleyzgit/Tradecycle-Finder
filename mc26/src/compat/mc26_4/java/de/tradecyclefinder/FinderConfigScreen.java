package de.tradecyclefinder;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;

public final class FinderConfigScreen extends FinderConfigScreenBase {
    public FinderConfigScreen(Screen parent) {
        super(parent);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        extractFinderContents(graphics);
        super.extractRenderState(graphics);
    }

    @Override
    protected void showScreen(Screen screen) {
        minecraft.gui.setScreen(screen);
    }
}
