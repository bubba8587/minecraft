// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.client.glimmer;

import net.minecraft.client.renderer.entity.state.AllayRenderState;

/** Render state for The Glimmer, extending vanilla AllayRenderState with its 0..3 illumination stage. */
public class GlimmerRenderState extends AllayRenderState {
	public int lightStage;
}
