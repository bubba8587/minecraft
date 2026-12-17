// dte:C1,B15,B17
package io.github.bubba8587.bubbas_reworked_mobs.slime;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.bubba8587.bubbas_reworked_mobs.BubbasReworkedMobs;
import io.github.bubba8587.bubbas_reworked_mobs.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.cubemob.Slime;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/** Per-dimension registry of Slime Geodes: first-visit initial spawn, weighted budding cap, and clearing when all buds are broken. */
public final class SlimeGeodes extends SavedData {
	/** One generated Slime Geode and its remaining Budding Slime positions. */
	public static final class Geode {
		static final Codec<Geode> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.LONG.fieldOf("id").forGetter(g -> g.id),
				BlockPos.CODEC.fieldOf("centre").forGetter(g -> g.centre),
				Codec.INT.fieldOf("radius").forGetter(g -> g.radius),
				Codec.BOOL.optionalFieldOf("visited", false).forGetter(g -> g.visited),
				Codec.BOOL.optionalFieldOf("cleared", false).forGetter(g -> g.cleared),
				BlockPos.CODEC.listOf().optionalFieldOf("buds", List.of()).forGetter(g -> List.copyOf(g.buds))
		).apply(i, Geode::new));

		public final long id;
		public final BlockPos centre;
		public final int radius;
		boolean visited;
		boolean cleared;
		final List<BlockPos> buds;

		Geode(long id, BlockPos centre, int radius, boolean visited, boolean cleared, List<BlockPos> buds) {
			this.id = id;
			this.centre = centre.immutable();
			this.radius = radius;
			this.visited = visited;
			this.cleared = cleared;
			this.buds = new ArrayList<>(buds);
		}

		public boolean visited() {
			return visited;
		}

		public boolean cleared() {
			return cleared;
		}

		public List<BlockPos> buds() {
			return List.copyOf(buds);
		}
	}

	private static final int[] INITIAL_SIZES = { 1, 2, 4 };

	public static final Codec<SlimeGeodes> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.LONG.optionalFieldOf("next_id", 1L).forGetter(d -> d.nextId),
			Geode.CODEC.listOf().optionalFieldOf("geodes", List.of()).forGetter(d -> List.copyOf(d.geodes.values()))
	).apply(i, SlimeGeodes::new));
	public static final SavedDataType<SlimeGeodes> TYPE = new SavedDataType<>(BubbasReworkedMobs.id("slime_geodes"),
			SlimeGeodes::new, CODEC, null);

	private long nextId = 1L;
	private final Map<Long, Geode> geodes = new LinkedHashMap<>();

	public SlimeGeodes() {
	}

	private SlimeGeodes(long nextId, List<Geode> entries) {
		this.nextId = nextId;
		for (Geode g : entries) {
			this.geodes.put(g.id, g);
		}
	}

	public static SlimeGeodes get(ServerLevel level) {
		return level.getDataStorage().computeIfAbsent(TYPE);
	}

	/** Registers a newly built Slime Geode and returns its entry. */
	public Geode register(BlockPos centre, int radius, List<BlockPos> buds) {
		long id = this.nextId++;
		Geode geode = new Geode(id, centre, radius, false, false, buds);
		this.geodes.put(id, geode);
		this.setDirty();
		return geode;
	}

	/** Weighted slime count: Small(1)=1, Medium(2)=2, Large(3-4)=4, Largest(5+)=8. */
	public static int slimeWeight(int size) {
		if (size <= 1) {
			return 1;
		}
		if (size == 2) {
			return 2;
		}
		if (size <= 4) {
			return 4;
		}
		return SlimeTuning.LARGEST_SIZE;
	}

	/** Counts weighted slimes inside and just outside a geode. */
	public static int weightedSlimesNear(ServerLevel level, BlockPos centre, int radius) {
		double span = radius + SlimeTuning.SLIME_COUNT_MARGIN;
		AABB box = AABB.ofSize(net.minecraft.world.phys.Vec3.atCenterOf(centre), span * 2.0, span * 2.0, span * 2.0);
		int total = 0;
		for (Slime slime : level.getEntitiesOfClass(Slime.class, box, s -> s.isAlive() && s.getType() == EntityTypes.SLIME)) {
			total += slimeWeight(slime.getSize());
		}
		return total;
	}

	/** Called when a Budding Slime block is broken; clears any visited geode whose last bud is gone. */
	public static void onBudBroken(ServerLevel level, BlockPos pos) {
		SlimeGeodes data = get(level);
		for (Geode geode : data.geodes.values()) {
			if (geode.cleared) {
				continue;
			}
			if (geode.buds.remove(pos)) {
				data.setDirty();
				if (geode.visited && geode.buds.isEmpty()) {
					data.markCleared(level, geode);
				}
			}
		}
	}

	/** Server level tick: wakes unvisited geodes on first player approach, and buds Small Slimes under the weighted cap. */
	public static void tick(ServerLevel level) {
		long time = level.getGameTime();
		if (time % 20L != 0L) {
			return;
		}
		SlimeGeodes data = get(level);
		if (data.geodes.isEmpty()) {
			return;
		}
		boolean budTick = (time % SlimeTuning.BUD_CHECK_INTERVAL) == 0L;
		for (Geode geode : List.copyOf(data.geodes.values())) {
			if (geode.cleared || !level.isLoaded(geode.centre)) {
				continue;
			}
			if (!geode.visited) {
				if (playerNear(level, geode.centre, SlimeTuning.VISIT_RADIUS)) {
					data.visitGeode(level, geode);
				}
				continue;
			}
			if (budTick) {
				data.budTick(level, geode);
			}
		}
	}

	private static boolean playerNear(ServerLevel level, BlockPos centre, double radius) {
		return level.hasNearbyAlivePlayer(centre.getX() + 0.5, centre.getY() + 0.5, centre.getZ() + 0.5, radius);
	}

	/** First approach: marks visited, spawns 2-3 randomly sized Slimes inside the cavity, or clears if already stripped. */
	public void visitGeode(ServerLevel level, Geode geode) {
		if (geode.visited) {
			return;
		}
		geode.visited = true;
		this.pruneMissingBuds(level, geode);
		if (geode.buds.isEmpty()) {
			this.markCleared(level, geode);
			return;
		}
		RandomSource random = level.getRandom();
		int count = SlimeTuning.INITIAL_SLIME_MIN + random.nextInt(SlimeTuning.INITIAL_SLIME_MAX - SlimeTuning.INITIAL_SLIME_MIN + 1);
		int budget = SlimeTuning.MAX_WEIGHTED_SLIMES;
		for (int i = 0; i < count && budget > 0; i++) {
			int size = INITIAL_SIZES[random.nextInt(INITIAL_SIZES.length)];
			while (slimeWeight(size) > budget && size > 1) {
				size /= 2;
			}
			spawnInsideCavity(level, geode, size, random);
			budget -= slimeWeight(size);
		}
		this.setDirty();
	}

	private void budTick(ServerLevel level, Geode geode) {
		this.pruneMissingBuds(level, geode);
		if (geode.buds.isEmpty()) {
			this.markCleared(level, geode);
			return;
		}
		if (weightedSlimesNear(level, geode.centre, geode.radius) >= SlimeTuning.MAX_WEIGHTED_SLIMES) {
			return;
		}
		RandomSource random = level.getRandom();
		int start = random.nextInt(geode.buds.size());
		for (int i = 0; i < geode.buds.size(); i++) {
			BlockPos bud = geode.buds.get((start + i) % geode.buds.size());
			if (level.isLoaded(bud) && level.getBlockState(bud).is(ModBlocks.BUDDING_SLIME)) {
				if (BuddingSlimeBlock.spawnSmallSlime(level, bud, random) != null) {
					return;
				}
			}
		}
	}

	private void pruneMissingBuds(ServerLevel level, Geode geode) {
		boolean changed = geode.buds.removeIf(pos -> level.isLoaded(pos) && !level.getBlockState(pos).is(ModBlocks.BUDDING_SLIME));
		if (changed) {
			this.setDirty();
		}
	}

	private void markCleared(ServerLevel level, Geode geode) {
		if (geode.cleared) {
			return;
		}
		geode.cleared = true;
		this.setDirty();
		level.playSound(null, geode.centre, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.7F, 1.3F);
		level.sendParticles(ParticleTypes.HAPPY_VILLAGER,
				geode.centre.getX() + 0.5, geode.centre.getY() + 0.5, geode.centre.getZ() + 0.5,
				24, geode.radius * 0.4, geode.radius * 0.3, geode.radius * 0.4, 0.05);
	}

	private static void spawnInsideCavity(ServerLevel level, Geode geode, int size, RandomSource random) {
		int inner = Math.max(2, geode.radius - 3);
		for (int attempt = 0; attempt < 12; attempt++) {
			int dx = random.nextInt(inner * 2 + 1) - inner;
			int dy = random.nextInt(inner) - inner / 2;
			int dz = random.nextInt(inner * 2 + 1) - inner;
			BlockPos spot = geode.centre.offset(dx, dy, dz);
			if (level.getBlockState(spot).isAir() && level.getBlockState(spot.above()).isAir() && level.getFluidState(spot).isEmpty()) {
				Slime slime = EntityTypes.SLIME.create(level, EntitySpawnReason.STRUCTURE);
				if (slime != null) {
					slime.setSize(size, true);
					slime.setPos(spot.getX() + 0.5, spot.getY() + 0.1, spot.getZ() + 0.5);
					level.addFreshEntity(slime);
				}
				return;
			}
		}
	}

	public @Nullable Geode geode(long id) {
		return this.geodes.get(id);
	}

	/** Clears all recorded geodes (tests). */
	public void clearAll() {
		this.geodes.clear();
		this.setDirty();
	}
}
