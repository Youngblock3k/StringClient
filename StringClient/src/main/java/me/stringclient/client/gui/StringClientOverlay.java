package me.stringclient.client.gui;

import com.google.gson.JsonObject;
import me.stringclient.client.LauncherConfig;
import me.stringclient.client.ModToggleRegistry;
import me.stringclient.client.OverlayState;
import imgui.ImGui;
import imgui.flag.ImGuiCol;
import imgui.flag.ImGuiWindowFlags;
import imgui.type.ImBoolean;

import java.util.Map;

/**
 * The overlay itself: a themed ImGui window with Mods / HUD Editor /
 * Cosmetics tabs. Layout takes cues from client-mod-style menus (left tab
 * rail, toggle rows, card-style sections) without copying any specific
 * client's exact assets — see the design mockup in the PR/session notes for
 * the reference layout this was built from.
 */
public class StringClientOverlay {
	private enum Tab { MODS, HUD, COSMETICS }

	private Tab activeTab = Tab.MODS;
	private final HudEditorPanel hudEditor = new HudEditorPanel();

	public void draw() {
		if (OverlayState.consumeJumpToHudEditor()) {
			activeTab = Tab.HUD;
		}

		pushTheme();

		ImGui.setNextWindowSize(600, 460, imgui.flag.ImGuiCond.FirstUseEver);
		ImBoolean open = new ImBoolean(true);
		boolean visible = ImGui.begin("String Client", open,
			ImGuiWindowFlags.NoCollapse | ImGuiWindowFlags.NoDocking);

		if (!open.get()) {
			OverlayState.close();
		}

		if (visible) {
			drawHeader();
			ImGui.separator();
			ImGui.spacing();

			drawTabRail();
			ImGui.sameLine();
			ImGui.beginChild("content", 0, 0, false);
			switch (activeTab) {
				case MODS -> drawModsTab();
				case HUD -> hudEditor.draw();
				case COSMETICS -> drawCosmeticsTab();
			}
			ImGui.endChild();
		}
		ImGui.end();

		popTheme();
	}

	private void drawHeader() {
		drawLogoMark();
		ImGui.sameLine();
		ImGui.beginGroup();
		ImGui.dummy(0, 2);
		ImGui.textColored(ThemeColors.TEXT[0], ThemeColors.TEXT[1], ThemeColors.TEXT[2], ThemeColors.TEXT[3], "STRING");
		ImGui.sameLine(0, 4);
		ImGui.textColored(ThemeColors.ACCENT[0], ThemeColors.ACCENT[1], ThemeColors.ACCENT[2], ThemeColors.ACCENT[3], "CLIENT");
		ImGui.textColored(ThemeColors.TEXT_DIM[0], ThemeColors.TEXT_DIM[1], ThemeColors.TEXT_DIM[2], ThemeColors.TEXT_DIM[3],
			"Left Shift or Esc to close");
		ImGui.endGroup();
	}

	/**
	 * Diamond brand mark drawn on the window draw list (no image asset —
	 * imgui-java has no bundled image loader here), echoing the watermark's
	 * diamond icon so the in-menu logo and the persistent HUD chip match.
	 */
	private void drawLogoMark() {
		float size = 28f;
		imgui.ImVec2 cursor = ImGui.getCursorScreenPos();
		imgui.ImDrawList draw = ImGui.getWindowDrawList();
		float cx = cursor.x + size / 2f;
		float cy = cursor.y + size / 2f;
		float r = size / 2f;
		int accent = imgui.ImColor.rgba(ThemeColors.ACCENT[0], ThemeColors.ACCENT[1], ThemeColors.ACCENT[2], ThemeColors.ACCENT[3]);
		int accentDim = imgui.ImColor.rgba(ThemeColors.ACCENT[0], ThemeColors.ACCENT[1], ThemeColors.ACCENT[2], 0.35f);
		draw.addQuadFilled(cx, cy - r, cx + r, cy, cx, cy + r, cx - r, cy, accentDim);
		draw.addQuad(cx, cy - r, cx + r, cy, cx, cy + r, cx - r, cy, accent, 1.5f);
		float ir = r * 0.42f;
		draw.addQuadFilled(cx, cy - ir, cx + ir, cy, cx, cy + ir, cx - ir, cy, accent);
		ImGui.dummy(size, size);
	}

	private void drawTabRail() {
		ImGui.beginChild("tabs", 130, 0, false);
		tabButton("Mods", Tab.MODS);
		tabButton("HUD Editor", Tab.HUD);
		tabButton("Cosmetics", Tab.COSMETICS);
		ImGui.endChild();
	}

	private void tabButton(String label, Tab tab) {
		boolean active = activeTab == tab;
		if (active) {
			ImGui.pushStyleColor(ImGuiCol.Button, ThemeColors.ACCENT_DIM[0], ThemeColors.ACCENT_DIM[1], ThemeColors.ACCENT_DIM[2], ThemeColors.ACCENT_DIM[3]);
		}
		if (ImGui.button(label, 120, 32)) {
			activeTab = tab;
		}
		if (active) {
			ImGui.popStyleColor();
		}
		ImGui.spacing();
	}

	private void drawModsTab() {
		ImGui.textColored(ThemeColors.TEXT_DIM[0], ThemeColors.TEXT_DIM[1], ThemeColors.TEXT_DIM[2], ThemeColors.TEXT_DIM[3], "LOADED CLIENT MODS");
		ImGui.spacing();
		for (Map.Entry<String, ModToggleRegistry.Entry> e : ModToggleRegistry.all().entrySet()) {
			ModToggleRegistry.Entry entry = e.getValue();
			panelBegin(e.getKey());
			ImGui.text(entry.name());
			ImGui.textColored(ThemeColors.TEXT_DIM[0], ThemeColors.TEXT_DIM[1], ThemeColors.TEXT_DIM[2], ThemeColors.TEXT_DIM[3], entry.description());
			ImGui.sameLine(ImGui.getWindowWidth() - 70);
			ImBoolean on = new ImBoolean(entry.getter().getAsBoolean());
			if (ImGui.checkbox("##" + e.getKey(), on)) {
				entry.setter().accept(on.get());
			}
			panelEnd();
		}
	}

	private void drawCosmeticsTab() {
		ImGui.textColored(ThemeColors.TEXT_DIM[0], ThemeColors.TEXT_DIM[1], ThemeColors.TEXT_DIM[2], ThemeColors.TEXT_DIM[3], "CAPE");
		ImGui.spacing();
		JsonObject cosmetics = LauncherConfig.readCosmetics();
		panelBegin("cape-summary");
		if (cosmetics == null || !cosmetics.has("capeId")) {
			ImGui.textWrapped("No cape selected — choose one in the launcher's Profile tab.");
		} else {
			String capeId = cosmetics.get("capeId").getAsString();
			ImGui.text("Active cape: " + capeId);
			if (cosmetics.has("capeUrl")) {
				ImGui.textColored(ThemeColors.TEXT_DIM[0], ThemeColors.TEXT_DIM[1], ThemeColors.TEXT_DIM[2], ThemeColors.TEXT_DIM[3],
					cosmetics.get("capeUrl").getAsString());
			}
		}
		panelEnd();
	}

	private void panelBegin(String id) {
		ImGui.pushStyleColor(ImGuiCol.ChildBg, ThemeColors.PANEL_BG[0], ThemeColors.PANEL_BG[1], ThemeColors.PANEL_BG[2], ThemeColors.PANEL_BG[3]);
		ImGui.beginChild("panel##" + id, 0, 56, true);
	}

	private void panelEnd() {
		ImGui.endChild();
		ImGui.popStyleColor();
		ImGui.spacing();
	}

	private void pushTheme() {
		ImGui.pushStyleVar(imgui.flag.ImGuiStyleVar.WindowRounding, ThemeColors.ROUNDING);
		ImGui.pushStyleVar(imgui.flag.ImGuiStyleVar.FrameRounding, ThemeColors.ROUNDING_SM);
		ImGui.pushStyleVar(imgui.flag.ImGuiStyleVar.ChildRounding, ThemeColors.ROUNDING_SM);
		ImGui.pushStyleColor(ImGuiCol.WindowBg, ThemeColors.WINDOW_BG[0], ThemeColors.WINDOW_BG[1], ThemeColors.WINDOW_BG[2], ThemeColors.WINDOW_BG[3]);
		ImGui.pushStyleColor(ImGuiCol.Border, ThemeColors.BORDER[0], ThemeColors.BORDER[1], ThemeColors.BORDER[2], ThemeColors.BORDER[3]);
		ImGui.pushStyleColor(ImGuiCol.Text, ThemeColors.TEXT[0], ThemeColors.TEXT[1], ThemeColors.TEXT[2], ThemeColors.TEXT[3]);
		ImGui.pushStyleColor(ImGuiCol.Button, ThemeColors.PANEL_BG[0], ThemeColors.PANEL_BG[1], ThemeColors.PANEL_BG[2], ThemeColors.PANEL_BG[3]);
		ImGui.pushStyleColor(ImGuiCol.ButtonHovered, ThemeColors.PANEL_BG_HOVER[0], ThemeColors.PANEL_BG_HOVER[1], ThemeColors.PANEL_BG_HOVER[2], ThemeColors.PANEL_BG_HOVER[3]);
		ImGui.pushStyleColor(ImGuiCol.CheckMark, ThemeColors.ACCENT[0], ThemeColors.ACCENT[1], ThemeColors.ACCENT[2], ThemeColors.ACCENT[3]);
	}

	private void popTheme() {
		ImGui.popStyleColor(6);
		ImGui.popStyleVar(3);
	}
}
