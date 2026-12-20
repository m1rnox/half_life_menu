package com.hlmenu;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** Dark, minimal Half-Life style main menu (left aligned). */
public class HLTitleScreen extends Screen {
	static final Identifier BG = HLMenuClient.id("textures/gui/menu_bg.png");
	static final Identifier LOGO = HLMenuClient.id("textures/gui/logo.png");
	static final int BG_W = 1656, BG_H = 912;
	static final int LOGO_W = 1660, LOGO_H = 136;

	private final boolean fadeIn;
	private long opened = -1;
	private String info = "";

	public HLTitleScreen(boolean fadeIn) {
		super(Component.translatable("narrator.screen.title"));
		this.fadeIn = fadeIn;
	}

	/** One "video pixel" in GUI units (the reference video is 456 px tall). */
	float u() {
		return this.height / 456.0F;
	}

	@Override
	protected void init() {
		float u = u();
		String[] labels = {"SINGLEPLAYER", "MULTIPLAYER", "MODS", "OPTIONS", "QUIT"};
		String[] tex = {"singleplayer", "multiplayer", "mods", "options", "quit"};
		int[] widths = {495, 451, 190, 291, 157};
		Runnable[] actions = {
				() -> open(Reflect.construct("net.minecraft.client.gui.screens.worldselection.SelectWorldScreen", this)),
				() -> open(Reflect.construct("net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen", this)),
				this::openMods,
				() -> open(Reflect.construct("net.minecraft.client.gui.screens.options.OptionsScreen", this, this.minecraft.options, Boolean.FALSE)),
				() -> this.minecraft.stop()
		};
		for (int i = 0; i < labels.length; i++) {
			float capTop = 181.0F + 34.3F * i;
			int x = Math.round(103 * u);
			int y = Math.round((capTop - 7) * u);
			this.addRenderableWidget(new MenuItem(x, y, u, labels[i], tex[i], widths[i], 66, actions[i]));
		}

		String mc = FabricLoader.getInstance().getModContainer("minecraft").map(m -> m.getMetadata().getVersion().getFriendlyString()).orElse("26.1.2");
		String loader = FabricLoader.getInstance().getModContainer("fabricloader").map(m -> m.getMetadata().getVersion().getFriendlyString()).orElse("?");
		long mods = FabricLoader.getInstance().getAllMods().stream().filter(m -> m.getContainingMod().isEmpty()).count();
		this.info = "Minecraft " + mc + "    Fabric " + loader + "    " + mods + " mods";
	}

	private void openMods() {
		if (FabricLoader.getInstance().isModLoaded("modmenu")) {
			Object s = Reflect.construct("com.terraformersmc.modmenu.gui.ModsScreen", this);
			if (s instanceof Screen) {
				open(s);
				return;
			}
		}
		this.minecraft.setScreen(new ModsListScreen(this));
	}

	private void open(Object screen) {
		if (screen instanceof Screen s) this.minecraft.setScreen(s);
	}

	static void drawBackground(Screen screen, GuiGraphicsExtractor graphics) {
		graphics.fill(0, 0, screen.width, screen.height, 0xFF000000);
		float sc = Math.max(screen.width / (float) BG_W, screen.height / (float) BG_H);
		int dw = Math.round(BG_W * sc);
		int dh = Math.round(BG_H * sc);
		graphics.blit(RenderPipelines.GUI_TEXTURED, BG, (screen.width - dw) / 2, (screen.height - dh) / 2, 0.0F, 0.0F, dw, dh, BG_W, BG_H, BG_W, BG_H);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		drawBackground(this, graphics);
		// the head photo, below the logo
		HLBackground.drawCard(graphics, this.width, this.height, Math.round(146 * u()));
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		if (opened < 0) opened = System.nanoTime();
		float u = u();

		super.extractRenderState(graphics, mouseX, mouseY, delta);

		// logo "M I N E C R λ F T  JAVA EDITION"
		graphics.blit(RenderPipelines.GUI_TEXTURED, LOGO, Math.round(100 * u), Math.round(104 * u), 0.0F, 0.0F,
				Math.round(LOGO_W / 4.0F * u), Math.round(LOGO_H / 4.0F * u), LOGO_W, LOGO_H, LOGO_W, LOGO_H);

		// faint version line at the bottom
		graphics.text(this.font, this.info, Math.round(102 * u), this.height - 11, 0xFF4B4953, false);

		if (fadeIn) {
			float t = (System.nanoTime() - opened) / 1.0E9F;
			if (t < 0.15F) {
				int a = Math.round((1.0F - t / 0.15F) * 255.0F);
				graphics.fill(0, 0, this.width, this.height, a << 24);
			}
		}
	}

	@Override
	public boolean shouldCloseOnEsc() {
		return false;
	}
}
