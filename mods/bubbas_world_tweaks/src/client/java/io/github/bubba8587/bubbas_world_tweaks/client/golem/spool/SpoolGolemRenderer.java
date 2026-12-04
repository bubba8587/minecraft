// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.client.golem.spool;

import io.github.bubba8587.bubbas_world_tweaks.BubbasWorldTweaks;
import io.github.bubba8587.bubbas_world_tweaks.golem.spool.SpoolGolem;
import io.github.bubba8587.bubbas_world_tweaks.golem.spool.SpoolGolems;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.LivingEntityEmissiveLayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;

/** Spool Golem renderer: chiseled Lodestone cube with glowing compass core. */
public class SpoolGolemRenderer extends MobRenderer<SpoolGolem, SpoolGolemRenderState, SpoolGolemModel> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(BubbasWorldTweaks.id("spool_golem"), "main");
	public static final Identifier TEXTURE = BubbasWorldTweaks.id("textures/entity/spool_golem/spool_golem.png");
	public static final Identifier GLOW_TEXTURE = BubbasWorldTweaks.id("textures/entity/spool_golem/spool_golem_glow.png");

	public SpoolGolemRenderer(EntityRendererProvider.Context context) {
		super(context, new SpoolGolemModel(context.bakeLayer(LAYER)), 0.3F);
		this.addLayer(new LivingEntityEmissiveLayer<>(this, state -> GLOW_TEXTURE, (state, ageInTicks) -> state.glow,
				new SpoolGolemModel(context.bakeLayer(LAYER)), RenderTypes::eyes, false));
	}

	public static void initialize() {
		ModelLayerRegistry.registerModelLayer(LAYER, SpoolGolemModel::createBodyLayer);
		EntityRenderers.register(SpoolGolems.SPOOL_GOLEM, SpoolGolemRenderer::new);
	}

	@Override
	public Identifier getTextureLocation(SpoolGolemRenderState state) {
		return TEXTURE;
	}

	@Override
	public SpoolGolemRenderState createRenderState() {
		return new SpoolGolemRenderState();
	}

	@Override
	public void extractRenderState(SpoolGolem entity, SpoolGolemRenderState state, float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		state.following = entity.isFollowing() || entity.isReeling();
		state.glow = entity.glow(partialTicks);
	}
}
