package com.hlmenu;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/** Background of all other menus (options, worlds, servers...) while no world is loaded: black + the photo on the right. */
public final class HLBackground {
	private HLBackground() {}

	static final Identifier CARD = HLMenuClient.id("textures/gui/submenu_card.png");
	static final int CARD_W = 1600, CARD_H = 1207;

	/** @return true if the background was drawn (vanilla background must be skipped). */
	public static boolean draw(Screen screen, GuiGraphicsExtractor g) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level != null || screen instanceof TitleScreen) return false;

		int w = g.guiWidth();
		int h = g.guiHeight();
		g.fill(0, 0, w, h, 0xFF000000);

		// photo = half of the screen width (but never taller than 90% of the screen)
		int cw = Math.round(w * 0.5F);
		int ch = Math.round(CARD_H * (cw / (float) CARD_W));
		if (ch > h * 0.9F) {
			ch = Math.round(h * 0.9F);
			cw = Math.round(CARD_W * (ch / (float) CARD_H));
		}
		int x = w - Math.round(w * 0.18F) - cw; // ~10 cm from the right edge on a usual monitor
		int y = (h - ch) / 2;
		g.blit(RenderPipelines.GUI_TEXTURED, CARD, x, y, 0.0F, 0.0F, cw, ch, CARD_W, CARD_H, CARD_W, CARD_H);
		return true;
	}
}
