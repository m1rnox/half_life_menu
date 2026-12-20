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
		drawCard(g, w, h, 0);
		return true;
	}

	/**
	 * Draws the photo: half of the screen width, right edge ~10 cm (18% of the width) from the right side.
	 * minTop = the photo never goes above this y (used to keep it below the MINECRAFT logo).
	 */
	public static void drawCard(GuiGraphicsExtractor g, int w, int h, int minTop) {
		int margin = Math.max(2, Math.round(h * 0.02F));
		int maxH = h - margin - Math.max(minTop, margin);
		int cw = Math.round(w * 0.5F);
		int ch = Math.round(CARD_H * (cw / (float) CARD_W));
		if (ch > maxH) {
			ch = maxH;
			cw = Math.round(CARD_W * (ch / (float) CARD_H));
		}
		int x = w - Math.round(w * 0.18F) - cw;
		int y = Math.max((h - ch) / 2, minTop);
		if (y + ch > h - margin) y = h - margin - ch;
		g.blit(RenderPipelines.GUI_TEXTURED, CARD, x, y, 0.0F, 0.0F, cw, ch, CARD_W, CARD_H, CARD_W, CARD_H);
	}
}
