package com.hlmenu;

/** Intro video frames: textures/intro/0.png .. 284.png, 30 fps. */
final class IntroFrames {
	private IntroFrames() {}

	static final int FPS = 30;
	/** Frame size (made by tools/make_intro.py). */
	static final int TEX_W = 1656, TEX_H = 912, VIEW_W = 1656;

	static final int[] SEQ = loadSeq();
	static final int COUNT = SEQ.length;

	/** intro_seq.txt (made by tools/make_intro.py): picture index for every frame; identical frames share a picture. */
	private static int[] loadSeq() {
		try (java.io.InputStream in = IntroFrames.class.getResourceAsStream("/assets/hlmenu/intro_seq.txt")) {
			if (in != null) {
				String[] parts = new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8).trim().split(",");
				int[] seq = new int[parts.length];
				for (int i = 0; i < parts.length; i++) seq[i] = Integer.parseInt(parts[i].trim());
				return seq;
			}
		} catch (Exception e) {
			HLMenuClient.LOGGER.warn("[hlmenu] could not read intro_seq.txt", e);
		}
		int[] seq = new int[285];
		for (int i = 0; i < seq.length; i++) seq[i] = i;
		return seq;
	}
}
