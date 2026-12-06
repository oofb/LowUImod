package dev.glyph2u.lowui.mixin;

import dev.glyph2u.lowui.gui.LowUITitleScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TitleScreen.class)
public class TitleScreenMixin {
    @Inject(method = "init", at = @At("HEAD"), cancellable = true)
    private void lowui$replaceTitleScreen(CallbackInfo ci) {
        Minecraft.getInstance().setScreen(new LowUITitleScreen());
        ci.cancel();
    }
}
