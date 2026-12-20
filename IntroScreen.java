package com.hlmenu;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import static com.hlmenu.IntroFrames.*;

/** Plays the intro (frames taken from the reference video) synced with the intro sound. Esc skips it. */
public class IntroScreen extends Screen {
	private long start = -1;
	private boolean finished = false;
	private boolean left = false;
	private int curTex = -1;
	private int prevTex = -1;

	public IntroScreen() {
		super(Component.empty());
	}

	static Identifier frame(int i) {
		return HLMenuClient.id("textures/intro/" + i + ".png");
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		graphics.fill(0, 0, this.width, this.height, 0xFF000000);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		graphics.fill(0, 0, this.width, this.height, 0xFF000000);

		long now = System.nanoTime();
		if (start < 0) {
			// Wait until the loading overlay is completely gone, then start picture + sound together.
			if (Reflect.call(this.minecraft, "getOverlay") != null) return;
			start = now;
			MenuAudio.playIntro();
		}

		int f = (int) ((now - start) * FPS / 1_000_000_000L);
		if (f >= COUNT) {
			finished = true;
			return;
		}

		int tex = SEQ[f];
		if (tex != curTex) {
			if (prevTex >= 0 && prevTex != tex) release(prevTex);
			prevTex = curTex;
			curTex = tex;
		}

		float sc = Math.min(this.width / (float) VIEW_W, this.height / (float) TEX_H);
		int dw = Math.round(VIEW_W * sc);
		int dh = Math.round(TEX_H * sc);
		int x = (this.width - dw) / 2;
		int y = (this.height - dh) / 2;
		graphics.blit(RenderPipelines.GUI_TEXTURED, frame(tex), x, y, 0.0F, 0.0F, dw, dh, VIEW_W, TEX_H, TEX_W, TEX_H);

		// soft fade-in from black during the first 0.4 s
		float t = (now - start) / 1.0E9F;
		if (t < 0.4F) {
			int a = Math.round((1.0F - t / 0.4F) * 255.0F);
			graphics.fill(0, 0, this.width, this.height, a << 24);
		}
	}

	private void release(int tex) {
		Reflect.call(this.minecraft.getTextureManager(), "release", frame(tex));
	}

	@Override
	public void tick() {
		if (finished) goToMenu();
	}

	@Override
	public void onClose() {
		// Esc = skip intro
		MenuAudio.skipIntro();
		goToMenu();
	}

	private void goToMenu() {
		if (left) return;
		left = true;
		if (curTex >= 0) release(curTex);
		if (prevTex >= 0) release(prevTex);
		this.minecraft.setScreen(new HLTitleScreen(true));
	}
}
