// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.warding;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.google.common.collect.ImmutableSet;

import io.github.bubba8587.bubbas_totems_artifacts.BubbasTotemsArtifacts;
import io.github.bubba8587.bubbas_totems_artifacts.registry.ModBlocks;
import io.github.bubba8587.bubbas_totems_artifacts.statue.TotemStatueBlock;
import io.github.bubba8587.bubbas_totems_artifacts.statue.TotemType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

/** Warding statues at the right spacing link into walls, and a closed loop of links wards everything inside. */
public final class WardLinks {
	/** Warding statues as a point of interest, so linked statues are found without scanning blocks. */
	public static final ResourceKey<PoiType> STATUE_POI = ResourceKey.create(Registries.POINT_OF_INTEREST_TYPE, BubbasTotemsArtifacts.id("warding_statue"));

	/** A linked group's ward key: its statues, sorted. */
	public record Group(List<BlockPos> statues) {
	}

	/** How the spacing guide looks (owner to pick); links are soul flames in every style. */
	public enum Style {
		/** Range ends: end rod columns. Between the ends: cyan dust every 2 blocks. */
		FLAME,
		/** Range ends: glow columns. Between the ends: electric sparks. */
		GLOW,
		/** Range ends: the ominous trial spawner's blue flames. Between the ends: fireflies. */
		OMEN
	}

	/** A shown link display. */
	private record Shown(ServerLevel level, ServerPlayer player, BlockPos statue, long until) {
	}

	/** Which style is drawn (tests switch it to shoot each). */
	public static Style style = Style.values()[WardingTuning.LINK_STYLE];

	private static final List<Shown> SHOWN = new ArrayList<>();
	/** Recently built group shapes, so a group isn't re-drawn every pulse. */
	private static final Map<List<BlockPos>, ColumnShape> SHAPES = new LinkedHashMap<>(16, 0.75F, true) {
		@Override
		protected boolean removeEldestEntry(Map.Entry<List<BlockPos>, ColumnShape> eldest) {
			return size() > 64;
		}
	};

	private WardLinks() {
	}

	public static void initialize() {
		Set<BlockState> states = ModBlocks.TOTEM_STATUE.getStateDefinition().getPossibleStates().stream()
				.filter(s -> s.getValue(TotemStatueBlock.TOTEM) == TotemType.WARDING).collect(ImmutableSet.toImmutableSet());
		PoiTypes.register(BuiltInRegistries.POINT_OF_INTEREST_TYPE, STATUE_POI, states, 0, 1);
		ServerTickEvents.END_LEVEL_TICK.register(WardLinks::tick);
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(server -> SHOWN.clear());
	}

	/** Whether two statues link: the right distance apart, flat, and not too far apart in height. */
	public static boolean links(BlockPos a, BlockPos b) {
		double dx = a.getX() - b.getX();
		double dz = a.getZ() - b.getZ();
		double flat = Math.sqrt(dx * dx + dz * dz);
		return flat >= WardingTuning.LINK_MIN_DISTANCE && flat <= WardingTuning.LINK_MAX_DISTANCE
				&& Math.abs(a.getY() - b.getY()) <= WardingTuning.LINK_MAX_RISE;
	}

	private static boolean isStatue(ServerLevel level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return state.is(ModBlocks.TOTEM_STATUE) && state.getValue(TotemStatueBlock.TOTEM) == TotemType.WARDING;
	}

	/** Loaded Warding statues this one links to. */
	public static List<BlockPos> neighbours(ServerLevel level, BlockPos pos) {
		Holder<PoiType> type = BuiltInRegistries.POINT_OF_INTEREST_TYPE.getOrThrow(STATUE_POI);
		int searchRadius = (int) Math.ceil(Math.hypot(WardingTuning.LINK_MAX_DISTANCE, WardingTuning.LINK_MAX_RISE));
		return level.getPoiManager().getInRange(t -> t.is(type), pos, searchRadius, PoiManager.Occupancy.ANY)
				.map(r -> r.getPos())
				.filter(p -> !p.equals(pos) && links(pos, p) && level.isLoaded(p) && isStatue(level, p))
				.sorted(Comparator.<BlockPos>comparingInt(BlockPos::getX).thenComparingInt(BlockPos::getZ).thenComparingInt(BlockPos::getY))
				.toList();
	}

	/** Every statue linked to this one, directly or through others (this one included), sorted. */
	public static List<BlockPos> group(ServerLevel level, BlockPos start) {
		List<BlockPos> found = new ArrayList<>(List.of(start.immutable()));
		ArrayDeque<BlockPos> queue = new ArrayDeque<>(found);
		while (!queue.isEmpty() && found.size() < WardingTuning.LINK_MAX_GROUP) {
			for (BlockPos next : neighbours(level, queue.poll())) {
				if (!found.contains(next) && found.size() < WardingTuning.LINK_MAX_GROUP) {
					found.add(next.immutable());
					queue.add(next);
				}
			}
		}
		found.sort(Comparator.<BlockPos>comparingInt(BlockPos::getX).thenComparingInt(BlockPos::getZ).thenComparingInt(BlockPos::getY));
		return List.copyOf(found);
	}

	/** The shape of a linked group: a wall along every link, and every column a closed loop of links surrounds. */
	public static ColumnShape shape(List<BlockPos> statues) {
		return SHAPES.computeIfAbsent(statues, WardLinks::build);
	}

	private static ColumnShape build(List<BlockPos> statues) {
		List<int[]> segments = new ArrayList<>();
		for (int i = 0; i < statues.size(); i++) {
			BlockPos a = statues.get(i);
			for (int j = i + 1; j < statues.size(); j++) {
				BlockPos b = statues.get(j);
				if (links(a, b)) {
					segments.add(new int[] { a.getX(), a.getZ(), b.getX(), b.getZ() });
				}
			}
		}
		return ColumnShape.of(segments.toArray(int[][]::new), true, new ColumnShape.Span() {
			@Override
			public int low(int x, int z) {
				return groundAt(statues, x, z) - WardingTuning.LINK_DEPTH_BELOW;
			}

			@Override
			public int high(int x, int z) {
				return groundAt(statues, x, z) + 1 + WardingTuning.LINK_HEIGHT_ABOVE;
			}
		});
	}

	/**
	 * The group's height at (x, z), so the ward tilts with its statues: on a link, the height along it between its two
	 * statues; elsewhere the links' heights blended, nearer links counting more (inverse square distance).
	 */
	public static int groundAt(List<BlockPos> statues, int x, int z) {
		double px = x + 0.5;
		double pz = z + 0.5;
		double sum = 0;
		double weights = 0;
		for (int i = 0; i < statues.size(); i++) {
			for (int j = i + 1; j < statues.size(); j++) {
				BlockPos a = statues.get(i);
				BlockPos b = statues.get(j);
				if (!links(a, b)) {
					continue;
				}
				double ax = a.getX() + 0.5;
				double az = a.getZ() + 0.5;
				double vx = b.getX() - a.getX();
				double vz = b.getZ() - a.getZ();
				double t = Math.clamp(((px - ax) * vx + (pz - az) * vz) / (vx * vx + vz * vz), 0.0, 1.0);
				double y = a.getY() + t * (b.getY() - a.getY());
				double dx = ax + t * vx - px;
				double dz = az + t * vz - pz;
				double d2 = dx * dx + dz * dz;
				if (d2 < 0.5) {
					return (int) Math.round(y);
				}
				sum += y / d2;
				weights += 1.0 / d2;
			}
		}
		return weights == 0 ? statues.getFirst().getY() : (int) Math.round(sum / weights);
	}

	/** Whether the group's links close round an inside (more columns than its walls alone). */
	public static boolean closed(List<BlockPos> statues) {
		return shape(statues).enclosed();
	}

	/** One Warding statue pulse: index it, and put or refresh its group's ward. */
	public static void pulse(ServerLevel level, BlockPos pos, int lifetimeTicks) {
		PoiManager poi = level.getPoiManager();
		if (poi.getType(pos).isEmpty()) {
			poi.add(pos.immutable(), BuiltInRegistries.POINT_OF_INTEREST_TYPE.getOrThrow(STATUE_POI));
		}
		List<BlockPos> statues = group(level, pos);
		if (statues.size() < 2) {
			return;
		}
		Wards.put(level, new Group(statues), shape(statues), true, closed(statues), lifetimeTicks);
	}

	/** A statue broke: its groups' wards end now (the rest re-link at their next pulse). */
	public static void removed(ServerLevel level, BlockPos pos) {
		Wards.removeIf(level, key -> key instanceof Group group && group.statues().contains(pos));
	}

	/** Right-click: show this statue's links and where another statue would link, for a few seconds. */
	public static void show(ServerPlayer player, BlockPos statue) {
		ServerLevel level = (ServerLevel) player.level();
		SHOWN.removeIf(s -> s.player == player);
		SHOWN.add(new Shown(level, player, statue.immutable(), level.getGameTime() + WardingTuning.LINK_SHOW_TICKS));
		draw(level, player, statue);
		level.playSound(null, statue, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 0.8F, 0.6F);
	}

	private static void tick(ServerLevel level) {
		long now = level.getGameTime();
		if (!SHOWN.isEmpty()) {
			for (Iterator<Shown> it = SHOWN.iterator(); it.hasNext();) {
				Shown s = it.next();
				if (s.player.isRemoved() || s.player.level() != s.level) {
					it.remove();
				} else if (s.level == level) {
					if (now > s.until || !level.isLoaded(s.statue) || !isStatue(level, s.statue)) {
						it.remove();
					} else if (now % WardingTuning.LINK_SHOW_EVERY == 0) {
						draw(level, s.player, s.statue);
					}
				}
			}
		}
		stopProjectiles(level);
	}

	/** Links as lines to each linked statue; the spacing guide as spokes along the ground, their ends at the nearest and farthest link distance. */
	private static void draw(ServerLevel level, ServerPlayer player, BlockPos statue) {
		if (!level.isLoaded(statue) || !isStatue(level, statue)) {
			return;
		}
		Vec3 from = Vec3.atBottomCenterOf(statue).add(0, 1.0, 0);
		List<BlockPos> linked = neighbours(level, statue);
		for (BlockPos other : linked) {
			Vec3 to = Vec3.atBottomCenterOf(other).add(0, 1.0, 0);
			int steps = (int) Math.ceil(from.distanceTo(to));
			for (int i = 1; i < steps; i++) {
				send(level, player, linkParticle(), from.lerp(to, i / (double) steps));
			}
		}
		int min = WardingTuning.LINK_MIN_DISTANCE;
		int max = WardingTuning.LINK_MAX_DISTANCE;
		for (int k = 0; k < 8; k++) {
			double angle = k * Math.PI / 4;
			double dx = Math.cos(angle);
			double dz = Math.sin(angle);
			if (linked.stream().anyMatch(o -> alongLink(statue, o, dx, dz))) {
				continue;
			}
			int feet = statue.getY();
			for (int d = 1; d <= max; d++) {
				BlockPos column = BlockPos.containing(from.x + dx * d, feet, from.z + dz * d);
				if (!level.isLoaded(column)) {
					break;
				}
				feet = ground(level, column);
				if (d < min) {
					continue;
				}
				Vec3 at = new Vec3(from.x + dx * d, feet + 1.0, from.z + dz * d);
				if (d == min || d == max) {
					end(level, player, at);
				} else if ((d - min) % 2 == 0) {
					send(level, player, bandParticle(), at);
				}
			}
		}
	}

	/** The standing height near pos: up out of anything solid, or down to the ground (8 blocks at most each way). */
	private static int ground(ServerLevel level, BlockPos pos) {
		BlockPos.MutableBlockPos at = pos.mutable();
		for (int i = 0; i < 8 && !level.getBlockState(at).getCollisionShape(level, at).isEmpty(); i++) {
			at.move(0, 1, 0);
		}
		for (int i = 0; i < 8 && level.getBlockState(at.below()).getCollisionShape(level, at.below()).isEmpty(); i++) {
			at.move(0, -1, 0);
		}
		return at.getY();
	}

	/** Whether a spoke heading (dx, dz) runs within about 20 degrees of the link to other. */
	private static boolean alongLink(BlockPos statue, BlockPos other, double dx, double dz) {
		double ox = other.getX() - statue.getX();
		double oz = other.getZ() - statue.getZ();
		return (ox * dx + oz * dz) / Math.sqrt(ox * ox + oz * oz) > 0.94;
	}

	private static ParticleOptions linkParticle() {
		return ParticleTypes.SOUL_FIRE_FLAME;
	}

	private static ParticleOptions bandParticle() {
		return switch (style) {
			case FLAME -> new DustParticleOptions(0x5FE3E8, 1.5F);
			case GLOW -> ParticleTypes.ELECTRIC_SPARK;
			case OMEN -> ParticleTypes.FIREFLY;
		};
	}

	private static void end(ServerLevel level, ServerPlayer player, Vec3 at) {
		ParticleOptions particle = switch (style) {
			case FLAME -> ParticleTypes.END_ROD;
			case GLOW -> ParticleTypes.GLOW;
			case OMEN -> ParticleTypes.TRIAL_SPAWNER_DETECTED_PLAYER_OMINOUS;
		};
		for (int k = 0; k < 5; k++) {
			send(level, player, particle, at.add(0, k * 0.4 - 0.6, 0));
		}
	}

	private static void send(ServerLevel level, ServerPlayer player, ParticleOptions particle, Vec3 at) {
		level.sendParticles(player, particle, true, false, at.x, at.y, at.z, 1, 0.0, 0.0, 0.0, 0.0);
	}

	/** Closed loops: monster projectiles from outside stop at the edge. */
	private static void stopProjectiles(ServerLevel level) {
		for (Wards.Ward ward : Wards.projectileStoppers(level)) {
			for (Projectile shot : level.getEntitiesOfClass(Projectile.class, ward.area().bounds().inflate(4.0),
					p -> p.isAlive() && p.getOwner() != null && WardBarrier.keptOut(p.getOwner()))) {
				if (entering(ward.area(), shot.position(), shot.getDeltaMovement())) {
					level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, shot.getX(), shot.getY(), shot.getZ(), 6, 0.15, 0.15, 0.15, 0.02);
					shot.discard();
				}
			}
		}
	}

	/** Whether a shot outside the shape is inside it within its next move. */
	static boolean entering(WardShape shape, Vec3 pos, Vec3 motion) {
		if (shape.contains(pos)) {
			return false;
		}
		for (int i = 1; i <= 4; i++) {
			if (shape.contains(pos.add(motion.scale(i / 4.0)))) {
				return true;
			}
		}
		return false;
	}
}
