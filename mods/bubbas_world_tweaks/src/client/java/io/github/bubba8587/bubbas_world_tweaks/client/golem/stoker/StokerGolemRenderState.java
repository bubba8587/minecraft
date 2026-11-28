// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.client.golem.stoker;

import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;

/** What the Stoker Golem model needs to pose itself. */
public class StokerGolemRenderState extends ArmedEntityRenderState {
	/** Stoking pose blend (0-1): working a furnace. */
	public float stoking;
	/** Rummaging pose blend (0-1): working a chest. */
	public float rummaging;
	/** Belly glow (0-1): worked a furnace recently. */
	public float glow;
	/** Holding items to carry. */
	public boolean carrying;
}
