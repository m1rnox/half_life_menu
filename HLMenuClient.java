package com.hlmenu;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class HLMenuClient implements ClientModInitializer {
	public static final String MOD_ID = "hlmenu";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static final SoundEvent INTRO = sound("intro");
	public static final SoundEvent MENU = sound("menu");
	public static final SoundEvent CLICK = sound("click");

	private static boolean introShown = false;

	@Override
	public void onInitializeClient() {
		ClientTickEvents.END_CLIENT_TICK.register(MenuAudio::tick);
		LOGGER.info("[hlmenu] Half-Life menu loaded");
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	private static SoundEvent sound(String name) {
		return SoundEvent.createVariableRangeEvent(id(name));
	}

	/** Called from {@code Minecraft#setScreen}: swaps the vanilla title screen for ours. */
	public static Screen replaceScreen(Screen screen) {
		if (screen != null && screen.getClass() == TitleScreen.class) {
			if (!introShown) {
				introShown = true;
				return new IntroScreen();
			}
			return new HLTitleScreen(false);
		}
		return screen;
	}
}
