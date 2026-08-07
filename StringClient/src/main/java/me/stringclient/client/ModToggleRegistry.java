package me.stringclient.client;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * Registry of toggleable client mods/features shown on the overlay's "Mods"
 * tab. Wire real feature flags in here — each entry is just a name plus a
 * getter/setter, so any existing on/off switch in the mod can be exposed
 * without the overlay needing to know about it directly.
 */
public final class ModToggleRegistry {
	public record Entry(String name, String description, BooleanSupplier getter, Consumer<Boolean> setter) {}

	private static final Map<String, Entry> ENTRIES = new LinkedHashMap<>();

	static {
		register("zoom", "Zoom", "Hold to zoom in, like an optic", true);
		register("freelook", "Freelook", "Decouple camera from player rotation", false);
		register("fps-boost", "Performance tweaks", "Reduces render distance jitter and GC pauses", true);
	}

	private ModToggleRegistry() {}

	private static void register(String id, String name, String description, boolean defaultOn) {
		boolean[] state = { defaultOn };
		ENTRIES.put(id, new Entry(name, description, () -> state[0], v -> state[0] = v));
	}

	public static Map<String, Entry> all() {
		return ENTRIES;
	}
}
