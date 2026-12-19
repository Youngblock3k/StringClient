package com.stringclient.core.api;

import com.google.gson.JsonElement;

import java.util.function.Consumer;

/** One option of a mod. Subclasses decide how it is stored and how the menu edits it. */
public abstract class Setting<T> {
	public final String id;
	public final String name;
	public final String description;

	protected T value;
	private final T defaultValue;
	private Consumer<T> listener = v -> {};

	protected Setting(String id, String name, String description, T defaultValue) {
		this.id = id;
		this.name = name;
		this.description = description;
		this.defaultValue = defaultValue;
		this.value = defaultValue;
	}

	public T get() { return value; }

	public void set(T v) {
		this.value = sanitize(v);
		listener.accept(this.value);
	}

	public void reset() { set(defaultValue); }
	public boolean isDefault() { return value.equals(defaultValue); }

	/** Called after every change. Used to save the config. */
	public void onChange(Consumer<T> l) { this.listener = l; }

	protected T sanitize(T v) { return v; }

	public abstract JsonElement toJson();
	public abstract void fromJson(JsonElement json);
	/** Text shown on the right of the row, e.g. "On", "120", "Left". */
	public abstract String display();
}
