// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.client.rope;

import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.client.renderer.BiomeColors;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.bubba8587.bubbas_world_tweaks.BubbasWorldTweaks;
import io.github.bubba8587.bubbas_world_tweaks.rope.RopeAnchorEntity;
import io.github.bubba8587.bubbas_world_tweaks.rope.Ropes;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * Renders swinging and catenary-spanned Ropes (4-sided 3D UV-mapped braided hemp tube + hook knots)
 * and Swinging Vines (twisted 3D vine stalk + alpha-cutout hanging vanilla-vine leaf curtains).
 */
public class RopeAnchorRenderer extends EntityRenderer<RopeAnchorEntity, RopeAnchorRenderState> {
	private static final int STEPS = 28;
	private static final float PIXEL = 1.0F / 16.0F;
	private static final float CORD_RADIUS = PIXEL;
	private static final float CORD_U0 = 7.0F * PIXEL;
	private static final float CORD_U1 = 9.0F * PIXEL;
	private static final Identifier ROPE_TEX = BubbasWorldTweaks.id("textures/block/hanging_rope.png");
	private static final Identifier VINE_STEM_TEX = BubbasWorldTweaks.id("textures/block/hanging_vine_stem.png");
	private static final Identifier VINE_LEAF_TEX = BubbasWorldTweaks.id("textures/block/hanging_vine.png");
	private static final float LEAF_HALF_WIDTH = 4.5F * PIXEL * Mth.SQRT_OF_TWO;
	private static final Identifier VINE_END_TEX = BubbasWorldTweaks.id("textures/block/hanging_vine_end.png");
	private static final Identifier VINE_DRAPE_TEX = BubbasWorldTweaks.id("textures/block/hanging_vine_drape.png");

	public RopeAnchorRenderer(EntityRendererProvider.Context context) {
		super(context);
	}

	public static void initialize() {
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, Ropes.ROPE_ANCHOR, RopeAnchorRenderer::new);
	}

	@Override
	public RopeAnchorRenderState createRenderState() {
		return new RopeAnchorRenderState();
	}

	private static boolean isHookDrop(RopeAnchorEntity entity) {
		return entity.mode() == RopeAnchorEntity.MODE_HANGING && !entity.overlappingItsBlocks()
				&& entity.level().getBlockState(entity.anchorPos()).is(Blocks.TRIPWIRE_HOOK);
	}

	@Override
	public boolean shouldRender(RopeAnchorEntity entity, Frustum frustum, double x, double y, double z, float partialTicks) {
		if (entity.mode() == RopeAnchorEntity.MODE_HANGING && !isHookDrop(entity) && !entity.overlappingItsBlocks()) {
			return false;
		}
		Vec3 a = entity.anchorPoint();
		Vec3 b = resolveEndPoint(entity, partialTicks);
		if (b == null) {
			return false;
		}
		double tail = entity.heldLength();
		AABB box = new AABB(a, b).minmax(new AABB(b.x, b.y - tail, b.z, b.x, b.y, b.z)).inflate(3.0);
		return frustum.isVisible(box);
	}

	@Override
	public void extractRenderState(RopeAnchorEntity entity, RopeAnchorRenderState state, float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		byte mode = entity.mode();
		state.vine = entity.isVine();
		state.tint = state.vine && entity.level() instanceof net.minecraft.client.multiplayer.ClientLevel tints
				? 0xFF000000 | BiomeColors.getAverageFoliageColor(tints, entity.anchorPos()) : -1;
		state.spanned = mode == RopeAnchorEntity.MODE_SPANNED;
		state.hookDrop = isHookDrop(entity);
		if (mode == RopeAnchorEntity.MODE_HANGING && !state.hookDrop && !entity.overlappingItsBlocks()) {
			state.visible = false;
			return;
		}
		Vec3 end = resolveEndPoint(entity, partialTicks);
		if (end == null) {
			state.visible = false;
			return;
		}
		Vec3 origin = entity.getPosition(partialTicks);
		Vec3 start = entity.anchorPoint();
		state.visible = true;
		state.startOffset = start.subtract(origin);
		state.endOffset = end.subtract(origin);
		state.startLight = packedLight(entity.level(), state.spanned ? BlockPos.containing(start) : entity.anchorPos().below());
		state.endLight = packedLight(entity.level(), BlockPos.containing(end));
		state.tail = mode == RopeAnchorEntity.MODE_SWINGING ? (float) Math.max(0.0, entity.heldLength() - end.distanceTo(start))
				: mode == RopeAnchorEntity.MODE_SETTLING ? (float) Math.max(0.0, entity.hangReach() - end.distanceTo(start)) : 0.0F;
		state.tailDirection = entity.tailDirection(partialTicks);
		state.textureStart = state.spanned ? 0.0F : (float) (entity.anchorPos().getY() - start.y);
	}

	private static int packedLight(Level level, BlockPos pos) {
		int block = level.getBrightness(LightLayer.BLOCK, pos);
		int sky = level.getBrightness(LightLayer.SKY, pos);
		return (sky << 20) | (block << 4);
	}

	private static Vec3 resolveEndPoint(RopeAnchorEntity entity, float partialTicks) {
		if (entity.overlappingItsBlocks()) {
			return entity.anchorPoint().add(0.0, -entity.hangReach(), 0.0);
		}
		if (isHookDrop(entity)) {
			BlockPos anchor = entity.anchorPos();
			return new Vec3(anchor.getX() + 0.5, anchor.getY() - 0.02, anchor.getZ() + 0.5);
		}
		if (entity.mode() == RopeAnchorEntity.MODE_SPANNED) {
			return entity.farAnchorPoint();
		}
		if (entity.mode() == RopeAnchorEntity.MODE_SETTLING) {
			return entity.settlingEnd(partialTicks);
		}
		Entity holder = entity.level().getEntity(entity.holderId());
		if (holder == null) {
			return null;
		}
		Minecraft mc = Minecraft.getInstance();
		if (holder == mc.player && mc.options.getCameraType().isFirstPerson()) {
			return firstPersonHand(mc.player, partialTicks);
		}
		return holder.getRopeHoldPosition(partialTicks);
	}

	/** The first-person hand: low and to the side of the view, turning with the head but not tipping with it. */
	private static Vec3 firstPersonHand(Player player, float partialTicks) {
		float yaw = player.getViewYRot(partialTicks) * Mth.DEG_TO_RAD;
		double side = player.getMainArm() == HumanoidArm.RIGHT ? -1.0 : 1.0;
		return new Vec3(0.39 * side, -0.6, 0.3).yRot(-yaw).add(player.getEyePosition(partialTicks));
	}

	@Override
	public void submit(RopeAnchorRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		if (!state.visible) {
			return;
		}
		float dx = (float) (state.endOffset.x - state.startOffset.x);
		float dy = (float) (state.endOffset.y - state.startOffset.y);
		float dz = (float) (state.endOffset.z - state.startOffset.z);
		float horiz = Mth.sqrt(dx * dx + dz * dz);
		float sag = state.spanned && !state.hookDrop ? RopeAnchorEntity.spanSag(horiz) : 0.0F;
		int steps = state.hookDrop ? 4 : STEPS;
		int tailSteps = state.tail > 0.0F ? 8 : 0;
		int last = steps + tailSteps;

		// Precompute catenary centerline points (with subtle organic meander for vines)
		Vec3[] pts = new Vec3[last + 1];
		float[] arcLen = new float[last + 1];
		Vec3 sideAxis = horiz > 1e-4F ? new Vec3(-dz / horiz, 0.0, dx / horiz) : new Vec3(1.0, 0.0, 0.0);
		for (int i = 0; i <= last; i++) {
			if (i > steps) {
				float along = (i - steps) / (float) tailSteps;
				Vec3 lean = new Vec3(0.0, -1.0, 0.0).lerp(state.tailDirection, along).normalize();
				pts[i] = pts[i - 1].add(lean.scale(state.tail / tailSteps));
				arcLen[i] = arcLen[i - 1] + (float) pts[i].distanceTo(pts[i - 1]);
				continue;
			}
			float t = i / (float) steps;
			float x = dx * t;
			float y = dy * t - 4.0F * t * (1.0F - t) * sag;
			float z = dz * t;
			if (state.vine && state.spanned && !state.hookDrop) {
				float wobble = Mth.sin(t * Mth.PI * 5.0F) * 0.06F * (4.0F * t * (1.0F - t));
				x += (float) sideAxis.x * wobble;
				z += (float) sideAxis.z * wobble;
			}
			pts[i] = new Vec3(x, y, z);
			arcLen[i] = i == 0 ? state.textureStart : arcLen[i - 1] + (float) pts[i].distanceTo(pts[i - 1]);
		}

		int tint = state.vine ? state.tint : -1;
		poseStack.pushPose();
		poseStack.translate(state.startOffset.x, state.startOffset.y, state.startOffset.z);

		// 1. 4-sided 3D UV-mapped tubular cord (braided hemp for Rope, twisted woody stalk for Swinging Vine)
		Identifier tubeTex = state.vine ? VINE_STEM_TEX : ROPE_TEX;
		float radius = CORD_RADIUS;
		boolean looseEnd = !state.spanned && !state.hookDrop;
		float total = arcLen[last];
		collector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(tubeTex), (pose, vc) -> {
			Matrix4f mat = pose.pose();
			if (!looseEnd) {
				emitTube(vc, pose, pts, arcLen, last, steps, state, tint, -1.0e6F, 1.0e6F, radius, CORD_U0, CORD_U1, false);
			} else if (state.vine) {
				// The hanging end block's stem: full to half way down it, then a thin tip
				emitTube(vc, pose, pts, arcLen, last, steps, state, tint, -1.0e6F, total - 8.0F * PIXEL, radius, CORD_U0, CORD_U1, true);
				emitTube(vc, pose, pts, arcLen, last, steps, state, tint, total - 8.0F * PIXEL, total - 4.0F * PIXEL, 0.5F * PIXEL, 7.0F * PIXEL, 8.0F * PIXEL, true);
			} else {
				// The hanging end block's cord and knot
				emitTube(vc, pose, pts, arcLen, last, steps, state, tint, -1.0e6F, total - 4.0F * PIXEL, radius, CORD_U0, CORD_U1, false);
				emitTube(vc, pose, pts, arcLen, last, steps, state, tint, total - 5.0F * PIXEL, total - PIXEL, 2.0F * PIXEL, 6.0F * PIXEL, 10.0F * PIXEL, true);
			}
			if (!state.vine) {
				emitKnotCollar(vc, mat, pose, pts[0], pts[1], state.spanned, state.startLight, 1.5F, 3.0F, 6.0F, 0.0F, 9.0F, 3.0F);
				if (state.spanned) {
					emitKnotCollar(vc, mat, pose, pts[steps], pts[steps - 1], state.spanned, state.endLight, 1.5F, 3.0F, 6.0F, 0.0F, 9.0F, 3.0F);
				}
			}
		});

		// 2. For Swinging Vines, drape real alpha-cutout vanilla-vine leaf curtains underneath & along the curve
		if (state.vine && !state.spanned && !state.hookDrop) {
			float endFrom = Math.max(state.textureStart, arcLen[last] - 1.0F);
			collector.submitCustomGeometry(poseStack, RenderTypes.entityCutoutCull(VINE_LEAF_TEX), (pose, vc) ->
					emitLeaves(vc, pose, pts, arcLen, last, steps, state, tint, -1.0e6F, endFrom, 0.0F));
			collector.submitCustomGeometry(poseStack, RenderTypes.entityCutoutCull(VINE_END_TEX), (pose, vc) ->
					emitLeaves(vc, pose, pts, arcLen, last, steps, state, tint, endFrom, 1.0e6F, endFrom));
		}
		if (state.vine && state.spanned && !state.hookDrop) {
			collector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(VINE_DRAPE_TEX), (pose, vc) -> {
				Matrix4f mat = pose.pose();
				for (int i = 1; i < steps - 1; i++) {
					Vec3 p0 = pts[i];
					Vec3 p1 = pts[i + 1];
					Vec3 tang = p1.subtract(p0);
					if (tang.lengthSqr() < 1e-6) {
						continue;
					}
					tang = tang.normalize();
					Vec3 cross = tang.cross(new Vec3(0.0, 1.0, 0.0));
					Vec3 right = cross.lengthSqr() < 1e-6 ? new Vec3(1.0, 0.0, 0.0) : cross.normalize();
					Vec3 down = tang.cross(right).normalize();
					if (down.y > 0.0) {
						down = down.scale(-1.0);
					}
					float tMid = (i + 0.5F) / steps;
					float drop = Math.round(RopeAnchorEntity.vineCurtainDepth(tMid) * (0.85F + 0.25F * Mth.sin(i * 1.7F)) * 16.0F) * PIXEL;
					float u0 = arcLen[i];
					float u1 = arcLen[i + 1];
					int light = i < steps / 2 ? state.startLight : state.endLight;

					// Leaf curtain under the vine: a rectangle square to this stretch of the curve
					Vec3 hang = down.scale(drop);
					emitDrape(vc, mat, pose, p0, p1, p1.add(hang), p0.add(hang), u0, u1, drop, drop, right, light, tint);

					// Side fronds every other stretch, also rectangles square to the curve
					if (i % 2 == 0) {
						double sign = (i % 4 == 0) ? 1.0 : -1.0;
						float frond = Math.round(drop * 0.9F * 16.0F) * PIXEL;
						Vec3 lean = down.scale(0.93).add(right.scale(0.37 * sign)).normalize().scale(frond);
						emitDrape(vc, mat, pose, p0, p1, p1.add(lean), p0.add(lean), u0 + 0.3125F, u1 + 0.3125F, frond, frond, new Vec3(0.0, 1.0, 0.0), light, tint);
					}
				}
			});
		}

		poseStack.popPose();
	}

	/** A square cord along the stretch between two distances from its start, textured as the hanging block's faces are; optionally closed at both ends. */
	private static void emitTube(VertexConsumer vc, PoseStack.Pose pose, Vec3[] pts, float[] arcLen, int last, int steps,
			RopeAnchorRenderState state, int tint, float from, float to, float radius, float u0, float u1, boolean capped) {
		Matrix4f mat = pose.pose();
		for (int i = 0; i < last; i++) {
			float a0 = arcLen[i];
			float a1 = arcLen[i + 1];
			float lo = Math.max(a0, from);
			float hi = Math.min(a1, to);
			if (hi <= lo || a1 - a0 < 1.0e-5F) {
				continue;
			}
			Vec3 p0 = pts[i].lerp(pts[i + 1], (lo - a0) / (a1 - a0));
			Vec3 p1 = pts[i].lerp(pts[i + 1], (hi - a0) / (a1 - a0));
			Vec3 tang = pts[i + 1].subtract(pts[i]).normalize();
			Vec3 up = crossAxis(tang, state.spanned);
			Vec3 right = tang.cross(up).normalize();
			Vec3 normalUp = right.cross(tang).normalize();
			int light = i < steps / 2 ? state.startLight : state.endLight;
			Vec3[] r0 = ring(p0, right, normalUp, radius);
			Vec3[] r1 = ring(p1, right, normalUp, radius);
			Vec3[] norms = {normalUp, right, normalUp.scale(-1.0), right.scale(-1.0)};
			for (int f = 0; f < 4; f++) {
				int next = (f + 1) & 3;
				emitQuad(vc, mat, pose, r0[f], r0[next], r1[next], r1[f], u1, lo, u0, hi, norms[f], light, tint);
			}
			float capV0 = u0;
			float capV1 = u1;
			if (capped && from >= a0 && from < a1) {
				emitQuad(vc, mat, pose, r0[0], r0[1], r0[2], r0[3], u0, capV0, u1, capV1, tang.scale(-1.0), light, tint);
			}
			if (capped && to > a0 && to <= a1) {
				emitQuad(vc, mat, pose, r1[0], r1[1], r1[2], r1[3], u0, capV0, u1, capV1, tang, light, tint);
			}
		}
	}

	/** The vine's two crossed leaf planes along the stretch of cord between two distances from its start; the texture runs from {@code textureFrom}. */
	private static void emitLeaves(VertexConsumer vc, PoseStack.Pose pose, Vec3[] pts, float[] arcLen, int last, int steps,
			RopeAnchorRenderState state, int tint, float from, float to, float textureFrom) {
		Matrix4f mat = pose.pose();
		Vec3 flat = new Vec3(0.0, 1.0, 0.0);
		for (int i = 0; i < last; i++) {
			float a0 = arcLen[i];
			float a1 = arcLen[i + 1];
			float lo = Math.max(a0, from);
			float hi = Math.min(a1, to);
			if (hi <= lo || a1 - a0 < 1.0e-5F) {
				continue;
			}
			Vec3 p0 = pts[i].lerp(pts[i + 1], (lo - a0) / (a1 - a0));
			Vec3 p1 = pts[i].lerp(pts[i + 1], (hi - a0) / (a1 - a0));
			Vec3 tang = pts[i + 1].subtract(pts[i]).normalize();
			Vec3 up = crossAxis(tang, state.spanned);
			Vec3 right = tang.cross(up).normalize();
			Vec3 normalUp = right.cross(tang).normalize();
			int light = i < steps / 2 ? state.startLight : state.endLight;
			for (int plane = 0; plane < 2; plane++) {
				Vec3 across = right.add(normalUp.scale(plane == 0 ? 1.0 : -1.0)).normalize().scale(LEAF_HALF_WIDTH);
				emitQuad(vc, mat, pose, p0.subtract(across), p0.add(across), p1.add(across), p1.subtract(across),
						13.0F * PIXEL, lo - textureFrom, 3.0F * PIXEL, hi - textureFrom, flat, light, tint);
				emitQuad(vc, mat, pose, p0.add(across), p0.subtract(across), p1.subtract(across), p1.add(across),
						13.0F * PIXEL, lo - textureFrom, 3.0F * PIXEL, hi - textureFrom, flat, light, tint);
			}
		}
	}

	/** The axis the cord's cross-section is squared to: a hanging or held cord keeps the hanging block's world-aligned faces at every angle. */
	private static Vec3 crossAxis(Vec3 tang, boolean spanned) {
		if (spanned) {
			return Math.abs(tang.y) > 0.92 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 1.0, 0.0);
		}
		return Math.abs(tang.x) > 0.9 ? new Vec3(0.0, 0.0, 1.0) : new Vec3(1.0, 0.0, 0.0);
	}

	private static Vec3[] ring(Vec3 center, Vec3 right, Vec3 up, float r) {
		return new Vec3[] {
				center.add(up.scale(r)).add(right.scale(-r)),
				center.add(up.scale(r)).add(right.scale(r)),
				center.add(up.scale(-r)).add(right.scale(r)),
				center.add(up.scale(-r)).add(right.scale(-r))
		};
	}

	private static void emitKnotCollar(VertexConsumer vc, Matrix4f mat, PoseStack.Pose pose,
			Vec3 anchor, Vec3 toward, boolean spanned, int light, float radiusPx, float lenPx, float u0Px, float v0Px, float u1Px, float v1Px) {
		int tint = -1;
		float radius = radiusPx * PIXEL;
		float len = lenPx * PIXEL;
		Vec3 tang = toward.subtract(anchor);
		if (tang.lengthSqr() < 1e-6) {
			return;
		}
		tang = tang.normalize();
		Vec3 up = crossAxis(tang, spanned);
		Vec3 right = tang.cross(up).normalize();
		Vec3 normalUp = right.cross(tang).normalize();
		Vec3 p1 = anchor.add(tang.scale(len));
		Vec3[] r0 = ring(anchor, right, normalUp, radius);
		Vec3[] r1 = ring(p1, right, normalUp, radius);
		Vec3[] norms = {normalUp, right, normalUp.scale(-1.0), right.scale(-1.0)};
		for (int f = 0; f < 4; f++) {
			int next = (f + 1) & 3;
			emitQuad(vc, mat, pose, r0[f], r0[next], r1[next], r1[f], u0Px * PIXEL, v0Px * PIXEL, u1Px * PIXEL, v1Px * PIXEL, norms[f], light, tint);
		}
	}

	/** A curtain quad hung from a..b, each lower corner's V set by its own drop so pixels stay square. */
	private static void emitDrape(VertexConsumer vc, Matrix4f mat, PoseStack.Pose pose,
			Vec3 a, Vec3 b, Vec3 c, Vec3 d, float u0, float u1, float dropB, float dropA, Vec3 n, int light, int tint) {
		float nx = (float) n.x;
		float ny = (float) n.y;
		float nz = (float) n.z;
		vc.addVertex(mat, (float) a.x, (float) a.y, (float) a.z).setColor(tint).setUv(u0, 0.0F)
				.setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
		vc.addVertex(mat, (float) b.x, (float) b.y, (float) b.z).setColor(tint).setUv(u1, 0.0F)
				.setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
		vc.addVertex(mat, (float) c.x, (float) c.y, (float) c.z).setColor(tint).setUv(u1, dropB)
				.setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
		vc.addVertex(mat, (float) d.x, (float) d.y, (float) d.z).setColor(tint).setUv(u0, dropA)
				.setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
	}

	private static void emitQuad(VertexConsumer vc, Matrix4f mat, PoseStack.Pose pose,
			Vec3 a, Vec3 b, Vec3 c, Vec3 d, float u0, float v0, float u1, float v1, Vec3 n, int light, int tint) {
		float nx = (float) n.x;
		float ny = (float) n.y;
		float nz = (float) n.z;
		vc.addVertex(mat, (float) a.x, (float) a.y, (float) a.z).setColor(tint).setUv(u0, v0)
				.setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
		vc.addVertex(mat, (float) b.x, (float) b.y, (float) b.z).setColor(tint).setUv(u1, v0)
				.setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
		vc.addVertex(mat, (float) c.x, (float) c.y, (float) c.z).setColor(tint).setUv(u1, v1)
				.setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
		vc.addVertex(mat, (float) d.x, (float) d.y, (float) d.z).setColor(tint).setUv(u0, v1)
				.setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
	}
}
