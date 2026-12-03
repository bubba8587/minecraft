// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.factory;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.bubba8587.bubbas_reworked_mobs.BubbasReworkedMobs;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BuiltinStructureSets;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import org.jspecify.annotations.Nullable;

/** Where Ancient Fabricators are, from the seed and the ancient-city placement (specs/mob-factory/worldgen.md). */
public final class FabricatorSites {
	/** Horizontal distance from the city's centre: clear of its pieces (they reach 116) with the cavern's radius. */
	public static final int CITY_DISTANCE = 150;
	/** First air above the deck (the city floors are at about -51). */
	public static final int DECK_Y = -50;
	/** The city's floor height, for the tunnel's end. */
	public static final int CITY_FLOOR_Y = -51;
	private static final long SALT = 0x4642_5249_4341_544FL;

	/** A site placed by the op command: saved with the level. */
	private record Saved(BlockPos origin, int turns, long seed, String mob) {
		static final Codec<Saved> CODEC = RecordCodecBuilder.create(i -> i.group(
				BlockPos.CODEC.fieldOf("origin").forGetter(Saved::origin),
				Codec.INT.fieldOf("turns").forGetter(Saved::turns),
				Codec.LONG.fieldOf("seed").forGetter(Saved::seed),
				Codec.STRING.fieldOf("mob").forGetter(Saved::mob)).apply(i, Saved::new));
	}

	/** A site's state: bit flags (see {@link #PREPARED} ...). */
	private record State(BlockPos origin, int flags) {
		static final Codec<State> CODEC = RecordCodecBuilder.create(i -> i.group(
				BlockPos.CODEC.fieldOf("origin").forGetter(State::origin),
				Codec.INT.fieldOf("flags").forGetter(State::flags)).apply(i, State::new));
	}

	public static final AttachmentType<List<Saved>> SAVED = AttachmentRegistry.createPersistent(
			BubbasReworkedMobs.id("fabricator_sites"), Saved.CODEC.listOf());
	public static final AttachmentType<List<State>> STATES = AttachmentRegistry.createPersistent(
			BubbasReworkedMobs.id("fabricator_states"), State.CODEC.listOf());

	/** The first time a player came near: shriekers fixed, pad cleared, jukebox loaded. */
	public static final int PREPARED = 1;
	/** Its Warden has been spawned (again only if Peaceful took it away). */
	public static final int WARDEN_SPAWNED = 2;
	/** The Fabricator Heart went into its floor beacon (Reworked Beacons). */
	public static final int HEART_PLACED = 4;
	/** Its hidden spawner was broken: stopped for good. */
	public static final int BROKEN = 8;

	private static final Map<ServerLevel, List<FabricatorSite>> EXTRA = new WeakHashMap<>();

	private FabricatorSites() {
	}

	/** Natural sites: the overworld with structures on, outside the game test server. */
	public static boolean naturalSites(ServerLevel level) {
		return level.dimension() == Level.OVERWORLD && !(level.getServer() instanceof GameTestServer)
				&& level.getServer().getWorldGenSettings().options().generateStructures();
	}

	/** A site at {@code origin} facing a city centred at {@code city} (world): turned so its tunnel heads there. */
	public static FabricatorSite forCity(BlockPos origin, long seed, FactoryDesign.Mob mob, BlockPos city) {
		int vx = city.getX() - origin.getX();
		int vz = city.getZ() - origin.getZ();
		Rotation best = Rotation.NONE;
		double bestDot = -Double.MAX_VALUE;
		for (Rotation r : Rotation.values()) {
			BlockPos front = new BlockPos(0, 0, 1).rotate(r);
			double dot = front.getX() * (double) vx + front.getZ() * (double) vz;
			if (dot > bestDot) {
				bestDot = dot;
				best = r;
			}
		}
		Rotation inverse = switch (best) {
			case CLOCKWISE_90 -> Rotation.COUNTERCLOCKWISE_90;
			case COUNTERCLOCKWISE_90 -> Rotation.CLOCKWISE_90;
			default -> best;
		};
		BlockPos local = new BlockPos(vx, city.getY() - origin.getY(), vz).rotate(inverse);
		return new FabricatorSite(origin, best, seed, mob, local);
	}

	/** Every known site (loaded natural structure starts and hand-placed) whose origin is within {@code radius}. */
	public static List<FabricatorSite> near(ServerLevel level, BlockPos pos, int radius) {
		return near(level, pos, radius, false);
	}

	/** Every known site within {@code radius}; with {@code load} true, generates STRUCTURE_STARTS on placement cells. */
	public static List<FabricatorSite> near(ServerLevel level, BlockPos pos, int radius, boolean load) {
		List<FabricatorSite> found = new ArrayList<>();
		double r2 = (double) radius * radius;
		for (FabricatorSite site : extra(level)) {
			if (horizontalDistSqr(site.origin(), pos) <= r2) {
				found.add(site);
			}
		}
		if (naturalSites(level)) {
			var registries = level.registryAccess();
			var structure = registries.lookupOrThrow(Registries.STRUCTURE).getValue(Fabricators.STRUCTURE_KEY);
			var set = registries.lookupOrThrow(Registries.STRUCTURE_SET).getValue(Fabricators.STRUCTURE_SET);
			if (structure != null && set != null && set.placement() instanceof RandomSpreadStructurePlacement placement) {
				int cell = placement.spacing() * 16;
				int rings = radius / cell + 1;
				int gx0 = Math.floorDiv(pos.getX() >> 4, placement.spacing());
				int gz0 = Math.floorDiv(pos.getZ() >> 4, placement.spacing());
				for (int gx = gx0 - rings; gx <= gx0 + rings; gx++) {
					for (int gz = gz0 - rings; gz <= gz0 + rings; gz++) {
						ChunkPos chunk = placement.getPotentialStructureChunk(level.getSeed(), gx * placement.spacing(), gz * placement.spacing());
						double cdx = chunk.getMiddleBlockX() - pos.getX();
						double cdz = chunk.getMiddleBlockZ() - pos.getZ();
						if (cdx * cdx + cdz * cdz > r2) {
							continue;
						}
						var access = level.getChunk(chunk.x(), chunk.z(), net.minecraft.world.level.chunk.status.ChunkStatus.STRUCTURE_STARTS, load);
						var start = access == null ? null : access.getStartForStructure(structure);
						if (start != null && start.isValid() && !start.getPieces().isEmpty()
								&& start.getPieces().getFirst() instanceof FabricatorPiece piece) {
							FabricatorSite site = piece.site();
							if (horizontalDistSqr(site.origin(), pos) <= r2) {
								found.add(site);
							}
						}
					}
				}
			}
		}
		return found;
	}

	public static @Nullable FabricatorSite nearest(ServerLevel level, BlockPos pos, int radius) {
		return nearest(level, pos, radius, false);
	}

	public static @Nullable FabricatorSite nearest(ServerLevel level, BlockPos pos, int radius, boolean load) {
		FabricatorSite best = null;
		for (FabricatorSite site : near(level, pos, radius, load)) {
			if (best == null || horizontalDistSqr(site.origin(), pos) < horizontalDistSqr(best.origin(), pos)) {
				best = site;
			}
		}
		return best;
	}

	/** Adds a site by hand (tests): forgotten when the server stops. */
	public static FabricatorSite addSite(ServerLevel level, FabricatorSite site) {
		extra(level).add(site);
		return site;
	}

	/** Adds a site by hand and saves it with the level (the op command). */
	public static FabricatorSite addSavedSite(ServerLevel level, FabricatorSite site) {
		addSite(level, site);
		List<Saved> saved = new ArrayList<>(level.getAttachedOrElse(SAVED, List.of()));
		saved.add(new Saved(site.origin(), site.rotation().ordinal(), site.seed(), site.mob().id()));
		level.setAttached(SAVED, List.copyOf(saved));
		return site;
	}

	public static void removeSite(ServerLevel level, FabricatorSite site) {
		extra(level).remove(site);
	}

	private static List<FabricatorSite> extra(ServerLevel level) {
		synchronized (EXTRA) {
			return EXTRA.computeIfAbsent(level, l -> {
				List<FabricatorSite> sites = new CopyOnWriteArrayList<>();
				for (Saved s : l.getAttachedOrElse(SAVED, List.of())) {
					sites.add(new FabricatorSite(s.origin(), Rotation.values()[Math.floorMod(s.turns(), 4)], s.seed(), FactoryDesign.Mob.byId(s.mob()), null));
				}
				return sites;
			});
		}
	}

	// ---- State ----

	public static boolean has(ServerLevel level, FabricatorSite site, int flag) {
		for (State s : level.getAttachedOrElse(STATES, List.of())) {
			if (s.origin().equals(site.origin())) {
				return (s.flags() & flag) != 0;
			}
		}
		return false;
	}

	public static void set(ServerLevel level, FabricatorSite site, int flag) {
		List<State> states = new ArrayList<>(level.getAttachedOrElse(STATES, List.of()));
		int flags = flag;
		for (int i = 0; i < states.size(); i++) {
			if (states.get(i).origin().equals(site.origin())) {
				flags |= states.get(i).flags();
				states.remove(i);
				break;
			}
		}
		states.add(new State(site.origin(), flags));
		level.setAttached(STATES, List.copyOf(states));
	}

	public static void clear(ServerLevel level, BlockPos origin, int flag) {
		List<State> states = new ArrayList<>(level.getAttachedOrElse(STATES, List.of()));
		for (int i = 0; i < states.size(); i++) {
			State s = states.get(i);
			if (s.origin().equals(origin) && (s.flags() & flag) != 0) {
				states.set(i, new State(origin, s.flags() & ~flag));
				level.setAttached(STATES, List.copyOf(states));
				return;
			}
		}
	}

	private static double horizontalDistSqr(BlockPos a, BlockPos b) {
		double dx = a.getX() - b.getX();
		double dz = a.getZ() - b.getZ();
		return dx * dx + dz * dz;
	}
}
