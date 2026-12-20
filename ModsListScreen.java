package com.hlmenu;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** Simple dark mod list, used when Mod Menu is not installed. */
public class ModsListScreen extends Screen {
	private static final Identifier TITLE = HLMenuClient.id("textures/gui/mods.png");
	private final Screen parent;
	private final List<String[]> mods = new ArrayList<>();
	private double scroll = 0;

	public ModsListScreen(Screen parent) {
		super(Component.literal("Mods"));
		this.parent = parent;
		for (ModContainer m : FabricLoader.getInstance().getAllMods()) {
			if (m.getContainingMod().isPresent()) continue;
			mods.add(new String[]{m.getMetadata().getName(), m.getMetadata().getVersion().getFriendlyString()});
		}
		mods.sort(Comparator.comparing((String[] a) -> a[0].toLowerCase()));
	}

	float u() {
		return this.height / 456.0F;
	}

	@Override
	protected void init() {
		float u = u();
		this.addRenderableWidget(new MenuItem(Math.round(103 * u), this.height - Math.round(60 * u), u, "BACK", "back", 181, 66, this::onClose));
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		HLTitleScreen.drawBackground(this, graphics);
		graphics.fill(0, 0, this.width, this.height, 0xB0000000);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		super.extractRenderState(graphics, mouseX, mouseY, delta);
		float u = u();
		int x = Math.round(112 * u);
		graphics.blit(RenderPipelines.GUI_TEXTURED, TITLE, x, Math.round(60 * u), 0.0F, 0.0F,
				Math.round(190 / 4.0F * u), Math.round(66 / 4.0F * u), 190, 66, 190, 66);

		int top = Math.round(95 * u);
		int bottom = this.height - Math.round(70 * u);
		int line = this.font.lineHeight + 4;
		int maxScroll = Math.max(0, mods.size() * line - (bottom - top));
		scroll = Math.max(0, Math.min(scroll, maxScroll));

		graphics.enableScissor(0, top, this.width, bottom);
		int y = top - (int) scroll;
		for (String[] m : mods) {
			if (y + line >= top && y <= bottom) {
				graphics.text(this.font, m[0], x, y, 0xFFE0E0E0, false);
				graphics.text(this.font, m[1], x + Math.round(200 * u), y, 0xFF6A6870, false);
			}
			y += line;
		}
		graphics.disableScissor();
	}

	// no @Override on purpose (signature may differ between versions)
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		scroll -= scrollY * (this.font.lineHeight + 4) * 3;
		return true;
	}

	@Override
	public void onClose() {
		this.minecraft.setScreen(this.parent);
	}
}
