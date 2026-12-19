package com.stringclient.home;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * What is playing on this PC right now (Spotify, a browser, VLC...), read from Windows' own media
 * session. One small PowerShell process reports every two seconds; nothing is sent anywhere.
 * On other systems, or if PowerShell is missing, there is simply never a track.
 */
final class NowPlaying {
	/** {@code pos} and {@code dur} are seconds; {@code at} is when pos was read, so the bar can keep moving. */
	record Track(String title, String artist, boolean playing, int pos, int dur, String art, long at) {
		/** Milliseconds into the track right now. */
		long millis() {
			long ms = pos * 1000L + (playing ? (System.nanoTime() - at) / 1_000_000L : 0);
			return dur > 0 ? Math.min(ms, dur * 1000L) : ms;
		}
		int position() {
			if (!playing) return pos;
			int p = pos + (int) ((System.nanoTime() - at) / 1_000_000_000L);
			return dur > 0 ? Math.min(p, dur) : p;
		}
	}

	private static volatile Track current;
	private static boolean started = false;
	private static Process process;

	private NowPlaying() {}

	/** The current track, or null when nothing is playing. Starts watching on first use. */
	static Track current() {
		if (!com.stringclient.core.ui.Prefs.extras()) return null;
		if (!started) start();
		return current;
	}

	private static synchronized void start() {
		if (started) return;
		started = true;
		if (!System.getProperty("os.name", "").toLowerCase().contains("win")) return;
		Thread t = new Thread(NowPlaying::watch, "StringClient now playing");
		t.setDaemon(true);
		t.start();
	}

	private static volatile Path cmd;

	/** Tell the media session behind the track to toggle, next or prev. The watcher script picks it up. */
	private static void send(String command) {
		Path target = cmd;
		if (target == null) return;
		try { Files.writeString(target, command); } catch (Exception e) { System.err.println("[StringClient] media control failed: " + e); }
	}

	static void playPause() {
		Track t = current;
		if (t != null) current = new Track(t.title(), t.artist(), !t.playing(), t.position(), t.dur(), t.art(), System.nanoTime());   // feels instant
		send("toggle");
	}
	static void next() { send("next"); }
	static void previous() { send("prev"); }

	private static int num(String s) { try { return Integer.parseInt(s.trim()); } catch (NumberFormatException e) { return 0; } }

	private static void watch() {
		try (InputStream script = NowPlaying.class.getResourceAsStream("/assets/stringclient-core/scripts/nowplaying.ps1")) {
			if (script == null) return;
			Path file = Files.createTempFile("stringclient-nowplaying", ".ps1");
			file.toFile().deleteOnExit();
			Files.copy(script, file, StandardCopyOption.REPLACE_EXISTING);
			process = new ProcessBuilder("powershell.exe", "-NoProfile", "-NonInteractive", "-ExecutionPolicy", "Bypass", "-File", file.toString(), Long.toString(ProcessHandle.current().pid()))
				.redirectErrorStream(false).start();
			cmd = Path.of(System.getProperty("java.io.tmpdir"), "stringclient-cmd-" + process.pid() + ".txt");
			Runtime.getRuntime().addShutdownHook(new Thread(() -> { if (process != null) process.destroy(); }));
			try (BufferedReader in = new BufferedReader(new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
				String line;
				while ((line = in.readLine()) != null) {
					String[] p = line.split("[|]", 6);
					if (p.length < 2 || p[0].equals("none") || p[1].isBlank()) { current = null; continue; }
					boolean playing = p[0].equalsIgnoreCase("Playing");
					long ms = p.length > 3 ? num(p[3]) : 0;
					int dur = (p.length > 4 ? num(p[4]) : 0) / 1000;
					Track old = current;
					// small disagreements are reporting jitter: keep counting smoothly
					if (old != null && playing && old.playing() && old.title().equals(p[1]) && Math.abs(old.millis() - ms) < 1500) ms = old.millis();
					current = new Track(p[1], p.length > 2 ? p[2] : "", playing, (int) (ms / 1000), dur, p.length > 5 ? p[5] : "",
						System.nanoTime() - (ms % 1000) * 1_000_000L);
				}
			}
		} catch (Exception e) {
			System.err.println("[StringClient] now playing is unavailable: " + e);
		}
	}
}
