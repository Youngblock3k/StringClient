package com.stringclient.home;

import com.mojang.blaze3d.platform.NativeImage;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.BlockModelPart;
import net.minecraft.client.renderer.block.model.BlockStateModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/** Reads the blocks around you, in the direction you are facing, and saves them for the "Recent" background. */
final class LastPlace {
	private LastPlace() {}

	static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("stringclient").resolve("last-place.bin");

	static void capture(Minecraft mc) {
		ClientLevel level = mc.level;
		if (level == null || mc.player == null || !com.stringclient.core.ui.Prefs.extras()) return;
		try {
			PlaceScene.Place place = read(mc, level);
			CompletableFuture.runAsync(() -> {
				try {
					Files.createDirectories(FILE.getParent());
					Path tmp = FILE.resolveSibling("last-place.tmp");
					try (OutputStream out = Files.newOutputStream(tmp)) { PlaceScene.write(out, place); }
					Files.move(tmp, FILE, StandardCopyOption.REPLACE_EXISTING);
					Backdrop.placeStale = true;
				} catch (Exception e) { System.err.println("[StringClient] could not save where you were: " + e); }
			});
		} catch (Exception e) { System.err.println("[StringClient] could not read the blocks around you: " + e); }
	}

	private static PlaceScene.Place read(Minecraft mc, ClientLevel level) {
		BlockPos feet = BlockPos.containing(mc.player.getX(), mc.player.getY() + 0.05, mc.player.getZ());
		Direction facing = mc.player.getDirection(), right = facing.getClockWise();
		List<PlaceScene.Kind> kinds = new ArrayList<>();
		Map<String, Integer> known = new HashMap<>();
		Map<Identifier, int[]> textures = new HashMap<>();
		short[] cells = new short[PlaceScene.XN * PlaceScene.YN * PlaceScene.ZN];
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int x = PlaceScene.X0; x < PlaceScene.X0 + PlaceScene.XN; x++) {
			for (int z = 0; z < PlaceScene.ZN; z++) {
				int ahead = z - PlaceScene.STAND;
				int wx = feet.getX() + right.getStepX() * x + facing.getStepX() * ahead;
				int wz = feet.getZ() + right.getStepZ() * x + facing.getStepZ() * ahead;
				for (int y = PlaceScene.Y0; y < PlaceScene.Y0 + PlaceScene.YN; y++) {
					// keep the view of you, the calendar and the gifts clear, like a cutaway
					if (y >= 0 && x >= -5 && x <= 4 && z <= 11) continue;
					pos.set(wx, feet.getY() + y, wz);
					BlockState state = level.getBlockState(pos);
					if (state.isAir()) continue;
					cells[PlaceScene.index(x, y, z)] = (short) kind(mc, level, pos, state, kinds, known, textures);
				}
			}
		}
		// never leave you or the calendar standing on nothing
		short floor = cells[PlaceScene.index(0, -1, PlaceScene.STAND)];
		if (floor == 0) {
			BlockState state = Blocks.SMOOTH_STONE.defaultBlockState();
			floor = (short) kind(mc, level, feet, state, kinds, known, textures);
		}
		for (int x = -6; x <= 5; x++) for (int z = 4; z <= 11; z++) if (cells[PlaceScene.index(x, -1, z)] == 0) cells[PlaceScene.index(x, -1, z)] = floor;
		return new PlaceScene.Place(kinds, cells);
	}

	/** 1 + the palette index for this block, or 0 when it has nothing to show. */
	private static int kind(Minecraft mc, ClientLevel level, BlockPos pos, BlockState state, List<PlaceScene.Kind> kinds,
			Map<String, Integer> known, Map<Identifier, int[]> textures) {
		boolean liquid = state.getBlock() instanceof LiquidBlock;
		if (!liquid && state.getRenderShape() == RenderShape.INVISIBLE) return 0;
		int tint = mc.getBlockColors().getColor(state, level, pos, 0);
		String key = state + "/" + tint;
		Integer done = known.get(key);
		if (done != null) return done;
		if (kinds.size() >= 3999) return 0;

		BlockStateModel model = mc.getBlockRenderer().getBlockModel(state);
		int[] top, side;
		float[] bounds = {0, 0, 0, 1, 1, 1};
		boolean cross = false;
		if (liquid) {
			boolean lava = state.getFluidState().is(net.minecraft.tags.FluidTags.LAVA);
			int[] t = texture(mc, Identifier.withDefaultNamespace(lava ? "block/lava_still" : "block/water_still"), textures).clone();
			if (!lava) {
				int water = net.minecraft.client.renderer.BiomeColors.getAverageWaterColor(level, pos);
				for (int i = 0; i < 256; i++) t[i] = multiply(t[i], water) | 0xFF000000;
			}
			top = side = t;
			bounds[4] = 0.88f;
		} else {
			List<BlockModelPart> parts = model.collectParts(RandomSource.create(42L));
			int[] particle = texture(mc, model.particleIcon().contents().name(), textures);
			top = face(mc, level, pos, state, parts, Direction.UP, textures);
			side = face(mc, level, pos, state, parts, Direction.NORTH, textures);
			if (side == null) side = face(mc, level, pos, state, parts, null, textures);
			if (side == null) side = particle;
			if (top == null) top = particle;
			VoxelShape shape = state.getShape(level, pos);
			if (!shape.isEmpty()) {
				AABB b = shape.bounds();
				bounds = new float[] {(float) b.minX, (float) b.minY, (float) b.minZ, (float) b.maxX, (float) Math.min(1, b.maxY), (float) b.maxZ};
			}
			// plants and the like: you walk through them and their models have no outer faces
			cross = state.getCollisionShape(level, pos).isEmpty() && face(mc, level, pos, state, parts, Direction.UP, textures) == null
				&& face(mc, level, pos, state, parts, Direction.NORTH, textures) == null;
		}
		kinds.add(new PlaceScene.Kind(top, side, bounds, cross, state.getLightEmission() > 7));
		known.put(key, kinds.size());
		return kinds.size();
	}

	/** One face of a block, its layers painted over each other with their biome colours. */
	private static int[] face(Minecraft mc, ClientLevel level, BlockPos pos, BlockState state, List<BlockModelPart> parts,
			Direction side, Map<Identifier, int[]> textures) {
		int[] out = null;
		for (BlockModelPart part : parts) {
			for (BakedQuad quad : part.getQuads(side)) {
				int[] t = texture(mc, quad.sprite().contents().name(), textures);
				int colour = quad.tintIndex() >= 0 ? mc.getBlockColors().getColor(state, level, pos, quad.tintIndex()) : -1;
				if (out == null) out = new int[256];
				for (int i = 0; i < 256; i++) {
					if ((t[i] >>> 24) < 40) continue;
					out[i] = colour == -1 ? t[i] : multiply(t[i], colour);
				}
			}
		}
		return out;
	}

	private static int multiply(int c, int tint) {
		return (c & 0xFF000000) | ((c >> 16 & 255) * (tint >> 16 & 255) / 255) << 16 | ((c >> 8 & 255) * (tint >> 8 & 255) / 255) << 8 | ((c & 255) * (tint & 255) / 255);
	}

	/** A block texture's first frame, at 16x16. Resource packs are respected. */
	private static int[] texture(Minecraft mc, Identifier sprite, Map<Identifier, int[]> cache) {
		return cache.computeIfAbsent(sprite, id -> {
			int[] px = new int[256];
			try (InputStream in = mc.getResourceManager().open(Identifier.fromNamespaceAndPath(id.getNamespace(), "textures/" + id.getPath() + ".png"));
				 NativeImage img = NativeImage.read(in)) {
				for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) px[y * 16 + x] = img.getPixel(x * img.getWidth() / 16, y * img.getWidth() / 16);
			} catch (Exception e) { java.util.Arrays.fill(px, 0xFF8A8A8A); }
			return px;
		});
	}
}
