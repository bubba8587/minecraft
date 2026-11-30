// dte:C1,B15,B16,B17
package io.github.bubba8587.bubbas_reworked_mobs.bosspiglin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.bubba8587.bubbas_reworked_mobs.BubbasReworkedMobs;
import io.github.bubba8587.bubbas_reworked_mobs.bosspiglin.ZombifiedBossPiglin;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.PiglinRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

/** Zombified Boss Piglin renderer: the boss's model, size and armour fit, its zombified skin and ragged cape. */
public class ZombifiedBossPiglinRenderer extends HumanoidMobRenderer<ZombifiedBossPiglin, BossPiglinRenderState, BossPiglinModel> {
	private static final Identifier TEXTURE = BubbasReworkedMobs.id("textures/entity/zombified_boss_piglin.png");
	private static final Identifier CAPE = BubbasReworkedMobs.id("textures/entity/zombified_boss_piglin_cape.png");

	public ZombifiedBossPiglinRenderer(EntityRendererProvider.Context context) {
		this(context, new ZombifiedBossPiglinModel(BossPiglinModel.createBodyLayer().bakeRoot()));
	}

	private ZombifiedBossPiglinRenderer(EntityRendererProvider.Context context, BossPiglinModel model) {
		super(context, model, model, 1.0F, PiglinRenderer.PIGLIN_CUSTOM_HEAD_TRANSFORMS);
		this.addLayer(new HumanoidArmorLayer<>(this, BossPiglinModel.bakeArmorModels(ZombifiedBossPiglinModel::new),
				context.getEquipmentRenderer()));
		this.addLayer(new BossPiglinCapeLayer<>(this, RenderTypes.entityCutout(CAPE)));
	}

	@Override
	protected void scale(BossPiglinRenderState state, PoseStack poseStack) {
		super.scale(state, poseStack);
		poseStack.scale(BossPiglinModel.RENDER_SCALE, BossPiglinModel.RENDER_SCALE, BossPiglinModel.RENDER_SCALE);
	}

	@Override
	public Identifier getTextureLocation(BossPiglinRenderState state) {
		return TEXTURE;
	}

	@Override
	public BossPiglinRenderState createRenderState() {
		return new ZombifiedBossPiglinRenderState();
	}

	@Override
	public void extractRenderState(ZombifiedBossPiglin entity, BossPiglinRenderState state, float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		if (state instanceof ZombifiedBossPiglinRenderState zombified) {
			zombified.isAggressive = entity.isAggressive();
		}
	}
}
