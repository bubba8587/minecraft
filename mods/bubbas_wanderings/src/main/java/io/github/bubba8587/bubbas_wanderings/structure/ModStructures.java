// dte:B15
package io.github.bubba8587.bubbas_wanderings.structure;

import io.github.bubba8587.bubbas_wanderings.BubbasWanderings;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;

/** The structure kinds of site: wishing wells, flagpoles and look-throughs, and their one piece type. */
public final class ModStructures {
	public static final StructureType<WishingWellStructure> WISHING_WELL = Registry.register(BuiltInRegistries.STRUCTURE_TYPE,
			BubbasWanderings.id("wishing_well"), () -> WishingWellStructure.CODEC);
	public static final StructureType<FlagpoleStructure> FLAGPOLE = Registry.register(BuiltInRegistries.STRUCTURE_TYPE,
			BubbasWanderings.id("flagpole"), () -> FlagpoleStructure.CODEC);
	public static final StructureType<LookThroughStructure> LOOK_THROUGH = Registry.register(BuiltInRegistries.STRUCTURE_TYPE,
			BubbasWanderings.id("look_through"), () -> LookThroughStructure.CODEC);
	public static final StructureType<GlideArchStructure> GLIDE_ARCH = Registry.register(BuiltInRegistries.STRUCTURE_TYPE,
			BubbasWanderings.id("glide_arch"), () -> GlideArchStructure.CODEC);
	public static final StructurePieceType SITE_PIECE = Registry.register(BuiltInRegistries.STRUCTURE_PIECE, BubbasWanderings.id("site_piece"),
			(StructurePieceType.ContextlessType) SitePiece::new);
	public static final StructurePieceType GLIDE_RING_PIECE = Registry.register(BuiltInRegistries.STRUCTURE_PIECE, BubbasWanderings.id("glide_ring_piece"),
			(StructurePieceType.ContextlessType) GlideRingPiece::new);

	/** The structures, by key. */
	public static final ResourceKey<Structure> WISHING_WELL_KEY = ResourceKey.create(Registries.STRUCTURE, BubbasWanderings.id("wishing_well"));
	public static final ResourceKey<Structure> FLAGPOLE_KEY = ResourceKey.create(Registries.STRUCTURE, BubbasWanderings.id("flagpole"));
	public static final ResourceKey<StructureSet> FLAGPOLES_SET = ResourceKey.create(Registries.STRUCTURE_SET, BubbasWanderings.id("flagpoles"));
	public static final ResourceKey<Structure> LOOK_THROUGH_KEY = ResourceKey.create(Registries.STRUCTURE, BubbasWanderings.id("look_through"));
	public static final ResourceKey<Structure> GLIDE_ARCH_KEY = ResourceKey.create(Registries.STRUCTURE, BubbasWanderings.id("glide_arch"));
	/** Biomes a look-through's arch, pumpkin and sightline may cross: open land, shores and water, no forests. */
	public static final TagKey<Biome> LOOK_THROUGH_BIOMES = TagKey.create(Registries.BIOME, BubbasWanderings.id("has_look_through"));

	private ModStructures() {
	}

	public static void initialize() {
	}

	/** The noise terrain a structure plans on, with look-through biomes as the open ones. */
	static Plans.Terrain terrain(Structure.GenerationContext context) {
		var generator = context.chunkGenerator();
		var heights = context.heightAccessor();
		var random = context.randomState();
		return new Plans.Terrain() {
			@Override
			public int surface(int x, int z) {
				return generator.getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, heights, random);
			}

			@Override
			public int floor(int x, int z) {
				return generator.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, heights, random);
			}

			@Override
			public boolean open(int x, int y, int z) {
				return biome(context, x, y, z).is(LOOK_THROUGH_BIOMES);
			}
		};
	}

	static Holder<Biome> biome(Structure.GenerationContext context, int x, int y, int z) {
		return context.biomeResolver().getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(y), QuartPos.fromBlock(z));
	}

	/** Arch and pumpkin stone for the biome: sandstone in deserts and on beaches, red sandstone in badlands, stone elsewhere. */
	static int stone(Holder<Biome> biome) {
		if (biome.is(BiomeTags.IS_BADLANDS)) {
			return SitePiece.RED_SANDSTONE;
		}
		return biome.is(Biomes.DESERT) || biome.is(Biomes.BEACH) ? SitePiece.SANDSTONE : SitePiece.STONE;
	}

}
