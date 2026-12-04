// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.client.wanderer;

import io.github.bubba8587.bubbas_reworked_mobs.BubbasReworkedMobs;
import io.github.bubba8587.bubbas_reworked_mobs.wanderer.Wanderers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.entity.WanderingTraderRenderer;
import net.minecraft.client.renderer.entity.state.VillagerRenderState;
import net.minecraft.resources.Identifier;

/** Reskinned WanderingTraderRenderer for Wandering Explorer, Apothecary, and Drover. */
public class WandererRenderer extends WanderingTraderRenderer {
	private static final Identifier EXPLORER_TEX = BubbasReworkedMobs.id("textures/entity/wanderer/wandering_explorer.png");
	private static final Identifier APOTHECARY_TEX = BubbasReworkedMobs.id("textures/entity/wanderer/wandering_apothecary.png");
	private static final Identifier DROVER_TEX = BubbasReworkedMobs.id("textures/entity/wanderer/wandering_drover.png");

	private final Identifier texture;

	public WandererRenderer(EntityRendererProvider.Context context, Identifier texture) {
		super(context);
		this.texture = texture;
	}

	public static void initialize() {
		EntityRenderers.register(Wanderers.WANDERING_EXPLORER, c -> new WandererRenderer(c, EXPLORER_TEX));
		EntityRenderers.register(Wanderers.WANDERING_APOTHECARY, c -> new WandererRenderer(c, APOTHECARY_TEX));
		EntityRenderers.register(Wanderers.WANDERING_DROVER, c -> new WandererRenderer(c, DROVER_TEX));
	}

	@Override
	public Identifier getTextureLocation(VillagerRenderState state) {
		return this.texture;
	}
}
