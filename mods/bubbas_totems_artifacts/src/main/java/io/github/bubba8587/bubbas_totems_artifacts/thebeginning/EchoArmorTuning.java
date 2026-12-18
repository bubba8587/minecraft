// dte:C6,B22
package io.github.bubba8587.bubbas_totems_artifacts.thebeginning;

/** Echo Armour (specs/totems-artifacts/echo-armor.md, "Numbers"). */
public final class EchoArmorTuning {
	// --- stats: diamond's (vanilla ArmorMaterials.DIAMOND) ---
	public static final int DURABILITY = 33;
	public static final int DEFENSE_BOOTS = 3;
	public static final int DEFENSE_LEGGINGS = 6;
	public static final int DEFENSE_CHESTPLATE = 8;
	public static final int DEFENSE_HELMET = 3;
	public static final int DEFENSE_BODY = 11;
	public static final int ENCHANTABILITY = 10;
	public static final float TOUGHNESS = 2.0F;
	/** Netherite's is 0.1 a piece; Echo Armour is about being pushed, so none. */
	public static final float KNOCKBACK_RESISTANCE = 0.0F;

	// --- the echo back (a full set; each piece is a quarter) ---
	/** Pieces in a full set. */
	public static final int FULL_SET = 4;
	/** Share of a hit (before armour) echoed back at the attacker as true damage. */
	public static final double RETURN_SHARE_FULL_SET = 1.0 / 3.0;
	/** Most one hit can echo back (3 hearts): a charged mace smash doesn't echo back 17. */
	public static final double MAX_RETURN = 6.0;
	/** Most one hit echoes back when the wearer is not a player (an Echo in its carrier's copied set): half a heart. */
	public static final double MAX_RETURN_NON_PLAYER = 1.0;
	/** Knockback added to vanilla's 0.4 on the wearer, away from the hit. */
	public static final double EXTRA_KNOCKBACK_FULL_SET = 0.6;

	private EchoArmorTuning() {
	}
}
