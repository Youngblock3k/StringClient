package com.stringclient.core.cape;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.stringclient.core.ui.Prefs;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.item.Items;

import java.util.HashMap;
import java.util.Map;

/** The String Client cape, and Cloth Capes: every nearby player's cape moves like fabric. */
public final class CapeCloth {
	private CapeCloth() {}

	private static final Identifier NIGHT = Identifier.fromNamespaceAndPath("stringclient-core", "cape/night_thread");
	private static final ClientAsset.Texture CAPE = new ClientAsset.ResourceTexture(NIGHT,
		Identifier.fromNamespaceAndPath("stringclient-core", "textures/cape/night_thread.png"));
	private static final Map<Integer, Cloth> CLOTHS = new HashMap<>();
	private static final float MODEL = 0.9375f;

	/** Puts the String Client cape and elytra on your own player. Only your game draws it. */
	public static void dress(int id, AvatarRenderState state) {
		Minecraft mc = Minecraft.getInstance();
		if (!Prefs.stringCape() || mc.player == null || id != mc.player.getId() || state.skin == null) return;
		PlayerSkin s = state.skin;
		state.skin = new PlayerSkin(s.body(), CAPE, CAPE, s.model(), s.secure());
		state.showCape = true;
	}

	public static void tick(Minecraft mc) {
		if (!Prefs.clothCapes() || mc.level == null || mc.player == null) {
			CLOTHS.clear();
			return;
		}
		if (mc.isPaused()) return;
		Map<Integer, Cloth> seen = new HashMap<>();
		for (AbstractClientPlayer p : mc.level.players()) {
			if (p.distanceToSqr(mc.player) > 32 * 32) continue;
			Cloth cloth = CLOTHS.getOrDefault(p.getId(), new Cloth());
			boolean crouch = p.getPose() == Pose.CROUCHING;
			cloth.tick(p.getX(), p.getY() + (crouch ? 1.095 : 1.407), p.getZ(), p.yBodyRot, crouch);
			seen.put(p.getId(), cloth);
		}
		CLOTHS.clear();
		CLOTHS.putAll(seen);
	}

	/** Draws the cloth in place of the game's flat cape. False leaves the game to draw its own. */
	public static boolean draw(PoseStack pose, SubmitNodeCollector out, int light, AvatarRenderState state) {
		if (!Prefs.clothCapes()) return false;
		Cloth cloth = CLOTHS.get(state.id);
		if (cloth == null || state.isInvisible || !state.showCape || state.skin.cape() == null) return false;
		if (state.chestEquipment.is(Items.ELYTRA)) return false;
		if (state.isFallFlying || state.swimAmount > 0 || (state.pose != Pose.STANDING && state.pose != Pose.CROUCHING)) return false;

		float partial = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(true);
		boolean armour = !state.chestEquipment.isEmpty();
		pose.pushPose();
		if (state.isCrouching) pose.translate(0f, 3.2f / 16f, 0f);
		if (armour) pose.translate(0f, -0.053f, 0.06875f);
		float[] outer = points(cloth, partial, 0.055f), inner = points(cloth, partial, 0f);
		out.submitCustomGeometry(pose, RenderTypes.entityCutoutNoCull(state.skin.cape().texturePath()), (matrix, v) -> {
			for (int r = 0; r < Cloth.ROWS - 1; r++) {
				float v0 = 1 + 16f * r / (Cloth.ROWS - 1), v1 = 1 + 16f * (r + 1) / (Cloth.ROWS - 1);
				for (int c = 0; c < Cloth.COLS - 1; c++) {
					int tl = r * Cloth.COLS + c, tr = tl + 1, bl = tl + Cloth.COLS, br = bl + 1;
					float a = 10f * c / (Cloth.COLS - 1), b = 10f * (c + 1) / (Cloth.COLS - 1);
					// the side people see, then the lining
					quad(matrix, v, light, outer, 1, tl, bl, br, tr, 1 + a, 1 + b, v0, v1);
					quad(matrix, v, light, inner, -1, tr, br, bl, tl, 22 - b, 22 - a, v0, v1);
				}
				int left = r * Cloth.COLS, right = left + Cloth.COLS - 1;
				edge(matrix, v, light, outer, inner, left, left + Cloth.COLS, 0.5f, v0, v1);
				edge(matrix, v, light, inner, outer, right, right + Cloth.COLS, 11.5f, v0, v1);
			}
		});
		pose.popPose();
		return true;
	}

	/** The cloth in model space, {@code lift} blocks further from the back. */
	private static float[] points(Cloth cloth, float partial, float lift) {
		float[] out = new float[cloth.now.length];
		for (int i = 0; i < out.length; i += 3) {
			float right = cloth.before[i] + (cloth.now[i] - cloth.before[i]) * partial;
			float down = cloth.before[i + 1] + (cloth.now[i + 1] - cloth.before[i + 1]) * partial;
			float back = cloth.before[i + 2] + (cloth.now[i + 2] - cloth.before[i + 2]) * partial;
			out[i] = -right / MODEL;
			out[i + 1] = down / MODEL;
			out[i + 2] = back / MODEL + lift;
		}
		return out;
	}

	private static void quad(PoseStack.Pose m, VertexConsumer v, int light, float[] p, int facing, int a, int b, int c, int d, float u0, float u1, float v0, float v1) {
		float ax = p[c * 3] - p[a * 3], ay = p[c * 3 + 1] - p[a * 3 + 1], az = p[c * 3 + 2] - p[a * 3 + 2];
		float bx = p[b * 3] - p[d * 3], by = p[b * 3 + 1] - p[d * 3 + 1], bz = p[b * 3 + 2] - p[d * 3 + 2];
		float nx = ay * bz - az * by, ny = az * bx - ax * bz, nz = ax * by - ay * bx;
		float length = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
		if (length < 1e-9f) return;
		if (nz * facing < 0) length = -length;
		nx /= length; ny /= length; nz /= length;
		boolean outside = facing > 0;
		float left = outside ? u0 : u1, right = outside ? u1 : u0;
		vertex(m, v, light, p, a, left, v0, nx, ny, nz);
		vertex(m, v, light, p, b, left, v1, nx, ny, nz);
		vertex(m, v, light, p, c, right, v1, nx, ny, nz);
		vertex(m, v, light, p, d, right, v0, nx, ny, nz);
	}

	private static void edge(PoseStack.Pose m, VertexConsumer v, int light, float[] from, float[] to, int top, int bottom, float u, float v0, float v1) {
		float nx = u < 1 ? 1 : -1;
		vertex(m, v, light, from, top, u, v0, nx, 0, 0);
		vertex(m, v, light, from, bottom, u, v1, nx, 0, 0);
		vertex(m, v, light, to, bottom, u, v1, nx, 0, 0);
		vertex(m, v, light, to, top, u, v0, nx, 0, 0);
	}

	private static void vertex(PoseStack.Pose m, VertexConsumer v, int light, float[] p, int i, float u, float t, float nx, float ny, float nz) {
		v.addVertex(m, p[i * 3], p[i * 3 + 1], p[i * 3 + 2]).setColor(-1).setUv(u / 64f, t / 32f)
			.setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(m, nx, ny, nz);
	}
}
