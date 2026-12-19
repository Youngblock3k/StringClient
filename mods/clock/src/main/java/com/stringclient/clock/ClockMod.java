package com.stringclient.clock;

import com.stringclient.core.api.BoolSetting;
import com.stringclient.core.api.ReadoutHud;
import net.fabricmc.api.ClientModInitializer;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/** The time on your computer. */
public class ClockMod implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ReadoutHud r = new ReadoutHud("clock", "Clock", "T", "The time on your computer, so you never lose track of it in game.", 0.01f, 0.18f, "TIME");
		BoolSetting h24 = r.mod.add(new BoolSetting("h24", "24-hour clock", "Off shows 12-hour time with AM and PM.", true));
		BoolSetting seconds = r.mod.add(new BoolSetting("seconds", "Show seconds", "Count the seconds too.", false));
		r.bind(() -> LocalTime.now().format(DateTimeFormatter.ofPattern((h24.get() ? "HH:mm" : "h:mm") + (seconds.get() ? ":ss" : "") + (h24.get() ? "" : " a"))), () -> 0);
	}
}
