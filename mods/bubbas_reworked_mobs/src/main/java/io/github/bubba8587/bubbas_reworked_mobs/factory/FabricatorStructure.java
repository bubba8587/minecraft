// dte:C1,B15,B17,B19
package io.github.bubba8587.bubbas_reworked_mobs.factory;

import java.util.Optional;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.structure.BuiltinStructureSets;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import org.jspecify.annotations.Nullable;

/** Ancient Fabricator structure (specs/mob-factory/real-structures.md). */
public class FabricatorStructure extends Structure {
	public static final MapCodec<FabricatorStructure> CODEC = simpleCodec(FabricatorStructure::new);
	/** Closest allowed ancient city centre (clear of the city's ~116-block pieces). */
	static final int MIN_CITY_DISTANCE = 128;
	/** Farthest ancient city to link with a tunnel (tunnel ends 70 from city -> <= 125 blocks, inside 8-chunk refs). */
	static final int MAX_CITY_DISTANCE = 195;
	/** How far an ancient city's centre piece can sit from its placement chunk's corner (its anchor), with room to spare. */
	private static final int CITY_CENTRE_SLACK = 64;

	public FabricatorStructure(StructureSettings settings) {
		super(settings);
	}

	@Override
	protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
		ChunkPos chunk = context.chunkPos();
		int ox = chunk.getMiddleBlockX();
		int oz = chunk.getMiddleBlockZ();
		Holder<Biome> biome = context.noiseBiomeResolver().getNoiseBiome(QuartPos.fromBlock(ox), QuartPos.fromBlock(-27), QuartPos.fromBlock(oz));
		if (!context.validBiome().test(biome)) {
			return Optional.empty();
		}
		BlockPos origin = new BlockPos(ox, FabricatorSites.DECK_Y, oz);
		@Nullable BlockPos nearbyCity = findNearbyAncientCity(context, origin);
		if (nearbyCity != null && nearbyCity.equals(TOO_CLOSE)) {
			return Optional.empty();
		}
		WorldgenRandom random = context.random();
		long seed = random.nextLong();
		FactoryDesign.Mob mob = FactoryDesign.Mob.values()[random.nextInt(FactoryDesign.Mob.values().length)];
		FabricatorSite site = nearbyCity != null
				? FabricatorSites.forCity(origin, seed, mob, nearbyCity)
				: new FabricatorSite(origin, Rotation.values()[random.nextInt(Rotation.values().length)], seed, mob, null);
		return Optional.of(new GenerationStub(origin, builder -> builder.addPiece(new FabricatorPiece(site))));
	}

	private static final BlockPos TOO_CLOSE = new BlockPos(Integer.MIN_VALUE, 0, Integer.MIN_VALUE);

	/**
	 * Checks surrounding ancient-city placement cells: returns TOO_CLOSE if a city overlaps this spot, the nearest
	 * reachable city centre (128-195 blocks away) for a connecting tunnel, or null to stand alone.
	 */
	private static @Nullable BlockPos findNearbyAncientCity(GenerationContext context, BlockPos origin) {
		var setOpt = context.registryAccess().lookupOrThrow(Registries.STRUCTURE_SET).get(BuiltinStructureSets.ANCIENT_CITIES);
		var cityOpt = context.registryAccess().lookupOrThrow(Registries.STRUCTURE).get(BuiltinStructures.ANCIENT_CITY);
		if (setOpt.isEmpty() || cityOpt.isEmpty() || !(setOpt.get().value().placement() instanceof RandomSpreadStructurePlacement placement)) {
			return null;
		}
		Structure cityStructure = cityOpt.get().value();
		int spacing = placement.spacing();
		int gx0 = Math.floorDiv(context.chunkPos().x(), spacing);
		int gz0 = Math.floorDiv(context.chunkPos().z(), spacing);
		BlockPos best = null;
		double bestDist2 = (double) MAX_CITY_DISTANCE * MAX_CITY_DISTANCE;
		double minDist2 = (double) MIN_CITY_DISTANCE * MIN_CITY_DISTANCE;
		for (int gx = gx0 - 1; gx <= gx0 + 1; gx++) {
			for (int gz = gz0 - 1; gz <= gz0 + 1; gz++) {
				ChunkPos cityChunk = placement.getPotentialStructureChunk(context.seed(), gx * spacing, gz * spacing);
				// the city's own start check (vanilla StructureCheck.canCreateStructure): its centre piece, in its biome
				if (Math.hypot(cityChunk.getMinBlockX() - origin.getX(), cityChunk.getMinBlockZ() - origin.getZ()) > MAX_CITY_DISTANCE + CITY_CENTRE_SLACK) {
					continue;
				}
				Optional<GenerationStub> city = cityStructure.findValidGenerationPoint(new GenerationContext(context.registryAccess(),
						context.chunkGenerator(), context.biomeSource(), context.climateSampler(), context.randomState(),
						context.structureTemplateManager(), context.seed(), cityChunk, context.heightAccessor(), cityStructure.biomes()::contains));
				if (city.isEmpty()) {
					continue;
				}
				int cx = city.get().position().getX();
				int cz = city.get().position().getZ();
				double dx = cx - origin.getX();
				double dz = cz - origin.getZ();
				double d2 = dx * dx + dz * dz;
				if (d2 > bestDist2) {
					continue;
				}
				if (d2 < minDist2) {
					return TOO_CLOSE;
				}
				bestDist2 = d2;
				best = new BlockPos(cx, FabricatorSites.CITY_FLOOR_Y, cz);
			}
		}
		return best;
	}

	@Override
	public StructureType<?> type() {
		return Fabricators.STRUCTURE_TYPE;
	}
}
