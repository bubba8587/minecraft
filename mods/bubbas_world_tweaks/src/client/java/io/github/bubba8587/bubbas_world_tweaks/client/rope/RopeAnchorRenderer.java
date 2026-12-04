// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.client.rope;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.bubba8587.bubbas_world_tweaks.rope.RopeAnchorEntity;
import io.github.bubba8587.bubbas_world_tweaks.rope.Ropes;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** Renders swinging and sagging-span Ropes and Swinging Vines as thick braided/leafy catenary cords. */
public class RopeAnchorRenderer extends EntityRenderer<RopeAnchorEntity, RopeAnchorRenderState> {
	private static final int STEPS = 24;

	public RopeAnchorRenderer(EntityRendererProvider.Context context) {
		super(context);
	}

	public static void initialize() {
		EntityRenderers.register(Ropes.ROPE_ANCHOR, RopeAnchorRenderer::new);
	}

	@Override
	public RopeAnchorRenderState createRenderState() {
		return new RopeAnchorRenderState();
	}

	@Override
	public boolean shouldRender(RopeAnchorEntity entity, Frustum frustum, double x, double y, double z, float partialTicks) {
		if (entity.mode() == RopeAnchorEntity.MODE_HANGING) {
			return false;
		}
		Vec3 a = entity.anchorPoint();
		Vec3 b = resolveEndPoint(entity, partialTicks);
		if (b == null) {
			return false;
		}
		AABB box = new AABB(a, b).inflate(2.5);
		return frustum.isVisible(box);
	}

	@Override
	public void extractRenderState(RopeAnchorEntity entity, RopeAnchorRenderState state, float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		byte mode = entity.mode();
		state.vine = entity.isVine();
		state.spanned = mode == RopeAnchorEntity.MODE_SPANNED;
		if (mode == RopeAnchorEntity.MODE_HANGING) {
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
		state.startLight = packedLight(entity.level(), BlockPos.containing(start));
		state.endLight = packedLight(entity.level(), BlockPos.containing(end));
	}

	private static int packedLight(Level level, BlockPos pos) {
		int block = level.getBrightness(LightLayer.BLOCK, pos);
		int sky = level.getBrightness(LightLayer.SKY, pos);
		return (sky << 20) | (block << 4);
	}

	private static Vec3 resolveEndPoint(RopeAnchorEntity entity, float partialTicks) {
		if (entity.mode() == RopeAnchorEntity.MODE_SPANNED) {
			return entity.farAnchorPoint();
		}
		Entity holder = entity.level().getEntity(entity.holderId());
		if (holder == null) {
			return null;
		}
		return holder.getPosition(partialTicks).add(0.0, holder.getBbHeight() * 0.72, 0.0);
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
		float width = state.vine ? 0.065F : 0.055F;
		float sag = state.spanned ? Math.min(2.4F, 0.35F + horiz * 0.14F) : 0.12F;

		float perpX = horiz > 1e-4F ? (-dz / horiz) * width : width;
		float perpZ = horiz > 1e-4F ? (dx / horiz) * width : 0.0F;

		poseStack.pushPose();
		poseStack.translate(state.startOffset.x, state.startOffset.y, state.startOffset.z);
		collector.submitCustomGeometry(poseStack, RenderTypes.leash(), (pose, consumer) -> {
			Matrix4f mat = pose.pose();
			// First ribbon (horizontal width)
			for (int i = 0; i <= STEPS; i++) {
				emitPair(consumer, mat, dx, dy, dz, sag, perpX, 0.0F, perpZ, i, state);
			}
			// Second ribbon (vertical width, crossed 90 deg)
			for (int i = STEPS; i >= 0; i--) {
				emitPair(consumer, mat, dx, dy, dz, sag, 0.0F, width, 0.0F, i, state);
			}
			// Organic leafy fronds along Swinging Vine cords so they read as vines, not green rope
			if (state.vine) {
				for (int i = 2; i <= STEPS - 2; i += 2) {
					float t = i / (float) STEPS;
					float x = dx * t;
					float y = dy * t - 4.0F * t * (1.0F - t) * sag;
					float z = dz * t;
					float side = (i % 4 == 0) ? 1.0F : -1.0F;
					float fx = perpX * 2.4F * side;
					float fz = perpZ * 2.4F * side;
					float fy = -0.18F - (i % 3) * 0.05F;
					int light = i < STEPS / 2 ? state.startLight : state.endLight;
					float r = (i % 4 == 0) ? 0.22F : 0.16F;
					float g = (i % 4 == 0) ? 0.56F : 0.46F;
					float b = 0.14F;
					// Degenerate bridge into a small hanging leaf diamond
					consumer.addVertex(mat, x, y, z).setColor(r, g, b, 1.0F).setLight(light);
					consumer.addVertex(mat, x, y, z).setColor(r, g, b, 1.0F).setLight(light);
					consumer.addVertex(mat, x + fx * 0.55F, y + fy * 0.45F, z + fz * 0.55F).setColor(r, g, b, 1.0F).setLight(light);
					consumer.addVertex(mat, x - fx * 0.25F, y + fy * 0.65F, z - fz * 0.25F).setColor(r * 0.85F, g * 0.85F, b * 0.85F, 1.0F).setLight(light);
					consumer.addVertex(mat, x + fx * 0.2F, y + fy * 1.15F, z + fz * 0.2F).setColor(r * 0.75F, g * 0.75F, b * 0.75F, 1.0F).setLight(light);
					consumer.addVertex(mat, x + fx * 0.2F, y + fy * 1.15F, z + fz * 0.2F).setColor(r * 0.75F, g * 0.75F, b * 0.75F, 1.0F).setLight(light);
				}
			}
		});
		poseStack.popPose();
	}

	private static void emitPair(VertexConsumer vc, Matrix4f mat, float dx, float dy, float dz, float sag,
			float ox, float oy, float oz, int step, RopeAnchorRenderState state) {
		float t = step / (float) STEPS;
		float x = dx * t;
		float y = dy * t - 4.0F * t * (1.0F - t) * sag;
		float z = dz * t;
		boolean dark = (step & 1) == 1;
		float r;
		float g;
		float b;
		if (state.vine) {
			r = dark ? 0.14F : 0.24F;
			g = dark ? 0.40F : 0.58F;
			b = dark ? 0.11F : 0.18F;
		} else {
			r = dark ? 0.56F : 0.74F;
			g = dark ? 0.42F : 0.59F;
			b = dark ? 0.24F : 0.36F;
		}
		int light = step < STEPS / 2 ? state.startLight : state.endLight;
		vc.addVertex(mat, x - ox, y - oy, z - oz).setColor(r, g, b, 1.0F).setLight(light);
		vc.addVertex(mat, x + ox, y + oy, z + oz).setColor(r, g, b, 1.0F).setLight(light);
	}
}
