// dte:C6,B16
package io.github.bubba8587.bubbas_totems_artifacts.client.chisel;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Vector3f;

import io.github.bubba8587.bubbas_totems_artifacts.BubbasTotemsArtifacts;
import io.github.bubba8587.bubbas_totems_artifacts.chisel.ChiselTuning;
import io.github.bubba8587.bubbas_totems_artifacts.chisel.RuneGroove;
import io.github.bubba8587.bubbas_totems_artifacts.chisel.RuneShade;
import io.github.bubba8587.bubbas_totems_artifacts.chisel.Runes;
import io.github.bubba8587.bubbas_totems_artifacts.registry.ModAttachments;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.BeginningTuning;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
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

/** Draws chiselled runes: carved, the block's own texture multiplied over it; lit, a glowing white layer (specs/totems-artifacts/chisel.md). */
public final class RuneRenderer {
	/** Vanilla's enchanting-table alphabet (the alt font): letters a to z are runes 0 to 25; its letters are white. */
	public static final Identifier FONT = Identifier.withDefaultNamespace("textures/font/ascii_sga.png");
	/** Each letter's width in pixels in its 8 x 8 cell (vanilla's ascii_sga.png); every letter is 7 tall. */
	private static final int[] WIDTH = { 5, 5, 2, 5, 5, 5, 3, 5, 1, 1, 5, 3, 5, 4, 4, 3, 5, 4, 2, 5, 5, 5, 5, 5, 3, 5 };
	private static final int TALL = 7;
	private static final float FONT_SIZE = 128.0F;
	/** The carving: vanilla's block-crack blend (block x 2 x vertex colour), unlit, so the vertex colour is half the multiplier. */
	private static final RenderType CARVE = RenderTypes.crumbling(FONT);
	/** A lit rune's white: vanilla's eyes glow (emissive, normal blend); the vertex alpha is how much white lies over the block. */
	private static final RenderType GLOW = RenderTypes.eyes(FONT);
	/** Corners of a pixel: bottom-left, bottom-right, top-right, top-left (counter-clockwise seen from outside). */
	private static final int[][] CORNERS = { { 0, 0 }, { 1, 0 }, { 1, 1 }, { 0, 1 } };
	/** Each block texture's first frame and average colour, read once per loaded texture. */
	private static final Map<SpriteContents, Texture> TEXTURES = new WeakHashMap<>();
	/** Key for per-face lit easing without truncating BlockPos bits. */
	private record LitKey(BlockPos pos, Direction face) {
	}

	/** How lit each carving is now (0..1), easing toward lit or out; keyed by position and face. */
	private static final Map<LitKey, Float> LIT = new HashMap<>();
	/** Each letter's set pixels (x, y from the top), read from vanilla's font texture. */
	private static boolean[][][] glyphs;
	private static long lastFrame;

	/** A block texture's first frame (ARGB) and average colour (sRGB, averaged in linear light). */
	private record Texture(int width, int height, int[] argb, float[] average) {
	}

	/** One rune pixel: corners (camera-relative), its font UVs, its carve colour and its glow colour with alpha (0..255 per channel). */
	private record Pixel(float[] xyz, float u0, float v0, float u1, float v1, int[] carve, int[] glow) {
	}

	private RuneRenderer() {
	}

	public static void initialize() {
		net.fabricmc.fabric.api.resource.v1.ResourceLoader.get(net.minecraft.server.packs.PackType.CLIENT_RESOURCES).registerReloadListener(
				io.github.bubba8587.bubbas_totems_artifacts.BubbasTotemsArtifacts.id("rune_glyphs"),
				(net.minecraft.server.packs.resources.ResourceManagerReloadListener) rm -> {
					glyphs = null;
					TEXTURES.clear();
				});
		LevelRenderEvents.COLLECT_SUBMITS.register(context -> {
			ClientLevel level = Minecraft.getInstance().level;
			if (level == null) {
				return;
			}
			Vec3 cam = context.levelState().cameraRenderState.pos;
			long now = System.nanoTime();
			float step = lastFrame == 0 ? 1.0F : Math.min(1.0F, (now - lastFrame) / 1.0e9F / ChiselTuning.LIGHT_SECONDS);
			lastFrame = now;
			List<Pixel> pixels = collect(level, cam, step);
			if (pixels.isEmpty()) {
				return;
			}
			PoseStack poseStack = context.poseStack();
			context.submitNodeCollector().submitCustomGeometry(poseStack, CARVE, (pose, buffer) -> {
				for (Pixel p : pixels) {
					if (p.carve() != null) {
						quad(buffer, pose, p, p.carve(), 255);
					}
				}
			});
			// After the carving (order 1): a lit rune's white core and soft 1-pixel halo over the block.
			context.submitNodeCollector().order(1).submitCustomGeometry(poseStack, GLOW, (pose, buffer) -> {
				for (Pixel p : pixels) {
					if (p.glow()[3] > 0) {
						quad(buffer, pose, p, p.glow(), p.glow()[3]);
					}
				}
			});
		});
	}

	private static List<Pixel> collect(ClientLevel level, Vec3 cam, float step) {
		List<Pixel> out = new ArrayList<>();
		Map<LitKey, Float> seen = new HashMap<>();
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
					decal(level, c, cam, max, step, seen, out);
				}
			}
		}
		LIT.clear();
		LIT.putAll(seen);
		return out;
	}

	/**
	 * How lit a carving is this frame: eased toward 1 while its panel is solved or its block is powered, toward how near the
	 * viewer is for a weathered gate's rune, toward 0 otherwise.
	 */
	private static float lit(ClientLevel level, Runes.Carving c, double distance, float step, Map<LitKey, Float> seen) {
		LitKey key = new LitKey(c.pos(), c.face());
		float target = c.lit() || level.hasNeighborSignal(c.pos())
				|| BeginningTuning.isBeginning(level) ? 1.0F : c.glowsNear() ? ChiselTuning.gateGlow(distance) : 0.0F;
		float was = LIT.getOrDefault(key, target);
		float now = was < target ? Math.min(target, was + step) : Math.max(target, was - step);
		if (now > 0.0F) {
			seen.put(key, now);
		}
		return now;
	}

	/** Adds one carving's pixels to out. */
	private static void decal(ClientLevel level, Runes.Carving c, Vec3 cam, double maxSq, float step, Map<LitKey, Float> seen, List<Pixel> out) {
		BlockPos pos = c.pos();
		Direction face = c.face();
		BlockState state = level.getBlockState(pos);
		if (!Runes.carvable(level, pos, state) || c.rune() < 0 || c.rune() >= ChiselTuning.RUNES || level.getBlockState(pos.relative(face)).isSolidRender()) {
			return;
		}
		double distSq = cam.distanceToSqr(Vec3.atCenterOf(pos));
		boolean[][] glyph = distSq > maxSq ? null : glyph(c.rune());
		List<BakedQuad> quads = glyph == null ? List.of() : faceQuads(state, pos, face);
		if (quads.isEmpty()) {
			return;
		}
		VoxelShape shape = state.getShape(level, pos);
		AABB box = shape.isEmpty() ? new AABB(0, 0, 0, 1, 1, 1) : shape.bounds();
		Direction.Axis axis = face.getAxis();
		Vector3f r = right(face);
		Vector3f u = up(face);
		Direction.Axis across = axisOf(r);
		float p = ChiselTuning.RUNE_PIXEL;
		int wide = WIDTH[c.rune()];
		float[] corner = new float[3];
		for (Direction.Axis a : Direction.Axis.values()) {
			if (a == axis) {
				corner[a.ordinal()] = (float) (face.getAxisDirection() == Direction.AxisDirection.POSITIVE
						? box.max(axis) + ChiselTuning.FACE_OFFSET : box.min(axis) - ChiselTuning.FACE_OFFSET);
				continue;
			}
			double size = (a == across ? wide : TALL) * p;
			double low = snap((box.min(a) + box.max(a)) / 2.0 - size / 2.0);
			// Bottom-left as seen from outside: the low end where right or up points positive, the high end where negative.
			float sign = a == across ? r.get(a.ordinal()) : u.get(a.ordinal());
			corner[a.ordinal()] = (float) (sign > 0 ? low : low + size);
		}
		float strength = ChiselTuning.strength(Math.sqrt(distSq));
		float lit = lit(level, c, Math.sqrt(distSq), step, seen);
		float litOpacity = (float) (BeginningTuning.isBeginning(level)
				? ChiselTuning.BEGINNING_LIT_OPACITY : ChiselTuning.LIT_OPACITY);
		float ox = (float) (pos.getX() - cam.x);
		float oy = (float) (pos.getY() - cam.y);
		float oz = (float) (pos.getZ() - cam.z);
		int cell = c.rune() + 1;
		boolean[][] lip = RuneGroove.lip(glyph);
		int minG = lit > 0.0F ? -1 : 0;
		for (int gy = minG; gy <= TALL; gy++) {
			for (int gx = minG; gx <= wide; gx++) {
				boolean cut = RuneGroove.cut(glyph, gx, gy);
				boolean isLip = gx >= 0 && gy >= 0 && lip[gx][gy];
				double halo = lit > 0.0F ? RuneGroove.haloOpacity(glyph, gx, gy) : 0.0;
				if (!cut && !isLip && halo <= 0.0) {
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
				int[] carve = null;
				int[] glow = new int[4];
				// The font texel drawn through: the pixel's own, or an adjacent cut pixel's (the font is clear off the glyph).
				int fx = gx;
				int fy = gy;
				if (cut) {
					carve = new int[3];
					TextureAtlasSprite sprite = quad.materialInfo().sprite();
					Texture texture = texture(sprite.contents());
					int tint = tint(level, state, pos, quad);
					float[] texel = tinted(texel(texture, sprite, quad, axis, mid), tint);
					float[] multiplier = RuneShade.multiplier(texel);
					for (int i = 0; i < 3; i++) {
						float multiply = multiplier[i] + (1.0F - multiplier[i]) * lit;
						multiply = 1.0F + (multiply - 1.0F) * strength;
						carve[i] = Math.clamp(Math.round(multiply * 127.5F), 0, 255);
						glow[i] = 255;
					}
					glow[3] = Math.clamp(Math.round(litOpacity * lit * strength * 255.0F), 0, 255);
				} else {
					if (isLip) {
						carve = new int[3];
						float multiply = 1.0F + (float) ChiselTuning.LIP * (1.0F - lit) * strength;
						Arrays.fill(carve, Math.clamp(Math.round(multiply * 127.5F), 0, 255));
					}
					if (halo > 0.0) {
						glow[0] = 255;
						glow[1] = 255;
						glow[2] = 255;
						glow[3] = Math.clamp(Math.round((float) halo * lit * strength * 255.0F), 0, 255);
					}
					int[] src = adjacentCut(glyph, gx, gy);
					fx = src[0];
					fy = src[1];
				}
				float[] xyz = new float[12];
				for (int k = 0; k < 4; k++) {
					float[] v = at(corner, r, u, (gx + CORNERS[k][0]) * p, (row + CORNERS[k][1]) * p);
					xyz[k * 3] = ox + v[0];
					xyz[k * 3 + 1] = oy + v[1];
					xyz[k * 3 + 2] = oz + v[2];
				}
				float fu = ((cell % 16) * 8 + fx) / FONT_SIZE;
				float fv = ((4 + cell / 16) * 8 + fy) / FONT_SIZE;
				out.add(new Pixel(xyz, fu, fv, fu + 1 / FONT_SIZE, fv + 1 / FONT_SIZE, carve, glow));
			}
		}
	}

	private static float[] tinted(float[] colour, int tint) {
		return new float[] { colour[0] * ((tint >> 16) & 0xFF) / 255.0F, colour[1] * ((tint >> 8) & 0xFF) / 255.0F, colour[2] * (tint & 0xFF) / 255.0F };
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

	/** A point's two coordinates in the plane of a face on this axis. */
	private static float[] inPlane(Direction.Axis axis, float x, float y, float z) {
		return switch (axis) {
			case X -> new float[] { z, y };
			case Y -> new float[] { x, z };
			case Z -> new float[] { x, y };
		};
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

	/** The texture's colour under a block-local point: the quad's corners map it to atlas UV, the sprite's bounds to its pixel. */
	private static float[] texel(Texture texture, TextureAtlasSprite sprite, BakedQuad q, Direction.Axis axis, float[] point) {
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
		float uu = UVPair.unpackU(uv0) + a * (UVPair.unpackU(uv1) - UVPair.unpackU(uv0)) + b * (UVPair.unpackU(uv3) - UVPair.unpackU(uv0));
		float vv = UVPair.unpackV(uv0) + a * (UVPair.unpackV(uv1) - UVPair.unpackV(uv0)) + b * (UVPair.unpackV(uv3) - UVPair.unpackV(uv0));
		int x = Math.clamp((int) ((uu - sprite.getU0()) / (sprite.getU1() - sprite.getU0()) * texture.width()), 0, texture.width() - 1);
		int y = Math.clamp((int) ((vv - sprite.getV0()) / (sprite.getV1() - sprite.getV0()) * texture.height()), 0, texture.height() - 1);
		int argb = texture.argb()[y * texture.width() + x];
		if ((argb >>> 24) < 128) {
			return texture.average();
		}
		return new float[] { ((argb >> 16) & 0xFF) / 255.0F, ((argb >> 8) & 0xFF) / 255.0F, (argb & 0xFF) / 255.0F };
	}

	/** A block texture's first frame and average colour (opaque pixels, averaged in linear light); flat grey if it can't be read. */
	private static Texture texture(SpriteContents sprite) {
		return TEXTURES.computeIfAbsent(sprite, s -> {
			Identifier name = s.name();
			Identifier file = Identifier.fromNamespaceAndPath(name.getNamespace(), "textures/" + name.getPath() + ".png");
			try (InputStream in = Minecraft.getInstance().getResourceManager().open(file); NativeImage image = NativeImage.read(in)) {
				int w = Math.min(s.width(), image.getWidth());
				int h = Math.min(s.height(), image.getHeight());
				int[] argb = new int[w * h];
				double[] sum = new double[3];
				int count = 0;
				for (int y = 0; y < h; y++) {
					for (int x = 0; x < w; x++) {
						int c = image.getPixel(x, y);
						argb[y * w + x] = c;
						if ((c >>> 24) < 128) {
							continue;
						}
						sum[0] += RuneShade.linear(((c >> 16) & 0xFF) / 255.0);
						sum[1] += RuneShade.linear(((c >> 8) & 0xFF) / 255.0);
						sum[2] += RuneShade.linear((c & 0xFF) / 255.0);
						count++;
					}
				}
				if (count > 0) {
					float[] average = { (float) RuneShade.encode(sum[0] / count), (float) RuneShade.encode(sum[1] / count),
							(float) RuneShade.encode(sum[2] / count) };
					return new Texture(w, h, argb, average);
				}
			} catch (Exception e) {
				BubbasTotemsArtifacts.LOGGER.warn("Couldn't read {} for its rune colour", file, e);
			}
			return new Texture(1, 1, new int[] { 0xFF808080 }, new float[] { 0.5F, 0.5F, 0.5F });
		});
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
							g[x][y] = (image.getPixel((cell % 16) * cellSize + x * cellSize / 8, (cell / 16) * cellSize + y * cellSize / 8) >>> 24) > 0x7F;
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

	private static final int[][] NEIGHBORS = {
			{ 0, -1 }, { -1, 0 }, { 1, 0 }, { 0, 1 },
			{ -1, -1 }, { 1, -1 }, { -1, 1 }, { 1, 1 }
	};

	private static int[] adjacentCut(boolean[][] glyph, int gx, int gy) {
		for (int[] d : NEIGHBORS) {
			if (RuneGroove.cut(glyph, gx + d[0], gy + d[1])) {
				return new int[] { gx + d[0], gy + d[1] };
			}
		}
		return new int[] { gx, gy };
	}

	private static void quad(VertexConsumer buffer, PoseStack.Pose pose, Pixel p, int[] rgb, int alpha) {
		float[] u = { p.u0(), p.u1(), p.u1(), p.u0() };
		float[] v = { p.v1(), p.v1(), p.v0(), p.v0() };
		for (int k = 0; k < 4; k++) {
			buffer.addVertex(pose, p.xyz()[k * 3], p.xyz()[k * 3 + 1], p.xyz()[k * 3 + 2])
					.setColor(rgb[0], rgb[1], rgb[2], alpha)
					.setUv(u[k], v[k])
					.setOverlay(OverlayTexture.NO_OVERLAY)
					.setLight(LightCoordsUtil.FULL_BRIGHT)
					.setNormal(pose, 0.0F, 1.0F, 0.0F);
		}
	}
}
