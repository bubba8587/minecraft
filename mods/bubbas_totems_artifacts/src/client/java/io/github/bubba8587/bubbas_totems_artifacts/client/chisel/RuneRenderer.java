// dte:C6,B16
package io.github.bubba8587.bubbas_totems_artifacts.client.chisel;

import io.github.bubba8587.bubbas_totems_artifacts.registry.ModAttachments;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Vector3f;

import io.github.bubba8587.bubbas_totems_artifacts.chisel.ChiselTuning;
import io.github.bubba8587.bubbas_totems_artifacts.chisel.Runes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;

/** Draws chiselled runes on their faces: carved darker in the block's colours, brighter and glowing when lit (specs/totems-artifacts/chisel.md). */
public final class RuneRenderer {
	/** Vanilla's enchanting-table alphabet (the alt font): letters a to z are runes 0 to 25. */
	public static final Identifier TEXTURE = Identifier.withDefaultNamespace("textures/font/ascii_sga.png");
	/** Each letter's width in pixels in its 8 x 8 cell (vanilla's ascii_sga.png); every letter is 7 tall. */
	private static final int[] WIDTH = { 5, 5, 2, 5, 5, 5, 3, 5, 1, 1, 5, 3, 5, 4, 4, 3, 5, 4, 2, 5, 5, 5, 5, 5, 3, 5 };
	private static final int TALL = 7;
	private static final float TEXTURE_SIZE = 128.0F;
	/** The carving: vanilla's block-crack blend (block colour times twice the shade), so it darkens or brightens in the block's own colours. */
	private static final RenderType CARVE = RenderTypes.crumbling(TEXTURE);
	/** A lit rune's glow: vanilla's charged-creeper aura (additive, emissive, unshaded), not scrolling; brightness is the vertex colour. */
	private static final RenderType GLOW = RenderTypes.energySwirl(TEXTURE, 0.0F, 0.0F);
	/** How lit each carving is now (0..1), easing toward lit or out; keyed by position and face. */
	private static final Map<Long, Float> LIT = new HashMap<>();
	private static long lastFrame;

	/** One decal to draw, camera-relative. */
	private record Decal(float cx, float cy, float cz, Direction face, float halfWide, float halfTall, int rune, int shade, int glow) {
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
					quad(buffer, pose, d, d.shade(), 255, LightCoordsUtil.FULL_BRIGHT);
				}
			});
			context.submitNodeCollector().submitCustomGeometry(poseStack, GLOW, (pose, buffer) -> {
				for (Decal d : decals) {
					if (d.glow() > 0) {
						quad(buffer, pose, d, d.glow(), 255, LightCoordsUtil.FULL_BRIGHT);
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
		double plane = face.getAxisDirection() == Direction.AxisDirection.POSITIVE
				? box.max(axis) + ChiselTuning.FACE_OFFSET : box.min(axis) - ChiselTuning.FACE_OFFSET;
		double[] at = new double[3];
		for (Direction.Axis a : Direction.Axis.values()) {
			double origin = a.choose(pos.getX(), pos.getY(), pos.getZ());
			if (a == axis) {
				at[a.ordinal()] = origin + plane;
				continue;
			}
			double size = a == across ? wide : tall;
			double low = origin + (box.min(a) + box.max(a)) / 2.0 - size / 2.0;
			at[a.ordinal()] = snap(low) + size / 2.0;
		}
		double distSq = cam.distanceToSqr(at[0], at[1], at[2]);
		if (distSq > maxSq) {
			return null;
		}
		float strength = ChiselTuning.strength(Math.sqrt(distSq));
		float lit = lit(level, c, step, seen);
		int shade = Math.round(ChiselTuning.shade(lit, strength) * 255.0F);
		int glow = Math.round(ChiselTuning.glow(lit, strength) * 255.0F);
		return new Decal((float) (at[0] - cam.x), (float) (at[1] - cam.y), (float) (at[2] - cam.z), face, wide / 2.0F, tall / 2.0F, c.rune(), shade,
				glow);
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

	private static void quad(VertexConsumer buffer, PoseStack.Pose pose, Decal d, int shade, int alpha, int light) {
		int wide = WIDTH[d.rune()];
		Vector3f r = right(d.face()).mul(d.halfWide());
		Vector3f u = up(d.face()).mul(d.halfTall());
		int cell = d.rune() + 1;
		float u0 = (cell % 16) * 8 / TEXTURE_SIZE;
		float u1 = ((cell % 16) * 8 + wide) / TEXTURE_SIZE;
		float v0 = (4 + cell / 16) * 8 / TEXTURE_SIZE;
		float v1 = ((4 + cell / 16) * 8 + TALL) / TEXTURE_SIZE;
		var n = d.face().getUnitVec3f();
		vertex(buffer, pose, d.cx() - r.x - u.x, d.cy() - r.y - u.y, d.cz() - r.z - u.z, u0, v1, n, shade, alpha, light);
		vertex(buffer, pose, d.cx() + r.x - u.x, d.cy() + r.y - u.y, d.cz() + r.z - u.z, u1, v1, n, shade, alpha, light);
		vertex(buffer, pose, d.cx() + r.x + u.x, d.cy() + r.y + u.y, d.cz() + r.z + u.z, u1, v0, n, shade, alpha, light);
		vertex(buffer, pose, d.cx() - r.x + u.x, d.cy() - r.y + u.y, d.cz() - r.z + u.z, u0, v0, n, shade, alpha, light);
	}

	private static void vertex(VertexConsumer buffer, PoseStack.Pose pose, float x, float y, float z, float u, float v, org.joml.Vector3fc n, int shade,
			int alpha, int light) {
		buffer.addVertex(pose, x, y, z)
				.setColor(shade, shade, shade, alpha)
				.setUv(u, v)
				.setOverlay(OverlayTexture.NO_OVERLAY)
				.setLight(light)
				.setNormal(pose, n.x(), n.y(), n.z());
	}
}
