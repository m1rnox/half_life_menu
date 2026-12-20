package com.hlmenu.mixin;

import com.hlmenu.HLLoading;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LoadingOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Covers the Mojang Studios loading screen (only the one shown when the game starts). */
@Mixin(LoadingOverlay.class)
public abstract class LoadingOverlayMixin {
	@Inject(method = "extractRenderState", at = @At("TAIL"), require = 0)
	private void hlmenu$coverMojang(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta, CallbackInfo ci) {
		HLLoading.draw(this, graphics);
	}
}
