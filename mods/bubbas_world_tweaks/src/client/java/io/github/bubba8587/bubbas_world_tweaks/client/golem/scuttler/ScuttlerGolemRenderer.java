// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.client.golem.scuttler;

import net.minecraft.client.core.registries.BuiltInClientRegistries;
import com.mojang.blaze3d.vertex.PoseStack;
import io.github.bubba8587.bubbas_world_tweaks.BubbasWorldTweaks;
import io.github.bubba8587.bubbas_world_tweaks.golem.scuttler.ScuttlerGolem;
import io.github.bubba8587.bubbas_world_tweaks.golem.scuttler.ScuttlerGolems;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;

/** Scuttler Golem renderer: body, glowing spots, the carried barrel, sinking into the ground. */
public class ScuttlerGolemRenderer extends MobRenderer<ScuttlerGolem, ScuttlerGolemRenderState, ScuttlerGolemModel> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(BubbasWorldTweaks.id("scuttler_golem"), "main");
	public static final Identifier TEXTURE = BubbasWorldTweaks.id("textures/entity/scuttler_golem/scuttler_golem.png");
	public static final Identifier GLOW = BubbasWorldTweaks.id("textures/entity/scuttler_golem/scuttler_golem_glow.png");
	private static final BlockDisplayContext CARGO_CONTEXT = BlockDisplayContext.create();
	private static final BlockState BARREL = Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP);
	/** Size of the whole creature (model units to world), and how deep (blocks) it goes when fully sunk. */
	public static final float BODY_SCALE = ScuttlerGolemModel.SCALE;
	private static final double SINK_DEPTH = 1.6;

	private final BlockModelResolver blockModelResolver;

	public ScuttlerGolemRenderer(EntityRendererProvider.Context context) {
		super(context, new ScuttlerGolemModel(context.bakeLayer(LAYER)), 0.6F * BODY_SCALE);
		this.blockModelResolver = context.getBlockModelResolver();
		this.addLayer(new GlowLayer(this));
		this.addLayer(new CargoLayer(this));
	}

	public static void initialize() {
		ModelLayerRegistry.registerModelLayer(LAYER, ScuttlerGolemModel::createBodyLayer);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, ScuttlerGolems.SCUTTLER_GOLEM, ScuttlerGolemRenderer::new);
	}

	@Override
	public Identifier getTextureLocation(ScuttlerGolemRenderState state) {
		return TEXTURE;
	}

	@Override
	public ScuttlerGolemRenderState createRenderState() {
		return new ScuttlerGolemRenderState();
	}

	@Override
	public void extractRenderState(ScuttlerGolem entity, ScuttlerGolemRenderState state, float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		state.sunk = entity.sunk(partialTicks);
		state.sinking = entity.phase() == ScuttlerGolem.State.SINKING;
		state.waiting = entity.phase() == ScuttlerGolem.State.WAITING;
		state.carrying = entity.isCarrying();
		if (entity.isCarrying()) {
			this.blockModelResolver.update(state.cargo, BARREL, CARGO_CONTEXT);
		} else {
			state.cargo.clear();
		}
	}

	@Override
	public Vec3 getRenderOffset(ScuttlerGolemRenderState state) {
		Vec3 offset = super.getRenderOffset(state);
		return state.sunk > 0.0F ? offset.add(0.0, -state.sunk * SINK_DEPTH, 0.0) : offset;
	}

	@Override
	protected void scale(ScuttlerGolemRenderState state, PoseStack poseStack) {
		poseStack.scale(BODY_SCALE, BODY_SCALE, BODY_SCALE);
	}

	@Override
	protected float getShadowRadius(ScuttlerGolemRenderState state) {
		return super.getShadowRadius(state) * (1.0F - state.sunk);
	}

	/** Glowing sculk spots. */
	private static class GlowLayer extends EyesLayer<ScuttlerGolemRenderState, ScuttlerGolemModel> {
		private static final RenderType GLOW_TYPE = RenderTypes.eyes(GLOW);

		GlowLayer(RenderLayerParent<ScuttlerGolemRenderState, ScuttlerGolemModel> renderer) {
			super(renderer);
		}

		@Override
		public RenderType renderType() {
			return GLOW_TYPE;
		}
	}

	/** The carried barrel, sitting on the cargo anchor. */
	private static class CargoLayer extends RenderLayer<ScuttlerGolemRenderState, ScuttlerGolemModel> {
		CargoLayer(RenderLayerParent<ScuttlerGolemRenderState, ScuttlerGolemModel> renderer) {
			super(renderer);
		}

		@Override
		public void submit(PoseStack poseStack, SubmitNodeCollector collector, int lightCoords, ScuttlerGolemRenderState state, float yRot,
				float xRot) {
			if (state.cargo.isEmpty()) {
				return;
			}
			ScuttlerGolemModel model = this.getParentModel();
			poseStack.pushPose();
			model.root().translateAndRotate(poseStack);
			model.body.translateAndRotate(poseStack);
			model.cargo.translateAndRotate(poseStack);
			float scale = 1.0F / BODY_SCALE;
			poseStack.scale(-scale, -scale, scale);
			poseStack.translate(-0.5F, 0.0F, -0.5F);
			state.cargo.submit(poseStack, collector, lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
			poseStack.popPose();
		}
	}
}
