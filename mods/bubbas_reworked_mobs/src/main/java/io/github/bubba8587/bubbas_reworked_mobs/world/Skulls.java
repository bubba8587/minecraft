// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.world;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.properties.RotationSegment;

/**
 * Standing skulls and heads: their 16-step rotation is the placer's facing (vanilla SkullBlock), so the face looks the
 * other way, back at the placer. Banners and signs count the opposite way round.
 */
public final class Skulls {
	private Skulls() {
	}

	/** The rotation whose face looks {@code face}. */
	public static int facing(Direction face) {
		return RotationSegment.convertToSegment(face.getOpposite());
	}

	/** The way the face of a skull with this rotation looks, to the nearest side. */
	public static Direction faceOf(int rotation) {
		return Direction.fromYRot(rotation * 22.5F).getOpposite();
	}
}
