package com.stringclient.home;

import com.mojang.authlib.yggdrasil.YggdrasilAuthenticationService;
import com.stringclient.home.mixin.MinecraftAccessor;
import com.sun.jna.platform.win32.Crypt32Util;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;
import net.minecraft.client.multiplayer.ProfileKeyPairManager;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Accounts you have asked StringClient to remember, kept in {@code accounts.db} on this PC.
 *
 * What is kept is the sign-in token the launcher gave the game (never a password). It is encrypted with
 * Windows' own protection, tied to your Windows user, and it stops working after about a day.
 */
final class Accounts {
	record Account(UUID id, String name, String sealed, String xuid, String client) {
		/** When the sign-in stops working, in epoch seconds; 0 if it cannot be told. */
		long expires() {
			try {
				String body = open(sealed).split("[.]")[1];
				String json = new String(Base64.getUrlDecoder().decode(body), StandardCharsets.UTF_8);
				var m = java.util.regex.Pattern.compile("\"exp\"\\s*:\\s*(\\d+)").matcher(json);
				return m.find() ? Long.parseLong(m.group(1)) : 0;
			} catch (Throwable e) { return 0; }
		}
		boolean expired() { long at = expires(); return at > 0 && at < System.currentTimeMillis() / 1000 + 60; }
	}

	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("stringclient").resolve("accounts.db");

	private Accounts() {}

	private static String seal(String token) {
		return Base64.getEncoder().encodeToString(Crypt32Util.cryptProtectData(token.getBytes(StandardCharsets.UTF_8)));
	}

	private static String open(String sealed) {
		return new String(Crypt32Util.cryptUnprotectData(Base64.getDecoder().decode(sealed)), StandardCharsets.UTF_8);
	}

	static List<Account> list() {
		List<Account> out = new ArrayList<>();
		if (!Files.exists(FILE)) return out;
		try {
			for (String line : Files.readAllLines(FILE)) {
				String[] p = line.split("\t", -1);
				if (p.length == 5) out.add(new Account(UUID.fromString(p[0]), p[1], p[2], p[3], p[4]));
			}
		} catch (Exception e) { System.err.println("[StringClient] could not read accounts.db: " + e); }
		return out;
	}

	private static void write(List<Account> all) throws java.io.IOException {
		Files.createDirectories(FILE.getParent());
		StringBuilder s = new StringBuilder();
		for (Account a : all) s.append(String.join("\t", a.id.toString(), a.name, a.sealed, a.xuid, a.client)).append('\n');
		Files.writeString(FILE, s.toString());
	}

	/** Remembers who the game is signed in as now. Returns what to tell you. */
	static String remember() {
		User u = Minecraft.getInstance().getUser();
		String token = u.getAccessToken();
		if (token == null || token.split("[.]").length < 3) return "This session has no real sign-in to save";
		try {
			List<Account> all = list();
			all.removeIf(a -> a.id.equals(u.getProfileId()));
			all.add(new Account(u.getProfileId(), u.getName(), seal(token), u.getXuid().orElse(""), u.getClientId().orElse("")));
			write(all);
			return "Saved " + u.getName();
		} catch (Throwable e) {
			System.err.println("[StringClient] could not save the account: " + e.getClass().getSimpleName());
			return "Could not save it. Saving needs Windows";
		}
	}

	static String forget(UUID id) {
		try {
			List<Account> all = list();
			all.removeIf(a -> a.id.equals(id));
			write(all);
			return "Removed";
		} catch (Exception e) { return "Could not remove it"; }
	}

	/** Signs the running game in as a saved account. Only from the menus, never inside a world. */
	static String use(Account a) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level != null) return "Leave the world or server first";
		if (a.expired()) return "That sign-in ran out. Start the game with it once more";
		try {
			String token = open(a.sealed);
			User user = new User(a.name, a.id, token, Optional.of(a.xuid).filter(v -> !v.isEmpty()), Optional.of(a.client).filter(v -> !v.isEmpty()));
			var api = new YggdrasilAuthenticationService(java.net.Proxy.NO_PROXY).createUserApiService(token);
			MinecraftAccessor game = (MinecraftAccessor) mc;
			game.stringclient$setUser(user);
			game.stringclient$setUserApiService(api);
			game.stringclient$setKeys(ProfileKeyPairManager.create(api, user, mc.gameDirectory.toPath()));
			game.stringclient$setProfile(CompletableFuture.supplyAsync(() -> mc.services().sessionService().fetchProfile(a.id, true)));
			PlayerStage.localSkin = null;
			return "";
		} catch (Throwable e) {
			System.err.println("[StringClient] could not switch account: " + e.getClass().getSimpleName());
			return "Could not switch to that account";
		}
	}
}
