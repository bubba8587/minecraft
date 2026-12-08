// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.relic;

import java.util.ArrayList;
import java.util.List;

import io.github.bubba8587.bubbas_totems_artifacts.chisel.ChiselTuning;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.XoroshiroRandomSource;

/** Each relic's rune code: one rune per map piece, from the world seed, the relic's name and its size alone. */
public final class RelicRunes {
	private static final long SALT = 0x7A2E_51C0_2026_1206L;

	private RelicRunes() {
	}

	/** The {@code size} runes (all different) of a relic, read left to right, top row first. */
	public static List<Integer> of(long worldSeed, String name, int size) {
		RandomSource random = new XoroshiroRandomSource(worldSeed ^ SALT, name.hashCode() * 31L + size);
		List<Integer> pool = new ArrayList<>();
		for (int i = 0; i < ChiselTuning.RUNES; i++) {
			pool.add(i);
		}
		List<Integer> out = new ArrayList<>(size);
		for (int i = 0; i < size; i++) {
			out.add(pool.remove(random.nextInt(pool.size())));
		}
		return List.copyOf(out);
	}

	/** Rows and columns of a size's grid (2 for 4, 3 for 9). */
	public static int side(int size) {
		return (int) Math.round(Math.sqrt(size));
	}
}
