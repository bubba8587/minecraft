// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.thebeginning;

/** Echo Armour's sums, per piece worn (a quarter of the full set's each, as vanilla Protection adds per piece). */
public final class EchoReturn {
	private EchoReturn() {
	}

	/** Share of a hit echoed back with this many pieces worn. */
	public static double share(int pieces) {
		return EchoArmorTuning.RETURN_SHARE_FULL_SET * clamp(pieces) / EchoArmorTuning.FULL_SET;
	}

	/** Knockback added to vanilla's on the wearer with this many pieces worn. */
	public static double extraKnockback(int pieces) {
		return EchoArmorTuning.EXTRA_KNOCKBACK_FULL_SET * clamp(pieces) / EchoArmorTuning.FULL_SET;
	}

	/** True damage echoed back for a hit of {@code damage} (before armour), capped per hit. */
	public static float returned(float damage, int pieces, boolean playerWearer) {
		double cap = playerWearer ? EchoArmorTuning.MAX_RETURN : EchoArmorTuning.MAX_RETURN_NON_PLAYER;
		return (float) Math.min(cap, Math.max(0.0, damage) * share(pieces));
	}

	static int clamp(int pieces) {
		return Math.max(0, Math.min(EchoArmorTuning.FULL_SET, pieces));
	}
}
