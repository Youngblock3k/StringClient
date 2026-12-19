package com.stringclient.core.api;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * A String Client mod as the menu sees it. Every mod ships as its own .jar and registers one of
 * these from its client entrypoint with {@link StringApi#register(StringMod)}.
 */
public final class StringMod {
	public final String id;
	public final String name;
	public final String description;
	public final String version;
	public final String category;
	/** One letter shown when the mod has no icon. */
	public final String glyph;
	/** Name of a drawn icon (see Icons), or empty. */
	public final String icon;
	/** Mods that only exist to run the menu itself cannot be switched off. */
	public final boolean canDisable;

	private boolean enabled = true;
	private final List<Setting<?>> settings = new ArrayList<>();
	private final List<HudElement> hud = new ArrayList<>();
	private Consumer<Boolean> enabledListener = e -> {};

	private StringMod(Builder b) {
		this.id = b.id;
		this.name = b.name;
		this.description = b.description;
		this.version = b.version;
		this.category = b.category;
		this.glyph = b.glyph;
		this.icon = b.icon;
		this.canDisable = b.canDisable;
	}

	public boolean enabled() { return enabled; }

	public void setEnabled(boolean e) {
		if (!canDisable) e = true;
		this.enabled = e;
		enabledListener.accept(e);
	}

	public void toggle() { setEnabled(!enabled); }
	public List<Setting<?>> settings() { return settings; }
	public List<HudElement> hudElements() { return hud; }

	public <S extends Setting<?>> S add(S setting) { settings.add(setting); return setting; }
	public <H extends HudElement> H add(H element) { element.mod = this; hud.add(element); return element; }

	/** Used by the config code. */
	public void onEnabledChange(Consumer<Boolean> l) { this.enabledListener = l; }
	public void loadEnabled(boolean e) { this.enabled = canDisable ? e : true; }

	public static Builder builder(String id, String name) { return new Builder(id, name); }

	public static final class Builder {
		private final String id, name;
		private String description = "", version = "1.0.0", category = "Utility", glyph = "?", icon = "";
		private boolean canDisable = true;

		private Builder(String id, String name) {
			this.id = id;
			this.name = name;
			this.glyph = name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase();
		}

		public Builder description(String d) { description = d; return this; }
		public Builder version(String v) { version = v; return this; }
		public Builder category(String c) { category = c; return this; }
		public Builder glyph(String g) { glyph = g; return this; }
		public Builder icon(String i) { icon = i; return this; }
		public Builder alwaysOn() { canDisable = false; return this; }
		public StringMod build() { return new StringMod(this); }
	}
}
