// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.client.golem.tether;

import net.minecraft.client.core.registries.BuiltInClientRegistries;
import io.github.bubba8587.bubbas_world_tweaks.BubbasWorldTweaks;
import io.github.bubba8587.bubbas_world_tweaks.golem.tether.TetherGolem;
import io.github.bubba8587.bubbas_world_tweaks.golem.tether.TetherGolems;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.LivingEntityEmissiveLayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;

/** Tether Golem renderer: chiseled Lodestone cube with glowing compass core. */
public class TetherGolemRenderer extends MobRenderer<TetherGolem, TetherGolemRenderState, TetherGolemModel> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(BubbasWorldTweaks.id("tether_golem"), "main");
	public static final Identifier TEXTURE = BubbasWorldTweaks.id("textures/entity/tether_golem/tether_golem.png");
	public static final Identifier GLOW_TEXTURE = BubbasWorldTweaks.id("textures/entity/tether_golem/tether_golem_glow.png");

	public TetherGolemRenderer(EntityRendererProvider.Context context) {
		super(context, new TetherGolemModel(context.bakeLayer(LAYER)), 0.3F);
		this.addLayer(new LivingEntityEmissiveLayer<>(this, state -> GLOW_TEXTURE, (state, ageInTicks) -> state.glow,
				new TetherGolemModel(context.bakeLayer(LAYER)), RenderTypes::eyes, false));
	}

	public static void initialize() {
		ModelLayerRegistry.registerModelLayer(LAYER, TetherGolemModel::createBodyLayer);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, TetherGolems.TETHER_GOLEM, TetherGolemRenderer::new);
	}

	@Override
	public Identifier getTextureLocation(TetherGolemRenderState state) {
		return TEXTURE;
	}

	@Override
	public TetherGolemRenderState createRenderState() {
		return new TetherGolemRenderState();
	}

	@Override
	public void extractRenderState(TetherGolem entity, TetherGolemRenderState state, float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		state.following = entity.isFollowing() || entity.isReeling();
		state.glow = entity.glow(partialTicks);
	}
}
