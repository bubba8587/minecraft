// dte:B15
package io.github.bubba8587.bubbas_wanderings.site;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.bubba8587.bubbas_wanderings.BubbasWanderings;
import io.github.bubba8587.bubbas_wanderings.WanderingsTuning;
import net.minecraft.world.item.Item;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A puzzle site: kind, solving block, optional reference block, solved flag, rune wall face (or glide ring axis), and fallen blocks to clear
 * (specs/wanderings/sites.md).
 */
public record Site(Kind kind, BlockPos pos, BlockPos ref, boolean solved, @Nullable Direction face, List<BlockPos> fallen, List<java.util.UUID> solvers) {
	/** Blocks a standing stone is rebuilt from. */
	public static final TagKey<Block> STANDING_STONES = TagKey.create(Registries.BLOCK, BubbasWanderings.id("standing_stones"));
	/** Blocks a trilithon's lintel is put back with: the standing stones and their slabs. */
	public static final TagKey<Block> LINTEL_STONES = TagKey.create(Registries.BLOCK, BubbasWanderings.id("lintel_stones"));
	/** Blocks that crown a flagpole: any lantern. */
	public static final TagKey<Block> FLAGPOLE_LIGHTS = TagKey.create(Registries.BLOCK, BubbasWanderings.id("flagpole_lights"));

	/** How far, sideways, a site's watched blocks and solving spots reach from its own block (a bench of up to 4 pots, or fallen stones). */
	public static final int REACH = 3;

	public static final Codec<Site> CODEC = RecordCodecBuilder.create(i -> i.group(
			Kind.CODEC.fieldOf("kind").forGetter(Site::kind),
			BlockPos.CODEC.fieldOf("pos").forGetter(Site::pos),
			BlockPos.CODEC.optionalFieldOf("ref").forGetter(s -> s.ref.equals(s.pos) ? Optional.empty() : Optional.of(s.ref)),
			Codec.BOOL.optionalFieldOf("solved", false).forGetter(Site::solved),
			Direction.CODEC.optionalFieldOf("face").forGetter(s -> Optional.ofNullable(s.face)),
			BlockPos.CODEC.listOf().optionalFieldOf("fallen", List.of()).forGetter(Site::fallen),
			net.minecraft.core.UUIDUtil.CODEC.listOf().optionalFieldOf("solvers", List.of()).forGetter(Site::solvers))
			.apply(i, (kind, pos, ref, solved, face, fallen, solvers) -> new Site(kind, pos, ref.orElse(pos), solved, face.orElse(null), List.copyOf(fallen), List.copyOf(solvers))));

	public Site(Kind kind, BlockPos pos, BlockPos ref, boolean solved, @Nullable Direction face, List<BlockPos> fallen) {
		this(kind, pos, ref, solved, face, fallen, List.of());
	}

	public Site(Kind kind, BlockPos pos) {
		this(kind, pos, pos);
	}

	public Site(Kind kind, BlockPos pos, BlockPos ref) {
		this(kind, pos, ref, (Direction) null);
	}

	/** A rune pattern: its blank, its ref cell, and the wall face its runes are carved on. */
	public Site(Kind kind, BlockPos pos, BlockPos ref, @Nullable Direction face) {
		this(kind, pos.immutable(), ref.immutable(), false, face, List.of());
	}

	/** A rebuild site with fallen blocks on the ground that must be cleared before it pays. */
	public Site(Kind kind, BlockPos pos, BlockPos ref, List<BlockPos> fallen) {
		this(kind, pos.immutable(), ref.immutable(), false, null, fallen.stream().map(BlockPos::immutable).toList());
	}

	/** A site storing both a wall face and a list of related positions (e.g. a surface rune monolith). */
	public Site(Kind kind, BlockPos pos, BlockPos ref, @Nullable Direction face, List<BlockPos> fallen) {
		this(kind, pos.immutable(), ref.immutable(), false, face, fallen.stream().map(BlockPos::immutable).toList());
	}

	public Site asSolved() {
		return new Site(kind, pos, ref, true, face, fallen, solvers);
	}

	/** Solved by this player: a replayable kind records them (each player once), any other is solved for good. */
	public Site solvedBy(net.minecraft.world.entity.player.@Nullable Player player) {
		if (!kind.replayable() || player == null) {
			return asSolved();
		}
		List<java.util.UUID> more = new java.util.ArrayList<>(solvers);
		more.add(player.getUUID());
		return new Site(kind, pos, ref, solved, face, fallen, List.copyOf(more));
	}

	/** Whether it has paid this player already: a replayable kind pays each player once (no player: once for nobody), any other once in all. */
	public boolean doneFor(net.minecraft.world.entity.player.@Nullable Player player) {
		return kind.replayable() && player != null ? solvers.contains(player.getUUID()) : solved;
	}

	/** A rune pattern's wall face: the stored one, or for a site saved without it, the side its ref cell carries a rune. */
	public @Nullable Direction runeFace(Level level) {
		return face != null ? face : RuneLink.face(level, ref);
	}

	/** A monolith reference block's wall face (encoded by the single air block in {@link #fallen}, else {@link #face}). */
	public @Nullable Direction refFace(Level level) {
		if (!fallen.isEmpty()) {
			BlockPos f = fallen.getFirst();
			Direction d = Direction.getNearest(f.getX() - ref.getX(), f.getY() - ref.getY(), f.getZ() - ref.getZ(), null);
			if (d != null) {
				return d;
			}
		}
		return runeFace(level);
	}

	/** Whether a change at this block can solve the site: its own block, any block of its column, or a fallen/pedestal block. */
	public boolean watches(BlockPos changed) {
		if (kind != Kind.RUNE_MONOLITH && kind != Kind.GLIDE_ARCH && fallen.contains(changed)) {
			return true;
		}
		return switch (kind) {
			case STANDING_STONES, TRILITHON -> changed.getX() == pos.getX() && changed.getZ() == pos.getZ()
					&& changed.getY() >= ref.getY() && changed.getY() <= pos.getY();
			case MUSHROOM_RING, FLOWER_RING, LILY_DIVE, WISHING_WELL, LOOK_THROUGH, HANGING_BELL, GLIDE_ARCH, OFFERING_PEDESTALS -> false;
			case FLOWER_POTS -> changed.getY() == pos.getY() && between(changed.getX(), pos.getX(), ref.getX()) && between(changed.getZ(), pos.getZ(), ref.getZ());
			default -> changed.equals(pos);
		};
	}

	/** Whether the site's blocks, as they are now, solve it. Rings are solved by a player, not by blocks. */
	public boolean solvedIn(Level level) {
		BlockState state = level.getBlockState(pos);
		return switch (kind) {
			case LONE_BLOCK, DIG -> state.canBeReplaced();
			case CAMPFIRE -> state.getBlock() instanceof CampfireBlock && state.getValue(CampfireBlock.LIT);
			case STANDING_STONES -> fallenCleared(level) && BlockPos.betweenClosedStream(ref, pos).allMatch(p -> level.getBlockState(p).is(STANDING_STONES));
			case TRILITHON -> fallenCleared(level) && BlockPos.betweenClosedStream(ref, pos).anyMatch(p -> level.getBlockState(p).is(LINTEL_STONES));
			case TWIN_BOULDERS -> !state.canBeReplaced() && state.is(level.getBlockState(ref).getBlock());
			case MUSHROOM_RING, FLOWER_RING, LILY_DIVE, WISHING_WELL, LOOK_THROUGH, HANGING_BELL, GLIDE_ARCH -> false;
			case STEPPING_STONES, PATTERN -> !state.canBeReplaced() && state.is(level.getBlockState(ref).getBlock());
			case FLOWER_POTS -> potsMatch(level);
			case RUNE_PATTERN -> RuneLink.solved(level, pos, ref, runeFace(level));
			case RUNE_MONOLITH -> RuneLink.solved(level, pos, runeFace(level), ref, refFace(level));
			case FLAGPOLE -> fallenCleared(level) && state.is(FLAGPOLE_LIGHTS);
			case OFFERING_PEDESTALS -> offeringsMatch(level);
		};
	}

	/** Whether every fallen block of a rebuild site has been cleared. */
	private boolean fallenCleared(Level level) {
		return fallen.stream().allMatch(p -> level.getBlockState(p).canBeReplaced());
	}

	/** Whether every pedestal holds the same non-empty offering (a placed block or a GROUND loot display). */
	private boolean offeringsMatch(Level level) {
		if (fallen.isEmpty()) {
			return false;
		}
		Item expected = null;
		for (BlockPos p : fallen) {
			Item found = offeringAt(level, p);
			if (found == null || found == net.minecraft.world.item.Items.AIR || (expected != null && found != expected)) {
				return false;
			}
			expected = found;
		}
		return expected != null;
	}

	/** The item offered on a pedestal: a loot display's item, or a placed block's item, or null if empty. */
	private static @Nullable Item offeringAt(Level level, BlockPos p) {
		var displayed = io.github.bubba8587.bubbas_reworked_mobs.api.Crypts.displayedItem(level, p);
		if (!displayed.isEmpty()) {
			return displayed.getItem();
		}
		BlockState s = level.getBlockState(p);
		if (s.canBeReplaced() || io.github.bubba8587.bubbas_reworked_mobs.api.Crypts.isDisplay(s)) {
			return null;
		}
		return s.getBlock().asItem();
	}

	/** Whether this water block is the bottom of a wishing well's shaft: pos is the mouth's corner, ref the water's top far corner. */
	public boolean wellWater(BlockPos water) {
		return kind == Kind.WISHING_WELL && water.getX() >= pos.getX() && water.getX() <= ref.getX() && water.getZ() >= pos.getZ()
				&& water.getZ() <= ref.getZ() && water.getY() <= ref.getY() && water.getY() > ref.getY() - WanderingsTuning.WELL_WATER_DEPTH - 1;
	}

	/** Where the Wanderite appears: the middle of the block it pops from, or a wishing well's 2 by 2 mouth. */
	public Vec3 payPoint(BlockPos at) {
		return kind == Kind.WISHING_WELL ? new Vec3(pos.getX() + 1.0, pos.getY() + 1.3, pos.getZ() + 1.0)
				: new Vec3(at.getX() + 0.5, at.getY() + 0.3, at.getZ() + 0.5);
	}

	/** How the Wanderite moves off: straight up, or a wishing well spits it out over the rim. */
	public Vec3 payMotion(RandomSource random) {
		if (kind != Kind.WISHING_WELL) {
			return new Vec3(0, 0.25, 0);
		}
		Direction side = Direction.Plane.HORIZONTAL.getRandomDirection(random);
		return new Vec3(side.getStepX() * WanderingsTuning.WELL_SPIT_SIDEWAYS, WanderingsTuning.WELL_SPIT_UP, side.getStepZ() * WanderingsTuning.WELL_SPIT_SIDEWAYS);
	}

	/** Whether every pot of the bench holds the same plant. */
	private boolean potsMatch(Level level) {
		Block plant = null;
		for (BlockPos p : BlockPos.betweenClosed(pos, ref)) {
			if (!(level.getBlockState(p).getBlock() instanceof FlowerPotBlock pot) || pot.getPotted() == Blocks.AIR || plant != null && pot.getPotted() != plant) {
				return false;
			}
			plant = pot.getPotted();
		}
		return plant != null;
	}

	private static boolean between(int v, int a, int b) {
		return v >= Math.min(a, b) && v <= Math.max(a, b);
	}

	/** Whether a player who just fell into water with their feet in this block, from this high, solves a lily pad dive. */
	public boolean solvedByDivingAt(BlockPos feet, double fall) {
		return kind == Kind.LILY_DIVE && fall >= WanderingsTuning.LILY_MIN_FALL && Math.abs(feet.getX() - pos.getX()) <= 1
				&& Math.abs(feet.getZ() - pos.getZ()) <= 1 && feet.getY() >= pos.getY() - 4 && feet.getY() <= pos.getY() + 1;
	}

	/** Where the Wanderite pops out, read from the world where the site needs it (a rune pattern pays in front of its blank). */
	public BlockPos payAt(Level level) {
		return (kind == Kind.RUNE_PATTERN || kind == Kind.RUNE_MONOLITH) ? RuneLink.front(pos, runeFace(level)) : payAt();
	}

	/** Whether a player standing (or jumping) with their feet in this block solves a ring site. */
	public boolean solvedByStandingAt(BlockPos feet) {
		return (kind == Kind.MUSHROOM_RING || kind == Kind.FLOWER_RING)
				&& feet.getX() == pos.getX() && feet.getZ() == pos.getZ() && (feet.getY() == pos.getY() || feet.getY() == pos.getY() + 1);
	}

	/** Where the Wanderite pops out: on top of what was put back, or out of the gap that was opened. */
	public BlockPos payAt() {
		return switch (kind) {
			case CAMPFIRE, STANDING_STONES, TRILITHON, TWIN_BOULDERS -> pos.above();
			case STEPPING_STONES, PATTERN -> pos.above();
			case FLOWER_POTS -> BlockPos.containing(Vec3.atCenterOf(pos).add(Vec3.atCenterOf(ref)).scale(0.5)).above();
			case FLAGPOLE, OFFERING_PEDESTALS -> pos.above();
			default -> pos;
		};
	}

	public enum Kind implements StringRepresentable {
		/** A lone out-of-place block: solved when it is broken. */
		LONE_BLOCK,
		/** The centre of an X of ground blocks: solved when it is dug out. */
		DIG,
		/** A cold campfire: solved when a campfire there is lit. */
		CAMPFIRE,
		/** A ring of mushrooms: solved when a player stands in the middle. */
		MUSHROOM_RING,
		/** A ring of one flower: solved when a player stands in the middle. */
		FLOWER_RING,
		/** A ring of pillars with one fallen: solved when its column is stone to the ring's height and fallen stones are cleared. */
		STANDING_STONES,
		/** Two pillars whose lintel fell: solved when a stone bridges their tops and the fallen lintel is cleared. */
		TRILITHON,
		/** Two identical boulders, one missing a block: solved when that block matches its twin's. */
		TWIN_BOULDERS,
		/** A ring of lily pads round open water: solved when a player falls into the middle from high enough. */
		LILY_DIVE,
		/** A line of stones across water, one missing: solved when the gap holds the same stone. */
		STEPPING_STONES,
		/** A bench of flower pots, one odd: solved when every pot holds the same plant (its two end pots are pos and ref). */
		FLOWER_POTS,
		/** A sparse diamond or plus of one ground block, one cell plain ground: solved when it holds the block its ref cell has. */
		PATTERN,
		/** A row or grid of chisel runes, one face blank: solved when it carries the rune its ref cell has (with Totems & Artifacts). */
		RUNE_PATTERN,
		/** A deep, dry well with water at the bottom: solved when an offering reaches the water (structure). */
		WISHING_WELL,
		/** A stone pole on a summit with its lantern on the ground: solved when a light crowns it and the fallen lantern is cleared (structure). */
		FLAGPOLE,
		/** An arch framing a far pumpkin: solved by a spyglass on the pumpkin through the arch (structure). */
		LOOK_THROUGH,
		/** Three or four spaced-out pedestals with matching offerings, one bare: solved when all match, consuming the offerings. */
		OFFERING_PEDESTALS,
		/** Twin tall biome-stone monoliths with multi-sided chisel runes, one blank: solved when the blank matches its twin. */
		RUNE_MONOLITH,
		/** A lone bell on a cave roof or high overhang: solved when rung by hand or projectile, paying on the player. */
		HANGING_BELL,
		/** A large stone ring (or rare aerial course of floating rings): solved by gliding through all rings without touching ground. */
		GLIDE_ARCH;

		public static final Codec<Kind> CODEC = StringRepresentable.fromEnum(Kind::values);

		/** Solving leaves nothing changed, so it pays each player once: rings, dives, wells, look-throughs, bells, glide rings. */
		public boolean replayable() {
			return switch (this) {
				case MUSHROOM_RING, FLOWER_RING, LILY_DIVE, WISHING_WELL, LOOK_THROUGH, HANGING_BELL, GLIDE_ARCH -> true;
				default -> false;
			};
		}

		@Override
		public String getSerializedName() {
			return name().toLowerCase(Locale.ROOT);
		}
	}
}
