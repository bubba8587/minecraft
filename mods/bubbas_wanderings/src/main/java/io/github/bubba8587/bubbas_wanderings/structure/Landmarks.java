// dte:B15
package io.github.bubba8587.bubbas_wanderings.structure;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;

import io.github.bubba8587.bubbas_wanderings.BubbasWanderings;
import io.github.bubba8587.bubbas_wanderings.WanderingsTuning;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import org.jspecify.annotations.Nullable;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLevelEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;

/** Spacing between Wander structures, and between them and small sites (specs/wanderings/sites.md, "Spacing"). */
public final class Landmarks {
	/** The structures, ranked: where two of different kinds would crowd each other, the earlier one is built. */
	public enum Kind {
		GLIDE_ARCH("glide_arch", "glide_arches"),
		FLAGPOLE("flagpole", "flagpoles"),
		LOOK_THROUGH("look_through", "look_throughs"),
		WISHING_WELL("wishing_well", "wishing_wells");

		final ResourceKey<Structure> structure;
		final ResourceKey<StructureSet> set;

		Kind(String structure, String set) {
			this.structure = ResourceKey.create(Registries.STRUCTURE, BubbasWanderings.id(structure));
			this.set = ResourceKey.create(Registries.STRUCTURE_SET, BubbasWanderings.id(set));
		}
	}

	/** A Wander structure's own plan, before any spacing. */
	public interface Planned {
		Optional<Structure.GenerationStub> plan(Structure.GenerationContext context);
	}

	/** How far a start has been checked: its plan kept clear of earlier kinds only, or every rule (what vanilla builds). */
	private enum Stage {
		APART_FROM_OTHER_KINDS, BUILT
	}

	private record Key(long seed, Kind kind, long chunk, Stage stage) {
	}

	/** What one level's structure generation shares with every start it plans. */
	private record World(net.minecraft.core.HolderGetter.Provider registries, ChunkGenerator generator, BiomeSource biomes, Climate.Sampler climate, RandomState random,
			StructureTemplateManager templates, long seed, LevelHeightAccessor heights, @Nullable ChunkGeneratorStructureState state) {
		static World of(Structure.GenerationContext context) {
			return new World(context.registryAccess(), context.chunkGenerator(), context.biomeSource(), context.climateSampler(), context.randomState(),
					context.structureTemplateManager(), context.seed(), context.heightAccessor(), STATES.get(context.chunkGenerator()));
		}
	}

	private static final Map<Key, List<BoundingBox>> CHECKED = new ConcurrentHashMap<>();
	private static final int CACHE_LIMIT = 50_000;
	/** Each loaded level's structure placement state, for vanilla's own placement check (exclusion zones). */
	private static final Map<ChunkGenerator, ChunkGeneratorStructureState> STATES = Collections.synchronizedMap(new WeakHashMap<>());

	private Landmarks() {
	}

	public static void initialize() {
		ServerLevelEvents.LOAD.register((server, level) -> STATES.put(level.getChunkSource().getGenerator(), level.getChunkSource().getGeneratorState()));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> forget());
	}

	/** Drops every cached plan: the next world may share the seed but not the generator, biomes or datapacks. */
	public static void forget() {
		CHECKED.clear();
		STATES.clear();
	}

	/**
	 * The plan, or none if it would come within LANDMARK_SPACING of a built earlier-ranked kind, or of a same-kind start earlier in
	 * chunk order that is kept clear of the earlier kinds.
	 */
	public static Optional<Structure.GenerationStub> spaced(Structure.GenerationContext context, Kind self, Optional<Structure.GenerationStub> stub) {
		if (stub.isEmpty()) {
			return stub;
		}
		World world = World.of(context);
		List<BoundingBox> mine = boxes(stub.get());
		if (crowdedByEarlierKinds(world, self, mine)) {
			Refusals.no("spacing: an earlier kind of Wander structure is near");
			return Optional.empty();
		}
		if (near(world, self, mine, WanderingsTuning.LANDMARK_SPACING, Stage.APART_FROM_OTHER_KINDS, context.chunkPos())) {
			Refusals.no("spacing: another Wander structure within " + WanderingsTuning.LANDMARK_SPACING);
			return Optional.empty();
		}
		return stub;
	}

	/** Whether any Wander structure is built within SITE_LANDMARK_MARGIN of this chunk (surface and shallow cave sites). */
	public static boolean nearChunk(WorldGenLevel level, int chunkX, int chunkZ) {
		var server = level.getLevel();
		ChunkGenerator generator = server.getChunkSource().getGenerator();
		RandomState random = server.getChunkSource().randomState();
		World world = new World(level.registryAccess(), generator, generator.getBiomeSource(),
				random.createClimateSampler(SamplerContext.builder().enableCaches().build()), random, server.getStructureTemplateManager(),
				level.getSeed(), level, server.getChunkSource().getGeneratorState());
		int x = chunkX << 4;
		int z = chunkZ << 4;
		List<BoundingBox> mine = List.of(new BoundingBox(x, level.getMinY(), z, x + 15, level.getMaxY(), z + 15));
		for (Kind kind : Kind.values()) {
			if (near(world, kind, mine, WanderingsTuning.SITE_LANDMARK_MARGIN, Stage.BUILT, null)) {
				return true;
			}
		}
		return false;
	}

	private static boolean crowdedByEarlierKinds(World world, Kind self, List<BoundingBox> mine) {
		for (Kind other : Kind.values()) {
			if (other.ordinal() >= self.ordinal()) {
				return false;
			}
			if (near(world, other, mine, WanderingsTuning.LANDMARK_SPACING, Stage.BUILT, null)) {
				return true;
			}
		}
		return false;
	}

	/**
	 * Whether a start of this kind, checked to {@code stage}, has a piece within {@code margin} blocks (horizontally) of any of these
	 * boxes; with {@code before}, only starts earlier than that chunk in chunk order count.
	 */
	private static boolean near(World world, Kind kind, List<BoundingBox> mine, int margin, Stage stage, @Nullable ChunkPos before) {
		StructureSet set = world.registries().get(kind.set).map(net.minecraft.core.Holder::value).orElse(null);
		if (set == null || !(set.placement() instanceof RandomSpreadStructurePlacement spread)) {
			return false;
		}
		int reach = (margin >> 4) + 1 + WanderingsTuning.LANDMARK_PIECE_REACH;
		int minX = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
		for (BoundingBox b : mine) {
			minX = Math.min(minX, b.minX() >> 4);
			minZ = Math.min(minZ, b.minZ() >> 4);
			maxX = Math.max(maxX, b.maxX() >> 4);
			maxZ = Math.max(maxZ, b.maxZ() >> 4);
		}
		int s = spread.spacing();
		Set<ChunkPos> starts = new HashSet<>();
		for (int gx = Math.floorDiv(minX - reach, s); gx <= Math.floorDiv(maxX + reach, s); gx++) {
			for (int gz = Math.floorDiv(minZ - reach, s); gz <= Math.floorDiv(maxZ + reach, s); gz++) {
				ChunkPos start = spread.getPotentialStructureChunk(world.seed(), gx * s, gz * s);
				if (start.x() >= minX - reach && start.x() <= maxX + reach && start.z() >= minZ - reach && start.z() <= maxZ + reach
						&& (before == null || earlier(start, before))) {
					starts.add(start);
				}
			}
		}
		for (ChunkPos start : starts) {
			for (BoundingBox theirs : checked(world, kind, spread, start, stage)) {
				for (BoundingBox b : mine) {
					if (apart(theirs, b) < margin) {
						return true;
					}
				}
			}
		}
		return false;
	}

	/** Chunk order for same-kind spacing: by x, then z. */
	static boolean earlier(ChunkPos a, ChunkPos b) {
		return a.x() < b.x() || a.x() == b.x() && a.z() < b.z();
	}

	/** The pieces this kind plans at this start chunk, checked to this stage, as vanilla places and plans it. */
	private static List<BoundingBox> checked(World world, Kind kind, RandomSpreadStructurePlacement spread, ChunkPos start, Stage stage) {
		Key key = new Key(world.seed(), kind, start.pack(), stage);
		List<BoundingBox> known = CHECKED.get(key);
		if (known != null) {
			return known;
		}
		List<BoundingBox> boxes = List.of();
		Structure structure = world.registries().get(kind.structure).map(net.minecraft.core.Holder::value).orElse(null);
		if (structure != null && (world.state() == null || spread.isStructureChunk(world.state(), start.x(), start.z()))) {
			Structure.GenerationContext context = new Structure.GenerationContext(world.registries(), world.generator(), world.biomes(),
					world.climate(), world.random(), world.templates(), world.seed(), start, world.heights(), structure.biomes()::contains);
			if (stage == Stage.BUILT) {
				boxes = structure.findValidGenerationPoint(context).map(Landmarks::boxes).orElse(List.of());
			} else if (structure instanceof Planned planned) {
				boxes = planned.plan(context).filter(context::isValidBiome).map(Landmarks::boxes).orElse(List.of());
				if (!boxes.isEmpty() && crowdedByEarlierKinds(world, kind, boxes)) {
					boxes = List.of();
				}
			}
		}
		if (CHECKED.size() > CACHE_LIMIT) {
			CHECKED.clear();
		}
		CHECKED.put(key, boxes);
		return boxes;
	}

	private static List<BoundingBox> boxes(Structure.GenerationStub stub) {
		List<BoundingBox> out = new ArrayList<>();
		for (StructurePiece piece : stub.getPiecesBuilder().build().pieces()) {
			out.add(piece.getBoundingBox());
		}
		return out;
	}

	/** Horizontal gap between two boxes in blocks (0 if they overlap). */
	public static double apart(BoundingBox a, BoundingBox b) {
		int dx = Math.max(0, Math.max(a.minX() - b.maxX(), b.minX() - a.maxX()));
		int dz = Math.max(0, Math.max(a.minZ() - b.maxZ(), b.minZ() - a.maxZ()));
		return Math.sqrt((double) dx * dx + (double) dz * dz);
	}
}
