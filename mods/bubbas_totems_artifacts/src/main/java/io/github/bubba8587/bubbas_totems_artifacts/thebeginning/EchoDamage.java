// dte:C6,B17,B22
package io.github.bubba8587.bubbas_totems_artifacts.thebeginning;

/** The Echo Sword's echo strike and Echoes' damage rules, as numbers (specs/totems-artifacts/echoes.md, "The Echo Sword"). */
public final class EchoDamage {
	/** What an Echo takes from a hit. */
	public enum Kind {
		/** Melee, projectiles, explosions, falling blocks: {@code #bubbas_totems_artifacts:echo_resistant_to}. */
		PHYSICAL,
		/** An Echo Sword's echo strike: {@code #bubbas_totems_artifacts:echo_weak_to}. */
		ECHO_STRIKE,
		/** Everything else (fire, magic, Smite's purge). */
		OTHER
	}

	private EchoDamage() {
	}

	/** The echo strike's damage for a sword hit of {@code hit} (the hit's damage before armor). */
	public static float strike(float hit) {
		return hit * EchoTuning.STRIKE_DAMAGE_FRACTION;
	}

	/** What an Echo takes of {@code damage} (after armor) of this kind. */
	public static float echoTakes(float damage, Kind kind) {
		return switch (kind) {
			case PHYSICAL -> damage * EchoTuning.PHYSICAL_DAMAGE_TAKEN;
			case ECHO_STRIKE -> damage * EchoTuning.STRIKE_DAMAGE_TAKEN;
			case OTHER -> damage;
		};
	}

	/** Full-strength swings (every SWORD_SWING_TICKS) to kill {@code health}: each hit deals {@code hitAfterArmour}; an Echo Sword's echo, at most once per STRIKE_COOLDOWN_TICKS, a share of {@code hitBeforeArmour}. */
	public static int hitsToKill(double health, float hitAfterArmour, float hitBeforeArmour, boolean echoTarget, boolean echoSword) {
		float hit = echoTarget ? echoTakes(hitAfterArmour, Kind.PHYSICAL) : hitAfterArmour;
		float strike = strike(hitBeforeArmour);
		float echo = echoTarget ? echoTakes(strike, Kind.ECHO_STRIKE) : strike;
		double dealt = 0.0;
		double lastEcho = Double.NEGATIVE_INFINITY;
		for (int swing = 1; ; swing++) {
			double at = (swing - 1) * EchoTuning.SWORD_SWING_TICKS;
			dealt += hit;
			if (echoSword && at - lastEcho >= EchoTuning.STRIKE_COOLDOWN_TICKS) {
				dealt += echo;
				lastEcho = at;
			}
			if (dealt >= health - 1.0E-6) {
				return swing;
			}
		}
	}
}
