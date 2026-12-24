package de.tradecyclefinder;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;

public final class FinderConfigScreen extends FinderConfigScreenBase {
    public FinderConfigScreen(Screen parent) {
        super(parent);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float deltaTicks) {
        extractFinderContents(graphics);
        super.extractRenderState(graphics, mouseX, mouseY, deltaTicks);
    }

    @Override
    protected void showScreen(Screen screen) {
        minecraft.gui.setScreen(screen);
    }
}
