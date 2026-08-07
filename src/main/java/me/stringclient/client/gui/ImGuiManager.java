package me.stringclient.client.gui;

import me.stringclient.client.OverlayState;
import imgui.ImFontAtlas;
import imgui.ImGui;
import imgui.gl3.ImGuiImplGl3;
import imgui.glfw.ImGuiImplGlfw;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.opengl.GL11C;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Owns the imgui-java lifecycle, bound to Minecraft's *existing* GLFW window
 * and OpenGL context — this does not create a second window. Call
 * {@link #render()} once per frame from the HUD render callback.
 */
public final class ImGuiManager {
	private static final Logger STRINGCLIENT_LOG = LoggerFactory.getLogger("StringClient/ImGuiManager");
	private static boolean initialized = false;
	private static ImGuiImplGlfw implGlfw;
	private static ImGuiImplGl3 implGl3;
	private static StringClientOverlay overlay;
	private static boolean loggedFirstRender = false;
	private static int frameLogCount = 0;
	private static boolean loggedBeginResult = false;

	private ImGuiManager() {}

	private static void init() {
		if (initialized) return;
		STRINGCLIENT_LOG.info("First-time init() running — creating ImGui context.");
		long windowHandle = MinecraftClient.getInstance().getWindow().getHandle();

		ImGui.createContext();
		ImGui.getIO().setIniFilename(null); // don't persist imgui.ini into the game dir

		// imgui-java-binding 1.87.7's GL3 backend does NOT build the font
		// atlas itself — it expects one to already exist by the time
		// createDeviceObjects() runs inside init(). Without this, every
		// subsequent ImGui.newFrame() throws "Font Atlas not built!" and
		// spams that assertion on every single frame the overlay is open,
		// which is what was crashing the game (native access violation from
		// the repeated failed native calls, exit code 0xC0000409).
		ImFontAtlas fonts = ImGui.getIO().getFonts();
		fonts.addFontDefault();
		fonts.build();

		implGlfw = new ImGuiImplGlfw();
		// `true` = chain onto Minecraft's existing GLFW callbacks instead of
		// replacing them, so normal gameplay input still works while the
		// overlay is closed (see README "Known risk areas").
		implGlfw.init(windowHandle, true);

		implGl3 = new ImGuiImplGl3();
		implGl3.init("#version 150");

		overlay = new StringClientOverlay();
		initialized = true;
		STRINGCLIENT_LOG.info("init() complete.");
	}

	// DIAGNOSTIC: render() used to bail out entirely (`return`) whenever
	// OverlayState wasn't open, so if the Shift-key toggle silently never
	// fired, ImGui never rendered a single frame — no crash, no visible
	// error, nothing, and "it doesn't work" gave no signal as to why.
	// render() now runs and draws a small always-visible debug window on
	// EVERY frame, completely independent of Shift/OverlayState, so the
	// rendering pipeline itself can be confirmed working (or not) without
	// depending on the toggle key at all. Once this is confirmed visible,
	// revert this to the original `if (!OverlayState.isOpen()) return;`
	// gate — this window is not meant to ship permanently.
	public static void render() {
		init();
		MinecraftClient client = MinecraftClient.getInstance();
		int fbWidth = client.getWindow().getFramebufferWidth();
		int fbHeight = client.getWindow().getFramebufferHeight();

		if (!loggedFirstRender) {
			loggedFirstRender = true;
			STRINGCLIENT_LOG.info("First render() frame — issuing ImGui draw calls now (debug window is unconditional).");
			STRINGCLIENT_LOG.info("Window: framebuffer={}x{}, scaled={}x{}, scaleFactor={}",
				fbWidth, fbHeight, client.getWindow().getScaledWidth(), client.getWindow().getScaledHeight(), client.getWindow().getScaleFactor());
			STRINGCLIENT_LOG.info("ImGui IO display size (before newFrame): {}x{}",
				ImGui.getIO().getDisplaySizeX(), ImGui.getIO().getDisplaySizeY());
		}

		// render() only ever runs from inside HudRenderCallback, so
		// Minecraft has already bound a valid, complete framebuffer for HUD
		// drawing by the time this executes — no need to rediscover or
		// rebind it (an earlier version of this method tried reaching into
		// GlTexture's private internals to do that, which was itself wrong,
		// but turned out not to be the actual crash cause — see below).
		GL11C.glViewport(0, 0, fbWidth, fbHeight);

		// Diagnostic build revealed io.DisplaySize was -1x-1 going into the
		// very first newFrame() — ImGuiImplGlfw's own size detection wasn't
		// reliably picking up Minecraft's window on this chained-callback
		// setup. Setting it explicitly and unconditionally, every frame,
		// from the same framebuffer size already used for glViewport removes
		// that uncertainty entirely rather than trusting implicit detection.
		ImGui.getIO().setDisplaySize(fbWidth, fbHeight);

		// Correct Dear ImGui frame lifecycle is: platform backend newFrame →
		// renderer backend newFrame → ImGui::NewFrame → submit UI →
		// ImGui::Render → renderer backend RenderDrawData. implGl3.newFrame()
		// was previously called AFTER ImGui.render() (right before
		// renderDrawData), which is out of order — it needs to run before
		// ImGui.newFrame() so the renderer backend (and its device objects:
		// shader/VAO/font-atlas texture) are ready before any widgets for
		// this frame are submitted.
		implGlfw.newFrame();
		implGl3.newFrame();
		ImGui.newFrame();

		drawDebugWindow();
		if (OverlayState.isOpen()) {
			overlay.draw();
		}

		ImGui.render();
		var drawData = ImGui.getDrawData();
		if (frameLogCount < 5) {
			frameLogCount++;
			STRINGCLIENT_LOG.info("Frame {}: ImGui draw data: cmdListsCount={}, totalVtxCount={}, totalIdxCount={}, displaySize={}x{}, displayPos=({},{}), valid={}",
				frameLogCount, drawData.getCmdListsCount(), drawData.getTotalVtxCount(), drawData.getTotalIdxCount(),
				drawData.getDisplaySizeX(), drawData.getDisplaySizeY(), drawData.getDisplayPosX(), drawData.getDisplayPosY(), drawData.getValid());
		}
		implGl3.renderDrawData(drawData);
	}

	// Small always-on window, top-left, unmissable bright colors — proves
	// the ImGui render pipeline itself is alive independent of the
	// Shift-key toggle. Also has a manual toggle button so the full overlay
	// can be opened without relying on the keybind at all while debugging.
	private static void drawDebugWindow() {
		ImGui.setNextWindowPos(20, 20, imgui.flag.ImGuiCond.Always);
		ImGui.setNextWindowBgAlpha(1.0f);
		ImGui.pushStyleColor(imgui.flag.ImGuiCol.WindowBg, 1.0f, 0.0f, 1.0f, 1.0f);
		ImGui.pushStyleColor(imgui.flag.ImGuiCol.Text, 1.0f, 1.0f, 1.0f, 1.0f);
		boolean visible = ImGui.begin("StringClient DEBUG", imgui.flag.ImGuiWindowFlags.AlwaysAutoResize | imgui.flag.ImGuiWindowFlags.NoCollapse);
		if (!loggedBeginResult) {
			loggedBeginResult = true;
			STRINGCLIENT_LOG.info("drawDebugWindow: begin() returned visible={}, windowSize={}x{}, windowPos=({},{})",
				visible, ImGui.getWindowWidth(), ImGui.getWindowHeight(), ImGui.getWindowPosX(), ImGui.getWindowPosY());
		}
		ImGui.text("ImGui IS rendering.");
		ImGui.text("Overlay open: " + OverlayState.isOpen());
		if (ImGui.button("Toggle overlay manually")) {
			if (OverlayState.isOpen()) {
				OverlayState.close();
			} else {
				OverlayState.openToHudEditor();
			}
		}
		ImGui.end();
		ImGui.popStyleColor(2);
	}
}
