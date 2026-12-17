// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.golem.scuttler;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.bubba8587.bubbas_world_tweaks.BubbasWorldTweaks;
import io.github.bubba8587.bubbas_world_tweaks.WorldTweaksTuning;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntitySpawnRequest;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.level.storage.TagValueOutput;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

/** Scuttlers underground, per dimension: each one's saved entity data, where it surfaces and when, sorted by that time. */
public class ScuttlerTransit extends SavedData {
	private static final Logger LOGGER = LogUtils.getLogger();

	/** One scuttler in transit; the carried barrel is inside {@code golem}. */
	public static final class Traveller {
		static final Codec<Traveller> CODEC = RecordCodecBuilder.create(i -> i.group(
				UUIDUtil.CODEC.fieldOf("id").forGetter(t -> t.id),
				CompoundTag.CODEC.fieldOf("golem").forGetter(t -> t.golem),
				BlockPos.CODEC.fieldOf("target").forGetter(t -> t.target),
				Codec.LONG.fieldOf("arrival").forGetter(t -> t.arrival),
				Codec.LONG.optionalFieldOf("stuck_since", -1L).forGetter(t -> t.stuckSince)
		).apply(i, Traveller::new));

		public final UUID id;
		public final CompoundTag golem;
		/** The patch (its corner sculk) it was sent to; it surfaces there, on another clear patch by it, or beside it once stranded. */
		public final BlockPos target;
		public final long arrival;
		/** First loaded tick it found nowhere clear to come up (-1 while it hasn't). */
		long stuckSince;
		/** Next tick to try surfacing (the arrival tick, later while the chunk is unloaded). */
		long nextCheck;
		/** Counted in {@code waitingChunks}. */
		boolean parked;

		Traveller(UUID id, CompoundTag golem, BlockPos target, long arrival, long stuckSince) {
			this.id = id;
			this.golem = golem;
			this.target = target;
			this.arrival = arrival;
			this.stuckSince = stuckSince;
			this.nextCheck = arrival;
		}
	}

	private static final Comparator<Traveller> ORDER = Comparator.comparingLong(t -> t.nextCheck);

	public static final Codec<ScuttlerTransit> CODEC = Traveller.CODEC.listOf()
			.xmap(ScuttlerTransit::new, data -> List.copyOf(data.travellers))
			.fieldOf("travellers").codec();
	public static final SavedDataType<ScuttlerTransit> TYPE = new SavedDataType<>(BubbasWorldTweaks.id("scuttler_transit"),
			ScuttlerTransit::new, CODEC, null);

	private final List<Traveller> travellers = new ArrayList<>();
	/** Unloaded arrival chunks with how many scuttlers wait on each. */
	private final Long2IntOpenHashMap waitingChunks = new Long2IntOpenHashMap();

	public ScuttlerTransit() {
	}

	private ScuttlerTransit(List<Traveller> list) {
		this.travellers.addAll(list);
		this.travellers.sort(ORDER);
	}

	public static ScuttlerTransit get(ServerLevel level) {
		return level.getDataStorage().computeIfAbsent(TYPE);
	}

	public List<Traveller> travellers() {
		return List.copyOf(this.travellers);
	}

	public @Nullable Traveller find(UUID id) {
		for (Traveller t : this.travellers) {
			if (t.id.equals(id)) {
				return t;
			}
		}
		return null;
	}

	/** Underground travel time for a trip of this many blocks. */
	public static int tripTicks(double distance) {
		return Math.max(WorldTweaksTuning.SCUTTLER_MIN_TRIP_TICKS, Mth.ceil(distance * WorldTweaksTuning.SCUTTLER_TICKS_PER_BLOCK));
	}

	/** Takes the golem out of the world into transit toward a sculk patch (its corner block). */
	public static boolean send(ServerLevel level, ScuttlerGolem golem, BlockPos target) {
		CompoundTag tag;
		try (ProblemReporter.ScopedCollector reporter = new ProblemReporter.ScopedCollector(golem.problemPath(), LOGGER)) {
			TagValueOutput output = TagValueOutput.createWithContext(reporter, golem.registryAccess());
			if (!golem.save(output)) {
				return false;
			}
			tag = output.buildResult();
		}
		long arrival = level.getGameTime() + tripTicks(Math.sqrt(golem.blockPosition().distSqr(target)));
		get(level).add(new Traveller(golem.getUUID(), tag, target.immutable(), arrival, -1L));
		golem.discard();
		return true;
	}

	private void insert(Traveller t) {
		int i = 0;
		while (i < this.travellers.size() && this.travellers.get(i).nextCheck <= t.nextCheck) {
			i++;
		}
		this.travellers.add(i, t);
	}

	private void add(Traveller t) {
		this.insert(t);
		this.setDirty();
	}

	/** Makes this scuttler due now (tests drive the clock with it). */
	public void arriveNow(ServerLevel level, UUID id) {
		Traveller t = this.find(id);
		if (t != null) {
			this.travellers.remove(t);
			t.nextCheck = level.getGameTime();
			this.insert(t);
		}
	}

	/** Makes this scuttler due now, as if it had found nowhere clear to come up for the whole time limit (tests drive the clock with it). */
	public void strandNow(ServerLevel level, UUID id) {
		Traveller t = this.find(id);
		if (t != null) {
			t.stuckSince = level.getGameTime() - WorldTweaksTuning.SCUTTLER_STRANDED_TICKS;
			this.arriveNow(level, id);
		}
	}

	/** Drops every traveller headed inside {@code box} (tests clean up with it). */
	public void forgetIn(net.minecraft.world.level.levelgen.structure.BoundingBox box) {
		for (Traveller t : List.copyOf(this.travellers)) {
			if (box.isInside(t.target)) {
				this.forget(t.id);
			}
		}
	}

	/** Drops a traveller and what it carries (tests clean up with it). */
	public void forget(UUID id) {
		Traveller t = this.find(id);
		if (t != null) {
			this.unpark(t, ChunkPos.pack(t.target));
			this.travellers.remove(t);
			this.setDirty();
		}
	}

	/** Surfaces every scuttler that is due and whose arrival chunk is loaded. */
	public static void tick(ServerLevel level) {
		ScuttlerTransit data = get(level);
		if (data.travellers.isEmpty()) {
			return;
		}
		long now = level.getGameTime();
		while (!data.travellers.isEmpty() && data.travellers.getFirst().nextCheck <= now) {
			Traveller t = data.travellers.removeFirst();
			BlockPos spot = t.target;
			long chunk = ChunkPos.pack(spot);
			data.unpark(t, chunk);
			if (level.isPositionEntityTicking(spot)) {
				if (t.stuckSince < 0) {
					t.stuckSince = now;
				}
				if (surface(level, t, now - t.stuckSince >= WorldTweaksTuning.SCUTTLER_STRANDED_TICKS)) {
					data.setDirty();
					continue;
				}
			}
			t.nextCheck = now + WorldTweaksTuning.SCUTTLER_UNLOADED_RECHECK_TICKS;
			t.parked = true;
			data.waitingChunks.addTo(chunk, 1);
			data.insert(t);
		}
	}

	private void unpark(Traveller t, long chunk) {
		if (t.parked) {
			t.parked = false;
			if (this.waitingChunks.addTo(chunk, -1) <= 1) {
				this.waitingChunks.remove(chunk);
			}
		}
	}

	/** An arrival chunk loaded: its waiting scuttlers try again on the next tick. */
	public static void chunkLoaded(ServerLevel level, long chunk) {
		ScuttlerTransit data = get(level);
		if (!data.waitingChunks.containsKey(chunk)) {
			return;
		}
		long now = level.getGameTime();
		List<Traveller> due = new ArrayList<>();
		for (Traveller t : data.travellers) {
			if (ChunkPos.pack(t.target) == chunk) {
				due.add(t);
			}
		}
		for (Traveller t : due) {
			data.unpark(t, chunk);
			data.travellers.remove(t);
			t.nextCheck = Math.max(t.arrival, now);
			data.insert(t);
		}
	}

	/**
	 * Back up on a clear patch by its destination, or once {@code stranded} beside the dead patch; false (stays under, tried
	 * again shortly) when there is nowhere yet or it can't load.
	 */
	private static boolean surface(ServerLevel level, Traveller t, boolean stranded) {
		Entity entity = EntityType.loadEntityRecursive(t.golem, level, new EntitySpawnRequest(EntitySpawnReason.LOAD, true), e -> e);
		if (!(entity instanceof ScuttlerGolem golem)) {
			LOGGER.error("Scuttler {} in transit could not be loaded; keeping its data", t.id);
			return false;
		}
		BlockPos corner = golem.arrivalPatch(level);
		if (corner != null) {
			golem.snapTo(corner.getX() + 1.0, corner.getY() + 1.0, corner.getZ() + 1.0, golem.getYRot(), golem.getXRot());
		} else if (stranded) {
			BlockPos spot = ScuttlerStations.besideSpot(level, t.target);
			golem.snapTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, golem.getYRot(), golem.getXRot());
		} else {
			return false;
		}
		golem.surfacing(level, corner);
		return level.addFreshEntity(golem);
	}
}
