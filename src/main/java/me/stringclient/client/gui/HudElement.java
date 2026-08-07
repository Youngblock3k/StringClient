package me.stringclient.client.gui;

/** One draggable box in the in-game HUD Editor. Positions are percentages of the preview area (0-100). */
public class HudElement {
	public String id;
	public String label;
	public float x;
	public float y;
	public float w;
	public float h;

	public HudElement(String id, String label, float x, float y, float w, float h) {
		this.id = id;
		this.label = label;
		this.x = x;
		this.y = y;
		this.w = w;
		this.h = h;
	}

	public static HudElement[] defaults() {
		return new HudElement[] {
			new HudElement("coords", "Coordinates", 2, 2, 34, 8),
			new HudElement("armor", "Armor", 2, 12, 30, 8),
			new HudElement("potions", "Potion effects", 62, 2, 36, 8),
			new HudElement("hotbar", "Hotbar", 30, 88, 40, 7),
			new HudElement("health", "Health / hunger", 30, 80, 40, 6),
			new HudElement("fps", "FPS counter", 2, 22, 22, 7),
		};
	}
}
