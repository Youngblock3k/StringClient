package me.stringclient.util;

/**
 * Single source of truth for whether the ImGui overlay is currently open.
 * Written by the Left Shift key mixin, read by the HUD render hook.
 */
public final class OverlayState {
	private static volatile boolean open = false;

	private static volatile boolean jumpToHudEditor = false;

	private OverlayState() {}

	public static boolean isOpen() {
		return open;
	}

	public static void openToHudEditor() {
		open = true;
		jumpToHudEditor = true;
	}

	public static void toggle() {
		open = !open;
		if (open) jumpToHudEditor = true;
	}

	public static void close() {
		open = false;
	}

	public static boolean consumeJumpToHudEditor() {
		boolean v = jumpToHudEditor;
		jumpToHudEditor = false;
		return v;
	}
}
