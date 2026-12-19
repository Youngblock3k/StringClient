package com.stringclient.home;

import com.mojang.blaze3d.platform.NativeImage;
import com.stringclient.ui.Row;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * Pick a skin file, see it on your player, then send it to Mojang with "Wear this skin".
 * Nothing leaves your PC until you press that button.
 */
final class SkinScreen extends PanelScreen {
	private static final Path FOLDER = FabricLoader.getInstance().getConfigDir().resolve("stringclient").resolve("skins");
	private static final Identifier PREVIEW = Identifier.fromNamespaceAndPath("stringclient-home", "dynamic/my_skin");

	private final Identifier before = PlayerStage.localSkin;
	private final boolean beforeSlim = PlayerStage.localSlim;
	private List<Path> files = new ArrayList<>();
	private Path chosen;
	private boolean slim, worn, busy;
	private int page;

	SkinScreen(Screen parent) {
		super(parent, "Skin changer");
		scan();
	}

	private void scan() {
		try {
			Files.createDirectories(FOLDER);
			try (Stream<Path> all = Files.list(FOLDER)) {
				files = all.filter(p -> p.getFileName().toString().toLowerCase().endsWith(".png")).sorted().toList();
			}
		} catch (IOException e) { note = "Could not open the skins folder"; }
		if (page * 5 >= files.size()) page = 0;
	}

	@Override protected String heading() { return "Skin changer"; }
	@Override protected String about() { return "Drag a skin PNG onto this window to add it"; }

	@Override
	protected List<Row> rows() {
		List<Row> out = new ArrayList<>();
		for (int i = page * 5; i < Math.min(files.size(), page * 5 + 5); i++) {
			Path f = files.get(i);
			String name = f.getFileName().toString();
			out.add(new Row("skin:" + i, name.substring(0, name.length() - 4), f.equals(chosen) ? "Previewing" : "", f.equals(chosen)));
		}
		return out;
	}

	@Override
	protected List<Row> buttons() {
		return List.of(new Row("back", "Back", "", false), new Row("arms", slim ? "Slim arms" : "Wide arms", "", false),
			new Row("folder", files.size() > 5 ? "More" : "Folder", "", false), new Row("wear", busy ? "Sending..." : "Wear it", "", true));
	}

	@Override
	protected void run(String id) {
		switch (id) {
			case "back" -> onClose();
			case "arms" -> { slim = !slim; if (chosen != null) preview(chosen); }
			case "folder" -> {
				if (files.size() > 5) page = (page + 1) * 5 >= files.size() ? 0 : page + 1;
				else net.minecraft.util.Util.getPlatform().openPath(FOLDER);
				scan();
			}
			case "wear" -> wear();
			default -> preview(files.get(Integer.parseInt(id.substring(id.indexOf(':') + 1))));
		}
	}

	private void preview(Path file) {
		try (var in = Files.newInputStream(file)) {
			NativeImage img = NativeImage.read(in);
			if (img.getWidth() != 64 || img.getHeight() != 64) {
				img.close();
				note = "A skin has to be 64 x 64 pixels";
				return;
			}
			DynamicTexture texture = new DynamicTexture(() -> "StringClient skin preview", img);
			Minecraft.getInstance().getTextureManager().register(PREVIEW, texture);
			texture.upload();
			chosen = file;
			PlayerStage.localSkin = PREVIEW;
			PlayerStage.localSlim = slim;
			PlayerStage.forgetSheet();
			note = "Only you see this until you press Wear it";
		} catch (IOException e) { note = "That file is not a readable PNG"; }
	}

	@Override
	public void onFilesDrop(List<Path> dropped) {
		for (Path p : dropped) {
			if (!p.getFileName().toString().toLowerCase().endsWith(".png")) continue;
			try {
				Path to = FOLDER.resolve(p.getFileName().toString());
				if (!Files.exists(to)) Files.copy(p, to);
				scan();
				preview(to);
			} catch (IOException e) { note = "Could not copy that file"; }
			return;
		}
		note = "Drop a .png skin file";
	}

	/** Uploads to your own Minecraft profile, the same call the official launcher makes. */
	private void wear() {
		if (chosen == null) { note = "Pick a skin first"; return; }
		if (busy) return;
		String token = Minecraft.getInstance().getUser().getAccessToken();
		String edge = "----StringClient" + System.nanoTime();
		HttpRequest request;
		try {
			ByteArrayOutputStream body = new ByteArrayOutputStream();
			body.write(("--" + edge + "\r\nContent-Disposition: form-data; name=\"variant\"\r\n\r\n" + (slim ? "slim" : "classic") + "\r\n"
				+ "--" + edge + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\"skin.png\"\r\nContent-Type: image/png\r\n\r\n").getBytes(StandardCharsets.UTF_8));
			body.write(Files.readAllBytes(chosen));
			body.write(("\r\n--" + edge + "--\r\n").getBytes(StandardCharsets.UTF_8));
			request = HttpRequest.newBuilder(URI.create("https://api.minecraftservices.com/minecraft/profile/skins"))
				.header("Authorization", "Bearer " + token)
				.header("Content-Type", "multipart/form-data; boundary=" + edge)
				.POST(HttpRequest.BodyPublishers.ofByteArray(body.toByteArray())).build();
		} catch (IOException e) { note = "Could not read that file"; return; }
		busy = true;
		HttpClient.newHttpClient().sendAsync(request, HttpResponse.BodyHandlers.discarding()).whenComplete((reply, error) ->
			Minecraft.getInstance().execute(() -> {
				busy = false;
				worn = error == null && reply.statusCode() == 200;
				note = worn ? "Done. Servers show it when you next join"
					: error != null ? "Could not reach Mojang" : "Mojang said no (" + reply.statusCode() + "). Try restarting the game";
			}));
	}

	@Override
	public void onClose() {
		if (!worn) {                                             // only a preview: put things back
			PlayerStage.localSkin = before;
			PlayerStage.localSlim = beforeSlim;
			PlayerStage.forgetSheet();
		}
		super.onClose();
	}
}
