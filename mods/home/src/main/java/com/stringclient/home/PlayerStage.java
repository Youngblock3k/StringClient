package com.stringclient.home;

import com.stringclient.core.ui.Ease;
import com.stringclient.core.ui.Spring;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.PartPose;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;

import java.util.function.Supplier;

/**
 * Your own skin, living on the home screen. Where it stands is up to the screen; this class only
 * poses it. Moods:
 * <ul>
 *   <li><b>walking in</b>: on open it walks toward you, facing front, growing as it comes closer</li>
 *   <li><b>idle</b>: breathes, arms sway, the head follows your cursor</li>
 *   <li><b>carried</b>: while you drag it around, it hangs by the arms and its legs swing</li>
 *   <li><b>waving</b>: click it</li>
 * </ul>
 */
final class PlayerStage {
	static final float REST_YAW = 0f;
	private static final float ENTRANCE_SECONDS = 2.4f;

	private final PlayerModel wide, slim;
	private final Supplier<PlayerSkin> skin;

	/** A skin chosen in the skin changer, shown instead of the one the game has cached. */
	static Identifier localSkin;
	static boolean localSlim;

	// skin and cape on one sheet, so they are drawn together and overlap properly
	private static final Identifier SHEET = Identifier.fromNamespaceAndPath("stringclient-home", "dynamic/skin_and_cape");
	private static String sheetKey = "";
	private static PlayerModel capeWide, capeSlim;

	/** Extra turn from the resting angle, in degrees. Set by right-drag or the scroll wheel. */
	final Spring spin = new Spring(0f, 110f, 21f);
	private boolean carried = false;
	/** Set while the player is being walked around, with the way he is heading (degrees). */
	boolean moving;
	private int lastMx, lastMy;
	private float still, glanceX, glanceY, nextGlance;
	float heading;
	private float lift = 0f, walk = 0f, walkPhase = 0f, wave = 0f, waveTimer = 0f;
	private float time = 0f, lookX = 0f, lookY = 0f;
	private int emoteId = -1;
	private float emoteT = 0f, hop = 0f;
	private float sway = 0f, swayVel = 0f;          // legs swinging while carried
	private float arrive = 0f;                      // 0..1 progress of the walk-in
	private long last = System.nanoTime();

	PlayerStage(boolean walkIn) {
		Minecraft mc = Minecraft.getInstance();
		wide = new PlayerModel(mc.getEntityModels().bakeLayer(ModelLayers.PLAYER), false);
		slim = new PlayerModel(mc.getEntityModels().bakeLayer(ModelLayers.PLAYER_SLIM), true);
		skin = mc.getSkinManager().createLookup(mc.getGameProfile(), false);
		arrive = walkIn ? 0f : 1f;
	}

	boolean arriving() { return arrive < 1f; }
	void setCarried(boolean c) { carried = c; }
	boolean carried() { return carried; }
	void wave() { waveTimer = 1.6f; }

	/** Plays an emote: 0 wave, 1 dance, 2 jump, 3 cheer, 4 spin, 5 point, 6 bow, 7 flex. */
	void emote(int id) {
		if (id == 0) { wave(); return; }
		emoteId = id; emoteT = 0f;
		if (id == 4) spin.target = spin.value + 360f;
	}
	/** The body eases toward the new angle, so dragging feels smooth rather than stepped. */
	void turn(float degrees) { spin.target += degrees; }

	/** Feed the carry speed (GUI px per second) so the legs can swing like a pendulum. */
	void carrySpeed(float vx) {
		swayVel += Math.max(-1f, Math.min(1f, -vx / 900f)) * 14f * (1f / 20f);
	}

	/**
	 * Draws the player standing with its feet at ({@code cx}, {@code feetY}), {@code height} GUI pixels tall.
	 * Returns the box it was drawn into as {x0, y0, x1, y1} so the screen can hit-test clicks.
	 */
	int[] render(GuiGraphics g, float cx, float feetY, float height, int mx, int my) {
		long now = System.nanoTime();
		float dt = Math.min(0.05f, (now - last) / 1_000_000_000f);
		last = now;
		time += dt;
		arrive = Math.min(1f, arrive + dt / ENTRANCE_SECONDS);
		spin.update();

		PlayerSkin s = skin.get();
		if (s == null) return new int[] {0, 0, 0, 0};
		boolean thin = localSkin != null ? localSlim : s.model() == PlayerModelType.SLIM;
		Identifier texture = localSkin != null ? localSkin : s.body().texturePath();
		PlayerModel m = thin ? slim : wide;
		if (s.cape() != null && sheet(texture, s.cape().texturePath())) {
			texture = SHEET;
			m = thin ? capeSlim : capeWide;
		}

		float e = Ease.smooth(arrive);
		boolean walkingIn = arrive < 1f;
		walk += (((walkingIn || moving) && !carried ? 1f : 0f) - walk) * (1f - (float) Math.exp(-dt * 7f));
		walkPhase += dt * (walkingIn || moving ? 8.5f : 6f) * walk;
		lift += ((carried ? 1f : 0f) - lift) * (1f - (float) Math.exp(-dt * 10f));
		waveTimer = Math.max(0f, waveTimer - dt);
		wave += ((waveTimer > 0f ? 1f : 0f) - wave) * (1f - (float) Math.exp(-dt * 10f));

		// legs swing like a pendulum while carried
		swayVel += (-sway * 38f - swayVel * 5.5f) * dt;
		sway += swayVel * dt;
		sway = Math.max(-0.9f, Math.min(0.9f, sway));
		if (!carried) { sway *= (1f - Math.min(1f, dt * 6f)); swayVel *= (1f - Math.min(1f, dt * 6f)); }

		// head follows the cursor
		float hx = cx, hy = feetY - height * 0.85f;
		float tx = Math.max(-1f, Math.min(1f, (mx - hx) / 240f));
		float ty = Math.max(-1f, Math.min(1f, (my - hy) / 220f));
		// with the cursor resting and nothing to do, he looks around on his own
		still = mx != lastMx || my != lastMy || moving || carried ? 0f : still + dt;
		lastMx = mx; lastMy = my;
		if (still > 2.5f) {
			nextGlance -= dt;
			if (nextGlance <= 0f) {
				nextGlance = 1.2f + (float) Math.random() * 2.4f;
				glanceX = (float) Math.random() * 1.6f - 0.8f;
				glanceY = (float) Math.random() * 0.8f - 0.35f;
			}
			tx = glanceX; ty = glanceY;
		}
		float k = 1f - (float) Math.exp(-dt * (still > 2.5f ? 4f : 8f));
		lookX += (tx - lookX) * k;
		lookY += (ty - lookY) * k;

		float breathe = (float) Math.sin(time * 1.7);
		float idle = 1f - Math.max(walk, lift);
		float facing = walkingIn ? 1f - e : 0f;           // looking straight at you while walking in

		m.head.yRot = -lookX * 0.85f * (1f - facing);
		m.head.xRot = lookY * 0.4f * (1f - facing) + 0.03f * breathe;
		m.head.zRot = 0f;
		m.body.xRot = 0f; m.body.yRot = 0f; m.body.zRot = 0f;

		float swing = (float) Math.cos(walkPhase) * walk;
		float armOut = 0.07f + 0.035f * breathe;
		m.rightArm.xRot = swing * 0.95f + 0.02f * breathe * idle - lift * 2.5f;
		m.leftArm.xRot = -swing * 0.95f - 0.02f * breathe * idle - lift * 2.5f;
		m.rightArm.zRot = (armOut * idle + 0.06f) + lift * 0.25f;
		m.leftArm.zRot = -(armOut * idle + 0.06f) - lift * 0.25f;
		m.rightArm.yRot = 0f; m.leftArm.yRot = 0f;
		m.rightLeg.xRot = -swing * 1.05f + sway * 0.5f * lift;
		m.leftLeg.xRot = swing * 1.05f + sway * 0.5f * lift;
		m.rightLeg.zRot = 0.02f + sway * lift;
		m.leftLeg.zRot = -0.02f + sway * lift;
		m.rightLeg.yRot = 0f; m.leftLeg.yRot = 0f;

		if (wave > 0.01f) {
			// a plain hello: hand up beside the head, swinging side to side
			m.leftArm.xRot += (0f - m.leftArm.xRot) * wave;
			m.leftArm.yRot = 0f;
			m.leftArm.zRot += ((-2.55f + (float) Math.sin(time * 7f) * 0.4f) - m.leftArm.zRot) * wave;
			m.head.zRot = -0.07f * wave;
		}

		// standing around: arms and head drift, and every few seconds a small stretch or a look about
		float calm = idle * (1f - wave) * (emoteId > 0 ? 0f : 1f);
		m.rightArm.xRot += (float) Math.sin(time * 1.3f) * 0.09f * calm;
		m.leftArm.xRot -= (float) Math.sin(time * 1.3f) * 0.09f * calm;
		m.rightArm.zRot += (0.05f + 0.05f * breathe) * calm;
		m.leftArm.zRot -= (0.05f + 0.05f * breathe) * calm;
		m.head.zRot += (float) Math.sin(time * 0.7f) * 0.05f * calm;
		m.body.yRot = (float) Math.sin(time * 0.55f) * 0.05f * calm;
		float cycle = time % 9f - 6.5f;
		if (!walkingIn && !moving && !carried && wave < 0.05f && emoteId <= 0 && cycle > 0f && cycle < 2.2f) {
			float amount = (float) Math.sin(cycle / 2.2f * Math.PI);
			m.rightArm.xRot -= amount * 2.2f;
			m.rightArm.zRot += amount * 0.35f;
			m.head.xRot -= amount * 0.15f;
		}

		hop = 0f;
		if (emoteId > 0) {
			float dur = emoteId == 2 ? 1.1f : emoteId == 4 ? 1.4f : 2.6f;
			emoteT += dt;
			if (emoteT >= dur) emoteId = -1;
			else {
				float w = Math.min(1f, Math.min(emoteT / 0.18f, (dur - emoteT) / 0.25f));
				w = w * w * (3f - 2f * w);
				float ph = time * 9f;
				switch (emoteId) {
					case 1 -> {                                           // dance: arms and legs swing out to the sides
						float beat = (float) Math.sin(time * 6f);
						m.rightArm.xRot += (0f - m.rightArm.xRot) * w;
						m.leftArm.xRot += (0f - m.leftArm.xRot) * w;
						m.rightArm.zRot += (1.4f + beat * 0.8f - m.rightArm.zRot) * w;
						m.leftArm.zRot += (-1.4f + beat * 0.8f - m.leftArm.zRot) * w;
						m.rightLeg.zRot += Math.max(0f, beat) * 0.35f * w;
						m.leftLeg.zRot -= Math.max(0f, -beat) * 0.35f * w;
						m.head.zRot = beat * 0.15f * w;
						hop = Math.abs(beat) * 4f * w;
					}
					case 2 -> {                                           // jump
						hop = (float) Math.sin(Math.PI * emoteT / dur) * 22f;
						m.rightArm.xRot += (-3.0f - m.rightArm.xRot) * w;
						m.leftArm.xRot += (-3.0f - m.leftArm.xRot) * w;
						m.rightLeg.xRot += (-0.35f - m.rightLeg.xRot) * w;
						m.leftLeg.xRot += (-0.35f - m.leftLeg.xRot) * w;
					}
					case 3 -> {                                           // cheer: arms up in a V
						float wig = (float) Math.sin(time * 10f) * 0.12f;
						m.rightArm.xRot += (0f - m.rightArm.xRot) * w;
						m.leftArm.xRot += (0f - m.leftArm.xRot) * w;
						m.rightArm.zRot += (2.6f + wig - m.rightArm.zRot) * w;
						m.leftArm.zRot += (-2.6f - wig - m.leftArm.zRot) * w;
						hop = Math.abs((float) Math.sin(ph)) * 2f * w;
					}
					case 5 -> {                                           // point
						m.rightArm.xRot += (-1.55f - m.rightArm.xRot) * w;
						m.rightArm.zRot += (0.05f - m.rightArm.zRot) * w;
					}
					case 6 -> {                                           // bow
						m.body.xRot += (0.65f - m.body.xRot) * w;
						m.head.xRot += (0.35f - m.head.xRot) * w;
						m.rightArm.xRot += (0.5f - m.rightArm.xRot) * w;
						m.leftArm.xRot += (0.5f - m.leftArm.xRot) * w;
					}
					case 7 -> {                                           // flex
						float pump = (float) Math.sin(time * 8f) * 0.1f;
						m.rightArm.xRot += (-0.4f - m.rightArm.xRot) * w;
						m.leftArm.xRot += (-0.4f - m.leftArm.xRot) * w;
						m.rightArm.zRot += (1.25f + pump - m.rightArm.zRot) * w;
						m.leftArm.zRot += (-1.25f - pump - m.leftArm.zRot) * w;
					}
					default -> { /* spin is the turn itself */ }
				}
			}
		}

		// walking in: starts small and far (higher up the screen), then steps toward you
		float grow = walkingIn ? 0.55f + 0.45f * e : 1f;
		float bob = Math.abs((float) Math.sin(walkPhase)) * 4f * walk;
		float drop = 0f;
		float h = height * grow;
		float w = h * 0.8f;
		int x0 = Math.round(cx - w / 2f), x1 = Math.round(cx + w / 2f);
		int y1 = Math.round(feetY + drop - bob - lift * 6f - hop), y0 = Math.round(y1 - h);

		float yaw = walkingIn ? REST_YAW * e : REST_YAW + spin.value;
		if (walkingIn) yaw += spin.value;
		yaw -= lookX * 16f * (1f - facing) * (1f - walk);
		yaw += heading * walk;               // the whole body turns a little toward your cursor
		yaw += (float) Math.sin(time * 0.45f) * 7f * (1f - walk) * (walkingIn ? 0f : 1f);   // shifts its weight
		// the skin is drawn outside the matrix stack, so apply the screen's scale and offset ourselves
		float ms = g.pose().m00(), ox = g.pose().m20(), oy = g.pose().m21();
		if (m == capeWide || m == capeSlim) {
			m.body.getChild("cape").xRot = -(0.12f + 0.5f * walk + 0.02f * breathe);
		}
		g.submitSkinRenderState(m, texture, 0.97f * h * ms / 2.125f, -4f - lookY * 3f * (1f - facing), yaw, -1.0625f,
			Math.round(x0 * ms + ox), Math.round(y0 * ms + oy), Math.round(x1 * ms + ox), Math.round(y1 * ms + oy));
		return new int[] {x0, y0, x1, y1};
	}

	/** The preview texture changes under the same name, so the sheet has to be rebuilt. */
	static void forgetSheet() { sheetKey = ""; }

	/** The pixels behind a texture: downloaded skins are kept in memory, the default ones are in the game files. */
	private static NativeImage copy(Identifier id) {
		AbstractTexture t = Minecraft.getInstance().getTextureManager().getTexture(id);
		if (t instanceof DynamicTexture d && d.getPixels() != null) {
			NativeImage src = d.getPixels();
			NativeImage out = new NativeImage(src.getWidth(), src.getHeight(), true);
			out.copyFrom(src);
			return out;
		}
		try (var in = Minecraft.getInstance().getResourceManager().getResourceOrThrow(id).open()) { return NativeImage.read(in); }
		catch (Exception e) { return null; }
	}

	private static PlayerModel capeModel(boolean thin) {
		MeshDefinition mesh = PlayerModel.createMesh(CubeDeformation.NONE, thin);
		mesh.getRoot().getChild("body").addOrReplaceChild("cape", CubeListBuilder.create().texOffs(0, 64).addBox(-5f, 0f, -1f, 10f, 16f, 1f),
			PartPose.offsetAndRotation(0f, 0f, 2f, 0f, (float) Math.PI, 0f));
		return new PlayerModel(LayerDefinition.create(mesh, 64, 96).bakeRoot(), thin);
	}

	/** Builds the combined sheet once per skin and cape. False if either picture cannot be read yet. */
	private static boolean sheet(Identifier body, Identifier cape) {
		String key = body + "+" + cape;
		if (key.equals(sheetKey)) return true;
		NativeImage a = copy(body), b = copy(cape);
		if (a == null || b == null) {
			if (a != null) a.close();
			if (b != null) b.close();
			return false;
		}
		int sa = Math.max(1, a.getWidth() / 64), sb = Math.max(1, b.getWidth() / 64);
		NativeImage out = new NativeImage(64, 96, true);
		for (int y = 0; y < Math.min(64, a.getHeight() / sa); y++) for (int x = 0; x < 64; x++) out.setPixel(x, y, a.getPixel(x * sa, y * sa));
		for (int y = 0; y < Math.min(32, b.getHeight() / sb); y++) for (int x = 0; x < 64; x++) out.setPixel(x, 64 + y, b.getPixel(x * sb, y * sb));
		a.close();
		b.close();
		DynamicTexture combined = new DynamicTexture(() -> "StringClient skin and cape", out);
		Minecraft.getInstance().getTextureManager().register(SHEET, combined);
		combined.upload();
		if (capeWide == null) { capeWide = capeModel(false); capeSlim = capeModel(true); }
		sheetKey = key;
		return true;
	}
}
