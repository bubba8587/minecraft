// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.client.rope;

import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.phys.Vec3;

/** Snapshot of a RopeAnchorEntity's visual cord endpoints and lighting for client rendering. */
public class RopeAnchorRenderState extends EntityRenderState {
	public boolean visible;
	public boolean vine;
	public int tint = -1;
	public boolean spanned;
	public boolean hookDrop;
	public float tail;
	public Vec3 tailDirection = new Vec3(0.0, -1.0, 0.0);
	public float textureStart;
	public Vec3 startOffset = Vec3.ZERO;
	public Vec3 endOffset = Vec3.ZERO;
	public int startLight = 0xF000F0;
	public int endLight = 0xF000F0;
}
