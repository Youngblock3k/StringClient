package com.stringclient.home;

import com.mojang.blaze3d.platform.InputConstants;
import com.stringclient.core.api.BoolSetting;
import com.stringclient.core.api.ChoiceSetting;
import com.stringclient.core.api.ColorSetting;
import com.stringclient.core.api.IntSetting;
import com.stringclient.core.api.Setting;
import com.stringclient.core.api.StringApi;
import com.stringclient.core.api.StringMod;
import com.stringclient.core.ui.Prefs;
import com.stringclient.ui.Frame;
import com.stringclient.ui.Hit;
import com.stringclient.ui.HomeUiKt;
import com.stringclient.ui.SPage;
import com.stringclient.ui.SRow;
import com.stringclient.ui.SettingsModel;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.language.LanguageInfo;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.PlayerModelPart;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import java.util.function.IntFunction;
import java.util.function.Supplier;

/**
 * One settings screen for everything: Minecraft's own options and the StringClient mods. A list of pages on
 * the left, rows on the right. Nothing here opens Minecraft's screens (except the resource packs page).
 */
final class SettingsScreen extends Screen {
	record Page(String group, String name, Supplier<List<Entry>> entries) {}

	static final class Entry {
		final String kind, label;
		BooleanSupplier on = () -> false;
		Supplier<String> value = () -> "";
		DoubleSupplier frac = () -> 0;
		DoubleConsumer setFrac = f -> {};
		Runnable click = () -> {};
		KeyMapping key;

		Entry(String kind, String label) { this.kind = kind; this.label = label; }
	}

	private final Screen parent;
	private final String title;
	private final List<Page> pages;
	private final UiSurface surface = new UiSurface();
	private List<Entry> entries = List.of();
	private int page, scroll;
	private String note = "";
	private String dragging = "";
	private KeyMapping capturing;
	private List<Hit> hits = new ArrayList<>();

	private SettingsScreen(Screen parent, String title, List<Page> pages, String start) {
		super(Component.literal(title));
		this.parent = parent;
		this.title = title;
		this.pages = pages;
		for (int i = 0; i < pages.size(); i++) if (pages.get(i).name().equals(start)) page = i;
		entries = pages.get(page).entries().get();
	}

	// ------------------------------------------------------------------------- the two screens

	static SettingsScreen minecraft(Screen parent, String start) {
		Minecraft mc = Minecraft.getInstance();
		Options o = mc.options;
		List<Page> pages = new ArrayList<>();
		pages.add(new Page("Game", "Video", () -> video(mc, o)));
		pages.add(new Page("Game", "Sound", () -> sound(o)));
		pages.add(new Page("Game", "Controls", () -> controls(o)));
		pages.add(new Page("Game", "Skin", () -> skin(o)));
		pages.add(new Page("Game", "Accessibility", () -> access(o)));
		pages.add(new Page("Game", "Language", () -> language(mc, o)));
		pages.add(new Page("Game", "Chat", () -> chat(o)));
		pages.add(new Page("Game", "Online", () -> online(o)));
		pages.add(new Page("Game", "Resource packs", () -> List.of(button("Resource packs", () -> "Open", () -> false,
			() -> mc.setScreen(new OptionsScreen(mc.screen, o))))));
		return new SettingsScreen(parent, "Settings", pages, start);
	}

	static SettingsScreen mods(Screen parent) {
		List<Page> pages = new ArrayList<>();
		pages.add(new Page("StringClient", "Look", SettingsScreen::look));
		for (StringMod mod : StringApi.all()) pages.add(new Page("Mods", mod.name, () -> mod(mod)));
		return new SettingsScreen(parent, "Mods", pages, "");
	}

	// ------------------------------------------------------------------------- building rows

	private static Entry header(String label) { return new Entry("header", label); }

	private static Entry toggle(String label, BooleanSupplier get, Consumer<Boolean> set) {
		Entry e = new Entry("toggle", label);
		e.on = get;
		e.click = () -> set.accept(!get.getAsBoolean());
		return e;
	}

	private static Entry slider(String label, DoubleSupplier frac, DoubleConsumer set, Supplier<String> text) {
		Entry e = new Entry("slider", label);
		e.frac = frac;
		e.setFrac = set;
		e.value = text;
		return e;
	}

	private static Entry choice(String label, Supplier<String> value, Runnable next) {
		Entry e = new Entry("choice", label);
		e.value = value;
		e.click = next;
		return e;
	}

	private static Entry button(String label, Supplier<String> value, BooleanSupplier on, Runnable click) {
		Entry e = new Entry("button", label);
		e.value = value;
		e.on = on;
		e.click = click;
		return e;
	}

	private static Entry bool(String label, OptionInstance<Boolean> o) { return toggle(label, o::get, o::set); }

	private static Entry pct(String label, OptionInstance<Double> o) { return pct(label, o, v -> Math.round(v * 100) + "%"); }

	private static Entry pct(String label, OptionInstance<Double> o, java.util.function.DoubleFunction<String> text) {
		return slider(label, () -> o.get(), f -> o.set(f), () -> text.apply(o.get()));
	}

	private static Entry dbl(String label, OptionInstance<Double> o, double lo, double hi, java.util.function.DoubleFunction<String> text) {
		return slider(label, () -> (o.get() - lo) / (hi - lo), f -> o.set(lo + f * (hi - lo)), () -> text.apply(o.get()));
	}

	private static Entry rng(String label, OptionInstance<Integer> o, int lo, int hi, int step, IntFunction<String> text) {
		return slider(label, () -> (o.get() - lo) / (double) (hi - lo),
			f -> o.set(Math.max(lo, Math.min(hi, (int) Math.round((lo + f * (hi - lo)) / step) * step))), () -> text.apply(o.get()));
	}

	private static <T extends Enum<T>> Entry cyc(String label, OptionInstance<T> o) {
		return choice(label, () -> pretty(o.get()), () -> {
			T[] all = o.get().getDeclaringClass().getEnumConstants();
			o.set(all[(o.get().ordinal() + 1) % all.length]);
		});
	}

	private static String pretty(Enum<?> e) {
		String s = e.name().toLowerCase(Locale.ROOT).replace('_', ' ');
		return Character.toUpperCase(s.charAt(0)) + s.substring(1);
	}

	private static List<Entry> video(Minecraft mc, Options o) {
		List<Entry> out = new ArrayList<>();
		out.add(header("General"));
		out.add(rng("FOV", o.fov(), 30, 110, 1, v -> v == 70 ? "Normal" : v == 110 ? "Quake Pro" : String.valueOf(v)));
		out.add(rng("Render distance", o.renderDistance(), 2, 32, 1, v -> v + " chunks"));
		out.add(rng("Simulation distance", o.simulationDistance(), 5, 32, 1, v -> v + " chunks"));
		out.add(pct("Brightness", o.gamma(), v -> v <= 0 ? "Moody" : v >= 1 ? "Bright" : Math.round(v * 100) + "%"));
		out.add(slider("GUI scale", () -> o.guiScale().get() / (double) Math.max(1, mc.getWindow().calculateScale(0, mc.isEnforceUnicode())),
			f -> o.guiScale().set((int) Math.round(f * mc.getWindow().calculateScale(0, mc.isEnforceUnicode()))),
			() -> o.guiScale().get() == 0 ? "Auto" : o.guiScale().get() + "x"));
		out.add(rng("Max framerate", o.framerateLimit(), 10, 260, 10, v -> v >= 260 ? "Unlimited" : v + " fps"));
		out.add(bool("Fullscreen", o.fullscreen()));
		out.add(bool("VSync", o.enableVsync()));
		out.add(bool("View bobbing", o.bobView()));
		out.add(bool("Autosave indicator", o.showAutosaveIndicator()));
		out.add(header("Quality"));
		out.add(cyc("Clouds", o.cloudStatus()));
		out.add(cyc("Particles", o.particles()));
		out.add(cyc("Attack indicator", o.attackIndicator()));
		out.add(bool("Smooth lighting", o.ambientOcclusion()));
		out.add(bool("Entity shadows", o.entityShadows()));
		out.add(bool("Vignette", o.vignette()));
		out.add(bool("Cutout leaves", o.cutoutLeaves()));
		out.add(bool("Improved transparency", o.improvedTransparency()));
		out.add(rng("Biome blend", o.biomeBlendRadius(), 0, 7, 1, v -> (2 * v + 1) + "x" + (2 * v + 1)));
		out.add(dbl("Entity distance", o.entityDistanceScaling(), 0.5, 5, v -> Math.round(v * 100) + "%"));
		out.add(rng("Mipmap levels", o.mipmapLevels(), 0, 4, 1, v -> v == 0 ? "Off" : String.valueOf(v)));
		return out;
	}

	private static List<Entry> sound(Options o) {
		List<Entry> out = new ArrayList<>();
		out.add(header("Volume"));
		for (SoundSource s : SoundSource.values()) {
			String n = s.getName();
			out.add(pct(s == SoundSource.MASTER ? "Master" : Character.toUpperCase(n.charAt(0)) + n.substring(1), o.getSoundSourceOptionInstance(s), v -> v <= 0 ? "Off" : Math.round(v * 100) + "%"));
		}
		out.add(header("Extras"));
		out.add(bool("Subtitles", o.showSubtitles()));
		out.add(bool("Directional audio", o.directionalAudio()));
		out.add(cyc("Music frequency", o.musicFrequency()));
		return out;
	}

	private KeyMapping[] keyList(Options o) { return o.keyMappings; }

	private static List<Entry> controls(Options o) {
		List<Entry> out = new ArrayList<>();
		out.add(header("Mouse"));
		out.add(pct("Sensitivity", o.sensitivity(), v -> v <= 0 ? "*yawn*" : Math.round(v * 200) + "%"));
		out.add(dbl("Scroll sensitivity", o.mouseWheelSensitivity(), 0.01, 10, v -> String.format(Locale.ROOT, "%.2f", v)));
		out.add(bool("Invert mouse X", o.invertMouseX()));
		out.add(bool("Invert mouse Y", o.invertMouseY()));
		out.add(bool("Raw input", o.rawMouseInput()));
		out.add(header("Movement"));
		out.add(bool("Auto-jump", o.autoJump()));
		out.add(bool("Toggle sneak", o.toggleCrouch()));
		out.add(bool("Toggle sprint", o.toggleSprint()));
		out.add(bool("Toggle attack", o.toggleAttack()));
		out.add(bool("Toggle use", o.toggleUse()));
		out.add(header("Keys: click one, then press the new key"));
		for (KeyMapping k : o.keyMappings) {
			Entry e = new Entry("key", net.minecraft.client.resources.language.I18n.get(k.getName()));
			e.key = k;
			e.value = () -> k.getTranslatedKeyMessage().getString();
			out.add(e);
		}
		return out;
	}

	private static List<Entry> skin(Options o) {
		List<Entry> out = new ArrayList<>();
		out.add(header("Skin layers"));
		for (PlayerModelPart part : PlayerModelPart.values())
			out.add(toggle(part.getName().getString(), () -> o.isModelPartEnabled(part), v -> o.setModelPart(part, v)));
		out.add(header("Hand"));
		out.add(cyc("Main hand", o.mainHand()));
		return out;
	}

	private static List<Entry> access(Options o) {
		List<Entry> out = new ArrayList<>();
		out.add(header("Seeing"));
		out.add(cyc("Narrator", o.narrator()));
		out.add(bool("Subtitles", o.showSubtitles()));
		out.add(bool("High contrast", o.highContrast()));
		out.add(bool("High contrast outlines", o.highContrastBlockOutline()));
		out.add(pct("Text background", o.textBackgroundOpacity()));
		out.add(bool("Only for chat background", o.backgroundForChatOnly()));
		out.add(rng("Menu blur", o.menuBackgroundBlurriness(), 0, 10, 1, v -> v == 0 ? "Off" : String.valueOf(v)));
		out.add(header("Motion"));
		out.add(pct("Screen effects", o.screenEffectScale()));
		out.add(pct("FOV effects", o.fovEffectScale()));
		out.add(pct("Darkness pulsing", o.darknessEffectScale()));
		out.add(pct("Damage tilt", o.damageTiltStrength()));
		out.add(pct("Glint speed", o.glintSpeed()));
		out.add(pct("Glint strength", o.glintStrength()));
		out.add(bool("Hide lightning flashes", o.hideLightningFlash()));
		out.add(pct("Panorama speed", o.panoramaSpeed()));
		return out;
	}

	private static List<Entry> language(Minecraft mc, Options o) {
		List<Entry> out = new ArrayList<>();
		out.add(header("Pick a language (the game reloads)"));
		for (Map.Entry<String, LanguageInfo> l : mc.getLanguageManager().getLanguages().entrySet()) {
			String code = l.getKey();
			out.add(button(l.getValue().name() + " (" + code + ")", () -> code.equals(mc.getLanguageManager().getSelected()) ? "Selected" : "",
				() -> code.equals(mc.getLanguageManager().getSelected()), () -> {
					mc.getLanguageManager().setSelected(code);
					o.languageCode = code;
					o.save();
					mc.reloadResourcePacks();
				}));
		}
		return out;
	}

	private static List<Entry> chat(Options o) {
		List<Entry> out = new ArrayList<>();
		out.add(header("Chat"));
		out.add(cyc("Chat", o.chatVisibility()));
		out.add(bool("Colours", o.chatColors()));
		out.add(bool("Web links", o.chatLinks()));
		out.add(bool("Ask before opening links", o.chatLinksPrompt()));
		out.add(bool("Command suggestions", o.autoSuggestions()));
		out.add(bool("Hide matched names", o.hideMatchedNames()));
		out.add(bool("Only secure chat", o.onlyShowSecureChat()));
		out.add(header("Look"));
		out.add(pct("Opacity", o.chatOpacity()));
		out.add(pct("Text size", o.chatScale()));
		out.add(pct("Line spacing", o.chatLineSpacing()));
		out.add(pct("Width", o.chatWidth()));
		out.add(pct("Height (focused)", o.chatHeightFocused()));
		out.add(pct("Height (unfocused)", o.chatHeightUnfocused()));
		out.add(dbl("Message delay", o.chatDelay(), 0, 6, v -> v <= 0 ? "None" : String.format(Locale.ROOT, "%.1f s", v)));
		return out;
	}

	private static List<Entry> online(Options o) {
		List<Entry> out = new ArrayList<>();
		out.add(header("Online"));
		out.add(bool("Realms notifications", o.realmsNotifications()));
		out.add(bool("Allow server listings", o.allowServerListing()));
		out.add(bool("Extra telemetry", o.telemetryOptInExtra()));
		return out;
	}

	/** Colour, font and corner style, the same questions the welcome screen asks. */
	private static List<Entry> look() {
		List<Entry> out = new ArrayList<>();
		out.add(header("Style of the other StringClient screens"));
		out.add(choice("UI style", () -> Prefs.CORNER_NAMES[Prefs.corners()], () -> Prefs.setCorners((Prefs.corners() + 1) % Prefs.CORNER_NAMES.length)));
		out.add(choice("Font", () -> Prefs.FONT_NAMES[Prefs.font()], () -> Prefs.setFont((Prefs.font() + 1) % Prefs.FONT_NAMES.length)));
		out.add(choice("Colour", () -> Prefs.COLOUR_NAMES[Prefs.colour()], () -> Prefs.setColour((Prefs.colour() + 1) % Prefs.COLOURS.length)));
		out.add(choice("Server list", () -> new String[] {"Tickets", "Rows", "Classic"}[ServersScreen.layout],
			() -> ServersScreen.saveLayout((ServersScreen.layout + 1) % 3)));
		out.add(choice("List background", () -> Backdrop.NAMES[Backdrop.selected], () -> Backdrop.select((Backdrop.selected + 1) % Backdrop.NAMES.length)));
		return out;
	}

	private static List<Entry> mod(StringMod mod) {
		List<Entry> out = new ArrayList<>();
		out.add(header(mod.description.isEmpty() ? mod.name : mod.description));
		if (mod.canDisable) out.add(toggle("Enabled", mod::enabled, mod::setEnabled));
		for (Setting<?> s : mod.settings()) {
			if (s instanceof BoolSetting b) out.add(toggle(b.name, b::get, v -> b.set(v)));
			else if (s instanceof IntSetting i) out.add(slider(i.name, i::fraction, f -> i.setFraction((float) f), i::display));
			else if (s instanceof ChoiceSetting c) out.add(choice(c.name, c::display, c::next));
			else if (s instanceof ColorSetting c) out.add(choice(c.name, c::display, () -> {
				int[] palette = ColorSetting.PALETTE;
				int at = -1;
				for (int k = 0; k < palette.length; k++) if (palette[k] == c.get()) at = k;
				c.set(at + 1 >= palette.length ? ColorSetting.RAINBOW : palette[at + 1]);
			}));
			else out.add(button(s.name, s::display, () -> false, () -> {}));
		}
		return out;
	}

	// ------------------------------------------------------------------------- screen

	@Override public boolean isPauseScreen() { return false; }
	@Override public void renderBackground(GuiGraphics g, int mx, int my, float delta) { /* drawn in render() */ }
	@Override public void removed() { surface.close(); Minecraft.getInstance().options.save(); }
	@Override public void onClose() { Minecraft.getInstance().setScreen(parent); }

	private float unit() { return surface.unit(); }

	private SettingsModel model(String hover) {
		List<SRow> rows = new ArrayList<>();
		for (int i = 0; i < entries.size(); i++) {
			Entry e = entries.get(i);
			rows.add(new SRow("row:" + i, e.kind, e.label, e.value.get(), (float) Math.max(0, Math.min(1, e.frac.getAsDouble())), e.on.getAsBoolean()));
		}
		List<SPage> list = new ArrayList<>();
		for (Page p : pages) list.add(new SPage(p.group(), p.name()));
		Frame frame = surface.frame();
		scroll = Math.max(0, Math.min(Math.max(0, rows.size() - HomeUiKt.settingsVisible(frame)), scroll));
		return new SettingsModel(title, list, page, rows, scroll, hover, note, capturing == null ? "" : "row:" + entries.indexOf(entries.stream().filter(e -> e.key == capturing).findFirst().orElse(null)));
	}

	@Override
	public void render(GuiGraphics g, int mx, int my, float delta) {
		Frame frame = surface.frame();
		float s = unit();
		UiSurface.background(g, width, height);
		g.fill(0, 0, width, height, 0xB0050508);
		SettingsModel m = model("");
		hits = HomeUiKt.settingsHits(frame, m);
		String hover = "";
		for (Hit hit : hits) if (hit.contains(mx / s, my / s)) { hover = hit.getId(); break; }
		if (!surface.draw(g, hover.isEmpty() ? m : model(hover))) {
			g.drawString(this.font, "Settings need StringClient UI. Press Esc.", 20, 20, 0xFFFFFFFF, true);
		}
	}

	private int index(String id) { return Integer.parseInt(id.substring(id.indexOf(':') + 1)); }

	private void sliderTo(String id, double mx) {
		for (Hit h : hits) {
			if (!h.getId().equals(id)) continue;
			entries.get(index(id)).setFrac.accept(Math.max(0, Math.min(1, (mx - h.getX()) / h.getW())));
			return;
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean doubled) {
		if (capturing != null) {                                   // a mouse button can be a key too
			capturing.setKey(InputConstants.Type.MOUSE.getOrCreate(e.button()));
			finishKey();
			return true;
		}
		if (e.button() != 0) return false;
		float s = unit();
		for (Hit hit : hits) {
			if (!hit.contains(e.x() / s, e.y() / s)) continue;
			String id = hit.getId();
			Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
			if (id.equals("back")) onClose();
			else if (id.startsWith("page:")) { page = index(id); scroll = 0; entries = pages.get(page).entries().get(); note = ""; }
			else if (id.startsWith("track:")) { dragging = id; sliderTo(id, e.x() / s); }
			else if (id.startsWith("row:")) {
				Entry entry = entries.get(index(id));
				if (entry.kind.equals("key")) capturing = entry.key;
				else if (!entry.kind.equals("slider")) {
					entry.click.run();
					if (entry.label.equals("Resource packs") || pages.get(page).name().equals("Language")) return true;
					Minecraft.getInstance().options.save();
					note = "Saved";
				}
			}
			return true;
		}
		return false;
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
		if (dragging.isEmpty()) return super.mouseDragged(e, dx, dy);
		sliderTo(dragging, e.x() / unit());
		return true;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent e) {
		if (dragging.isEmpty()) return super.mouseReleased(e);
		dragging = "";
		Minecraft.getInstance().options.save();
		note = "Saved";
		return true;
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double sx, double sy) {
		scroll = Math.max(0, scroll - (int) Math.signum(sy) * 2);
		return true;
	}

	private void finishKey() {
		KeyMapping.resetMapping();
		Minecraft.getInstance().options.save();
		capturing = null;
		note = "Saved";
	}

	@Override
	public boolean keyPressed(KeyEvent e) {
		if (capturing != null) {
			capturing.setKey(e.key() == GLFW.GLFW_KEY_ESCAPE ? InputConstants.UNKNOWN : InputConstants.getKey(e));
			finishKey();
			return true;
		}
		return super.keyPressed(e);
	}
}
