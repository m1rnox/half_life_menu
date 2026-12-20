package com.hlmenu;

import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

/** Non-positional (UI) sound with optional looping and fade-out. */
public class HLSound extends AbstractTickableSoundInstance {
	private boolean fading = false;

	public HLSound(SoundEvent event, boolean loop, float vol) {
		super(event, SoundSource.MASTER, SoundInstance.createUnseededRandom());
		this.looping = loop;
		this.delay = 0;
		this.volume = vol;
		this.pitch = 1.0F;
		this.relative = true;
		this.attenuation = SoundInstance.Attenuation.NONE;
		this.x = 0.0;
		this.y = 0.0;
		this.z = 0.0;
	}

	public void fadeOut() {
		this.fading = true;
	}

	@Override
	public void tick() {
		if (this.fading) {
			this.volume -= 0.08F;
			if (this.volume <= 0.0F) {
				this.volume = 0.0F;
				this.stop();
			}
		}
	}
}
