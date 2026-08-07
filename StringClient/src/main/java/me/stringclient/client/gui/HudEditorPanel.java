package me.stringclient.client.gui;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import imgui.ImDrawList;
import imgui.ImGui;
import imgui.ImVec2;
import me.stringclient.client.LauncherConfig;

import java.util.ArrayList;
import java.util.List;

/**
 * The in-game HUD Editor: a mini preview of the game screen with draggable
 * boxes for each HUD element. Positions persist to hud-layout.json (the same
 * file the launcher used to write before the HUD Editor moved in-game) so a
 * future HUD render hook can read them at the coordinates chosen here.
 */
public class HudEditorPanel {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private final List<HudElement> elements = new ArrayList<>();
	private String draggingId = null;
	private boolean dirty = false;

	public HudEditorPanel() {
		load();
	}

	private void load() {
		elements.clear();
		JsonObject layout = LauncherConfig.readHudLayout();
		if (layout != null && layout.has("elements")) {
			HudElement[] loaded = GSON.fromJson(layout.getAsJsonArray("elements"), HudElement[].class);
			if (loaded != null && loaded.length > 0) {
				for (HudElement e : loaded) elements.add(e);
				return;
			}
		}
		for (HudElement e : HudElement.defaults()) elements.add(e);
	}

	private void save() {
		JsonObject out = new JsonObject();
		out.add("elements", GSON.toJsonTree(elements));
		out.addProperty("updatedAt", System.currentTimeMillis());
		LauncherConfig.writeHudLayout(out);
	}

	private void resetToDefault() {
		elements.clear();
		for (HudElement e : HudElement.defaults()) elements.add(e);
		save();
	}

	public void draw() {
		ImGui.textColored(ThemeColors.TEXT_DIM[0], ThemeColors.TEXT_DIM[1], ThemeColors.TEXT_DIM[2], ThemeColors.TEXT_DIM[3], "HUD LAYOUT");
		ImGui.spacing();

		if (ImGui.button("Reset to default")) {
			resetToDefault();
		}
		ImGui.sameLine();
		ImGui.textColored(ThemeColors.TEXT_DIM[0], ThemeColors.TEXT_DIM[1], ThemeColors.TEXT_DIM[2], ThemeColors.TEXT_DIM[3], "Drag a box to reposition it");
		ImGui.spacing();

		float previewH = 240f;
		ImGui.pushStyleColor(imgui.flag.ImGuiCol.ChildBg, 0.06f, 0.12f, 0.09f, 0.5f);
		ImGui.beginChild("hud-preview", 0, previewH, true);

		ImVec2 origin = ImGui.getCursorScreenPos();
		float previewW = ImGui.getContentRegionAvailX();
		ImDrawList drawList = ImGui.getWindowDrawList();

		boolean anyActive = false;
		for (HudElement el : elements) {
			float boxX = origin.x + (el.x / 100f) * previewW;
			float boxY = origin.y + (el.y / 100f) * previewH;
			float boxW = Math.max(28f, (el.w / 100f) * previewW);
			float boxH = Math.max(20f, (el.h / 100f) * previewH);

			ImGui.setCursorScreenPos(boxX, boxY);
			ImGui.invisibleButton("##hud-" + el.id, boxW, boxH);
			boolean active = ImGui.isItemActive();
			boolean hovered = ImGui.isItemHovered();

			if (active) {
				anyActive = true;
				draggingId = el.id;
				float dx = ImGui.getIO().getMouseDeltaX();
				float dy = ImGui.getIO().getMouseDeltaY();
				el.x = clamp(el.x + (dx / previewW) * 100f, 0f, 100f - el.w);
				el.y = clamp(el.y + (dy / previewH) * 100f, 0f, 100f - el.h);
			}
			if (ImGui.isItemDeactivatedAfterEdit() || (draggingId != null && draggingId.equals(el.id) && !active)) {
				dirty = true;
			}

			float[] fill = hovered || active ? ThemeColors.ACCENT_DIM : ThemeColors.PANEL_BG;
			int fillCol = ImGui.colorConvertFloat4ToU32(fill[0], fill[1], fill[2], Math.max(fill[3], 0.5f));
			int borderCol = ImGui.colorConvertFloat4ToU32(ThemeColors.BORDER[0], ThemeColors.BORDER[1], ThemeColors.BORDER[2], 0.8f);
			drawList.addRectFilled(boxX, boxY, boxX + boxW, boxY + boxH, fillCol, 6f);
			drawList.addRect(boxX, boxY, boxX + boxW, boxY + boxH, borderCol, 6f);
			int textCol = ImGui.colorConvertFloat4ToU32(ThemeColors.TEXT[0], ThemeColors.TEXT[1], ThemeColors.TEXT[2], ThemeColors.TEXT[3]);
			drawList.addText(boxX + 6f, boxY + 4f, textCol, el.label);
		}

		if (!anyActive && dirty) {
			save();
			dirty = false;
			draggingId = null;
		}

		ImGui.endChild();
		ImGui.popStyleColor();
	}

	private static float clamp(float v, float min, float max) {
		if (max < min) return min;
		return Math.max(min, Math.min(max, v));
	}
}
