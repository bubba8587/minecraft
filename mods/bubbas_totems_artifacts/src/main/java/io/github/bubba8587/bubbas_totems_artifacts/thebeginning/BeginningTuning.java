// dte:C6,B15,B19,B22
package io.github.bubba8587.bubbas_totems_artifacts.thebeginning;

import io.github.bubba8587.bubbas_totems_artifacts.BubbasTotemsArtifacts;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/** Tuning numbers and dimension keys for The Beginning (specs/totems-artifacts/the-beginning.md). */
public final class BeginningTuning {
	public static final Identifier DIMENSION_ID = BubbasTotemsArtifacts.id("the_beginning");
	public static final ResourceKey<Level> DIMENSION = ResourceKey.create(Registries.DIMENSION, DIMENSION_ID);

	/** Dimension slot ids for the three cardinal gates. */
	public static final Identifier OVERWORLD_ID = Identifier.withDefaultNamespace("overworld");
	public static final Identifier NETHER_ID = Identifier.withDefaultNamespace("the_nether");
	public static final Identifier END_ID = Identifier.withDefaultNamespace("the_end");

	/** Sanctuary geometry. */
	public static final int PLAZA_Y = 64;
	public static final int PLAZA_RADIUS = 11;
	public static final int PLINTH_RADIUS = 8;
	public static final int GATE_DISTANCE = 36;
	public static final int PLATFORM_HALF = 4;
	/** Last z the dissolving south bridge stub reaches (loose fragments drift a few blocks further). */
	public static final int SOUTH_STUB_END = 26;
	public static final int FINALITY_BRIDGE_START_Z = -41;
	public static final int FINALITY_ISLAND_Z = -74;
	public static final int FINALITY_ISLAND_Y = 74;
	public static final int FINALITY_ISLAND_RADIUS = 7;

	/** "SIFT" title at the end of the south stub: how far below the deck its last piece may sink, reach, check rate, cooldown, title timing. */
	public static final int SIFT_HINT_STUB_DROP = 2;
	public static final int SIFT_HINT_RADIUS = 6;
	public static final int SIFT_HINT_CHECK_TICKS = 10;
	public static final int SIFT_HINT_COOLDOWN_TICKS = 1200;
	public static final int SIFT_HINT_FADE_IN_TICKS = 20;
	public static final int SIFT_HINT_STAY_TICKS = 40;
	public static final int SIFT_HINT_FADE_OUT_TICKS = 30;

	/** Void rescue threshold. */
	public static final int VOID_RESCUE_Y = 32;

	/** Self-healing delay for player-placed and player-broken blocks (3 s). */
	public static final int SELF_HEAL_TICKS = 60;
	/** How often the sanctuary is checked against its canonical layout (1 s). */
	public static final int SANCTUARY_SWEEP_TICKS = 20;

	/** Portal transition ticks standing inside a white Beginning Gate (1 s; 0 in creative). */
	public static final int PORTAL_TRANSITION_TICKS = 20;

	/** Totem of Unending: temporary gate lifetime and cooldowns. */
	public static final int TEMP_GATE_DURATION_TICKS = 600;
	public static final int UNENDING_PORTAL_COOLDOWN_TICKS = 600;
	public static final int UNENDING_SAVE_COOLDOWN_TICKS = 6000;
	/** Health a fatal-blow rescue leaves (1 heart). */
	public static final float UNENDING_SAVE_HEALTH = 2.0F;
	/** Open-air spots a pocket gate needs out of its 3x3. */
	public static final int UNENDING_POCKET_MIN_BLOCKS = 6;

	/** Sky: the white void fades into the galaxy over this many ticks once Finality is reached (5 s); last keyframe of timeline beginning_sky. */
	public static final int SKY_FADE_TICKS = 100;

	/** Wild Glimmers kept living round the plaza. */
	public static final int WILD_GLIMMERS = 5;

	/** Weathered Ruined Gates in the Overworld: random_spread spacing and separation in chunks (structure_set weathered_gates holds the same). */
	public static final int WEATHERED_GATE_SPACING = 64;
	public static final int WEATHERED_GATE_SEPARATION = 24;
	/** Runes in each of the pattern's two halves; a gate keeps all of one. */
	public static final int WEATHERED_GATE_HALF = 7;
	/** Stones a gate keeps from the other half. */
	public static final int WEATHERED_GATE_MIN_EXTRA = 1;
	public static final int WEATHERED_GATE_MAX_EXTRA = 3;
	/** Deepest water or hollow below sea level a gate's ground is built up out of (by terrain adaptation) to stand above it. */
	public static final int WEATHERED_GATE_MAX_RAISE = 6;
	/** Blocks of clear air kept before and behind every gate face (owner rule). */
	public static final int WEATHERED_GATE_RUNE_CLEARANCE = 2;

	private BeginningTuning() {
	}

	/** Whether this level is The Beginning dimension. */
	public static boolean isBeginning(Level level) {
		return level.dimension().equals(DIMENSION);
	}
	/** A Beginning gate's sounds: stepping in (a low amethyst shimmer) and arriving (a beacon's swell), in place of the Nether portal's. */
	public static final float GATE_ENTER_PITCH = 0.6F;
	public static final float GATE_ENTER_VOLUME = 0.5F;
	public static final float GATE_ARRIVE_PITCH = 1.5F;
	public static final float GATE_ARRIVE_VOLUME = 0.8F;
}
