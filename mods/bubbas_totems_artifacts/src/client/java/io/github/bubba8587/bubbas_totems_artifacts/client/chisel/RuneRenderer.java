// dte:C6,B16
package io.github.bubba8587.bubbas_totems_artifacts.client.chisel;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import io.github.bubba8587.bubbas_totems_artifacts.BubbasTotemsArtifacts;
import io.github.bubba8587.bubbas_totems_artifacts.chisel.ChiselTuning;
import io.github.bubba8587.bubbas_totems_artifacts.chisel.Runes;
import io.github.bubba8587.bubbas_totems_artifacts.registry.ModAttachments;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;

/**
 * Draws chiselled runes on their faces: each rune pixel is the block's own texel multiplied over itself, slightly darkened, and
 * brighter and glowing when lit (specs/totems-artifacts/chisel.md).
 */
public final class RuneRenderer {
	/** Vanilla's enchanting-table alphabet (the alt font): letters a to z are runes 0 to 25. */
	public static final Identifier FONT = Identifier.withDefaultNamespace("textures/font/ascii_sga.png");
	/** Each letter's width in pixels in its 8 x 8 cell (vanilla's ascii_sga.png); every letter is 7 tall. */
	private static final int[] WIDTH = { 5, 5, 2, 5, 5, 5, 3, 5, 1, 1, 5, 3, 5, 4, 4, 3, 5, 4, 2, 5, 5, 5, 5, 5, 3, 5 };
	private static final int TALL = 7;
	/** The carving: vanilla's block-crack blend (2 x source x block) over the block atlas, so a texel multiplies its own block. */
	private static final RenderType CARVE = RenderTypes.crumbling(TextureAtlas.LOCATION_BLOCKS);
	/** A lit rune's glow: vanilla's charged-creeper aura pipeline (additive, emissive), not scrolling, on the block's own texels. */
	private static final RenderType GLOW = RenderTypes.energySwirl(TextureAtlas.LOCATION_BLOCKS, 0.0F, 0.0F);
	/** Corners of a pixel: bottom-left, bottom-right, top-right, top-left (counter-clockwise seen from outside). */
	private static final int[][] CORNERS = { { 0, 0 }, { 1, 0 }, { 1, 1 }, { 0, 1 } };
	/** How lit each carving is now (0..1), easing toward lit or out; keyed by position and face. */
	private static final Map<Long, Float> LIT = new HashMap<>();
	/** Each letter's set pixels (x, y from the top), read from vanilla's font texture. */
	private static boolean[][][] glyphs;
	private static long lastFrame;

	/** One rune pixel to draw: its four corners (camera-relative) and block-atlas UVs, and its tint. */
	private record Texel(float[] xyz, float[] uv, int tint) {
	}

	/** One carving to draw: its texels, normal, and carve and glow shades (0..255). */
	private record Decal(List<Texel> texels, Direction face, int shade, int glow) {
	}

	private RuneRenderer() {
	}

	public static void initialize() {
		LevelRenderEvents.COLLECT_SUBMITS.register(context -> {
			ClientLevel level = Minecraft.getInstance().level;
			if (level == null) {
				return;
			}
			Vec3 cam = context.levelState().cameraRenderState.pos;
			long now = System.nanoTime();
			float step = lastFrame == 0 ? 1.0F : Math.min(1.0F, (now - lastFrame) / 1.0e9F / ChiselTuning.LIGHT_SECONDS);
			lastFrame = now;
			List<Decal> decals = collect(level, cam, step);
			if (decals.isEmpty()) {
				return;
			}
			PoseStack poseStack = context.poseStack();
			context.submitNodeCollector().submitCustomGeometry(poseStack, CARVE, (pose, buffer) -> {
				for (Decal d : decals) {
					quads(buffer, pose, d, d.shade());
				}
			});
			context.submitNodeCollector().submitCustomGeometry(poseStack, GLOW, (pose, buffer) -> {
				for (Decal d : decals) {
					if (d.glow() > 0) {
						quads(buffer, pose, d, d.glow());
					}
				}
			});
		});
	}

	private static List<Decal> collect(ClientLevel level, Vec3 cam, float step) {
		List<Decal> out = new ArrayList<>();
		Map<Long, Float> seen = new HashMap<>();
		int reach = (int) Math.ceil(ChiselTuning.DRAW_RANGE / 16.0);
		int ccx = BlockPos.containing(cam).getX() >> 4;
		int ccz = BlockPos.containing(cam).getZ() >> 4;
		double max = ChiselTuning.DRAW_RANGE * ChiselTuning.DRAW_RANGE;
		for (int cx = ccx - reach; cx <= ccx + reach; cx++) {
			for (int cz = ccz - reach; cz <= ccz + reach; cz++) {
				LevelChunk chunk = level.getChunkSource().getChunk(cx, cz, false);
				List<Runes.Carving> carvings = chunk == null ? null : chunk.getAttached(ModAttachments.RUNES);
				if (carvings == null) {
					continue;
				}
				for (Runes.Carving c : carvings) {
					Decal d = decal(level, c, cam, max, step, seen);
					if (d != null) {
						out.add(d);
					}
				}
			}
		}
		LIT.clear();
		LIT.putAll(seen);
		return out;
	}

	/** How lit a carving is this frame: eased toward 1 while its panel is solved or its block is powered, toward 0 otherwise. */
	private static float lit(ClientLevel level, Runes.Carving c, float step, Map<Long, Float> seen) {
		long key = c.pos().asLong() * 6 + c.face().ordinal();
		float target = c.lit() || level.hasNeighborSignal(c.pos()) ? 1.0F : 0.0F;
		float was = LIT.getOrDefault(key, target);
		float now = was < target ? Math.min(target, was + step) : Math.max(target, was - step);
		if (now > 0.0F) {
			seen.put(key, now);
		}
		return now;
	}

	private static Decal decal(ClientLevel level, Runes.Carving c, Vec3 cam, double maxSq, float step, Map<Long, Float> seen) {
		BlockPos pos = c.pos();
		Direction face = c.face();
		BlockState state = level.getBlockState(pos);
		if (state.isAir() || c.rune() >= ChiselTuning.RUNES || level.getBlockState(pos.relative(face)).isSolidRender()) {
			return null;
		}
		if (cam.distanceToSqr(Vec3.atCenterOf(pos)) > maxSq) {
			return null;
		}
		boolean[][] glyph = glyph(c.rune());
		List<BakedQuad> quads = glyph == null ? List.of() : faceQuads(state, pos, face);
		if (quads.isEmpty()) {
			return null;
		}
		VoxelShape shape = state.getShape(level, pos);
		AABB box = shape.isEmpty() ? new AABB(0, 0, 0, 1, 1, 1) : shape.bounds();
		Direction.Axis axis = face.getAxis();
		Vector3f r = right(face);
		Vector3f u = up(face);
		Direction.Axis across = axisOf(r);
		float p = ChiselTuning.RUNE_PIXEL;
		float wide = WIDTH[c.rune()] * p;
		float tall = TALL * p;
		float[] corner = new float[3];
		for (Direction.Axis a : Direction.Axis.values()) {
			if (a == axis) {
				corner[a.ordinal()] = (float) (face.getAxisDirection() == Direction.AxisDirection.POSITIVE
						? box.max(axis) + ChiselTuning.FACE_OFFSET : box.min(axis) - ChiselTuning.FACE_OFFSET);
				continue;
			}
			double size = a == across ? wide : tall;
			double low = snap((box.min(a) + box.max(a)) / 2.0 - size / 2.0);
			// Bottom-left as seen from outside: the low end along +right / +up, the high end where they point negative.
			float sign = a == across ? r.get(a.ordinal()) : u.get(a.ordinal());
			corner[a.ordinal()] = (float) (sign > 0 ? low : low + size);
		}
		float ox = (float) (pos.getX() - cam.x);
		float oy = (float) (pos.getY() - cam.y);
		float oz = (float) (pos.getZ() - cam.z);
		List<Texel> texels = new ArrayList<>();
		for (int gy = 0; gy < TALL; gy++) {
			for (int gx = 0; gx < WIDTH[c.rune()]; gx++) {
				if (!glyph[gx][gy]) {
					continue;
				}
				float row = TALL - gy - 1;
				float[] mid = at(corner, r, u, (gx + 0.5F) * p, (row + 0.5F) * p);
				BakedQuad quad = null;
				for (BakedQuad q : quads) {
					if (covers(q, axis, mid)) {
						quad = q;
						break;
					}
				}
				if (quad == null) {
					continue;
				}
				float[] xyz = new float[12];
				float[] uv = new float[8];
				for (int k = 0; k < 4; k++) {
					float[] v = at(corner, r, u, (gx + CORNERS[k][0]) * p, (row + CORNERS[k][1]) * p);
					xyz[k * 3] = ox + v[0];
					xyz[k * 3 + 1] = oy + v[1];
					xyz[k * 3 + 2] = oz + v[2];
					uvAt(quad, axis, v, uv, k * 2);
				}
				texels.add(new Texel(xyz, uv, tint(level, state, pos, quad)));
			}
		}
		if (texels.isEmpty()) {
			return null;
		}
		float lit = lit(level, c, step, seen);
		return new Decal(texels, face, Math.round(ChiselTuning.shade(lit) * 255.0F), Math.round(ChiselTuning.glow(lit) * 255.0F));
	}

	/** A block-local point: the corner, a along right and b along up. */
	private static float[] at(float[] corner, Vector3f r, Vector3f u, float a, float b) {
		return new float[] { corner[0] + r.x * a + u.x * b, corner[1] + r.y * a + u.y * b, corner[2] + r.z * a + u.z * b };
	}

	/** The block model's quads facing this way, as the chunk renderer picks them (same random seed). */
	private static List<BakedQuad> faceQuads(BlockState state, BlockPos pos, Direction face) {
		RandomSource random = RandomSource.create(state.getSeed(pos));
		List<BlockStateModelPart> parts = new ArrayList<>();
		Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(state).collectParts(random, parts);
		List<BakedQuad> out = new ArrayList<>();
		for (BlockStateModelPart part : parts) {
			out.addAll(part.getQuads(face));
			for (BakedQuad q : part.getQuads(null)) {
				if (q.direction() == face) {
					out.add(q);
				}
			}
		}
		return out;
	}

	/** Whether a quad covers a block-local point, judged in the face's plane. */
	private static boolean covers(BakedQuad q, Direction.Axis axis, float[] point) {
		float min1 = Float.MAX_VALUE, max1 = -Float.MAX_VALUE, min2 = Float.MAX_VALUE, max2 = -Float.MAX_VALUE;
		for (int k = 0; k < 4; k++) {
			float[] in = inPlane(axis, q.position(k).x(), q.position(k).y(), q.position(k).z());
			min1 = Math.min(min1, in[0]);
			max1 = Math.max(max1, in[0]);
			min2 = Math.min(min2, in[1]);
			max2 = Math.max(max2, in[1]);
		}
		float[] at = inPlane(axis, point[0], point[1], point[2]);
		return at[0] >= min1 && at[0] <= max1 && at[1] >= min2 && at[1] <= max2;
	}

	/** A point's two coordinates in the plane of a face on this axis. */
	private static float[] inPlane(Direction.Axis axis, float x, float y, float z) {
		return switch (axis) {
			case X -> new float[] { z, y };
			case Y -> new float[] { x, z };
			case Z -> new float[] { x, y };
		};
	}

	/** The atlas UV the quad maps a block-local point to (its corners as an affine frame), written to out at i. */
	private static void uvAt(BakedQuad q, Direction.Axis axis, float[] point, float[] out, int i) {
		float[] p0 = inPlane(axis, q.position(0).x(), q.position(0).y(), q.position(0).z());
		float[] p1 = inPlane(axis, q.position(1).x(), q.position(1).y(), q.position(1).z());
		float[] p3 = inPlane(axis, q.position(3).x(), q.position(3).y(), q.position(3).z());
		float[] at = inPlane(axis, point[0], point[1], point[2]);
		float e1x = p1[0] - p0[0], e1y = p1[1] - p0[1];
		float e3x = p3[0] - p0[0], e3y = p3[1] - p0[1];
		float det = e1x * e3y - e1y * e3x;
		float dx = at[0] - p0[0], dy = at[1] - p0[1];
		float a = det == 0 ? 0 : (dx * e3y - dy * e3x) / det;
		float b = det == 0 ? 0 : (e1x * dy - e1y * dx) / det;
		long uv0 = q.packedUV(0), uv1 = q.packedUV(1), uv3 = q.packedUV(3);
		out[i] = UVPair.unpackU(uv0) + a * (UVPair.unpackU(uv1) - UVPair.unpackU(uv0)) + b * (UVPair.unpackU(uv3) - UVPair.unpackU(uv0));
		out[i + 1] = UVPair.unpackV(uv0) + a * (UVPair.unpackV(uv1) - UVPair.unpackV(uv0)) + b * (UVPair.unpackV(uv3) - UVPair.unpackV(uv0));
	}

	/** The quad's biome or block tint (grass, leaves), white if it has none. */
	private static int tint(ClientLevel level, BlockState state, BlockPos pos, BakedQuad quad) {
		int index = quad.materialInfo().tintIndex();
		if (index < 0) {
			return 0xFFFFFF;
		}
		BlockTintSource source = Minecraft.getInstance().getBlockColors().getTintSource(state, index);
		return source == null ? 0xFFFFFF : source.colorInWorld(state, level, pos) & 0xFFFFFF;
	}

	/** A letter's set pixels, read once from vanilla's font texture (null if it can't be read). */
	private static boolean[][] glyph(int rune) {
		if (glyphs == null) {
			glyphs = new boolean[ChiselTuning.RUNES][][];
			try (InputStream in = Minecraft.getInstance().getResourceManager().open(FONT); NativeImage image = NativeImage.read(in)) {
				int cellSize = image.getWidth() / 16;
				for (int k = 0; k < ChiselTuning.RUNES; k++) {
					int cell = k + 1 + 16 * 4;
					boolean[][] g = new boolean[WIDTH[k]][TALL];
					for (int x = 0; x < WIDTH[k]; x++) {
						for (int y = 0; y < TALL; y++) {
							int px = (cell % 16) * cellSize + x * cellSize / 8;
							int py = (cell / 16) * cellSize + y * cellSize / 8;
							g[x][y] = (image.getPixel(px, py) >>> 24) > 0x7F;
						}
					}
					glyphs[k] = g;
				}
			} catch (Exception e) {
				BubbasTotemsArtifacts.LOGGER.error("Couldn't read the rune letters from {}", FONT, e);
			}
		}
		return glyphs[rune];
	}

	/** To the nearest pixel of the block grid, so the rune's pixels sit on the block's. */
	private static double snap(double coordinate) {
		return Math.round(coordinate / ChiselTuning.RUNE_PIXEL) * (double) ChiselTuning.RUNE_PIXEL;
	}

	private static Direction.Axis axisOf(Vector3f unit) {
		return unit.x != 0 ? Direction.Axis.X : unit.y != 0 ? Direction.Axis.Y : Direction.Axis.Z;
	}

	/** Right, as seen looking at the face from outside. */
	private static Vector3f right(Direction face) {
		return switch (face) {
			case NORTH -> new Vector3f(-1, 0, 0);
			case SOUTH, UP -> new Vector3f(1, 0, 0);
			case WEST -> new Vector3f(0, 0, 1);
			case EAST -> new Vector3f(0, 0, -1);
			case DOWN -> new Vector3f(-1, 0, 0);
		};
	}

	/** Up, as seen looking at the face from outside (north for the top and bottom). */
	private static Vector3f up(Direction face) {
		return face.getAxis() == Direction.Axis.Y ? new Vector3f(0, 0, -1) : new Vector3f(0, 1, 0);
	}

	/** Every texel of a decal, its colour the tint times the shade. */
	private static void quads(VertexConsumer buffer, PoseStack.Pose pose, Decal d, int shade) {
		Vector3fc n = d.face().getUnitVec3f();
		for (Texel t : d.texels()) {
			int red = ((t.tint() >> 16) & 0xFF) * shade / 255;
			int green = ((t.tint() >> 8) & 0xFF) * shade / 255;
			int blue = (t.tint() & 0xFF) * shade / 255;
			for (int k = 0; k < 4; k++) {
				buffer.addVertex(pose, t.xyz()[k * 3], t.xyz()[k * 3 + 1], t.xyz()[k * 3 + 2])
						.setColor(red, green, blue, 255)
						.setUv(t.uv()[k * 2], t.uv()[k * 2 + 1])
						.setOverlay(OverlayTexture.NO_OVERLAY)
						.setLight(LightCoordsUtil.FULL_BRIGHT)
						.setNormal(pose, n.x(), n.y(), n.z());
			}
		}
	}
}
