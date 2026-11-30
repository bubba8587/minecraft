// dte:C1,B16,B17
package io.github.bubba8587.bubbas_reworked_mobs.bosspiglin.client;

import net.minecraft.client.renderer.entity.state.PiglinRenderState;

/** Boss Piglin render state: seated on its throne, fleeing, urging his guards on and cheering, each a 0..1 blend. */
public class BossPiglinRenderState extends PiglinRenderState {
	public float seated;
	public float fleeing;
	public float urging;
	public float cheering;
}
