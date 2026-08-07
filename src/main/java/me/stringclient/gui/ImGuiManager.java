package me.stringclient.gui;

import me.stringclient.util.OverlayState;
import imgui.ImFontAtlas;
import imgui.ImGui;
import imgui.gl3.ImGuiImplGl3;
import imgui.glfw.ImGuiImplGlfw;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.opengl.GL11C;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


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


		ImFontAtlas fonts = ImGui.getIO().getFonts();
		fonts.addFontDefault();
		fonts.build();

		implGlfw = new ImGuiImplGlfw();

		implGlfw.init(windowHandle, true);

		implGl3 = new ImGuiImplGl3();
		implGl3.init("#version 150");

		overlay = new StringClientOverlay();
		initialized = true;
		STRINGCLIENT_LOG.info("init() complete.");
	}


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


		GL11C.glViewport(0, 0, fbWidth, fbHeight);

		ImGui.getIO().setDisplaySize(fbWidth, fbHeight);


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
