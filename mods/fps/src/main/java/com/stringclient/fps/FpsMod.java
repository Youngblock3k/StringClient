package com.stringclient.fps;

import com.stringclient.core.api.BoolSetting;
import com.stringclient.core.api.ReadoutHud;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.Minecraft;

/** Frames per second, as a readout you can restyle completely. */
public class FpsMod implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ReadoutHud r = new ReadoutHud("fps", "FPS", "F", "How many frames per second you are getting, as a small readout you can place anywhere.", 0.01f, 0.02f, "FPS");
		BoolSetting byPerformance = r.mod.add(new BoolSetting("performanceColour", "Colour by performance", "Green when it runs smooth, amber when it dips, red when it struggles.", false));
		r.bind(() -> Integer.toString(Minecraft.getInstance().getFps()), () -> {
			if (!byPerformance.get()) return 0;
			int fps = Minecraft.getInstance().getFps();
			return fps >= 60 ? 0xFF69DB7C : fps >= 30 ? 0xFFFFC857 : 0xFFFF5F5F;
		});
	}
}
