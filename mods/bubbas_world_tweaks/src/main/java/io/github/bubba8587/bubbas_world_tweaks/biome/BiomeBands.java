// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.biome;

import io.github.bubba8587.bubbas_world_tweaks.WorldTweaksTuning;
import net.minecraft.world.level.biome.Climate;

/** Overworld climate bands moved: a narrower warm band (savanna, jungle) and frozen band (specs/world-tweaks/biome-bands.md). */
public final class BiomeBands {
	/** Band edges on the temperature map, and the humidity edges inside the warm band, each from -1 to 1. */
	public record Edges(float[] temperature, float[] warmHumidity) {
	}

	/** Vanilla's edges (OverworldBiomeBuilder.temperatures and humidities). */
	public static final Edges VANILLA = new Edges(new float[] {-1.0F, -0.45F, -0.15F, 0.2F, 0.55F, 1.0F},
			new float[] {-1.0F, -0.35F, -0.1F, 0.1F, 0.3F, 1.0F});
	private static final ThreadLocal<Edges> OVERRIDE = new ThreadLocal<>();

	private BiomeBands() {
	}

	/**
	 * Edges with the frozen band's warm edge at frozenEdge, the warm band's cool edge at warmEdge, and, inside the warm
	 * band, the dry biomes' wet edge at warmDryEdge (the driest step scaled with it).
	 */
	public static Edges edges(float frozenEdge, float warmEdge, float warmDryEdge) {
		float[] t = VANILLA.temperature().clone();
		t[1] = frozenEdge;
		t[3] = warmEdge;
		float[] h = VANILLA.warmHumidity().clone();
		h[1] = -1.0F + (h[1] + 1.0F) * (warmDryEdge + 1.0F) / (h[2] + 1.0F);
		h[2] = warmDryEdge;
		return new Edges(t, h);
	}

	public static Edges current() {
		Edges o = OVERRIDE.get();
		return o != null ? o : WorldTweaksTuning.BIOME_EDGES;
	}

	/** Runs build (a biome table being built on this thread) with other edges: reports and tests. */
	public static void with(Edges edges, Runnable build) {
		Edges before = OVERRIDE.get();
		OVERRIDE.set(edges);
		try {
			build.run();
		} finally {
			OVERRIDE.set(before);
		}
	}

	/** Whether vanilla's band indices are savanna's (warm, the two driest steps): the only place windswept savanna stays. */
	public static boolean savannaClimate(int temperatureIndex, int humidityIndex) {
		return temperatureIndex == 3 && humidityIndex < 2;
	}

	/** Whether a vanilla temperature range lies inside vanilla's warm band. */
	public static boolean warm(Climate.Parameter temperature) {
		return temperature.min() >= Climate.quantizeCoord(VANILLA.temperature()[3]) && temperature.max() <= Climate.quantizeCoord(VANILLA.temperature()[4]);
	}

	/** A vanilla range with each end moved from vanilla's edges to these (straight lines between edges). */
	public static Climate.Parameter remap(Climate.Parameter p, float[] from, float[] to) {
		return new Climate.Parameter(map(p.min(), from, to), map(p.max(), from, to));
	}

	private static long map(long q, float[] from, float[] to) {
		float v = Climate.unquantizeCoord(q);
		for (int i = 0; i + 1 < from.length; i++) {
			if (v >= from[i] && v <= from[i + 1]) {
				float f = (v - from[i]) / (from[i + 1] - from[i]);
				return Climate.quantizeCoord(to[i] + f * (to[i + 1] - to[i]));
			}
		}
		return q;
	}
}
