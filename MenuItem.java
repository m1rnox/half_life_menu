package com.hlmenu;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * Half-Life style text button: plain text, on hover it turns tan, slides right and a brown bar fades in on the left.
 * Widget origin = top-left of the bar. All sizes are in "video pixels" (456 px screen height) multiplied by {@code u}.
 */
public class MenuItem extends AbstractButton {
	private static final int BAR_RGB = 0x8A5A34;

	private final Identifier tex;
	private final Identifier texHover;
	private final int texW, texH;
	private final float u;
	private final Runnable action;

	private float p = 0.0F;
	private long last = -1;

	public MenuItem(int x, int y, float u, String label, String texName, int texW, int texH, Runnable action) {
		super(x, y, Math.round((13 + texW / 4.0F + 10) * u), Math.round(27.5F * u), Component.literal(label));
		this.tex = HLMenuClient.id("textures/gui/" + texName + ".png");
		this.texHover = HLMenuClient.id("textures/gui/" + texName + "_hover.png");
		this.texW = texW;
		this.texH = texH;
		this.u = u;
		this.action = action;
	}

	@Override
	protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		long now = System.nanoTime();
		float dt = last < 0 ? 0.0F : Math.min(0.1F, (now - last) / 1.0E9F);
		last = now;

		boolean hov = this.isHovered() || this.isFocused();
		p = hov ? Math.min(1.0F, p + dt / 0.10F) : Math.max(0.0F, p - dt / 0.30F);
		float e = p * p * (3 - 2 * p); // smoothstep

		int x = this.getX();
		int y = this.getY();

		// left bar
		int alpha = Math.round(e * 255.0F);
		if (alpha > 0) {
			int bw = Math.max(1, Math.round(4 * u));
			graphics.fill(x, y, x + bw, y + this.height, (alpha << 24) | BAR_RGB);
		}

		// label
		int tx = x + Math.round((9 + 7 * e) * u);
		int ty = y + Math.round(6 * u);
		int dw = Math.round(texW / 4.0F * u);
		int dh = Math.round(texH / 4.0F * u);
		Identifier t = (hov || p > 0.35F) ? texHover : tex;
		graphics.blit(RenderPipelines.GUI_TEXTURED, t, tx, ty, 0.0F, 0.0F, dw, dh, texW, texH, texW, texH);
	}

	@Override
	public void onPress(InputWithModifiers input) {
		this.action.run();
	}

	// Replaces the vanilla button click with the click from the video (no @Override on purpose: compiles even if renamed).
	public void playDownSound(SoundManager soundManager) {
		MenuAudio.click(soundManager);
	}

	@Override
	protected void updateWidgetNarration(NarrationElementOutput output) {
	}
}
