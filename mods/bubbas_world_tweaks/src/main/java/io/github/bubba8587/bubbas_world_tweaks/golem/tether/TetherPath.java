// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.golem.tether;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import io.github.bubba8587.bubbas_world_tweaks.WorldTweaksTuning;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

/** Tidy breadcrumb path from a Tether Golem's Lodestone station to its current spot. */
public final class TetherPath {
	private static final int FIXED_SCALE = 16;
	private static final int STRAIGHTEN_WINDOW = 6;
	private final List<Vec3> nodes = new ArrayList<>();

	public List<Vec3> nodes() {
		return Collections.unmodifiableList(this.nodes);
	}

	public int size() {
		return this.nodes.size();
	}

	public boolean isEmpty() {
		return this.nodes.isEmpty();
	}

	public void clear() {
		this.nodes.clear();
	}

	/** Current farthest node on the line (used when reeling/shuttling). */
	public Vec3 lastNode() {
		return this.nodes.getLast();
	}

	/** Pops the farthest node once the golem passes it, keeping the Lodestone anchor at index 0. */
	public void popLast() {
		if (this.nodes.size() > 1) {
			this.nodes.removeLast();
		}
	}

	/** Appends a node directly (used when closing a leg onto a Lodestone anchor). */
	public void addNode(Vec3 pos) {
		if (this.nodes.isEmpty() || this.nodes.getLast().distanceToSqr(pos) > 0.04) {
			this.nodes.add(pos);
		}
	}

	/** Returns an independent copy of this path. */
	public TetherPath copy() {
		TetherPath copy = new TetherPath();
		copy.nodes.addAll(this.nodes);
		return copy;
	}

	/** Returns a copy with nodes in reverse order. */
	public TetherPath reversed() {
		TetherPath rev = new TetherPath();
		for (int i = this.nodes.size() - 1; i >= 0; i--) {
			rev.nodes.add(this.nodes.get(i));
		}
		return rev;
	}

	/** Appends all nodes of {@code other}, skipping a duplicate join point. */
	public void append(TetherPath other) {
		for (Vec3 node : other.nodes) {
			this.addNode(node);
		}
	}

	/** Starts a fresh path anchored above the given Lodestone. */
	public void anchor(BlockPos lodestone) {
		this.nodes.clear();
		this.nodes.add(anchorPoint(lodestone));
	}

	public static Vec3 anchorPoint(BlockPos lodestone) {
		return new Vec3(lodestone.getX() + 0.5, lodestone.getY() + 1.425, lodestone.getZ() + 0.5);
	}

	/** Records the golem's current position, pruning backtracked loops and straightening corners. */
	public void record(Level level, Vec3 pos) {
		if (this.nodes.isEmpty()) {
			this.nodes.add(pos);
			return;
		}
		double pruneSqr = WorldTweaksTuning.TETHER_PRUNE_RADIUS * WorldTweaksTuning.TETHER_PRUNE_RADIUS;
		for (int i = 0; i < this.nodes.size() - 1; i++) {
			Vec3 earlier = this.nodes.get(i);
			if (pos.distanceToSqr(earlier) <= pruneSqr && hasLineOfSight(level, pos, earlier)) {
				this.nodes.subList(i + 1, this.nodes.size()).clear();
				return;
			}
		}
		double spacingSqr = WorldTweaksTuning.TETHER_NODE_SPACING * WorldTweaksTuning.TETHER_NODE_SPACING;
		if (pos.distanceToSqr(this.nodes.getLast()) >= spacingSqr) {
			if (this.nodes.size() >= WorldTweaksTuning.TETHER_MAX_NODES) {
				return;
			}
			this.nodes.add(pos);
			straightenTail(level);
		}
	}

	/** Pulls the recent tail of the line taut across open rooms. */
	private void straightenTail(Level level) {
		double maxSegSqr = WorldTweaksTuning.TETHER_MAX_SEGMENT * WorldTweaksTuning.TETHER_MAX_SEGMENT;
		boolean changed = true;
		while (changed && this.nodes.size() >= 3) {
			changed = false;
			int last = this.nodes.size() - 1;
			int from = Math.max(0, last - STRAIGHTEN_WINDOW);
			for (int a = from; a <= last - 2; a++) {
				for (int c = last; c >= a + 2; c--) {
					Vec3 va = this.nodes.get(a);
					Vec3 vc = this.nodes.get(c);
					if (va.distanceToSqr(vc) <= maxSegSqr && hasLineOfSight(level, va, vc)) {
						this.nodes.subList(a + 1, c).clear();
						changed = true;
						break;
					}
				}
				if (changed) {
					break;
				}
			}
		}
	}

	/** Clear block collision check between two path points. */
	public static boolean hasLineOfSight(Level level, Vec3 a, Vec3 b) {
		if (a.distanceToSqr(b) < 1e-4) {
			return true;
		}
		HitResult hit = level.clip(new ClipContext(a, b, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
		return hit.getType() == HitResult.Type.MISS;
	}

	private static final ParticleOptions INVALID_PARTICLE = new DustParticleOptions(0xFF4B2B, 0.9F);

	/** Emits End Rod guideline dots and a homeward travelling pulse (red-orange when destination is obstructed). */
	public void emitParticles(ServerLevel level, Vec3 golemPos, long gameTime, boolean sonarPulse) {
		emitParticles(level, golemPos, gameTime, sonarPulse, true);
	}

	public void emitParticles(ServerLevel level, Vec3 golemPos, long gameTime, boolean sonarPulse, boolean valid) {
		if (this.nodes.isEmpty()) {
			return;
		}
		ParticleOptions particle = valid ? ParticleTypes.END_ROD : INVALID_PARTICLE;
		List<Vec3> chain = new ArrayList<>(this.nodes.size() + 1);
		chain.addAll(this.nodes);
		if (golemPos.distanceToSqr(this.nodes.getLast()) > 0.25) {
			chain.add(golemPos);
		}
		if (chain.size() < 2) {
			return;
		}
		double rangeSqr = WorldTweaksTuning.TETHER_PARTICLE_RANGE * WorldTweaksTuning.TETHER_PARTICLE_RANGE;
		List<ServerPlayer> players = level.players();
		double totalLen = 0.0;
		double[] segLengths = new double[chain.size() - 1];
		for (int i = 0; i < segLengths.length; i++) {
			segLengths[i] = chain.get(i).distanceTo(chain.get(i + 1));
			totalLen += segLengths[i];
		}
		if (totalLen < 0.25) {
			return;
		}
		int phase = (int) ((gameTime / WorldTweaksTuning.TETHER_PARTICLE_INTERVAL) % 3);
		double spacing = sonarPulse ? WorldTweaksTuning.TETHER_PARTICLE_SPACING * 0.6 : WorldTweaksTuning.TETHER_PARTICLE_SPACING;
		double pulsePeriod = Math.max(12.0, Math.min(totalLen, 36.0));
		double pulseFromGolem = ((gameTime * 0.45) % pulsePeriod);
		double distFromGolem = 0.0;
		for (int i = segLengths.length - 1; i >= 0; i--) {
			Vec3 end = chain.get(i + 1);
			Vec3 start = chain.get(i);
			double len = segLengths[i];
			if (len < 1e-3) {
				continue;
			}
			Vec3 mid = start.lerp(end, 0.5);
			if (nearViewer(mid, golemPos, players, rangeSqr)) {
				int steps = Math.max(1, (int) Math.floor(len / spacing));
				for (int s = 0; s <= steps; s++) {
					if (!sonarPulse && (s + i) % 3 != phase) {
						continue;
					}
					double t = steps == 0 ? 0.5 : (double) s / steps;
					Vec3 pt = end.lerp(start, t);
					send(level, players, rangeSqr, particle, pt, 0.02);
				}
				double firstBead = pulseFromGolem - (distFromGolem % pulsePeriod);
				if (firstBead < 0.0) {
					firstBead += pulsePeriod;
				}
				for (double d = firstBead; d <= len; d += pulsePeriod) {
					double t = d / len;
					Vec3 pt = end.lerp(start, t);
					Vec3 towardHome = start.subtract(end).normalize().scale(0.06);
					send(level, players, rangeSqr, particle, pt, 0.0);
					send(level, players, rangeSqr, particle, pt.add(towardHome), 0.0);
				}
			}
			distFromGolem += len;
		}
	}

	/** One dot to each player within the trail's range of it (past vanilla's 32-block particle limit, which would cut the line short). */
	private static void send(ServerLevel level, List<ServerPlayer> players, double rangeSqr, ParticleOptions particle, Vec3 pt, double spread) {
		for (ServerPlayer player : players) {
			if (player.position().distanceToSqr(pt) <= rangeSqr) {
				level.sendParticles(player, particle, true, false, pt.x, pt.y, pt.z, 1, spread, spread, spread, 0.0);
			}
		}
	}

	private static boolean nearViewer(Vec3 point, Vec3 golemPos, List<ServerPlayer> players, double rangeSqr) {
		if (point.distanceToSqr(golemPos) <= rangeSqr) {
			return true;
		}
		for (ServerPlayer player : players) {
			if (player.position().distanceToSqr(point) <= rangeSqr) {
				return true;
			}
		}
		return false;
	}

	/** Compact fixed-point encoding (1/16 block) for NBT persistence. */
	public int[] encode() {
		int[] data = new int[this.nodes.size() * 3];
		for (int i = 0; i < this.nodes.size(); i++) {
			Vec3 v = this.nodes.get(i);
			data[i * 3] = (int) Math.round(v.x * FIXED_SCALE);
			data[i * 3 + 1] = (int) Math.round(v.y * FIXED_SCALE);
			data[i * 3 + 2] = (int) Math.round(v.z * FIXED_SCALE);
		}
		return data;
	}

	public void decode(int[] data) {
		this.nodes.clear();
		int count = Math.min(data.length / 3, WorldTweaksTuning.TETHER_MAX_NODES);
		for (int i = 0; i < count; i++) {
			this.nodes.add(new Vec3(data[i * 3] / (double) FIXED_SCALE, data[i * 3 + 1] / (double) FIXED_SCALE, data[i * 3 + 2] / (double) FIXED_SCALE));
		}
	}
}
