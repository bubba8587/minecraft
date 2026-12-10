// dte:B15
package io.github.bubba8587.bubbas_wanderings.site;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

import io.github.bubba8587.bubbas_wanderings.WanderingsTuning;
import io.github.bubba8587.bubbas_wanderings.advancement.EventTrigger;
import io.github.bubba8587.bubbas_wanderings.registry.ModAttachments;
import io.github.bubba8587.bubbas_wanderings.registry.ModItems;
import net.minecraft.world.entity.Entity;
import org.jspecify.annotations.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.NoteBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;

/** The shared site system: record a site on its chunk, check it when its blocks change or a player stands in it, pay once (specs/wanderings/sites.md). */
public final class Sites {
	private Sites() {
	}

	/** Records a site on the chunk holding its block (worldgen and tests). */
	public static void add(ChunkAccess chunk, Site site) {
		List<Site> list = new ArrayList<>(chunk.getAttachedOrElse(ModAttachments.SITES, List.of()));
		list.add(site);
		chunk.setAttached(ModAttachments.SITES, List.copyOf(list));
	}

	/** Forgets every site whose block is inside {@code box} (game tests: a finished test's area). */
	public static void forgetIn(ServerLevel level, BoundingBox box) {
		ChunkPos.rangeClosed(new ChunkPos(box.minX() >> 4, box.minZ() >> 4), new ChunkPos(box.maxX() >> 4, box.maxZ() >> 4)).forEach(cp -> {
			LevelChunk chunk = level.getChunkSource().getChunkNow(cp.x(), cp.z());
			List<Site> sites = chunk == null ? null : chunk.getAttached(ModAttachments.SITES);
			if (sites != null && sites.stream().anyMatch(s -> box.isInside(s.pos()))) {
				chunk.setAttached(ModAttachments.SITES, sites.stream().filter(s -> !box.isInside(s.pos())).toList());
			}
		});
		List<Long> courses = level.getAttached(ModAttachments.SOLVED_COURSES);
		if (courses != null && courses.stream().anyMatch(c -> box.isInside(BlockPos.of(c)))) {
			level.setAttached(ModAttachments.SOLVED_COURSES, courses.stream().filter(c -> !box.isInside(BlockPos.of(c))).toList());
		}
	}

	/** The sites recorded on the chunk holding this position. */
	public static List<Site> at(ServerLevel level, BlockPos pos) {
		return level.getChunkAt(pos).getAttachedOrElse(ModAttachments.SITES, List.of());
	}

	/** After any block change on the server: every unsolved site that watches this block and is now solved pays out. */
	public static void blockChanged(ServerLevel level, BlockPos pos, BlockState old, BlockState now) {
		if (old != now || io.github.bubba8587.bubbas_reworked_mobs.api.Crypts.isDisplay(now)) {
			solveWhere(level, pos, site -> site.watches(pos) && site.solvedIn(level));
		}
	}

	/** Once a second per player, from vanilla's location check: a player standing in the middle of a ring solves it. */
	public static void playerChecked(ServerPlayer player) {
		if (EntitySelector.NO_SPECTATORS.test(player)) {
			BlockPos feet = player.blockPosition();
			solveWhere(player.level(), feet, site -> site.solvedByStandingAt(feet));
		}
	}

	/** After a Chisel carving (Totems & Artifacts): an unsolved rune pattern or monolith whose blank this is pays out. */
	public static void runeCarved(ServerLevel level, BlockPos pos, Direction face) {
		solveWhere(level, pos, site -> (site.kind() == Site.Kind.RUNE_PATTERN || site.kind() == Site.Kind.RUNE_MONOLITH)
				&& site.watches(pos) && face == site.runeFace(level) && site.solvedIn(level));
	}

	/** When a bell is rung (hand or projectile): an unsolved hanging bell there pays out on the player. */
	public static void bellRung(ServerLevel level, BlockPos pos, @Nullable Entity ringer) {
		ServerPlayer player = resolvePlayer(level, pos, ringer);
		if (player == null || !EntitySelector.NO_SPECTATORS.test(player)) {
			return;
		}
		LevelChunk chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
		List<Site> sites = chunk == null ? null : chunk.getAttached(ModAttachments.SITES);
		if (sites == null) {
			return;
		}
		for (int i = 0; i < sites.size(); i++) {
			Site site = sites.get(i);
			if (!site.solved() && site.kind() == Site.Kind.HANGING_BELL && site.pos().equals(pos)) {
				level.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 12, 0.3, 0.3, 0.3, 0.05);
				solveForPlayer(level, chunk, i, player);
			}
		}
	}

	private static @org.jspecify.annotations.Nullable ServerPlayer resolvePlayer(ServerLevel level, BlockPos pos,
			@Nullable Entity entity) {
		if (entity instanceof ServerPlayer sp) {
			return sp;
		}
		if (entity instanceof net.minecraft.world.entity.projectile.Projectile proj && proj.getOwner() instanceof ServerPlayer sp) {
			return sp;
		}
		net.minecraft.world.entity.player.Player nearest = level.getNearestPlayer(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
				WanderingsTuning.BELL_PLAYER_SEARCH, EntitySelector.NO_SPECTATORS);
		return nearest instanceof ServerPlayer sp ? sp : null;
	}

	/** When a player falls into water (vanilla's fall distance, read just before entering the water clears it): a lily pad dive's middle solves it. */
	public static void playerSplashed(ServerPlayer player, double fall) {
		if (EntitySelector.NO_SPECTATORS.test(player)) {
			BlockPos feet = player.blockPosition();
			solveWhere(player.level(), feet, site -> site.solvedByDivingAt(feet, fall));
		}
	}

	/** Solves every unsolved site that {@code solves} accepts, on the loaded chunks within {@link Site#REACH} of {@code pos}: a site's blocks can cross into the next chunk. */
	private static void solveWhere(ServerLevel level, BlockPos pos, Predicate<Site> solves) {
		int r = Site.REACH;
		for (int cx = (pos.getX() - r) >> 4; cx <= (pos.getX() + r) >> 4; cx++) {
			for (int cz = (pos.getZ() - r) >> 4; cz <= (pos.getZ() + r) >> 4; cz++) {
				LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
				List<Site> sites = chunk == null ? null : chunk.getAttached(ModAttachments.SITES);
				if (sites == null) {
					continue;
				}
				for (int i = 0; i < sites.size(); i++) {
					Site site = sites.get(i);
					if (!site.solved() && solves.test(site)) {
						solve(level, chunk, i);
					}
				}
			}
		}
	}

	/** Marks site i of this chunk solved and pays it out (also used by the structure kinds' own checks). */
	public static void solve(ServerLevel level, LevelChunk chunk, int i) {
		solveForPlayer(level, chunk, i, null);
	}

	/** Marks site i solved and pays into {@code player}'s inventory when given (hanging bells, glide arches), else at the site. */
	public static void solveForPlayer(ServerLevel level, LevelChunk chunk, int i, @org.jspecify.annotations.Nullable ServerPlayer player) {
		List<Site> list = new ArrayList<>(chunk.getAttachedOrElse(ModAttachments.SITES, List.of()));
		Site site = list.get(i);
		list.set(i, site.asSolved());
		chunk.setAttached(ModAttachments.SITES, List.copyOf(list));
		chunk.markUnsaved();
		if (site.kind() == Site.Kind.OFFERING_PEDESTALS) {
			consumeOfferings(level, site);
		}
		pay(level, site, player);
		if (site.kind() == Site.Kind.RUNE_PATTERN || site.kind() == Site.Kind.RUNE_MONOLITH) {
			RuneLink.solved(level, site, site.payAt(level));
		}
	}

	/** Deletes every offered item or block on the pedestals in a flash of particles before paying. */
	private static void consumeOfferings(ServerLevel level, Site site) {
		for (BlockPos p : site.fallen()) {
			if (!io.github.bubba8587.bubbas_reworked_mobs.api.Crypts.clearDisplay(level, p)) {
				level.setBlock(p, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), net.minecraft.world.level.block.Block.UPDATE_ALL);
			}
			level.sendParticles(ParticleTypes.END_ROD, p.getX() + 0.5, p.getY() + 0.4, p.getZ() + 0.5, 10, 0.25, 0.25, 0.25, 0.04);
			level.sendParticles(ParticleTypes.POOF, p.getX() + 0.5, p.getY() + 0.3, p.getZ() + 0.5, 6, 0.2, 0.2, 0.2, 0.02);
		}
	}

	/** A Wanderite pops out of the site (or goes straight into {@code player}'s inventory, dropped at them if it's full) with a short rising chime tune and a burst of sparkles. */
	private static void pay(ServerLevel level, Site site, @org.jspecify.annotations.Nullable ServerPlayer player) {
		BlockPos pos = player != null ? player.blockPosition() : site.payAt(level);
		var at = player != null ? player.position().add(0, 0.5, 0) : site.payPoint(pos);
		double x = at.x;
		double y = at.y;
		double z = at.z;
		List<ServerPlayer> payees = payees(level, site, pos, player);
		if (player != null) {
			for (ServerPlayer payee : payees) {
				payee.getInventory().placeItemBackInInventory(new ItemStack(ModItems.WANDERITE), Prediction.SERVER_ONLY);
			}
		} else if (payees.isEmpty()) {
			popOut(level, site, x, y, z, null);
		} else {
			for (ServerPlayer payee : payees) {
				popOut(level, site, x, y, z, payee);
			}
		}
		int[] notes = WanderingsTuning.SOLVE_TUNE;
		for (int i = 0; i < notes.length; i++) {
			TUNE.add(new Note(level, pos, notes[i], i == notes.length - 1, level.getGameTime() + (long) i * WanderingsTuning.SOLVE_NOTE_TICKS));
		}
		level.sendParticles(ParticleTypes.HAPPY_VILLAGER, x, y + 0.3, z, WanderingsTuning.SOLVE_PARTICLES, 0.5, 0.5, 0.5, 0);
		level.sendParticles(ParticleTypes.END_ROD, x, y + 0.3, z, WanderingsTuning.SOLVE_SPARKLES, 0.2, 0.3, 0.2, WanderingsTuning.SOLVE_SPARKLE_SPEED);
		level.sendParticles(ParticleTypes.WAX_ON, x, y + 0.3, z, WanderingsTuning.SOLVE_SPARKLES, 0.4, 0.4, 0.4, 0);
		EventTrigger.awardIn(level, new AABB(pos).inflate(WanderingsTuning.SOLVE_CREDIT_RANGE), solvedEvent(site.kind()));
	}

	/** Everyone a solve pays, one Wanderite each: the solver and every survival or adventure player within SOLVE_CREDIT_RANGE (gliding too, for a glide ring). */
	static List<ServerPlayer> payees(ServerLevel level, Site site, BlockPos pos, @org.jspecify.annotations.Nullable ServerPlayer solver) {
		double r = WanderingsTuning.SOLVE_CREDIT_RANGE;
		List<ServerPlayer> out = new ArrayList<>(level.getPlayers(p -> p != solver && p.isAlive() && !p.isSpectator() && !p.isCreative()
				&& p.blockPosition().distSqr(pos) <= r * r && (site.kind() != Site.Kind.GLIDE_ARCH || p.isFallFlying())));
		if (solver != null) {
			out.addFirst(solver);
		}
		return out;
	}

	/** One Wanderite popping out of the site; only {@code owner} can pick it up, when given. */
	private static void popOut(ServerLevel level, Site site, double x, double y, double z, @org.jspecify.annotations.Nullable ServerPlayer owner) {
		var motion = site.payMotion(level.getRandom());
		ItemEntity item = new ItemEntity(level, x, y, z, new ItemStack(ModItems.WANDERITE), motion.x, motion.y, motion.z);
		item.setDefaultPickUpDelay();
		if (owner != null) {
			item.setTarget(owner.getUUID());
		}
		level.addFreshEntity(item);
	}

	/** The advancement event a solved site of this kind sends to the players around it. */
	public static String solvedEvent(Site.Kind kind) {
		return "solved_" + kind.getSerializedName();
	}

	/** The solve tune's notes still to play: a chime per note block note, the last one doubled by a bell. */
	private record Note(ServerLevel level, BlockPos pos, int note, boolean last, long due) {
	}

	private static final List<Note> TUNE = new ArrayList<>();

	/** When the server stops: notes still to play and active glide-course progress are dropped. */
	public static void dropTune() {
		TUNE.clear();
		io.github.bubba8587.bubbas_wanderings.structure.GlideRings.clearAll();
	}

	/** Each level tick: plays the tune's notes that are due in this level. */
	public static void playTune(ServerLevel level) {
		if (TUNE.isEmpty()) {
			return;
		}
		long now = level.getGameTime();
		TUNE.removeIf(n -> {
			if (n.level() != level || n.due() > now) {
				return false;
			}
			float pitch = NoteBlock.getPitchFromNote(n.note());
			level.playSound(null, n.pos(), SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.BLOCKS, WanderingsTuning.SOLVE_VOLUME, pitch);
			if (n.last()) {
				level.playSound(null, n.pos(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, WanderingsTuning.SOLVE_VOLUME, pitch);
			}
			return true;
		});
	}
}
