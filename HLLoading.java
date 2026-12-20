package com.hlmenu;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Hides the Mojang Studios loading screen on game start: everything is covered with black
 * and only a thin progress line (menu style) is drawn. Then it fades out into the intro.
 */
public final class HLLoading {
	private HLLoading() {}

	private static Object startupOverlay = null;
	private static long doneAt = -1;
	private static float shown = 0.0F;

	public static void draw(Object overlay, GuiGraphicsExtractor g) {
		if (startupOverlay == null) startupOverlay = overlay;
		if (overlay != startupOverlay) return; // later resource reloads (F3+T) stay vanilla

		int w = g.guiWidth();
		int h = g.guiHeight();
		float u = h / 456.0F;

		Object fo = Reflect.field(overlay, "fadeOutStart");
		boolean done = fo instanceof Long l && l > -1L;
		if (done && doneAt < 0) doneAt = System.currentTimeMillis();

		float alpha = 1.0F;
		if (doneAt >= 0) {
			float t = (System.currentTimeMillis() - doneAt) / 1000.0F;
			alpha = t < 1.0F ? 1.0F : Math.max(0.0F, 1.0F - (t - 1.0F));
		}
		int a = Math.round(alpha * 255.0F);
		if (a <= 0) return;
		g.fill(0, 0, w, h, a << 24);

		// progress line
		Object pr = Reflect.field(overlay, "currentProgress");
		float progress = pr instanceof Float f ? f : 0.0F;
		if (done) progress = 1.0F;
		shown += (progress - shown) * 0.15F;
		float lineAlpha = doneAt >= 0 ? Math.max(0.0F, 1.0F - (System.currentTimeMillis() - doneAt) / 600.0F) : 1.0F;
		int la = Math.round(lineAlpha * alpha * 255.0F);
		if (la <= 0) return;

		int bx = Math.round(103 * u);
		int by = h - Math.round(22 * u);
		int bw = Math.round(220 * u);
		int bh = Math.max(1, Math.round(1.5F * u));
		g.fill(bx, by, bx + bw, by + bh, (la << 24) | 0x1A1A1A);
		int fw = Math.round(bw * Math.min(1.0F, shown));
		if (fw > 0) g.fill(bx, by, bx + fw, by + bh, (la << 24) | 0x8A5A34);
	}
}
