// dte:B15
package io.github.bubba8587.bubbas_wanderings.structure;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import io.github.bubba8587.bubbas_wanderings.WanderingsTuning;
import io.github.bubba8587.bubbas_wanderings.registry.ModAttachments;
import io.github.bubba8587.bubbas_wanderings.site.Site;
import io.github.bubba8587.bubbas_wanderings.site.Sites;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.level.block.NoteBlock;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Glide-through arches and aerial ring courses: checked only while a player is fall-flying (or clearing course progress on landing). */
public final class GlideRings {
	private record Progress(BlockPos course, Set<BlockPos> rings) {
	}

	private static final Map<UUID, Progress> PROGRESS = new HashMap<>();
	/** Each fall-flying player's body centre on its last check: vanilla resets xo before doTick, so it can't give the move. */
	private static final Map<UUID, Vec3> LAST = new HashMap<>();

	private GlideRings() {
	}

	/** Whether this player has course progress or a tracked glide to clear. */
	public static boolean hasProgress(ServerPlayer player) {
		return PROGRESS.containsKey(player.getUUID()) || LAST.containsKey(player.getUUID());
	}

	public static void clearAll() {
		PROGRESS.clear();
		LAST.clear();
	}

	/** Drops one player's course progress and tracked position (landing, disconnect). */
	public static void forget(ServerPlayer player) {
		PROGRESS.remove(player.getUUID());
		LAST.remove(player.getUUID());
	}

	/** Called per player tick only while fall-flying or carrying active aerial course progress; ground, liquid, a ladder or a mount resets it. */
	public static void tick(ServerPlayer player) {
		if (!EntitySelector.NO_SPECTATORS.test(player) || player.onGround() || player.isInLiquid() || player.onClimbable() || player.isPassenger()) {
			forget(player);
			return;
		}
		if (!player.isFallFlying()) {
			LAST.remove(player.getUUID());
			return;
		}
		ServerLevel level = player.level();
		double mid = player.getBbHeight() * 0.5;
		Vec3 center = player.position().add(0, mid, 0);
		Vec3 prev = LAST.getOrDefault(player.getUUID(), center);
		LAST.put(player.getUUID(), center);
		int cx0 = player.blockPosition().getX() >> 4;
		int cz0 = player.blockPosition().getZ() >> 4;
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				LevelChunk chunk = level.getChunkSource().getChunkNow(cx0 + dx, cz0 + dz);
				List<Site> sites = chunk == null ? null : chunk.getAttached(ModAttachments.SITES);
				if (sites == null) {
					continue;
				}
				for (int i = 0; i < sites.size(); i++) {
					Site site = sites.get(i);
					if (site.kind() != Site.Kind.GLIDE_ARCH || (site.fallen().isEmpty() ? site.doneFor(player) : courseSolved(level, site.pos(), player))) {
						continue;
					}
					BlockPos ringPos = site.fallen().isEmpty() ? site.pos() : site.ref();
					if (!passesThrough(prev, center, Vec3.atCenterOf(ringPos), axis(site))) {
						continue;
					}
					if (site.fallen().isEmpty()) {
						Sites.solveForPlayer(level, chunk, i, player);
					} else {
						hitCourseRing(level, player, site, ringPos);
					}
				}
			}
		}
	}

	/** The direction flown through a ring: a course ring's from its neighbours (as GlideRingPiece built it), else its face. */
	static @Nullable Vec3 axis(Site site) {
		int octant = site.fallen().isEmpty() ? -1 : GlideCourse.axis(site.fallen(), site.ref());
		if (octant >= 0) {
			return GlideCourse.dir(octant);
		}
		Direction face = site.face();
		return face == null ? null : new Vec3(face.getStepX(), face.getStepY(), face.getStepZ());
	}

	/**
	 * Whether the move prev→cur crosses the ring's plane (normal {@code axis}) inside its opening: the crossing point within
	 * GLIDE_PASS_RADIUS of the centre. No plane (no axis), no move, or a move past GLIDE_MAX_SWEEP (a teleport) never counts.
	 */
	static boolean passesThrough(Vec3 prev, Vec3 cur, Vec3 ring, @Nullable Vec3 axis) {
		if (axis == null || prev.distanceToSqr(cur) > WanderingsTuning.GLIDE_MAX_SWEEP * WanderingsTuning.GLIDE_MAX_SWEEP) {
			return false;
		}
		Vec3 p0 = prev.subtract(ring);
		Vec3 p1 = cur.subtract(ring);
		double a0 = p0.dot(axis);
		double a1 = p1.dot(axis);
		boolean crosses = a0 < 0.0 && a1 >= 0.0 || a0 > 0.0 && a1 <= 0.0;
		if (!crosses) {
			return false;
		}
		Vec3 at = p0.add(p1.subtract(p0).scale(a0 / (a0 - a1)));
		Vec3 radial = at.subtract(axis.scale(at.dot(axis)));
		double r = WanderingsTuning.GLIDE_PASS_RADIUS;
		return radial.lengthSqr() <= r * r;
	}

	private static void hitCourseRing(ServerLevel level, ServerPlayer player, Site site, BlockPos ringPos) {
		Progress prog = PROGRESS.get(player.getUUID());
		if (prog == null || !prog.course().equals(site.pos())) {
			prog = new Progress(site.pos(), new HashSet<>());
			PROGRESS.put(player.getUUID(), prog);
		}
		if (!prog.rings().add(ringPos)) {
			return;
		}
		int hit = prog.rings().size();
		int total = site.fallen().size();
		if (hit >= total) {
			PROGRESS.remove(player.getUUID());
			solveCourse(level, site, player);
		} else {
			int note = Math.min(24, 10 + hit * 3);
			level.playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.BLOCKS, 1.0F, NoteBlock.getPitchFromNote(note));
			level.sendParticles(ParticleTypes.END_ROD, ringPos.getX() + 0.5, ringPos.getY() + 0.5, ringPos.getZ() + 0.5, 12, 0.8, 0.8, 0.8, 0.04);
		}
	}

	/** One player's paid run of a course (by its first ring). */
	public record Run(BlockPos course, java.util.UUID player) {
		public static final com.mojang.serialization.Codec<Run> CODEC = com.mojang.serialization.codecs.RecordCodecBuilder.create(i -> i.group(
				BlockPos.CODEC.fieldOf("course").forGetter(Run::course),
				net.minecraft.core.UUIDUtil.CODEC.fieldOf("player").forGetter(Run::player)).apply(i, Run::new));
	}

	/** Whether this course has paid this player: kept on the level, since its rings' chunks are not all loaded when it pays. */
	public static boolean courseSolved(ServerLevel level, BlockPos course, ServerPlayer player) {
		return level.getAttachedOrElse(ModAttachments.COURSE_RUNS, List.of()).contains(new Run(course, player.getUUID()));
	}

	/** Records the player's run on the level and pays them, once per player per course. */
	private static void solveCourse(ServerLevel level, Site anyRing, ServerPlayer player) {
		if (courseSolved(level, anyRing.pos(), player)) {
			return;
		}
		List<Run> runs = new ArrayList<>(level.getAttachedOrElse(ModAttachments.COURSE_RUNS, List.of()));
		runs.add(new Run(anyRing.pos().immutable(), player.getUUID()));
		level.setAttached(ModAttachments.COURSE_RUNS, List.copyOf(runs));
		Sites.pay(level, anyRing, player);
	}
}
