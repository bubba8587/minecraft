// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.nexus;

import io.github.bubba8587.bubbas_totems_artifacts.BubbasTotemsArtifacts;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/** Tuning numbers and dimension key for The Beginning and Totem of Unending. */
public final class BeginningTuning {
	public static final ResourceKey<Level> THE_BEGINNING = ResourceKey.create(Registries.DIMENSION, BubbasTotemsArtifacts.id("the_beginning"));

	// Sanctuary geometry.
	public static final int SANCTUARY_Y = 80;
	public static final int PLAZA_RADIUS = 8;
	public static final int BRIDGE_LENGTH = 9;
	public static final int GATE_PLATFORM_HALF = 3;
	public static final int VOID_RESCUE_Y = 58;
	public static final int CLOUD_FLOOR_Y = 56;

	// Self-healing and portals.
	public static final int SELF_HEAL_TICKS = 60;
	public static final int PORTAL_COOLDOWN_TICKS = 60;
	public static final int TEMP_GATE_LIFETIME_TICKS = 400;

	// Weathered ruined gates.
	public static final int RUINED_MIN_RUNES = 5;
	public static final int RUINED_MAX_RUNES = 7;

	// Totem of Unending.
	public static final int UNENDING_GATE_COOLDOWN_TICKS = 600;
	public static final int UNENDING_SAVE_COOLDOWN_TICKS = 6000;
	public static final int APPARITION_INTERVAL_TICKS = 300;
	public static final int APPARITION_MAX_NEAR = 4;
	public static final double APPARITION_CHECK_RANGE = 32.0;
	public static final int APPARITION_MIN_DIST = 12;
	public static final int APPARITION_MAX_DIST = 24;
	public static final float APPARITION_ARMOR_CHANCE = 0.85F;

	private BeginningTuning() {
	}
}
