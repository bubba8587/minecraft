// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.client.golem.scuttler;

import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/** What the Scuttler Golem model and its layers need. */
public class ScuttlerGolemRenderState extends LivingEntityRenderState {
	/** How far into the ground it is (0 standing, 1 fully under). */
	public float sunk;
	/** Sinking (true) or surfacing (false) while {@link #sunk} is above 0. */
	public boolean sinking;
	/** Waiting at a blocked drop-off. */
	public boolean waiting;
	/** Has a barrel on its back. */
	public boolean carrying;
	/** The carried barrel (empty when not carrying). */
	public final BlockModelRenderState cargo = new BlockModelRenderState();
}
