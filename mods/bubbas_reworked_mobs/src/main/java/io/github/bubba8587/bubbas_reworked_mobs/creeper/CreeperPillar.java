// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.creeper;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

import io.github.bubba8587.bubbas_reworked_mobs.BubbasReworkedMobs;
import io.github.bubba8587.bubbas_reworked_mobs.sense.Gaze;
import io.github.bubba8587.bubbas_reworked_mobs.shared.ai.Attempts;
import io.github.bubba8587.bubbas_reworked_mobs.shared.ai.Phases;
import io.github.bubba8587.bubbas_reworked_mobs.shared.ai.Travel;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.jspecify.annotations.Nullable;

/**
 * Pillar creeper (specs/creepers/pillars.md): with no cover anywhere and mobGriefing on, a watcher stacks a 2-high pillar
 * of surface blocks (moved as they are) and peeks from behind it. One job per creeper, its stages a {@link Phases}, run
 * by {@link CreeperWatchGoal} while the mind is in BUILD.
 */
public final class CreeperPillar {
	/** Natural terrain a creeper may stack (data: tags/block/creeper_pillar). */
	public static final TagKey<Block> PILLAR_BLOCKS = TagKey.create(Registries.BLOCK, BubbasReworkedMobs.id("creeper_pillar"));

	/** The block a creeper carries (shown over its head). */
	public static final AttachmentType<BlockState> CARRIED = AttachmentRegistry.create(BubbasReworkedMobs.id("creeper_carried"),
			builder -> builder.persistent(BlockState.CODEC).syncWith(ByteBufCodecs.idMapper(Block.BLOCK_STATE_REGISTRY), AttachmentSyncPredicate.all()));

	/** Job stages. */
	public enum Stage {
		/** No job. */
		IDLE,
		/** Walking to the block it will dig. */
		TO_SOURCE,
		/** Looking at the block, then taking it. */
		TAKING,
		/** Carrying it to where it stands to build. */
		TO_SITE,
		/** Looking at the cell, then placing it. */
		PLACING,
		/** Looked at mid-build: frozen, staring. */
		CAUGHT
	}

	/** What a tick of the job came to. */
	enum Outcome {
		RUNNING, BUILT, GAVE_UP, CAUGHT_OUT
	}

	/** A planned pillar: base cell, the cells to fill (bottom first), where it stands to place, and where blocks come from. */
	record Plan(BlockPos base, List<BlockPos> fill, BlockPos stand, List<BlockPos> sources) {
	}

	private final Creeper creeper;
	private final Phases<Stage> phases;
	/** Walking to a block or the stand cell; a block it can't reach is skipped for the rest of the job. */
	private final Travel<BlockPos> travel = new Travel<>(CreeperTuning.PILLAR_WALK_TRIES, CreeperTuning.PILLAR_SITE_FORGET_TICKS, CreeperTuning.PATH_PAUSE_TICKS);
	/** Sites whose job was given up, skipped a while. */
	private final Attempts<BlockPos> sites = new Attempts<>(1, CreeperTuning.PILLAR_SITE_FORGET_TICKS);
	private @Nullable Plan plan;
	private Stage resume = Stage.TO_SOURCE;
	private int placed;
	private int sourceIndex;
	private long nextSiteSearch = Long.MIN_VALUE;
	private @Nullable BlockPos takenFrom;
	/** How a time limit ended the job, for the watch goal's next tick. */
	private @Nullable Outcome endedBy;

	CreeperPillar(Creeper creeper) {
		this.creeper = creeper;
		Phases.Builder<Stage> builder = Phases.of("creeper pillar", Stage.class)
				.openEnded(Stage.IDLE, "no job: the watcher decides when to build")
				.limit(Stage.TO_SOURCE, CreeperTuning.PILLAR_WALK_TICKS, Stage.IDLE)
				.limit(Stage.TAKING, CreeperTuning.PILLAR_TAKE_TICKS + 10, Stage.IDLE)
				.beat(Stage.TAKING, CreeperTuning.PILLAR_TAKE_TICKS)
				.limit(Stage.TO_SITE, CreeperTuning.PILLAR_WALK_TICKS, Stage.IDLE)
				.limit(Stage.PLACING, CreeperTuning.PILLAR_PLACE_TICKS + 10, Stage.IDLE)
				.beat(Stage.PLACING, CreeperTuning.PILLAR_PLACE_TICKS)
				.limit(Stage.CAUGHT, CreeperTuning.PILLAR_CAUGHT_TICKS, Stage.IDLE)
				.onExit(Stage.CAUGHT, why -> {
					if (why.startsWith("timed out")) {
						end(null, Outcome.CAUGHT_OUT);
					}
				});
		for (Stage stage : List.of(Stage.TO_SOURCE, Stage.TAKING, Stage.TO_SITE, Stage.PLACING)) {
			builder.onExit(stage, why -> {
				if (why.startsWith("timed out")) {
					end(takenFrom, Outcome.GAVE_UP);
				}
			});
		}
		this.phases = builder.start(Stage.IDLE);
		if (!creeper.level().isClientSide()) {
			phases.track(creeper);
		}
	}

	boolean active() {
		return plan != null;
	}

	public Stage stage() {
		return phases.state();
	}

	/** Whether this creeper may move blocks: vanilla's mobGriefing rule, as endermen. */
	static boolean griefing(Level level) {
		return level instanceof ServerLevel server && server.getGameRules().get(GameRules.MOB_GRIEFING);
	}

	/** Plans and starts a pillar against {@code target} if allowed and a site exists; false otherwise. */
	boolean tryStart(CreeperMind mind, LivingEntity target, double distance, boolean looked) {
		long now = creeper.level().getGameTime();
		if (!griefing(creeper.level()) || mind.leaving() || looked || now < mind.nextPillarTime || now < nextSiteSearch || creeper.hasAttached(CARRIED)) {
			return false;
		}
		Plan found = planFor(creeper.level(), creeper, target, distance, base -> sites.skipped(base, now));
		if (found == null) {
			nextSiteSearch = now + CreeperTuning.PILLAR_SITE_FORGET_TICKS;
			return false;
		}
		plan = found;
		placed = 0;
		sourceIndex = 0;
		endedBy = null;
		travel.startNew();
		phases.go(Stage.TO_SOURCE, "no cover: builds its own at " + found.base().toShortString());
		return true;
	}

	/** One tick of the job. */
	Outcome tick(CreeperMind mind, LivingEntity target, boolean looked) {
		phases.tick();
		Outcome ended = endedBy;
		endedBy = null;
		Plan p = plan;
		if (ended != null || p == null) {
			return ended != null ? ended : Outcome.GAVE_UP;
		}
		Level level = creeper.level();
		long now = level.getGameTime();
		if (!griefing(level)) {
			return giveUp();
		}
		boolean caught = looked && CoverFinder.clear(level, target.getEyePosition(), creeper.getEyePosition());
		if (phases.is(Stage.CAUGHT)) {
			creeper.getNavigation().stop();
			if (!caught) {
				travel.restart();
				phases.go(resume, "looked away");
			}
			return Outcome.RUNNING;
		}
		if (caught) {
			resume = phases.state();
			creeper.getNavigation().stop();
			phases.go(Stage.CAUGHT, "looked at mid-build");
			return Outcome.RUNNING;
		}
		switch (phases.state()) {
			case TO_SOURCE -> {
				BlockPos source = p.sources().get(sourceIndex);
				if (horizontal(source) < CreeperTuning.PILLAR_REACH || creeper.getNavigation().isDone() && horizontal(source) < CreeperTuning.PILLAR_FAR_REACH) {
					creeper.getNavigation().stop();
					travel.arrived();
					phases.go(Stage.TAKING, "at its block");
				} else if (travel.tick(creeper, source, Vec3.atBottomCenterOf(source.above()), CreeperTuning.WATCH_SPEED, now) == Travel.Step.GAVE_UP) {
					return nextSource("can't reach its block");
				}
			}
			case TAKING -> {
				BlockPos source = p.sources().get(sourceIndex);
				creeper.getLookControl().setLookAt(Vec3.atCenterOf(source));
				if (phases.settling()) {
					return Outcome.RUNNING;
				}
				BlockState state = level.getBlockState(source);
				if (!takeable(level, source, state)) {
					return nextSource("its block changed");
				}
				level.removeBlock(source, false);
				level.levelEvent(LevelEvent.PARTICLES_AND_SOUND_DESTROY_BLOCK, source, Block.getId(state));
				level.gameEvent(GameEvent.BLOCK_DESTROY, source, GameEvent.Context.of(creeper, state));
				creeper.setAttached(CARRIED, state);
				takenFrom = source;
				travel.startNew();
				phases.go(Stage.TO_SITE, "took " + state.getBlock().getName().getString());
			}
			case TO_SITE -> {
				Vec3 stand = Vec3.atBottomCenterOf(p.stand());
				double dx = creeper.getX() - stand.x;
				double dz = creeper.getZ() - stand.z;
				BlockPos at = p.fill().get(placed);
				boolean inTheWay = creeper.getBoundingBox().intersects(new AABB(at));
				if (!inTheWay && (dx * dx + dz * dz < 0.6 * 0.6 || creeper.getNavigation().isDone() && horizontal(at) < CreeperTuning.PILLAR_FAR_REACH)) {
					creeper.getNavigation().stop();
					travel.arrived();
					phases.go(Stage.PLACING, "at its site");
				} else if (inTheWay && creeper.getNavigation().isDone()) {
					creeper.getMoveControl().setWantedPosition(stand.x, stand.y, stand.z, CreeperTuning.WATCH_SPEED);
				} else if (!inTheWay && travel.tick(creeper, p.stand(), stand, CreeperTuning.WATCH_SPEED, now, 0) == Travel.Step.GAVE_UP) {
					return giveUp();
				}
			}
			case PLACING -> {
				BlockPos at = p.fill().get(placed);
				creeper.getLookControl().setLookAt(Vec3.atCenterOf(at));
				BlockState carried = creeper.getAttached(CARRIED);
				if (carried == null) {
					return giveUp();
				}
				if (phases.settling()) {
					return Outcome.RUNNING;
				}
				if (!level.getBlockState(at).isAir()) {
					return giveUp();
				}
				if (!level.isUnobstructed(carried, at, CollisionContext.empty())) {
					travel.restart();
					phases.go(Stage.TO_SITE, "something in the way");
					return Outcome.RUNNING;
				}
				place(level, at, carried);
				creeper.removeAttached(CARRIED);
				takenFrom = null;
				placed++;
				if (placed >= p.fill().size()) {
					mind.pillar = p.base();
					mind.nextPillarTime = now + CreeperTuning.PILLAR_COOLDOWN_TICKS;
					plan = null;
					phases.go(Stage.IDLE, "built");
					return Outcome.BUILT;
				}
				return nextSource("placed one");
			}
			default -> {
			}
		}
		return Outcome.RUNNING;
	}

	/** Gives up: whatever it carries goes back where it came from (or close by); the site is skipped a while. */
	void abort() {
		if (plan != null) {
			sites.giveUp(plan.base(), creeper.level().getGameTime());
		}
		plan = null;
		phases.go(Stage.IDLE, "job stopped");
		putDown(creeper, takenFrom);
		takenFrom = null;
	}

	private Outcome giveUp() {
		abort();
		return Outcome.GAVE_UP;
	}

	/** A stage's time limit ended the job: the block goes back to {@code dent} (null: beside it); the site is skipped a while. */
	private void end(@Nullable BlockPos dent, Outcome outcome) {
		if (plan != null) {
			sites.giveUp(plan.base(), creeper.level().getGameTime());
		}
		plan = null;
		putDown(creeper, dent);
		takenFrom = null;
		endedBy = outcome;
	}

	private Outcome nextSource(String why) {
		Plan p = plan;
		if (p == null) {
			return Outcome.GAVE_UP;
		}
		sourceIndex++;
		if (sourceIndex >= p.sources().size()) {
			return giveUp();
		}
		travel.startNew();
		phases.go(Stage.TO_SOURCE, why);
		return Outcome.RUNNING;
	}

	private double horizontal(BlockPos pos) {
		double dx = creeper.getX() - (pos.getX() + 0.5);
		double dz = creeper.getZ() - (pos.getZ() + 0.5);
		return Math.sqrt(dx * dx + dz * dz);
	}

	private static void place(Level level, BlockPos at, BlockState state) {
		level.setBlock(at, state, Block.UPDATE_ALL);
		SoundType sound = state.getSoundType();
		level.playSound(null, at, sound.getPlaceSound(), SoundSource.BLOCKS, (sound.getVolume() + 1.0F) / 2.0F, sound.getPitch() * 0.8F);
		level.gameEvent(GameEvent.BLOCK_PLACE, at, GameEvent.Context.of(state));
	}

	/** Sets down a carried block: back in its dent if that is still open, else next to the creeper, else as an item. */
	public static void putDown(Creeper creeper, @Nullable BlockPos dent) {
		BlockState carried = creeper.getAttached(CARRIED);
		if (carried == null) {
			return;
		}
		creeper.removeAttached(CARRIED);
		Level level = creeper.level();
		List<BlockPos> spots = new ArrayList<>();
		if (dent != null) {
			spots.add(dent);
		}
		BlockPos feet = creeper.blockPosition();
		for (Direction d : Direction.Plane.HORIZONTAL) {
			spots.add(feet.relative(d));
		}
		for (BlockPos spot : spots) {
			BlockPos below = spot.below();
			if (level.getBlockState(spot).isAir() && level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)
					&& level.isUnobstructed(carried, spot, CollisionContext.empty())) {
				place(level, spot, carried);
				return;
			}
		}
		Block.popResource(level, feet, new ItemStack(carried.getBlock()));
	}

	/** A surface block it may take: natural terrain (tag), a full cube, no block entity, breakable, open above, solid below. */
	static boolean takeable(Level level, BlockPos pos, BlockState state) {
		if (!state.is(PILLAR_BLOCKS) || state.hasBlockEntity() || !state.getFluidState().isEmpty() || state.getDestroySpeed(level, pos) < 0.0F
				|| state.is(BlockTags.WITHER_IMMUNE) || !state.isCollisionShapeFullBlock(level, pos)) {
			return false;
		}
		BlockPos above = pos.above();
		BlockPos below = pos.below();
		return level.getBlockState(above).getCollisionShape(level, above).isEmpty() && level.getFluidState(above).isEmpty()
				&& level.getBlockState(below).isFaceSturdy(level, below, Direction.UP);
	}

	/**
	 * A pillar site for watching {@code target}: within PILLAR_SITE_RADIUS of the creeper, at a watching distance, with
	 * room to stand behind it and enough surface blocks around to dig. A lone natural block sticking up is used as the
	 * bottom block. Prefers sites the target isn't looking at. Block lookups only.
	 */
	static @Nullable Plan planFor(Level level, Creeper creeper, LivingEntity target, double distance, Predicate<BlockPos> skip) {
		Vec3 eye = target.getEyePosition();
		double preferred = Math.clamp(distance, CreeperTuning.PILLAR_MIN_DISTANCE + 2.0, CreeperTuning.PILLAR_PREFERRED_DISTANCE);
		BlockPos around = creeper.blockPosition();
		int r = CreeperTuning.PILLAR_SITE_RADIUS;
		Plan best = null;
		double bestScore = Double.MAX_VALUE;
		for (BlockPos column : BlockPos.betweenClosed(around.offset(-r, 0, -r), around.offset(r, 0, r))) {
			int x = column.getX();
			int z = column.getZ();
			double vx = x + 0.5 - eye.x;
			double vz = z + 0.5 - eye.z;
			double toViewer = Math.sqrt(vx * vx + vz * vz);
			if (toViewer < CreeperTuning.PILLAR_MIN_DISTANCE || toViewer > CreeperTuning.PILLAR_MAX_DISTANCE || !level.hasChunk(x >> 4, z >> 4)) {
				continue;
			}
			double walkX = x - around.getX();
			double walkZ = z - around.getZ();
			double score = Math.abs(toViewer - preferred) + 0.3 * Math.sqrt(walkX * walkX + walkZ * walkZ);
			if (score - CreeperTuning.PILLAR_BUMP_BONUS >= bestScore) {
				continue;
			}
			Plan plan = site(level, x, around.getY(), z, eye, vx / toViewer, vz / toViewer);
			if (plan == null || skip.test(plan.base())) {
				continue;
			}
			if (plan.fill().size() == 1) {
				score -= CreeperTuning.PILLAR_BUMP_BONUS;
			}
			if (target instanceof Player && Gaze.looksAt(level, target, CreeperTuning.PLAYER_LOOK_HALF_ANGLE, false, Vec3.atCenterOf(plan.base()))) {
				score += CreeperTuning.PILLAR_SEEN_PENALTY;
			}
			if (score < bestScore) {
				best = plan;
				bestScore = score;
			}
		}
		return best;
	}

	/** The pillar at column x, z (away: unit vector from the viewer), or null when it doesn't suit. */
	private static @Nullable Plan site(Level level, int x, int y, int z, Vec3 eye, double ax, double az) {
		BlockPos top = CoverFinder.standableIn(level, x, y, z, 2, 2);
		if (top == null) {
			return null;
		}
		BlockPos ground = top.below();
		BlockState groundState = level.getBlockState(ground);
		BlockPos base;
		List<BlockPos> fill;
		if (bump(level, ground, groundState)) {
			base = ground;
			fill = List.of(top);
		} else if (groundState.isFaceSturdy(level, ground, Direction.UP)) {
			base = top;
			fill = List.of(top, top.above());
		} else {
			return null;
		}
		int floor = base.getY();
		// Where it stands behind the pillar, and the cells either side (its peek spots).
		Vec3 behind = Vec3.atBottomCenterOf(base).add(ax * 1.4, 0.0, az * 1.4);
		BlockPos stand = BlockPos.containing(behind.x, floor, behind.z);
		BlockPos left = BlockPos.containing(behind.x - az, floor, behind.z + ax);
		BlockPos right = BlockPos.containing(behind.x + az, floor, behind.z - ax);
		List<BlockPos> keep = List.of(base, stand, left, right);
		for (BlockPos cell : List.of(stand, left, right)) {
			if (cell.equals(base) || !CoverFinder.standable(level, cell)) {
				return null;
			}
		}
		// The view to where it will hide is open now (else there is cover already).
		if (!CoverFinder.clear(level, eye, behind.add(0.0, 1.4, 0.0))) {
			return null;
		}
		List<BlockPos> sources = sources(level, base, floor, keep, ax, az, fill.size() + CreeperTuning.PILLAR_SPARE_SOURCES);
		if (sources.size() < fill.size()) {
			return null;
		}
		return new Plan(base, fill, stand, sources);
	}

	/** A lone natural block sticking up out of level ground (three or four sides open). */
	private static boolean bump(Level level, BlockPos pos, BlockState state) {
		if (!state.is(PILLAR_BLOCKS) || !state.isCollisionShapeFullBlock(level, pos)) {
			return false;
		}
		BlockPos below = pos.below();
		if (!level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)) {
			return false;
		}
		int open = 0;
		for (Direction d : Direction.Plane.HORIZONTAL) {
			BlockPos side = pos.relative(d);
			if (level.getBlockState(side).getCollisionShape(level, side).isEmpty()) {
				open++;
			}
		}
		return open >= 3;
	}

	/**
	 * Surface blocks to dig, nearest first: on the pillar's far side from the viewer ({@code ax, az}: away from it),
	 * PILLAR_DIG_MIN_DISTANCE to PILLAR_DIG_RADIUS out, each the top of its own column on level ground (no side higher
	 * than it), never two side by side, so every dent is 1 deep and out of the viewer's sight behind the pillar.
	 */
	private static List<BlockPos> sources(Level level, BlockPos base, int floor, List<BlockPos> keep, double ax, double az, int limit) {
		List<BlockPos> found = new ArrayList<>();
		int r = CreeperTuning.PILLAR_DIG_RADIUS;
		for (BlockPos.MutableBlockPos column : BlockPos.spiralAround(base, r, Direction.EAST, Direction.SOUTH)) {
			if (found.size() >= limit) {
				break;
			}
			int x = column.getX();
			int z = column.getZ();
			double dx = x - base.getX();
			double dz = z - base.getZ();
			double out = Math.sqrt(dx * dx + dz * dz);
			if (out < CreeperTuning.PILLAR_DIG_MIN_DISTANCE || out > r || (dx * ax + dz * az) / out < CreeperTuning.PILLAR_DIG_FAR_SIDE
					|| kept(keep, x, z) || nextTo(found, x, z)) {
				continue;
			}
			BlockPos top = CoverFinder.standableIn(level, x, floor, z, 1, 2);
			if (top == null) {
				continue;
			}
			BlockPos source = top.below();
			if (!takeable(level, source, level.getBlockState(source))) {
				continue;
			}
			boolean flat = true;
			for (Direction d : Direction.Plane.HORIZONTAL) {
				BlockPos side = source.above().relative(d);
				if (!level.getBlockState(side).getCollisionShape(level, side).isEmpty()) {
					flat = false;
					break;
				}
			}
			if (flat) {
				found.add(source);
			}
		}
		return found;
	}

	private static boolean kept(List<BlockPos> keep, int x, int z) {
		for (BlockPos pos : keep) {
			if (pos.getX() == x && pos.getZ() == z) {
				return true;
			}
		}
		return false;
	}

	private static boolean nextTo(List<BlockPos> found, int x, int z) {
		for (BlockPos pos : found) {
			if (Math.abs(pos.getX() - x) <= 1 && Math.abs(pos.getZ() - z) <= 1) {
				return true;
			}
		}
		return false;
	}
}
