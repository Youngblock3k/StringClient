package com.stringclient.home;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerList;
import net.minecraft.client.multiplayer.ServerStatusPinger;
import net.minecraft.server.network.EventLoopGroupHolder;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Looks a server up (icon, message of the day, players, ping) for Quick play and the add / connect cards. */
final class ServerProbe {
	private ServerProbe() {}

	private static final class Entry {
		ServerData data;
		long at;
	}

	private static final ServerStatusPinger PINGER = new ServerStatusPinger();
	private static final Map<String, Entry> CACHE = new HashMap<>();
	private static ServerList saved;

	/** The saved server with this address, so its own name is used. */
	static ServerData savedFor(String ip) {
		if (saved == null) reload();
		for (int i = 0; i < saved.size(); i++) if (saved.get(i).ip.equalsIgnoreCase(ip)) return saved.get(i);
		return null;
	}

	static void reload() {
		saved = new ServerList(Minecraft.getInstance());
		saved.load();
	}

	/** A name to show: what you called it, otherwise something readable made from the address. */
	static String nameFor(String ip, String recorded) {
		ServerData s = savedFor(ip);
		String n = s != null ? s.name : recorded;
		return n == null || n.isBlank() || n.equals("Direct") || n.equals("Minecraft Server") || n.equals(ip) ? pretty(ip) : n;
	}

	/** "mc.hypixel.net:25565" reads as "Hypixel". */
	static String pretty(String ip) {
		String host = ip.contains(":") ? ip.substring(0, ip.indexOf(':')) : ip;
		String[] p = host.split("\\.");
		if (p.length < 2 || host.matches("[0-9.]+")) return host;
		String word = p[p.length - 2];
		return word.isEmpty() ? host : word.substring(0, 1).toUpperCase(Locale.ROOT) + word.substring(1);
	}

	static ServerData get(String ip) {
		Entry e = CACHE.computeIfAbsent(ip, k -> new Entry());
		long now = System.nanoTime();
		if (e.data == null || now - e.at > 60_000_000_000L) {
			e.at = now;
			ServerData d = new ServerData(pretty(ip), ip, ServerData.Type.OTHER);
			d.ping = -2L;
			ServerData before = e.data;
			if (before != null) { d.motd = before.motd; d.players = before.players; d.ping = before.ping; }   // keep showing the old answer meanwhile
			e.data = d;
			Minecraft mc = Minecraft.getInstance();
			EventLoopGroupHolder holder = EventLoopGroupHolder.remote(mc.options.useNativeTransport());
			mc.execute(() -> {                                          // the same way the server list pings
				try { PINGER.pingServer(d, () -> {}, () -> mc.execute(() -> ServerIcons.register(d)), holder); }
				catch (Exception ex) {
					d.ping = -1L;
					System.err.println("[StringClient] could not ping " + d.ip + ": " + ex);
				}
			});
		}
		return e.data;
	}

	static boolean online(ServerData d) { return d.ping >= 0 && d.players != null; }

	static String status(ServerData d) {
		if (online(d)) return String.format(Locale.US, "%,d online  \u00b7  %d ms", d.players.online(), d.ping);
		Entry e = CACHE.get(d.ip);
		return e != null && System.nanoTime() - e.at < 15_000_000_000L ? "Saying hello\u2026" : "Not answering";
	}

	static void tick() { PINGER.tick(); }
}
