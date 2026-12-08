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
					if (site.solved() || site.kind() != Site.Kind.GLIDE_ARCH || !site.fallen().isEmpty() && courseSolved(level, site.pos())) {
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

	/** Whether the move prev→cur touches the cylinder along the ring's axis (a unit vector; none: a sphere around the centre). */
	static boolean passesThrough(Vec3 prev, Vec3 cur, Vec3 ring, @Nullable Vec3 axis) {
		double r = WanderingsTuning.GLIDE_RING_RADIUS;
		double depth = WanderingsTuning.GLIDE_RING_DEPTH;
		if (axis == null) {
			return cur.distanceToSqr(ring) <= r * r;
		}
		if (prev.distanceToSqr(cur) > WanderingsTuning.GLIDE_MAX_SWEEP * WanderingsTuning.GLIDE_MAX_SWEEP) {
			prev = cur;
		}
		Vec3 n = axis;
		Vec3 p0 = prev.subtract(ring);
		Vec3 p1 = cur.subtract(ring);
		double a0 = p0.dot(n);
		double a1 = p1.dot(n);
		double lo = 0.0;
		double hi = 1.0;
		if (Math.abs(a1 - a0) < 1.0E-6) {
			if (Math.abs(a0) > depth) {
				return false;
			}
		} else {
			double tA = (-depth - a0) / (a1 - a0);
			double tB = (depth - a0) / (a1 - a0);
			lo = Math.max(lo, Math.min(tA, tB));
			hi = Math.min(hi, Math.max(tA, tB));
			if (lo > hi) {
				return false;
			}
		}
		Vec3 r0 = p0.subtract(n.scale(a0));
		Vec3 dr = p1.subtract(n.scale(a1)).subtract(r0);
		double len = dr.lengthSqr();
		double t = len < 1.0E-9 ? lo : Math.clamp(-r0.dot(dr) / len, lo, hi);
		return r0.add(dr.scale(t)).lengthSqr() <= r * r;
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

	/** Whether this course (by its first ring) has paid: kept on the level, since its rings' chunks are not all loaded when it pays. */
	public static boolean courseSolved(ServerLevel level, BlockPos course) {
		return level.getAttachedOrElse(ModAttachments.SOLVED_COURSES, List.of()).contains(course.asLong());
	}

	/** Records the course as paid on the level, marks its loaded ring entries solved and pays the player once. */
	private static void solveCourse(ServerLevel level, Site anyRing, ServerPlayer player) {
		if (courseSolved(level, anyRing.pos())) {
			return;
		}
		List<Long> paid = new ArrayList<>(level.getAttachedOrElse(ModAttachments.SOLVED_COURSES, List.of()));
		paid.add(anyRing.pos().asLong());
		level.setAttached(ModAttachments.SOLVED_COURSES, List.copyOf(paid));
		LevelChunk payChunk = null;
		int payIndex = -1;
		Set<Long> seen = new HashSet<>();
		for (BlockPos ring : anyRing.fallen()) {
			int cx = ring.getX() >> 4;
			int cz = ring.getZ() >> 4;
			if (!seen.add((((long) cx) << 32) | (cz & 0xffffffffL))) {
				continue;
			}
			LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
			List<Site> list = chunk == null ? null : chunk.getAttached(ModAttachments.SITES);
			if (list == null) {
				continue;
			}
			List<Site> copy = null;
			for (int i = 0; i < list.size(); i++) {
				Site s = list.get(i);
				if (!s.solved() && s.kind() == Site.Kind.GLIDE_ARCH && s.pos().equals(anyRing.pos())) {
					if (payChunk == null) {
						payChunk = chunk;
						payIndex = i;
					} else {
						if (copy == null) {
							copy = new ArrayList<>(list);
						}
						copy.set(i, s.asSolved());
					}
				}
			}
			if (copy != null) {
				chunk.setAttached(ModAttachments.SITES, List.copyOf(copy));
				chunk.markUnsaved();
			}
		}
		if (payChunk != null) {
			Sites.solveForPlayer(level, payChunk, payIndex, player);
		}
	}
}
