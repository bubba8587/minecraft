// dte:B15
package io.github.bubba8587.bubbas_wanderings.site;

import java.util.Locale;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.bubba8587.bubbas_wanderings.BubbasWanderings;
import io.github.bubba8587.bubbas_wanderings.WanderingsTuning;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * A puzzle site: its kind, the block whose state solves it, an optional second block it reads (the bottom of a column,
 * or a twin's block), and whether it has paid (specs/wanderings/README.md).
 */
public record Site(Kind kind, BlockPos pos, BlockPos ref, boolean solved) {
	/** Blocks a standing stone is rebuilt from. */
	public static final TagKey<Block> STANDING_STONES = TagKey.create(Registries.BLOCK, BubbasWanderings.id("standing_stones"));
	/** Blocks a trilithon's lintel is put back with: the standing stones and their slabs. */
	public static final TagKey<Block> LINTEL_STONES = TagKey.create(Registries.BLOCK, BubbasWanderings.id("lintel_stones"));
	/** Blocks that crown a flagpole: any lantern. */
	public static final TagKey<Block> FLAGPOLE_LIGHTS = TagKey.create(Registries.BLOCK, BubbasWanderings.id("flagpole_lights"));

	public static final Codec<Site> CODEC = RecordCodecBuilder.create(i -> i.group(
			Kind.CODEC.fieldOf("kind").forGetter(Site::kind),
			BlockPos.CODEC.fieldOf("pos").forGetter(Site::pos),
			BlockPos.CODEC.optionalFieldOf("ref").forGetter(s -> s.ref.equals(s.pos) ? Optional.empty() : Optional.of(s.ref)),
			Codec.BOOL.optionalFieldOf("solved", false).forGetter(Site::solved))
			.apply(i, (kind, pos, ref, solved) -> new Site(kind, pos, ref.orElse(pos), solved)));

	public Site(Kind kind, BlockPos pos) {
		this(kind, pos, pos);
	}

	public Site(Kind kind, BlockPos pos, BlockPos ref) {
		this(kind, pos.immutable(), ref.immutable(), false);
	}

	public Site asSolved() {
		return new Site(kind, pos, ref, true);
	}

	/** Whether a change at this block can solve the site: its own block, or any block of its column. */
	public boolean watches(BlockPos changed) {
		return switch (kind) {
			case STANDING_STONES, TRILITHON -> changed.getX() == pos.getX() && changed.getZ() == pos.getZ()
					&& changed.getY() >= ref.getY() && changed.getY() <= pos.getY();
			case MUSHROOM_RING, FLOWER_RING -> false;
			case WISHING_WELL, LOOK_THROUGH -> false;
			default -> changed.equals(pos);
		};
	}

	/** Whether the site's blocks, as they are now, solve it. Rings are solved by a player, not by blocks. */
	public boolean solvedIn(Level level) {
		BlockState state = level.getBlockState(pos);
		return switch (kind) {
			case LONE_BLOCK, DIG -> state.canBeReplaced();
			case CAMPFIRE -> state.getBlock() instanceof CampfireBlock && state.getValue(CampfireBlock.LIT);
			case STANDING_STONES -> BlockPos.betweenClosedStream(ref, pos).allMatch(p -> level.getBlockState(p).is(STANDING_STONES));
			case TRILITHON -> BlockPos.betweenClosedStream(ref, pos).anyMatch(p -> level.getBlockState(p).is(LINTEL_STONES));
			case TWIN_BOULDERS -> !state.canBeReplaced() && state.is(level.getBlockState(ref).getBlock());
			case MUSHROOM_RING, FLOWER_RING -> false;
			case FLAGPOLE -> state.is(FLAGPOLE_LIGHTS);
			case WISHING_WELL, LOOK_THROUGH -> false;
		};
	}

	/** Whether this water block is the bottom of a wishing well's shaft: pos is the mouth's corner, ref the water's top far corner. */
	public boolean wellWater(BlockPos water) {
		return kind == Kind.WISHING_WELL && water.getX() >= pos.getX() && water.getX() <= ref.getX() && water.getZ() >= pos.getZ()
				&& water.getZ() <= ref.getZ() && water.getY() <= ref.getY() && water.getY() > ref.getY() - WanderingsTuning.WELL_WATER_DEPTH - 1;
	}

	/** Where the Wanderite appears: the middle of the block it pops from, or a wishing well's 2 by 2 mouth. */
	public Vec3 payPoint() {
		BlockPos at = payAt();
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

	/** Whether a player standing (or jumping) with their feet in this block solves a ring site. */
	public boolean solvedByStandingAt(BlockPos feet) {
		return (kind == Kind.MUSHROOM_RING || kind == Kind.FLOWER_RING)
				&& feet.getX() == pos.getX() && feet.getZ() == pos.getZ() && (feet.getY() == pos.getY() || feet.getY() == pos.getY() + 1);
	}

	/** Where the Wanderite pops out: on top of what was put back, or out of the gap that was opened. */
	public BlockPos payAt() {
		return switch (kind) {
			case CAMPFIRE, STANDING_STONES, TRILITHON, TWIN_BOULDERS -> pos.above();
			case FLAGPOLE -> pos.above();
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
		/** A ring of pillars with one fallen: solved when its column is stone to the ring's height. */
		STANDING_STONES,
		/** Two pillars whose lintel fell: solved when a stone bridges their tops. */
		TRILITHON,
		/** Two identical boulders, one missing a block: solved when that block matches its twin's. */
		TWIN_BOULDERS,
		/** A deep, dry well with water at the bottom: solved when an offering reaches the water (structure). */
		WISHING_WELL,
		/** A stone pole on a summit with its lantern on the ground: solved when a light crowns it (structure). */
		FLAGPOLE,
		/** An arch framing a far pumpkin: solved by a spyglass on the pumpkin through the arch (structure). */
		LOOK_THROUGH;

		public static final Codec<Kind> CODEC = StringRepresentable.fromEnum(Kind::values);

		@Override
		public String getSerializedName() {
			return name().toLowerCase(Locale.ROOT);
		}
	}
}
