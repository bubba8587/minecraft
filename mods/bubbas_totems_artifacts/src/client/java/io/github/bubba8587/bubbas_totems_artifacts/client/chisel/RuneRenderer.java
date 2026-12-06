// dte:C6,B16
package io.github.bubba8587.bubbas_totems_artifacts.client.chisel;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import io.github.bubba8587.bubbas_totems_artifacts.BubbasTotemsArtifacts;
import io.github.bubba8587.bubbas_totems_artifacts.chisel.ChiselTuning;
import io.github.bubba8587.bubbas_totems_artifacts.chisel.RuneShade;
import io.github.bubba8587.bubbas_totems_artifacts.chisel.Runes;
import io.github.bubba8587.bubbas_totems_artifacts.registry.ModAttachments;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.SpriteContents;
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
 * Draws chiselled runes on their faces: the block multiplied by its own hue to a set lightness below it, or lit to a set lightness
 * above it (RuneShade; specs/totems-artifacts/chisel.md).
 */
public final class RuneRenderer {
	/** Vanilla's enchanting-table alphabet (the alt font): letters a to z are runes 0 to 25; its letters are white, so it is the mask. */
	public static final Identifier FONT = Identifier.withDefaultNamespace("textures/font/ascii_sga.png");
	/** Each letter's width in pixels in its 8 x 8 cell (vanilla's ascii_sga.png); every letter is 7 tall. */
	private static final int[] WIDTH = { 5, 5, 2, 5, 5, 5, 3, 5, 1, 1, 5, 3, 5, 4, 4, 3, 5, 4, 2, 5, 5, 5, 5, 5, 3, 5 };
	private static final int TALL = 7;
	private static final float FONT_SIZE = 128.0F;
	/** The carving: vanilla's block-crack blend (block x 2 x vertex colour), unlit, so the vertex colour is half the multiplier. */
	private static final RenderType CARVE = RenderTypes.crumbling(FONT);
	/** A lit rune's light: vanilla's charged-creeper aura pipeline (additive, emissive), not scrolling; the vertex colour is what it adds. */
	private static final RenderType GLOW = RenderTypes.energySwirl(FONT, 0.0F, 0.0F);
	/** Each block texture's average colour (sRGB, averaged in linear light), read once per loaded texture. */
	private static final Map<SpriteContents, float[]> AVERAGE = new WeakHashMap<>();
	/** How lit each carving is now (0..1), easing toward lit or out; keyed by position and face. */
	private static final Map<Long, Float> LIT = new HashMap<>();
	private static long lastFrame;

	/** A rune's two colours for one block colour: the carving's multiplier and the lit rune's added light. */
	private record Shade(float[] carve, float[] lit) {
	}

	private static final Map<Long, Shade> SHADES = new HashMap<>();

	/** One decal to draw: camera-relative centre, face, half sizes, rune, and its carve and glow colours (0..255 per channel). */
	private record Decal(float cx, float cy, float cz, Direction face, float halfWide, float halfTall, int rune, int[] carve, int[] glow) {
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
					quad(buffer, pose, d, d.carve());
				}
			});
			context.submitNodeCollector().submitCustomGeometry(poseStack, GLOW, (pose, buffer) -> {
				for (Decal d : decals) {
					if (d.glow()[0] + d.glow()[1] + d.glow()[2] > 0) {
						quad(buffer, pose, d, d.glow());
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
		VoxelShape shape = state.getShape(level, pos);
		AABB box = shape.isEmpty() ? new AABB(0, 0, 0, 1, 1, 1) : shape.bounds();
		Direction.Axis axis = face.getAxis();
		Direction.Axis across = axisOf(right(face));
		float wide = WIDTH[c.rune()] * ChiselTuning.RUNE_PIXEL;
		float tall = TALL * ChiselTuning.RUNE_PIXEL;
		float[] centre = new float[3];
		for (Direction.Axis a : Direction.Axis.values()) {
			if (a == axis) {
				centre[a.ordinal()] = (float) (face.getAxisDirection() == Direction.AxisDirection.POSITIVE
						? box.max(axis) + ChiselTuning.FACE_OFFSET : box.min(axis) - ChiselTuning.FACE_OFFSET);
				continue;
			}
			double size = a == across ? wide : tall;
			centre[a.ordinal()] = (float) (snap((box.min(a) + box.max(a)) / 2.0 - size / 2.0) + size / 2.0);
		}
		double distSq = cam.distanceToSqr(pos.getX() + centre[0], pos.getY() + centre[1], pos.getZ() + centre[2]);
		if (distSq > maxSq) {
			return null;
		}
		Shade shade = shade(level, state, pos, face, centre);
		if (shade == null) {
			return null;
		}
		float strength = ChiselTuning.strength(Math.sqrt(distSq));
		float lit = lit(level, c, step, seen);
		int[] carve = new int[3];
		int[] glow = new int[3];
		for (int i = 0; i < 3; i++) {
			float multiply = shade.carve()[i] + (1.0F - shade.carve()[i]) * lit;
			multiply = 1.0F + (multiply - 1.0F) * strength;
			carve[i] = Math.clamp(Math.round(multiply * 127.5F), 0, 255);
			glow[i] = Math.clamp(Math.round(shade.lit()[i] * lit * strength * 255.0F), 0, 255);
		}
		return new Decal((float) (pos.getX() + centre[0] - cam.x), (float) (pos.getY() + centre[1] - cam.y), (float) (pos.getZ() + centre[2] - cam.z),
				face, wide / 2.0F, tall / 2.0F, c.rune(), carve, glow);
	}

	/** The rune's colours on this face: from the average colour (times its tint) of the model quad under the rune's middle. */
	private static Shade shade(ClientLevel level, BlockState state, BlockPos pos, Direction face, float[] centre) {
		BakedQuad quad = null;
		for (BakedQuad q : faceQuads(state, pos, face)) {
			if (quad == null || covers(q, face.getAxis(), centre)) {
				quad = q;
			}
		}
		if (quad == null) {
			return null;
		}
		float[] average = average(quad.materialInfo().sprite().contents());
		int tint = tint(level, state, pos, quad);
		float[] colour = { average[0] * ((tint >> 16) & 0xFF) / 255.0F, average[1] * ((tint >> 8) & 0xFF) / 255.0F, average[2] * (tint & 0xFF) / 255.0F };
		long key = (long) Math.round(colour[0] * 1023) << 20 | (long) Math.round(colour[1] * 1023) << 10 | Math.round(colour[2] * 1023);
		return SHADES.computeIfAbsent(key, k -> new Shade(RuneShade.carve(colour), RuneShade.lit(colour)));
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
		int i = axis == Direction.Axis.X ? 2 : 0;
		int j = axis == Direction.Axis.Y ? 2 : 1;
		float min1 = Float.MAX_VALUE, max1 = -Float.MAX_VALUE, min2 = Float.MAX_VALUE, max2 = -Float.MAX_VALUE;
		for (int k = 0; k < 4; k++) {
			Vector3fc p = q.position(k);
			float a = i == 0 ? p.x() : p.z();
			float b = j == 1 ? p.y() : p.z();
			min1 = Math.min(min1, a);
			max1 = Math.max(max1, a);
			min2 = Math.min(min2, b);
			max2 = Math.max(max2, b);
		}
		return point[i] >= min1 && point[i] <= max1 && point[j] >= min2 && point[j] <= max2;
	}

	/** A block texture's average colour: its first frame's opaque pixels, averaged in linear light (grey if it can't be read). */
	private static float[] average(SpriteContents sprite) {
		return AVERAGE.computeIfAbsent(sprite, s -> {
			Identifier name = s.name();
			Identifier file = Identifier.fromNamespaceAndPath(name.getNamespace(), "textures/" + name.getPath() + ".png");
			try (InputStream in = Minecraft.getInstance().getResourceManager().open(file); NativeImage image = NativeImage.read(in)) {
				double[] sum = new double[3];
				int count = 0;
				int w = Math.min(s.width(), image.getWidth());
				int h = Math.min(s.height(), image.getHeight());
				for (int x = 0; x < w; x++) {
					for (int y = 0; y < h; y++) {
						int argb = image.getPixel(x, y);
						if ((argb >>> 24) < 128) {
							continue;
						}
						sum[0] += RuneShade.linear(((argb >> 16) & 0xFF) / 255.0);
						sum[1] += RuneShade.linear(((argb >> 8) & 0xFF) / 255.0);
						sum[2] += RuneShade.linear((argb & 0xFF) / 255.0);
						count++;
					}
				}
				if (count > 0) {
					return new float[] { (float) RuneShade.encode(sum[0] / count), (float) RuneShade.encode(sum[1] / count),
							(float) RuneShade.encode(sum[2] / count) };
				}
			} catch (Exception e) {
				BubbasTotemsArtifacts.LOGGER.warn("Couldn't read {} for its rune colour", file, e);
			}
			return new float[] { 0.5F, 0.5F, 0.5F };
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

	private static void quad(VertexConsumer buffer, PoseStack.Pose pose, Decal d, int[] rgb) {
		int wide = WIDTH[d.rune()];
		Vector3f r = right(d.face()).mul(d.halfWide());
		Vector3f u = up(d.face()).mul(d.halfTall());
		int cell = d.rune() + 1;
		float u0 = (cell % 16) * 8 / FONT_SIZE;
		float u1 = ((cell % 16) * 8 + wide) / FONT_SIZE;
		float v0 = (4 + cell / 16) * 8 / FONT_SIZE;
		float v1 = ((4 + cell / 16) * 8 + TALL) / FONT_SIZE;
		Vector3fc n = d.face().getUnitVec3f();
		vertex(buffer, pose, d.cx() - r.x - u.x, d.cy() - r.y - u.y, d.cz() - r.z - u.z, u0, v1, n, rgb);
		vertex(buffer, pose, d.cx() + r.x - u.x, d.cy() + r.y - u.y, d.cz() + r.z - u.z, u1, v1, n, rgb);
		vertex(buffer, pose, d.cx() + r.x + u.x, d.cy() + r.y + u.y, d.cz() + r.z + u.z, u1, v0, n, rgb);
		vertex(buffer, pose, d.cx() - r.x + u.x, d.cy() - r.y + u.y, d.cz() - r.z + u.z, u0, v0, n, rgb);
	}

	private static void vertex(VertexConsumer buffer, PoseStack.Pose pose, float x, float y, float z, float u, float v, Vector3fc n, int[] rgb) {
		buffer.addVertex(pose, x, y, z)
				.setColor(rgb[0], rgb[1], rgb[2], 255)
				.setUv(u, v)
				.setOverlay(OverlayTexture.NO_OVERLAY)
				.setLight(LightCoordsUtil.FULL_BRIGHT)
				.setNormal(pose, n.x(), n.y(), n.z());
	}
}
