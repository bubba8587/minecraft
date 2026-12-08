// dte:B15
package io.github.bubba8587.bubbas_wanderings.test;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import io.github.bubba8587.bubbas_wanderings.WanderingsTuning;
import io.github.bubba8587.bubbas_wanderings.site.Site;
import io.github.bubba8587.bubbas_wanderings.structure.Landmarks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** The Wanderings spacing rules, checked over what a real-world survey found (specs/wanderings/README.md, "Spacing"). */
final class SpacingChecks {
	/** A built structure: its set's name and its pieces. */
	record Built(String kind, BlockPos start, List<BoundingBox> boxes) {
	}

	private static final Set<Site.Kind> WATER_KINDS = EnumSet.of(Site.Kind.LILY_DIVE, Site.Kind.STEPPING_STONES);
	private static final Set<Site.Kind> STRUCTURE_KINDS = EnumSet.of(Site.Kind.WISHING_WELL, Site.Kind.FLAGPOLE, Site.Kind.LOOK_THROUGH,
			Site.Kind.GLIDE_ARCH);

	private SpacingChecks() {
	}

	/** No two structures' pieces within LANDMARK_SPACING, of one kind or of two. */
	static void structures(List<Built> built) {
		double same = Double.POSITIVE_INFINITY;
		double other = Double.POSITIVE_INFINITY;
		String worst = "";
		for (int i = 0; i < built.size(); i++) {
			for (int j = i + 1; j < built.size(); j++) {
				Built a = built.get(i);
				Built b = built.get(j);
				double d = gap(a.boxes(), b.boxes());
				if (a.kind().equals(b.kind())) {
					same = Math.min(same, d);
				} else {
					other = Math.min(other, d);
				}
				if (d < WanderingsTuning.LANDMARK_SPACING) {
					worst = a.kind() + " at " + a.start().toShortString() + " and " + b.kind() + " at " + b.start().toShortString() + ", " + Math.round(d) + " blocks";
				}
			}
		}
		System.out.println(String.format(Locale.ROOT, "[spacing] %d structures: closest two of one kind %.0f blocks apart, of two kinds %.0f (rule: %d)",
				built.size(), same, other, WanderingsTuning.LANDMARK_SPACING));
		if (!worst.isEmpty()) {
			throw new AssertionError("structures closer than " + WanderingsTuning.LANDMARK_SPACING + " blocks: " + worst);
		}
	}

	/**
	 * Land sites near the surface at least CAVE_SEPARATION + 1 chunks apart, water sites WATER_SEPARATION + 1 apart (each grid on
	 * its own), and both SITE_LANDMARK_MARGIN from every structure site.
	 */
	static void sites(ServerLevel level, List<Site> sites) {
		List<BlockPos> shallow = new ArrayList<>();
		List<BlockPos> water = new ArrayList<>();
		List<BlockPos> structures = new ArrayList<>();
		for (Site s : sites) {
			if (STRUCTURE_KINDS.contains(s.kind())) {
				structures.add(s.pos());
				structures.add(s.ref());
			}
		}
		for (Site s : sites) {
			if (STRUCTURE_KINDS.contains(s.kind())) {
				continue;
			}
			if (WATER_KINDS.contains(s.kind()) && openWater(level, s)) {
				water.add(s.pos());
			} else if (s.pos().getY() >= level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, s.pos().getX(), s.pos().getZ())
					- WanderingsTuning.CAVE_SURFACE_DEPTH) {
				shallow.add(s.pos());
			}
		}
		String worst = grid("land sites near the surface", shallow, structures, WanderingsTuning.CAVE_SEPARATION + 1);
		String wet = grid("water sites", water, structures, WanderingsTuning.WATER_SEPARATION + 1);
		if (!worst.isEmpty() || !wet.isEmpty()) {
			throw new AssertionError("sites too close: " + worst + " " + wet);
		}
	}

	/** Whether a water kind sits on open water, the water layer's: a cave layer's stepping stones lie on a lake under the ground, on the cave grid. */
	static boolean openWater(ServerLevel level, Site s) {
		return s.pos().getY() >= level.getHeight(Heightmap.Types.WORLD_SURFACE, s.pos().getX(), s.pos().getZ()) - 2;
	}

	private static String grid(String what, List<BlockPos> shallow, List<BlockPos> structures, int minChunks) {
		double apart = Double.POSITIVE_INFINITY;
		double fromStructure = Double.POSITIVE_INFINITY;
		String worst = "";
		for (int i = 0; i < shallow.size(); i++) {
			BlockPos a = shallow.get(i);
			for (int j = i + 1; j < shallow.size(); j++) {
				BlockPos b = shallow.get(j);
				apart = Math.min(apart, flat(a, b));
				if (Math.hypot((a.getX() >> 4) - (b.getX() >> 4), (a.getZ() >> 4) - (b.getZ() >> 4)) < minChunks) {
					worst = "sites at " + a.toShortString() + " and " + b.toShortString();
				}
			}
			for (BlockPos p : structures) {
				fromStructure = Math.min(fromStructure, flat(a, p));
				if (flat(a, p) < WanderingsTuning.SITE_LANDMARK_MARGIN) {
					worst = "site at " + a.toShortString() + " and structure block " + p.toShortString();
				}
			}
		}
		System.out.println(String.format(Locale.ROOT, "[spacing] %d %s: closest two %.0f blocks apart, closest to a structure %.0f (rules: %d chunks, %d blocks)",
				shallow.size(), what, apart, fromStructure, minChunks, WanderingsTuning.SITE_LANDMARK_MARGIN));
		return worst;
	}

	private static double gap(List<BoundingBox> a, List<BoundingBox> b) {
		double best = Double.POSITIVE_INFINITY;
		for (BoundingBox x : a) {
			for (BoundingBox y : b) {
				best = Math.min(best, Landmarks.apart(x, y));
			}
		}
		return best;
	}

	private static double flat(BlockPos a, BlockPos b) {
		return Math.hypot(a.getX() - b.getX(), a.getZ() - b.getZ());
	}
}
