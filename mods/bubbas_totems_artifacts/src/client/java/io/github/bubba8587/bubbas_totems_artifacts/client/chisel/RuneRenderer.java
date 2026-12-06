// dte:C6,B16
package io.github.bubba8587.bubbas_totems_artifacts.client.chisel;

import io.github.bubba8587.bubbas_totems_artifacts.registry.ModAttachments;
import java.util.ArrayList;
import java.util.List;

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

/** Draws chiselled runes as decals on their faces: glowing close up, fading to a faint carving far off (specs/totems-artifacts/chisel.md). */
public final class RuneRenderer {
	/** Vanilla's enchanting-table alphabet (the alt font): letters a to z are runes 0 to 25. */
	public static final Identifier TEXTURE = Identifier.withDefaultNamespace("textures/font/ascii_sga.png");
	/** Each letter's width in pixels in its 8 x 8 cell (vanilla's ascii_sga.png); every letter is 7 tall. */
	private static final int[] WIDTH = { 5, 5, 2, 5, 5, 5, 3, 5, 1, 1, 5, 3, 5, 4, 4, 3, 5, 4, 2, 5, 5, 5, 5, 5, 3, 5 };
	private static final int TALL = 7;
	private static final float TEXTURE_SIZE = 128.0F;
	private static final RenderType TYPE = RenderTypes.entityTranslucent(TEXTURE);
	/** The glow: the same quads white, unshaded and full bright; near runes are drawn with it, far ones as black ink (TYPE), between them a mix. */
	private static final RenderType GLOW = RenderTypes.eyes(TEXTURE);

	/** One decal to draw, camera-relative. */
	private record Decal(float cx, float cy, float cz, Direction face, float half, int rune, int alpha, int light, int glow) {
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
			List<Decal> decals = collect(level, cam);
			if (decals.isEmpty()) {
				return;
			}
			PoseStack poseStack = context.poseStack();
			context.submitNodeCollector().submitCustomGeometry(poseStack, TYPE, (pose, buffer) -> {
				for (Decal d : decals) {
					if (d.alpha() > 0) {
						quad(buffer, pose, d, 0, d.alpha());
					}
				}
			});
			context.submitNodeCollector().submitCustomGeometry(poseStack, GLOW, (pose, buffer) -> {
				for (Decal d : decals) {
					if (d.glow() > 0) {
						quad(buffer, pose, d, 255, d.glow());
					}
				}
			});
		});
	}

	private static List<Decal> collect(ClientLevel level, Vec3 cam) {
		List<Decal> out = new ArrayList<>();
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
					Decal d = decal(level, c, cam, max);
					if (d != null) {
						out.add(d);
					}
				}
			}
		}
		return out;
	}

	private static Decal decal(ClientLevel level, Runes.Carving c, Vec3 cam, double maxSq) {
		BlockPos pos = c.pos();
		Direction face = c.face();
		BlockState state = level.getBlockState(pos);
		if (state.isAir() || c.rune() >= ChiselTuning.RUNES || level.getBlockState(pos.relative(face)).isSolidRender()) {
			return null;
		}
		VoxelShape shape = state.getShape(level, pos);
		AABB box = shape.isEmpty() ? new AABB(0, 0, 0, 1, 1, 1) : shape.bounds();
		Vector3f right = right(face);
		Vector3f up = up(face);
		Direction.Axis axis = face.getAxis();
		double plane = face.getAxisDirection() == Direction.AxisDirection.POSITIVE
				? box.max(axis) + ChiselTuning.FACE_OFFSET : box.min(axis) - ChiselTuning.FACE_OFFSET;
		Vec3 mid = box.getCenter();
		double x = pos.getX() + (axis == Direction.Axis.X ? plane : mid.x);
		double y = pos.getY() + (axis == Direction.Axis.Y ? plane : mid.y);
		double z = pos.getZ() + (axis == Direction.Axis.Z ? plane : mid.z);
		double distSq = cam.distanceToSqr(x, y, z);
		if (distSq > maxSq) {
			return null;
		}
		double w = extent(box, right);
		double h = extent(box, up);
		float half = (float) (Math.min(w, h) * ChiselTuning.RUNE_SIZE / 2.0);
		double dist = Math.sqrt(distSq);
		float near = ChiselTuning.nearness(dist);
		float opacity = ChiselTuning.alpha(dist) * 255.0F;
		float glowShare = near * ChiselTuning.GLOW_STRENGTH;
		int alpha = Math.round(opacity * (1.0F - glowShare));
		int world = LightCoordsUtil.getLightCoords(level, pos.relative(face));
		int glow = Math.round(15.0F * near);
		int light = LightCoordsUtil.pack(Math.max(LightCoordsUtil.block(world), glow), Math.max(LightCoordsUtil.sky(world), glow));
		int shine = Math.round(opacity * glowShare);
		return new Decal((float) (x - cam.x), (float) (y - cam.y), (float) (z - cam.z), face, half, c.rune(), alpha, light, shine);
	}

	private static double extent(AABB box, Vector3f along) {
		return Math.abs(along.x) * box.getXsize() + Math.abs(along.y) * box.getYsize() + Math.abs(along.z) * box.getZsize();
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

	private static void quad(VertexConsumer buffer, PoseStack.Pose pose, Decal d, int shade, int alpha) {
		int wide = WIDTH[d.rune()];
		float pixel = d.half() * 2.0F / TALL;
		Vector3f r = right(d.face()).mul(pixel * wide / 2.0F);
		Vector3f u = up(d.face()).mul(d.half());
		int cell = d.rune() + 1;
		float u0 = (cell % 16) * 8 / TEXTURE_SIZE;
		float u1 = ((cell % 16) * 8 + wide) / TEXTURE_SIZE;
		float v0 = (4 + cell / 16) * 8 / TEXTURE_SIZE;
		float v1 = ((4 + cell / 16) * 8 + TALL) / TEXTURE_SIZE;
		var n = d.face().getUnitVec3f();
		vertex(buffer, pose, d.cx() - r.x - u.x, d.cy() - r.y - u.y, d.cz() - r.z - u.z, u0, v1, d, n, shade, alpha);
		vertex(buffer, pose, d.cx() + r.x - u.x, d.cy() + r.y - u.y, d.cz() + r.z - u.z, u1, v1, d, n, shade, alpha);
		vertex(buffer, pose, d.cx() + r.x + u.x, d.cy() + r.y + u.y, d.cz() + r.z + u.z, u1, v0, d, n, shade, alpha);
		vertex(buffer, pose, d.cx() - r.x + u.x, d.cy() - r.y + u.y, d.cz() - r.z + u.z, u0, v0, d, n, shade, alpha);
	}

	private static void vertex(VertexConsumer buffer, PoseStack.Pose pose, float x, float y, float z, float u, float v, Decal d, org.joml.Vector3fc n, int shade, int alpha) {
		buffer.addVertex(pose, x, y, z)
				.setColor(shade, shade, shade, alpha)
				.setUv(u, v)
				.setOverlay(OverlayTexture.NO_OVERLAY)
				.setLight(d.light())
				.setNormal(pose, n.x(), n.y(), n.z());
	}
}
