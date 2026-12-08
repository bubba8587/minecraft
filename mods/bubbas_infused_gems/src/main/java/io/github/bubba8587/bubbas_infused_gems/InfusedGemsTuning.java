// dte:C4
package io.github.bubba8587.bubbas_infused_gems;

/** Every number the owner tunes by playing that is not in balance.json (tools/gem-balance.py writes that). */
public final class InfusedGemsTuning {
	private InfusedGemsTuning() {
	}

	/** Potency hits linger at least 4 s. */
	public static final int POTENCY_FLOOR_TICKS = 80;
	/** A hit-applied Poison or Wither deals damage this often (ticks). */
	public static final int DAMAGE_INTERVAL = 10;
	/** Always-on worn effects are re-applied for this long, checked this often. */
	public static final int ALWAYS_ON_TICKS = 100;
	public static final int ALWAYS_ON_REFRESH = 20;
	/** How near the owner an Oozing slime counts toward the cap. */
	public static final double SLIME_NEAR = 128.0;
	/** Brewing-stand moments go to players this close to the stand. */
	public static final double BREWING_WITNESS_RADIUS = 16.0;
}
