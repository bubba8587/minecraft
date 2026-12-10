// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.spider;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.WeakHashMap;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.bubba8587.bubbas_reworked_mobs.BubbasReworkedMobs;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import io.github.bubba8587.bubbas_reworked_mobs.world.Absence;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Giant spider territories (specs/spiders/territories.md "Territories"): a 2x2 chunk square per giant, keyed by the giant's UUID,
 * saved with the level (a Fabric data attachment). Lookups are by chunk.
 */
public final class SpiderTerritories {
	/** One of a territory's webs: the entity and its hub (for the chunk it sits in). */
	public record WebSpot(UUID id, BlockPos hub) {
		static final Codec<WebSpot> CODEC = RecordCodecBuilder.create(i -> i.group(
				UUIDUtil.CODEC.fieldOf("id").forGetter(WebSpot::id),
				BlockPos.CODEC.fieldOf("hub").forGetter(WebSpot::hub)).apply(i, WebSpot::new));
	}

	/** A claimed 2x2 chunk square; {@link #webs} holds the home web first, then the subsidiary webs. */
	public static final class Territory {
		static final Codec<Territory> CODEC = RecordCodecBuilder.create(i -> i.group(
				UUIDUtil.CODEC.fieldOf("owner").forGetter(t -> t.owner),
				Codec.INT.fieldOf("min_x").forGetter(t -> t.minX),
				Codec.INT.fieldOf("min_z").forGetter(t -> t.minZ),
				Codec.INT.optionalFieldOf("span", 2).forGetter(t -> t.span),
				WebSpot.CODEC.listOf().fieldOf("webs").forGetter(t -> List.copyOf(t.webs)),
				Codec.LONG.optionalFieldOf("last_seen").forGetter(t -> t.lastSeen)).apply(i, Territory::new));

		public final UUID owner;
		/** Chunk coordinates of the square's lowest corner chunk. */
		public final int minX;
		public final int minZ;
		/** The square's width in chunks: 2 for a nest's giant, 3 round a lair. */
		public final int span;
		final List<WebSpot> webs;
		int missingTicks;
		/** The chunk its giant was last seen in (packed), if it has been seen. */
		Optional<Long> lastSeen;

		Territory(UUID owner, int minX, int minZ, int span, List<WebSpot> webs, Optional<Long> lastSeen) {
			this.owner = owner;
			this.minX = minX;
			this.minZ = minZ;
			this.span = span;
			this.webs = new ArrayList<>(webs);
			this.lastSeen = lastSeen;
		}

		public List<WebSpot> webs() {
			return List.copyOf(webs);
		}

		public boolean contains(BlockPos pos) {
			int cx = pos.getX() >> 4;
			int cz = pos.getZ() >> 4;
			return cx >= minX && cx < minX + span && cz >= minZ && cz < minZ + span;
		}

		/** The square's block box from {@code minY} to {@code maxY}. */
		public AABB box(double minY, double maxY) {
			return new AABB(minX << 4, minY, minZ << 4, (minX + span) << 4, maxY, (minZ + span) << 4);
		}

		long[] chunks() {
			long[] out = new long[span * span];
			for (int i = 0; i < out.length; i++) {
				out[i] = ChunkPos.pack(minX + i % span, minZ + i / span);
			}
			return out;
		}
	}

	public static final AttachmentType<List<Territory>> SAVED = AttachmentRegistry.createPersistent(BubbasReworkedMobs.id("spider_territories"),
			Territory.CODEC.listOf());

	private static final class Claims {
		final Map<UUID, Territory> byOwner = new LinkedHashMap<>();
		final Long2ObjectMap<Territory> byChunk = new Long2ObjectOpenHashMap<>();

		void put(Territory t) {
			byOwner.put(t.owner, t);
			for (long c : t.chunks()) {
				byChunk.put(c, t);
			}
		}

		void remove(Territory t) {
			byOwner.remove(t.owner);
			for (long c : t.chunks()) {
				if (byChunk.get(c) == t) {
					byChunk.remove(c);
				}
			}
		}
	}

	private static final Map<ServerLevel, Claims> LEVELS = new WeakHashMap<>();

	private SpiderTerritories() {
	}

	private static Claims claims(ServerLevel level) {
		return LEVELS.computeIfAbsent(level, l -> {
			Claims claims = new Claims();
			List<Territory> saved = l.getAttached(SAVED);
			if (saved != null) {
				for (Territory t : saved) {
					claims.put(new Territory(t.owner, t.minX, t.minZ, t.span, t.webs, t.lastSeen));
				}
			}
			return claims;
		});
	}

	/** Drops the in-memory claims so the next lookup reads them back from the saved attachment (tests: a reload). */
	public static void reloadFromSaved(ServerLevel level) {
		LEVELS.remove(level);
	}

	private static void save(ServerLevel level) {
		level.setAttached(SAVED, List.copyOf(claims(level).byOwner.values()));
	}

	public static List<Territory> all(ServerLevel level) {
		return List.copyOf(claims(level).byOwner.values());
	}

	public static @Nullable Territory of(ServerLevel level, UUID owner) {
		return claims(level).byOwner.get(owner);
	}

	public static @Nullable Territory at(ServerLevel level, BlockPos pos) {
		return claims(level).byChunk.get(ChunkPos.pack(pos));
	}

	/** Whether the giant {@code owner} may spin a web with its hub at {@code hub}: inside its own territory, or unclaimed land if it has none. */
	public static boolean mayWeb(ServerLevel level, UUID owner, Vec3 hub) {
		Territory here = at(level, BlockPos.containing(hub));
		Territory mine = of(level, owner);
		return mine != null ? here == mine : here == null;
	}

	/**
	 * Claims a 2x2-chunk territory holding {@code home} for {@code owner}, or null if every choice overlaps a claim.
	 */
	public static @Nullable Territory claim(ServerLevel level, UUID owner, SpunWeb home) {
		Claims claims = claims(level);
		Territory had = claims.byOwner.get(owner);
		if (had != null) {
			return had;
		}
		BlockPos hub = BlockPos.containing(home.position());
		int cx = hub.getX() >> 4;
		int cz = hub.getZ() >> 4;
		int px = (hub.getX() & 15) < 8 ? cx - 1 : cx;
		int pz = (hub.getZ() & 15) < 8 ? cz - 1 : cz;
		int ox = px == cx ? cx - 1 : cx;
		int oz = pz == cz ? cz - 1 : cz;
		int[][] squares = {{px, pz}, {ox, pz}, {px, oz}, {ox, oz}};
		for (int[] sq : squares) {
			Territory t = new Territory(owner, sq[0], sq[1], 2, List.of(new WebSpot(home.getUUID(), hub)), Optional.of(ChunkPos.pack(hub)));
			boolean free = true;
			for (long c : t.chunks()) {
				Territory other = claims.byChunk.get(c);
				if (other != null && !other.owner.equals(owner)) {
					free = false;
					break;
				}
			}
			if (free) {
				claims.put(t);
				save(level);
				return t;
			}
		}
		return null;
	}

	/** Claims the given 2x2-chunk square for {@code owner} with {@code webs} (home first), over any claim there (a lair's giant). */
	public static Territory claimSquare(ServerLevel level, UUID owner, int minX, int minZ, int span, List<WebSpot> webs) {
		Claims claims = claims(level);
		Territory had = claims.byOwner.get(owner);
		if (had != null) {
			claims.remove(had);
		}
		Territory t = new Territory(owner, minX, minZ, span, webs, Optional.empty());
		for (long c : t.chunks()) {
			Territory other = claims.byChunk.get(c);
			if (other != null) {
				claims.remove(other);
			}
		}
		claims.put(t);
		save(level);
		return t;
	}

	public static void addWeb(ServerLevel level, Territory t, SpunWeb web) {
		t.webs.add(new WebSpot(web.getUUID(), BlockPos.containing(web.position())));
		save(level);
	}

	/**
	 * Forgets webs that are gone (only where their chunk's entities are loaded: an unloaded web still counts) and
	 * returns the loaded live ones, home first.
	 */
	public static List<SpunWeb> liveWebs(ServerLevel level, Territory t) {
		List<SpunWeb> out = new ArrayList<>();
		boolean changed = t.webs.removeIf(spot -> {
			if (!level.areEntitiesLoaded(ChunkPos.pack(spot.hub()))) {
				return false;
			}
			if (level.getEntity(spot.id()) instanceof SpunWeb web && !web.isRemoved()) {
				out.add(web);
				return false;
			}
			return true;
		});
		if (changed) {
			save(level);
		}
		return out;
	}

	/** Its home web if loaded and standing, else null. */
	public static @Nullable SpunWeb home(ServerLevel level, Territory t) {
		List<SpunWeb> live = liveWebs(level, t);
		return !live.isEmpty() && !t.webs.isEmpty() && live.getFirst().getUUID().equals(t.webs.getFirst().id()) ? live.getFirst() : null;
	}

	/** Its subsidiary webs that are loaded and standing (all but the home web). */
	public static List<SpunWeb> subsidiaryWebs(ServerLevel level, Territory t) {
		List<SpunWeb> live = liveWebs(level, t);
		if (t.webs.isEmpty()) {
			return live;
		}
		UUID home = t.webs.getFirst().id();
		return live.stream().filter(w -> !w.getUUID().equals(home)).toList();
	}

	public static void release(ServerLevel level, UUID owner) {
		Claims claims = claims(level);
		Territory t = claims.byOwner.get(owner);
		if (t != null) {
			claims.remove(t);
			save(level);
		}
	}

	/** A giant unloaded with its chunk: where it went is remembered, so it isn't counted missing from where it was. */
	public static void unloaded(ServerLevel level, Entity giant) {
		Territory t = claims(level).byOwner.get(giant.getUUID());
		if (t != null) {
			seenIn(t, giant.chunkPosition());
			save(level);
		}
	}

	/** Releases territories whose giant has been known gone for {@link SpiderTuning#TERRITORY_STALE_TICKS}. */
	public static void tick(ServerLevel level) {
		if (level.getGameTime() % SpiderTuning.TERRITORY_CHECK_TICKS != 0) {
			return;
		}
		Claims claims = claims(level);
		if (claims.byOwner.isEmpty()) {
			return;
		}
		List<Territory> stale = new ArrayList<>();
		boolean seen = false;
		for (Territory t : claims.byOwner.values()) {
			Optional<Long> was = t.lastSeen;
			if (!ownerGone(level, t)) {
				t.missingTicks = 0;
				seen |= !t.lastSeen.equals(was);
			} else if ((t.missingTicks += SpiderTuning.TERRITORY_CHECK_TICKS) >= SpiderTuning.TERRITORY_STALE_TICKS) {
				stale.add(t);
			}
		}
		stale.forEach(claims::remove);
		if (seen || !stale.isEmpty()) {
			save(level);
		}
	}

	/**
	 * Whether its giant is known gone: not loaded where every chunk round its last-seen spot has its entities loaded.
	 */
	public static boolean ownerGone(ServerLevel level, Territory t) {
		if (level.getEntity(t.owner) instanceof GiantSpider giant && giant.isAlive()) {
			t.lastSeen = Optional.of(giant.chunkPosition().pack());
			return false;
		}
		if (t.lastSeen.isPresent()) {
			return Absence.aroundLoaded(level, ChunkPos.unpack(t.lastSeen.get()));
		}
		for (long c : t.chunks()) {
			if (!level.areEntitiesLoaded(c)) {
				return false;
			}
		}
		return true;
	}

	/** Tests: the chunk its giant was last seen in. */
	public static Optional<Long> lastSeen(Territory t) {
		return t.lastSeen;
	}

	/** Tests: where its giant was last seen. */
	public static void seenIn(Territory t, ChunkPos chunk) {
		t.lastSeen = Optional.of(chunk.pack());
	}
}
