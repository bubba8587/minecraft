// dte:C1,C6,B22
package io.github.bubba8587.bubbas_reworked_mobs.camp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.InputStream;

import javax.imageio.ImageIO;

import net.minecraft.world.item.DyeColor;
import org.junit.jupiter.api.Test;

/** Haunted camps: the fire, turning haunted, the keys, and the banner reading as a ring with four spokes. */
class HauntedCampRulesTest {
	@Test
	void aHauntedCampIgnoresItsFire() {
		assertTrue(HauntedCampRules.quieted(true, false));
		assertFalse(HauntedCampRules.quieted(true, true));
		assertFalse(HauntedCampRules.quieted(false, false));
	}

	@Test
	void turningHauntedResetsAClearedCamp() {
		// cleared (banners broken, roster dead): banners go back up, the roster comes back
		assertEquals(new HauntedCampRules.Outcome(true, false), HauntedCampRules.haunt(false, true, true, 3));
		// banners standing, roster alive: armed, the roster stays out and turns ghostly
		assertEquals(new HauntedCampRules.Outcome(true, true), HauntedCampRules.haunt(true, true, false, 3));
		// nowhere to put a banner back: stays cleared, its roster stays gone
		assertEquals(new HauntedCampRules.Outcome(false, true), HauntedCampRules.haunt(false, true, true, 0));
		// never visited: armed, waiting for its first roster
		assertEquals(new HauntedCampRules.Outcome(true, false), HauntedCampRules.haunt(true, false, true, 2));
	}

	@Test
	void theHauntedBannerIsAKeyOnlyOnceCampsHaunt() {
		assertTrue(HauntedCampRules.isKey(true, false, false));
		assertFalse(HauntedCampRules.isKey(false, true, false));
		assertTrue(HauntedCampRules.isKey(false, true, true));
		assertFalse(HauntedCampRules.isKey(false, false, true));
	}

	/** Composes the banner's front face (20 x 40) from vanilla's pattern masks: true where it is dark. */
	private static boolean[][] dark() throws Exception {
		boolean[][] grid = new boolean[40][20];
		assertEquals(DyeColor.WHITE, HauntedCampRules.BASE);
		for (HauntedCampRules.Layer layer : HauntedCampRules.LAYERS) {
			BufferedImage mask;
			try (InputStream in = HauntedCampRulesTest.class.getResourceAsStream("/assets/minecraft/textures/entity/banner/" + layer.pattern() + ".png")) {
				assertNotNull(in, "vanilla's banner pattern " + layer.pattern());
				mask = ImageIO.read(in);
			}
			for (int y = 0; y < 40; y++) {
				for (int x = 0; x < 20; x++) {
					if ((mask.getRGB(x + 1, y + 1) >>> 24) > 128) {
						grid[y][x] = layer.color() != DyeColor.WHITE;
					}
				}
			}
		}
		return grid;
	}

	@Test
	void theBannerIsARingWithFourSpokes() throws Exception {
		boolean[][] g = dark();
		int cx = 9;
		int cy = 19;
		// the hub's middle is light: a ring, not a disc
		assertFalse(g[cy][cx] || g[cy][cx + 1] || g[cy + 1][cx] || g[cy + 1][cx + 1], "the ring's middle is open");
		// walking out from the middle along each axis: light, then the ring (dark), then a gap, then a spoke out to the edge
		int[][] dirs = { { 1, 0 }, { -1, 0 }, { 0, 1 }, { 0, -1 } };
		for (int[] d : dirs) {
			int x = d[0] < 0 ? cx : cx + (d[0] > 0 ? 1 : 0);
			int y = d[1] < 0 ? cy : cy + (d[1] > 0 ? 1 : 0);
			int changes = 0;
			boolean last = false;
			boolean edgeDark = false;
			for (; x >= 0 && x < 20 && y >= 0 && y < 40; x += d[0], y += d[1]) {
				if (g[y][x] != last) {
					changes++;
					last = g[y][x];
				}
				edgeDark = g[y][x];
			}
			assertTrue(changes >= 3, "ring, gap and spoke along " + d[0] + "," + d[1] + " (" + changes + " changes)");
			assertTrue(edgeDark, "the spoke reaches the edge along " + d[0] + "," + d[1]);
		}
		// the ring is closed: the light middle is walled in (a flood fill from it never reaches the banner's edge)
		boolean[][] seen = new boolean[40][20];
		java.util.ArrayDeque<int[]> open = new java.util.ArrayDeque<>();
		open.add(new int[] { cx, cy });
		seen[cy][cx] = true;
		int cells = 0;
		while (!open.isEmpty()) {
			int[] at = open.poll();
			cells++;
			assertTrue(at[0] > 0 && at[0] < 19 && at[1] > 0 && at[1] < 39, "the ring's middle leaks out at " + at[0] + "," + at[1]);
			for (int[] d : dirs) {
				int x = at[0] + d[0];
				int y = at[1] + d[1];
				if (!g[y][x] && !seen[y][x]) {
					seen[y][x] = true;
					open.add(new int[] { x, y });
				}
			}
		}
		assertTrue(cells >= 4, "the ring's middle is more than a dot: " + cells + " cells");
	}
}
