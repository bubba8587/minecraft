// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import io.github.bubba8587.bubbas_world_tweaks.api.ScuttlerRunes;
import io.github.bubba8587.bubbas_world_tweaks.golem.scuttler.ScuttlerNetwork;
import io.github.bubba8587.shared.test.TestCleanup;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.jspecify.annotations.Nullable;

/** In-memory ScuttlerRunes backend for World Tweaks standalone game tests (Totems & Artifacts provides the real one). */
public final class TestScuttlerRunes implements ScuttlerRunes.Provider {
	private record Key(BlockPos pos, Direction face) {
	}

	private record Entry(int rune, boolean lit, @Nullable BlockPos toward) {
	}

	private static final TestScuttlerRunes INSTANCE = new TestScuttlerRunes();
	private final Map<Key, Entry> entries = new HashMap<>();
	/** The Chisel's backend it stands in for: the rune count comes from there. */
	private ScuttlerRunes.@Nullable Provider chisel;

	private TestScuttlerRunes() {
	}

	public static TestScuttlerRunes install() {
		if (ScuttlerRunes.provider() != INSTANCE) {
			INSTANCE.chisel = ScuttlerRunes.provider();
			ScuttlerRunes.register(INSTANCE);
			TestCleanup.onAreaWipe(TestScuttlerRunes::forgetIn);
		}
		return INSTANCE;
	}

	/** Forgets the runes and the Scuttler network's patches inside a finished test's area. */
	public static void forgetIn(ServerLevel level, BoundingBox box) {
		INSTANCE.entries.keySet().removeIf(k -> box.isInside(k.pos()));
		ScuttlerNetwork.forgetIn(level, box);
	}

	/** Lights or dims one rune directly, as a stale glow left from before a restart would be. */
	public static void setLit(BlockPos pos, Direction face, boolean lit) {
		Key k = new Key(pos.immutable(), face);
		Entry old = INSTANCE.entries.get(k);
		if (old != null) {
			INSTANCE.entries.put(k, new Entry(old.rune(), lit, null));
		}
	}

	public static void clearArea(BlockPos origin, int size) {
		INSTANCE.entries.keySet().removeIf(k -> k.pos().getX() >= origin.getX() - 4 && k.pos().getX() <= origin.getX() + size + 4
				&& k.pos().getZ() >= origin.getZ() - 4 && k.pos().getZ() <= origin.getZ() + size + 4);
	}

	public static void carve(ServerLevel level, BlockPos pos, Direction face, int rune) {
		install();
		Key k = new Key(pos.immutable(), face);
		if (rune < 0) {
			INSTANCE.entries.remove(k);
		} else {
			INSTANCE.entries.put(k, new Entry(rune, false, null));
		}
		ScuttlerRunes.onCarved(level, null, pos.immutable(), face);
	}

	/** Carves all 4 top faces of a 2x2 sculk patch (NW, NE, SW, SE). */
	public static void carvePatch(ServerLevel level, BlockPos corner, int nw, int ne, int sw, int se) {
		carve(level, corner, Direction.UP, nw);
		carve(level, corner.offset(1, 0, 0), Direction.UP, ne);
		carve(level, corner.offset(0, 0, 1), Direction.UP, sw);
		carve(level, corner.offset(1, 0, 1), Direction.UP, se);
	}

	private static final AtomicInteger NEXT_ADDRESS = new AtomicInteger();

	/**
	 * A patch address no other test's patch shares while both live (patches with one address pair up world-wide): rune 0, which
	 * no fixed test address uses, and three different runes, a new set each call (2300 before it repeats).
	 */
	public static int[] uniqueAddress() {
		int n = NEXT_ADDRESS.getAndIncrement() % 2300;
		for (int a = 1; a <= 23; a++) {
			for (int b = a + 1; b <= 24; b++) {
				for (int c = b + 1; c <= 25; c++) {
					if (n-- == 0) {
						return new int[] {0, a, b, c};
					}
				}
			}
		}
		throw new IllegalStateException();
	}

	/** Carves a 2x2 sculk patch's 4 top faces with an address (NW, NE, SW, SE). */
	public static void carvePatch(ServerLevel level, BlockPos corner, int[] address) {
		carvePatch(level, corner, address[0], address[1], address[2], address[3]);
	}

	/** Carves all 4 top faces of a 2x2 sculk patch with the same rune. */
	public static void carvePatch(ServerLevel level, BlockPos corner, int rune) {
		carvePatch(level, corner, rune, rune, rune, rune);
	}

	public static boolean isLit(BlockPos pos, Direction face) {
		Entry e = INSTANCE.entries.get(new Key(pos.immutable(), face));
		return e != null && e.lit();
	}

	@Override
	public int runeCount() {
		return this.chisel != null ? this.chisel.runeCount() : 0;
	}

	@Override
	public int at(Level level, BlockPos pos, Direction face) {
		Entry e = this.entries.get(new Key(pos.immutable(), face));
		return e == null ? ScuttlerRunes.BLANK : e.rune();
	}

	@Override
	public void set(Level level, BlockPos pos, Direction face, int rune) {
		Key k = new Key(pos.immutable(), face);
		if (rune < 0) {
			this.entries.remove(k);
		} else {
			this.entries.put(k, new Entry(rune, false, null));
		}
	}

	@Override
	public List<ScuttlerRunes.Face> near(Level level, BlockPos centre, int radius) {
		List<ScuttlerRunes.Face> out = new ArrayList<>();
		for (var entry : this.entries.entrySet()) {
			BlockPos p = entry.getKey().pos();
			if (Math.abs(p.getX() - centre.getX()) <= radius
					&& Math.abs(p.getY() - centre.getY()) <= radius
					&& Math.abs(p.getZ() - centre.getZ()) <= radius) {
				out.add(new ScuttlerRunes.Face(p, entry.getKey().face(), entry.getValue().rune(), entry.getValue().lit()));
			}
		}
		return out;
	}

	@Override
	public void lightAll(Level level, Direction face, boolean lit, Map<BlockPos, @Nullable BlockPos> towardByCell, boolean intoBlock) {
		towardByCell.forEach((pos, toward) -> {
			Key k = new Key(pos.immutable(), face);
			Entry old = this.entries.get(k);
			if (old != null) {
				this.entries.put(k, new Entry(old.rune(), lit, lit ? toward : null));
			}
		});
	}
}
