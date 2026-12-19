package com.stringclient.home;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.List;

/** Keeps a small log of how long you spend in a world or on a server. It stays on this PC. */
final class Stats {
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("stringclient").resolve("playtime.csv");
	static final long LAUNCHED = System.currentTimeMillis();
	private static long joinedAt = 0;
	private static String kind = "", name = "", ip = "";

	private Stats() {}

	static void init() {
		ClientPlayConnectionEvents.JOIN.register((h, s, mc) -> {
			joinedAt = System.currentTimeMillis();
			kind = Recent.kind; name = Recent.name; ip = Recent.address;
		});
		ClientPlayConnectionEvents.DISCONNECT.register((h, mc) -> flush());
		ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> flush());
	}

	private static void flush() {
		if (joinedAt <= 0) return;
		long end = System.currentTimeMillis(), secs = (end - joinedAt) / 1000;
		joinedAt = 0;
		if (secs < 5 || !com.stringclient.core.ui.Prefs.extras()) return;
		try {
			Files.createDirectories(FILE.getParent());
			Files.writeString(FILE, end + "," + secs + "," + kind + "," + name.replace(',', ' ') + "," + ip.replace(',', ' ') + "\n", StandardOpenOption.CREATE, StandardOpenOption.APPEND);
		} catch (Exception e) { System.err.println("[StringClient] could not save play time: " + e); }
	}

	/** {seconds played, sessions} within the last {@code windowMs}, counting the one you are in now. */
	static long[] within(long windowMs) {
		long now = System.currentTimeMillis(), from = now - windowMs, secs = 0, n = 0;
		try {
			List<String> lines = Files.exists(FILE) ? Files.readAllLines(FILE) : List.of();
			for (String l : lines) {
				String[] p = l.split(",");
				if (p.length < 2) continue;
				long end = Long.parseLong(p[0]), d = Long.parseLong(p[1]);
				if (end >= from) { secs += d; n++; }
			}
		} catch (Exception ignored) { /* unreadable log counts as empty */ }
		if (joinedAt > 0) { secs += (now - Math.max(joinedAt, from)) / 1000; n++; }
		return new long[] {secs, n};
	}

	/** Seconds played in each of {@code n} equal slices ending now, oldest first. */
	static double[] buckets(int n, long sliceMs) {
		double[] out = new double[n];
		long now = System.currentTimeMillis();
		java.util.List<long[]> all = new java.util.ArrayList<>();
		try {
			for (String l : Files.exists(FILE) ? Files.readAllLines(FILE) : List.<String>of()) {
				String[] p = l.split(",");
				if (p.length >= 2) { long e = Long.parseLong(p[0]); all.add(new long[] {e - Long.parseLong(p[1]) * 1000, e}); }
			}
		} catch (Exception ignored) { /* unreadable log counts as empty */ }
		if (joinedAt > 0) all.add(new long[] {joinedAt, now});
		for (int i = 0; i < n; i++) {
			long end = now - (long) (n - 1 - i) * sliceMs, start = end - sliceMs;
			for (long[] s : all) out[i] += Math.max(0, Math.min(s[1], end) - Math.max(s[0], start)) / 1000.0;
		}
		return out;
	}

	/** One place you played: what it is, its name, its address and the seconds spent there. */
	record Place(String kind, String name, String ip, long secs) {}

	/** Where your time went in the last {@code windowMs}, most first. */
	static List<Place> places(long windowMs) {
		long now = System.currentTimeMillis(), from = now - windowMs;
		java.util.Map<String, long[]> secs = new java.util.LinkedHashMap<>();
		java.util.Map<String, String[]> meta = new java.util.HashMap<>();
		try {
			for (String l : Files.exists(FILE) ? Files.readAllLines(FILE) : List.<String>of()) {
				String[] p = l.split(",", -1);
				if (p.length < 5) continue;
				long end = Long.parseLong(p[0]), d = Long.parseLong(p[1]);
				long start = end - d * 1000, ov = Math.max(0, Math.min(end, now) - Math.max(start, from)) / 1000;
				if (ov <= 0 || p[3].isBlank()) continue;
				String key = p[2].equals("server") ? "server|" + p[4] : p[2] + "|" + p[3];
				secs.computeIfAbsent(key, k -> new long[1])[0] += ov;
				meta.put(key, new String[] {p[2], p[3], p[4]});
			}
		} catch (Exception ignored) { /* unreadable log counts as empty */ }
		if (joinedAt > 0 && !name.isBlank()) {
			String key = kind.equals("server") ? "server|" + ip : kind + "|" + name;
			secs.computeIfAbsent(key, k -> new long[1])[0] += (now - Math.max(joinedAt, from)) / 1000;
			meta.put(key, new String[] {kind, name, ip});
		}
		List<Place> out = new java.util.ArrayList<>();
		for (var e : secs.entrySet()) { String[] m = meta.get(e.getKey()); out.add(new Place(m[0], m[0].equals("server") ? ServerProbe.nameFor(m[2], m[1]) : m[1], m[2], e.getValue()[0])); }
		out.sort((a, b) -> Long.compare(b.secs(), a.secs()));
		return out;
	}

	static long inGameNow() { return joinedAt > 0 ? (System.currentTimeMillis() - joinedAt) / 1000 : 0; }

	static String span(long secs) {
		if (secs < 60) return secs + " s";
		long m = secs / 60;
		if (m < 60) return m + " min";
		return (m / 60) + " h " + (m % 60) + " min";
	}
}
