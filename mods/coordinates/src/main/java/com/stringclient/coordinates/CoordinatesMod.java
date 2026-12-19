package com.stringclient.coordinates;

import com.stringclient.core.api.BoolSetting;
import com.stringclient.core.api.ChoiceSetting;
import com.stringclient.core.api.ReadoutHud;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;

import java.util.List;
import java.util.Locale;

/** Where you are: X, Y, Z and the way you face. */
public class CoordinatesMod implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ReadoutHud r = new ReadoutHud("coordinates", "Coordinates", "C", "Where you are in the world: X, Y and Z, and which way you face. Handy for finding your way back.", 0.01f, 0.10f, "XYZ");
		ChoiceSetting layout = r.mod.add(new ChoiceSetting("layout", "Layout", "All on one line, or stacked.", "Line", List.of("Line", "Stacked")));
		BoolSetting decimals = r.mod.add(new BoolSetting("decimals", "Decimals", "Show one decimal instead of whole blocks.", false));
		BoolSetting direction = r.mod.add(new BoolSetting("direction", "Facing", "Add the direction you are looking in.", false));
		r.bind(() -> {
			Player p = Minecraft.getInstance().player;
			if (p == null) return "0  0  0";
			String x = fmt(p.getX(), decimals.get()), y = fmt(p.getY(), decimals.get()), z = fmt(p.getZ(), decimals.get());
			String face = direction.get() ? p.getDirection().getName().substring(0, 1).toUpperCase(Locale.ROOT) + p.getDirection().getName().substring(1) : "";
			if (layout.get().equals("Stacked")) return "X  " + x + "\nY  " + y + "\nZ  " + z + (face.isEmpty() ? "" : "\n" + face);
			return x + "  " + y + "  " + z + (face.isEmpty() ? "" : "  " + face);
		}, () -> 0);
	}

	private static String fmt(double v, boolean decimals) {
		return decimals ? String.format(Locale.ROOT, "%.1f", v) : Integer.toString((int) Math.floor(v));
	}
}
