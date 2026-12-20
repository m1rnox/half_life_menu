package com.hlmenu;

import net.minecraft.client.Minecraft;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.sounds.SoundSource;

/** Plays the intro track, then the looping menu ambience while no world is loaded; silences vanilla menu music meanwhile. */
final class MenuAudio {
	private MenuAudio() {}

	private static final long INTRO_LENGTH_MS = 10100;

	private static HLSound intro;
	private static HLSound menu;
	private static long introStart = -1;
	private static int menuTicks = 0;
	private static boolean started = false;

	static void playIntro() {
		Minecraft mc = Minecraft.getInstance();
		stopVanillaMusic(mc);
		intro = new HLSound(HLMenuClient.INTRO, false, 1.0F);
		mc.getSoundManager().play(intro);
		introStart = System.currentTimeMillis();
		started = true;
	}

	static void skipIntro() {
		if (intro != null) {
			Minecraft.getInstance().getSoundManager().stop(intro);
			intro = null;
		}
		started = true;
	}

	static void click(SoundManager sm) {
		sm.play(new HLSound(HLMenuClient.CLICK, false, 1.0F));
	}

	static void tick(Minecraft mc) {
		// No vanilla menu music at all while in the menus (also during loading, before the intro starts).
		if (mc.level == null) stopVanillaMusic(mc);
		if (!started) return;

		if (mc.level != null) {
			// In a world: let vanilla music take over again.
			if (intro != null) { intro.fadeOut(); intro = null; }
			if (menu != null) { menu.fadeOut(); menu = null; }
			return;
		}

		if (intro != null) {
			long t = System.currentTimeMillis() - introStart;
			Boolean active = isActive(mc, intro);
			boolean over = (active != null && !active && t > 1500) || t > INTRO_LENGTH_MS + 300;
			if (!over) return;
			intro = null;
		}

		menuTicks++;
		if (menu == null) {
			startMenuLoop(mc);
		} else if (menuTicks > 40) {
			Boolean active = isActive(mc, menu);
			if (active != null && !active) startMenuLoop(mc);
		}
	}

	private static void startMenuLoop(Minecraft mc) {
		menu = new HLSound(HLMenuClient.MENU, true, 1.0F);
		mc.getSoundManager().play(menu);
		menuTicks = 0;
	}

	private static Boolean isActive(Minecraft mc, HLSound s) {
		Object r = Reflect.call(mc.getSoundManager(), "isActive", s);
		return r instanceof Boolean b ? b : null;
	}

	private static void stopVanillaMusic(Minecraft mc) {
		Object mm = mc.getMusicManager();
		if (Reflect.field(mm, "currentMusic") != null) {
			Reflect.call(mm, "stopPlaying");
		}
		Reflect.call(mc.getSoundManager(), "stop", null, SoundSource.MUSIC);
	}
}
