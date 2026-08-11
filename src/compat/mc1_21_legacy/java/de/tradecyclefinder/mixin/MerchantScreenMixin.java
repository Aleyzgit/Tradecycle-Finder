package de.tradecyclefinder.mixin;

import de.tradecyclefinder.TradeCycleFinderClient;
import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Screen.class)
abstract class MerchantScreenMixin {
    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void tradecycleFinder$keyPressed(int keyCode, int scanCode, int modifiers, CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof MerchantScreen screen
                && TradeCycleFinderClient.handleMerchantKey(screen, keyCode, scanCode)) {
            cir.setReturnValue(true);
        }
    }
}
