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

	/** The echo strike's damage for a sword hit of {@code hit} (the hit's damage before armour). */
	public static float strike(float hit) {
		return hit * EchoTuning.STRIKE_DAMAGE_FRACTION;
	}

	/** What an Echo takes of {@code damage} (after armour) of this kind. */
	public static float echoTakes(float damage, Kind kind) {
		return switch (kind) {
			case PHYSICAL -> damage * EchoTuning.PHYSICAL_DAMAGE_TAKEN;
			case ECHO_STRIKE -> damage * EchoTuning.STRIKE_DAMAGE_TAKEN;
			case OTHER -> damage;
		};
	}

	/** Full-strength swings to kill {@code health}: each hit deals {@code hitAfterArmour}, its echo (Echo Sword only) a share of {@code hitBeforeArmour}. */
	public static int hitsToKill(double health, float hitAfterArmour, float hitBeforeArmour, boolean echoTarget, boolean echoSword) {
		float perSwing = echoTarget ? echoTakes(hitAfterArmour, Kind.PHYSICAL) : hitAfterArmour;
		if (echoSword) {
			float strike = strike(hitBeforeArmour);
			perSwing += echoTarget ? echoTakes(strike, Kind.ECHO_STRIKE) : strike;
		}
		return (int) Math.ceil(health / perSwing - 1.0E-6);
	}
}
