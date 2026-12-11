// dte:C1,B15,B17,B21
package io.github.bubba8587.bubbas_reworked_mobs.camp;

import java.util.List;

import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BannerPattern;
import net.minecraft.world.level.block.entity.BannerPatterns;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/** The kinds of monster camp, each with its mob, banner and materials (specs/monster-camps/camp-basics.md). */
public enum CampKind {
	SKELETON(EntityTypes.SKELETON, DyeColor.BLACK, List.of(new Layer(BannerPatterns.SKULL, DyeColor.WHITE), new Layer(BannerPatterns.STRIPE_BOTTOM,
			DyeColor.WHITE))),
	ZOMBIE(EntityTypes.ZOMBIE, DyeColor.GREEN, List.of(new Layer(BannerPatterns.SKULL, DyeColor.BLACK), new Layer(BannerPatterns.TRIANGLES_BOTTOM,
			DyeColor.BLACK))),
	HUSK(EntityTypes.HUSK, DyeColor.BROWN, List.of(new Layer(BannerPatterns.SKULL, DyeColor.YELLOW), new Layer(BannerPatterns.TRIANGLES_BOTTOM,
			DyeColor.YELLOW))),
	STRAY(EntityTypes.STRAY, DyeColor.LIGHT_BLUE, List.of(new Layer(BannerPatterns.SKULL, DyeColor.WHITE), new Layer(BannerPatterns.TRIANGLES_TOP,
			DyeColor.WHITE))),
	BOGGED(EntityTypes.BOGGED, DyeColor.GRAY, List.of(new Layer(BannerPatterns.GRADIENT_UP, DyeColor.GREEN), new Layer(BannerPatterns.SKULL,
			DyeColor.LIME))),
	PIGLIN(EntityTypes.PIGLIN, DyeColor.BLACK, List.of(new Layer(BannerPatterns.PIGLIN, DyeColor.YELLOW), new Layer(BannerPatterns.TRIANGLES_BOTTOM,
			DyeColor.ORANGE))),
	FROSTBITE(EntityTypes.FROSTBITE, DyeColor.CYAN, List.of(new Layer(BannerPatterns.SKULL, DyeColor.WHITE), new Layer(BannerPatterns.TRIANGLES_BOTTOM,
			DyeColor.LIGHT_BLUE)));

	/** One layer of a camp banner: a vanilla pattern in a colour. */
	public record Layer(ResourceKey<BannerPattern> pattern, DyeColor color) {
	}

	private final EntityType<? extends Mob> mob;
	private final DyeColor bannerBase;
	private final List<Layer> bannerLayers;

	CampKind(EntityType<? extends Mob> mob, DyeColor bannerBase, List<Layer> bannerLayers) {
		this.mob = mob;
		this.bannerBase = bannerBase;
		this.bannerLayers = bannerLayers;
	}

	public EntityType<? extends Mob> mob() {
		return mob;
	}

	public DyeColor bannerBase() {
		return bannerBase;
	}

	public List<Layer> bannerLayers() {
		return bannerLayers;
	}

	public String id() {
		return name().toLowerCase(java.util.Locale.ROOT);
	}

	/** Whether its mobs shoot (archers on the towers, a bow for the leader). */
	public boolean archers() {
		return this != ZOMBIE && this != HUSK && this != FROSTBITE;
	}

	/** Whether its towers are manned: archers, or Frostbites throwing Ice Balls. */
	public boolean lookouts() {
		return this.archers() || this == FROSTBITE;
	}

	/** Whether its tower lookouts shoot: their towers have corner posts but no rails, which would catch the shots. */
	public boolean shootsFromTowers() {
		return this.lookouts() && !this.nether();
	}

	/** Whether its mobs burn by day (patrols only at night). */
	public boolean burns() {
		return this != HUSK && this != PIGLIN;
	}

	/** Its patrols' mount, or null (bogged and piglins go on foot). */
	public @Nullable EntityType<? extends Mob> mount() {
		return switch (this) {
			case ZOMBIE, FROSTBITE -> EntityTypes.ZOMBIE_HORSE;
			case SKELETON, STRAY -> EntityTypes.SKELETON_HORSE;
			case HUSK -> EntityTypes.CAMEL_HUSK;
			default -> null;
		};
	}

	/** The Nether outpost kind. */
	public boolean nether() {
		return this == PIGLIN;
	}

	/** The camp kind for a biome: husks in deserts and badlands, strays or frostbites in snow, bogged in swamps, else skeletons or zombies. */
	public static CampKind forBiome(Holder<Biome> biome, RandomSource random) {
		boolean skeletons = random.nextBoolean(); // rolled always, so the stream doesn't depend on the biome
		if (biome.is(Biomes.DESERT) || biome.is(BiomeTags.IS_BADLANDS)) {
			return HUSK;
		}
		if (biome.is(Biomes.SWAMP) || biome.is(Biomes.MANGROVE_SWAMP)) {
			return BOGGED;
		}
		if (biome.value().getBaseTemperature() < 0.15F) {
			return skeletons ? STRAY : FROSTBITE;
		}
		return skeletons ? SKELETON : ZOMBIE;
	}

	// --- materials --------------------------------------------------------------------------------

	/** Tower posts and seats. */
	public BlockState log() {
		return switch (this) {
			case SKELETON, STRAY, FROSTBITE -> Blocks.SPRUCE_LOG.defaultBlockState();
			case ZOMBIE -> Blocks.DARK_OAK_LOG.defaultBlockState();
			case HUSK -> Blocks.STRIPPED_ACACIA_LOG.defaultBlockState();
			case BOGGED -> Blocks.MANGROVE_LOG.defaultBlockState();
			case PIGLIN -> Blocks.CRIMSON_STEM.defaultBlockState();
		};
	}

	public BlockState planks() {
		return switch (this) {
			case SKELETON, STRAY, FROSTBITE -> Blocks.SPRUCE_PLANKS.defaultBlockState();
			case ZOMBIE -> Blocks.DARK_OAK_PLANKS.defaultBlockState();
			case HUSK -> Blocks.ACACIA_PLANKS.defaultBlockState();
			case BOGGED -> Blocks.MANGROVE_PLANKS.defaultBlockState();
			case PIGLIN -> Blocks.CRIMSON_PLANKS.defaultBlockState();
		};
	}

	public BlockState slab() {
		return switch (this) {
			case SKELETON, STRAY, FROSTBITE -> Blocks.SPRUCE_SLAB.defaultBlockState();
			case ZOMBIE -> Blocks.DARK_OAK_SLAB.defaultBlockState();
			case HUSK -> Blocks.ACACIA_SLAB.defaultBlockState();
			case BOGGED -> Blocks.MANGROVE_SLAB.defaultBlockState();
			case PIGLIN -> Blocks.POLISHED_BLACKSTONE_BRICK_SLAB.defaultBlockState();
		};
	}

	public BlockState fence() {
		return switch (this) {
			case SKELETON, STRAY, FROSTBITE -> Blocks.SPRUCE_FENCE.defaultBlockState();
			case ZOMBIE -> Blocks.DARK_OAK_FENCE.defaultBlockState();
			case HUSK -> Blocks.ACACIA_FENCE.defaultBlockState();
			case BOGGED -> Blocks.MANGROVE_FENCE.defaultBlockState();
			case PIGLIN -> Blocks.NETHER_BRICK_FENCE.defaultBlockState();
		};
	}

	/** The stable's gate. */
	public BlockState fenceGate() {
		return switch (this) {
			case SKELETON, STRAY, FROSTBITE -> Blocks.SPRUCE_FENCE_GATE.defaultBlockState();
			case ZOMBIE -> Blocks.DARK_OAK_FENCE_GATE.defaultBlockState();
			case HUSK -> Blocks.ACACIA_FENCE_GATE.defaultBlockState();
			case BOGGED -> Blocks.MANGROVE_FENCE_GATE.defaultBlockState();
			case PIGLIN -> Blocks.CRIMSON_FENCE_GATE.defaultBlockState();
		};
	}

	/** The undead mount kept in a camp's stable: zombie horses, camel husks, else skeleton horses (none for piglins). */
	public EntityType<? extends Mob> undeadMount() {
		return switch (this) {
			case ZOMBIE, FROSTBITE -> EntityTypes.ZOMBIE_HORSE;
			case HUSK -> EntityTypes.CAMEL_HUSK;
			case SKELETON, STRAY, BOGGED, PIGLIN -> EntityTypes.SKELETON_HORSE;
		};
	}

	/** Wooden stairs of ramps and the winding tower. */
	public BlockState woodStairs() {
		return switch (this) {
			case SKELETON, STRAY, FROSTBITE -> Blocks.SPRUCE_STAIRS.defaultBlockState();
			case ZOMBIE -> Blocks.DARK_OAK_STAIRS.defaultBlockState();
			case HUSK -> Blocks.ACACIA_STAIRS.defaultBlockState();
			case BOGGED -> Blocks.MANGROVE_STAIRS.defaultBlockState();
			case PIGLIN -> Blocks.CRIMSON_STAIRS.defaultBlockState();
		};
	}

	/** Stairs of the underground room's tunnel. */
	public BlockState stairs() {
		return switch (this) {
			case SKELETON, STRAY, FROSTBITE -> Blocks.COBBLESTONE_STAIRS.defaultBlockState();
			case ZOMBIE -> Blocks.MOSSY_COBBLESTONE_STAIRS.defaultBlockState();
			case HUSK -> Blocks.SANDSTONE_STAIRS.defaultBlockState();
			case BOGGED -> Blocks.MUD_BRICK_STAIRS.defaultBlockState();
			case PIGLIN -> Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS.defaultBlockState();
		};
	}

	/** The trodden ground of the camp, by roll in [0, 1). */
	public BlockState trodden(float roll) {
		return switch (this) {
			// (No dirt path: it turns back to dirt under anything built on it.)
			case SKELETON -> roll < 0.45F ? Blocks.COARSE_DIRT.defaultBlockState() : roll < 0.75F ? Blocks.GRAVEL.defaultBlockState()
					: Blocks.PACKED_MUD.defaultBlockState();
			case ZOMBIE -> roll < 0.4F ? Blocks.COARSE_DIRT.defaultBlockState() : roll < 0.7F ? Blocks.ROOTED_DIRT.defaultBlockState()
					: Blocks.PODZOL.defaultBlockState();
			case HUSK -> roll < 0.5F ? Blocks.SAND.defaultBlockState() : roll < 0.8F ? Blocks.COARSE_DIRT.defaultBlockState()
					: Blocks.SMOOTH_SANDSTONE.defaultBlockState();
			case STRAY, FROSTBITE -> roll < 0.4F ? Blocks.SNOW_BLOCK.defaultBlockState() : roll < 0.75F ? Blocks.GRAVEL.defaultBlockState()
					: Blocks.PACKED_ICE.defaultBlockState();
			case BOGGED -> roll < 0.45F ? Blocks.MUD.defaultBlockState() : roll < 0.75F ? Blocks.PACKED_MUD.defaultBlockState()
					: Blocks.COARSE_DIRT.defaultBlockState();
			case PIGLIN -> roll < 0.4F ? Blocks.BLACKSTONE.defaultBlockState() : roll < 0.75F ? Blocks.NETHERRACK.defaultBlockState()
					: roll < 0.9F ? Blocks.SOUL_SOIL.defaultBlockState() : Blocks.POLISHED_BLACKSTONE.defaultBlockState();
		};
	}

	/** The rock of a bone-and-skull outcrop, by roll in [0, 1). */
	public BlockState rock(float roll) {
		return switch (this) {
			case SKELETON -> roll < 0.4F ? Blocks.STONE.defaultBlockState() : roll < 0.7F ? Blocks.ANDESITE.defaultBlockState()
					: Blocks.COBBLESTONE.defaultBlockState();
			case ZOMBIE -> roll < 0.5F ? Blocks.MOSSY_COBBLESTONE.defaultBlockState() : roll < 0.8F ? Blocks.COBBLESTONE.defaultBlockState()
					: Blocks.TUFF.defaultBlockState();
			case HUSK -> roll < 0.5F ? Blocks.SANDSTONE.defaultBlockState() : roll < 0.8F ? Blocks.SMOOTH_SANDSTONE.defaultBlockState()
					: Blocks.TERRACOTTA.defaultBlockState();
			case STRAY, FROSTBITE -> roll < 0.45F ? Blocks.STONE.defaultBlockState() : roll < 0.75F ? Blocks.PACKED_ICE.defaultBlockState()
					: Blocks.DIORITE.defaultBlockState();
			case BOGGED -> roll < 0.45F ? Blocks.MUD_BRICKS.defaultBlockState() : roll < 0.75F ? Blocks.MOSSY_COBBLESTONE.defaultBlockState()
					: Blocks.PACKED_MUD.defaultBlockState();
			case PIGLIN -> roll < 0.45F ? Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState() : roll < 0.6F ? Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS.defaultBlockState()
					: roll < 0.88F ? Blocks.BLACKSTONE.defaultBlockState() : Blocks.GILDED_BLACKSTONE.defaultBlockState();
		};
	}

	/** Skulls on the outcrops and pikes. */
	public BlockState skull() {
		return switch (this) {
			case PIGLIN -> Blocks.PIGLIN_HEAD.defaultBlockState();
			case ZOMBIE, HUSK, FROSTBITE -> Blocks.ZOMBIE_HEAD.defaultBlockState();
			case SKELETON, STRAY, BOGGED -> Blocks.SKELETON_SKULL.defaultBlockState();
		};
	}

	/** A scrap of plant life round the camp's edge. */
	public BlockState weed(float roll) {
		return switch (this) {
			case SKELETON, ZOMBIE -> roll < 0.5F ? Blocks.SHORT_GRASS.defaultBlockState() : Blocks.FERN.defaultBlockState();
			case HUSK -> Blocks.DEAD_BUSH.defaultBlockState();
			case STRAY, FROSTBITE -> Blocks.SNOW.defaultBlockState();
			case BOGGED -> roll < 0.5F ? Blocks.RED_MUSHROOM.defaultBlockState() : Blocks.MOSS_CARPET.defaultBlockState();
			case PIGLIN -> roll < 0.6F ? Blocks.CRIMSON_ROOTS.defaultBlockState() : Blocks.NETHER_SPROUTS.defaultBlockState();
		};
	}

	/** The stone ring round the fire. */
	public BlockState hearth() {
		return this == PIGLIN ? Blocks.GILDED_BLACKSTONE.defaultBlockState() : Blocks.COBBLESTONE.defaultBlockState();
	}

	/** What juts from an outcrop: bones, or gold for piglins. */
	public BlockState accent() {
		return this == PIGLIN ? Blocks.GOLD_BLOCK.defaultBlockState() : Blocks.BONE_BLOCK.defaultBlockState();
	}

	/** A bridge's deck and its sagging middle. */
	public BlockState deck(boolean sag) {
		if (this == PIGLIN) {
			return sag ? Blocks.NETHER_BRICK_SLAB.defaultBlockState() : Blocks.NETHER_BRICKS.defaultBlockState();
		}
		return sag ? slab() : planks();
	}

	// --- mini dungeon materials (specs/monster-camps/dungeons.md "Camps become mini dungeons") ---

	private static BlockState b(net.minecraft.world.level.block.Block block) {
		return block.defaultBlockState();
	}

	/** Middle floor walls: the old masonry the camp moved into, by roll in [0, 1). */
	public BlockState oldRock(float roll) {
		return switch (this) {
			case SKELETON -> roll < 0.4F ? b(Blocks.COBBLESTONE) : roll < 0.7F ? b(Blocks.STONE_BRICKS) : roll < 0.9F ? b(Blocks.CRACKED_STONE_BRICKS) : b(Blocks.ANDESITE);
			case ZOMBIE -> roll < 0.4F ? b(Blocks.MOSSY_COBBLESTONE) : roll < 0.7F ? b(Blocks.MOSSY_STONE_BRICKS) : roll < 0.9F ? b(Blocks.TUFF) : b(Blocks.COBBLESTONE);
			case HUSK -> roll < 0.4F ? b(Blocks.SANDSTONE) : roll < 0.7F ? b(Blocks.CUT_SANDSTONE) : roll < 0.9F ? b(Blocks.SMOOTH_SANDSTONE) : b(Blocks.TERRACOTTA);
			case STRAY -> roll < 0.3F ? b(Blocks.STONE) : roll < 0.6F ? b(Blocks.PACKED_ICE) : roll < 0.8F ? b(Blocks.POLISHED_DIORITE) : b(Blocks.COBBLESTONE);
			case BOGGED -> roll < 0.4F ? b(Blocks.MUD_BRICKS) : roll < 0.65F ? b(Blocks.PACKED_MUD) : roll < 0.9F ? b(Blocks.MOSSY_COBBLESTONE) : b(Blocks.MOSSY_STONE_BRICKS);
			case FROSTBITE -> roll < 0.35F ? b(Blocks.PACKED_ICE) : roll < 0.65F ? b(Blocks.SNOW_BRICKS) : roll < 0.85F ? b(Blocks.PACKED_ICE_BRICKS) : b(Blocks.STONE);
			case PIGLIN -> rock(roll);
		};
	}

	/** The leader's hall walls: the oldest masonry, a tenth of it bone, by roll in [0, 1). */
	public BlockState ancientRock(float roll) {
		if (roll >= 0.9F) {
			return b(Blocks.BONE_BLOCK);
		}
		float r = roll / 0.9F;
		return switch (this) {
			case SKELETON -> r < 0.5F ? b(Blocks.STONE_BRICKS) : r < 0.83F ? b(Blocks.CRACKED_STONE_BRICKS) : r < 0.89F ? b(Blocks.CHISELED_STONE_BRICKS) : b(Blocks.COBBLESTONE);
			case ZOMBIE -> r < 0.45F ? b(Blocks.MOSSY_STONE_BRICKS) : r < 0.73F ? b(Blocks.TUFF_BRICKS) : r < 0.89F ? b(Blocks.CRACKED_STONE_BRICKS) : b(Blocks.CHISELED_TUFF_BRICKS);
			case HUSK -> r < 0.5F ? b(Blocks.CUT_SANDSTONE) : r < 0.81F ? b(Blocks.SMOOTH_SANDSTONE) : b(Blocks.DYED_TERRACOTTA.pick(DyeColor.ORANGE));
			case STRAY -> r < 0.44F ? b(Blocks.PACKED_ICE) : r < 0.72F ? b(Blocks.STONE_BRICKS) : r < 0.89F ? b(Blocks.BLUE_ICE) : b(Blocks.POLISHED_DIORITE);
			case BOGGED -> r < 0.5F ? b(Blocks.MUD_BRICKS) : r < 0.72F ? b(Blocks.MOSSY_STONE_BRICKS) : r < 0.89F ? b(Blocks.PACKED_MUD) : b(Blocks.MOSSY_COBBLESTONE);
			case FROSTBITE -> r < 0.45F ? b(Blocks.PACKED_ICE_BRICKS) : r < 0.72F ? b(Blocks.SNOW_BRICKS) : r < 0.89F ? b(Blocks.BLUE_ICE) : b(Blocks.CHISELED_PACKED_ICE);
			case PIGLIN -> rock(r);
		};
	}

	/** A band through the hall's walls two above its floor (husks: chiseled sandstone, a temple nod), or null. */
	public @Nullable BlockState hallBand() {
		return this == HUSK ? b(Blocks.CHISELED_SANDSTONE) : null;
	}

	/** The middle floor's or the hall's floor blocks, by roll in [0, 1). */
	public BlockState deepFloor(float roll, boolean hall) {
		if (hall) {
			return switch (this) {
				case SKELETON -> roll < 0.5F ? b(Blocks.POLISHED_ANDESITE) : roll < 0.8F ? b(Blocks.STONE_BRICKS) : b(Blocks.CRACKED_STONE_BRICKS);
				case ZOMBIE -> roll < 0.4F ? b(Blocks.TUFF_BRICKS) : roll < 0.7F ? b(Blocks.POLISHED_TUFF) : b(Blocks.MOSSY_STONE_BRICKS);
				case HUSK -> roll < 0.5F ? b(Blocks.SMOOTH_SANDSTONE) : roll < 0.8F ? b(Blocks.CUT_SANDSTONE) : b(Blocks.DYED_TERRACOTTA.pick(DyeColor.ORANGE));
				case STRAY -> roll < 0.4F ? b(Blocks.PACKED_ICE) : roll < 0.7F ? b(Blocks.STONE_BRICKS) : b(Blocks.POLISHED_DIORITE);
				case BOGGED -> roll < 0.5F ? b(Blocks.MUD_BRICKS) : roll < 0.8F ? b(Blocks.PACKED_MUD) : b(Blocks.MOSSY_STONE_BRICKS);
				case FROSTBITE -> roll < 0.4F ? b(Blocks.PACKED_ICE_BRICKS) : roll < 0.7F ? b(Blocks.PACKED_ICE) : b(Blocks.SNOW_BRICKS);
				case PIGLIN -> trodden(roll);
			};
		}
		return switch (this) {
			case SKELETON -> roll < 0.5F ? b(Blocks.COBBLESTONE) : roll < 0.75F ? b(Blocks.STONE) : b(Blocks.GRAVEL);
			case ZOMBIE -> roll < 0.3F ? b(Blocks.ROOTED_DIRT) : roll < 0.6F ? b(Blocks.COARSE_DIRT) : b(Blocks.MOSSY_COBBLESTONE);
			case HUSK -> roll < 0.5F ? b(Blocks.SMOOTH_SANDSTONE) : roll < 0.8F ? b(Blocks.SANDSTONE) : b(Blocks.SAND);
			case STRAY -> roll < 0.4F ? b(Blocks.STONE) : roll < 0.7F ? b(Blocks.PACKED_ICE) : b(Blocks.SNOW_BLOCK);
			case BOGGED -> roll < 0.5F ? b(Blocks.PACKED_MUD) : roll < 0.8F ? b(Blocks.MUD_BRICKS) : b(Blocks.COARSE_DIRT);
			case FROSTBITE -> roll < 0.4F ? b(Blocks.PACKED_ICE) : roll < 0.7F ? b(Blocks.SNOW_BLOCK) : b(Blocks.STONE);
			case PIGLIN -> trodden(roll);
		};
	}

	/** The hall's dais slabs. */
	public BlockState hallSlab() {
		return switch (this) {
			case SKELETON, STRAY, PIGLIN -> b(Blocks.STONE_BRICK_SLAB);
			case ZOMBIE -> b(Blocks.TUFF_BRICK_SLAB);
			case HUSK -> b(Blocks.CUT_SANDSTONE_SLAB);
			case BOGGED -> b(Blocks.MUD_BRICK_SLAB);
			case FROSTBITE -> b(Blocks.PACKED_ICE_BRICK_SLAB);
		};
	}

	/** Stairs of the tunnel down into the hall. */
	public BlockState hallStairs() {
		return switch (this) {
			case SKELETON, STRAY, PIGLIN -> b(Blocks.STONE_BRICK_STAIRS);
			case ZOMBIE -> b(Blocks.MOSSY_STONE_BRICK_STAIRS);
			case HUSK -> b(Blocks.SMOOTH_SANDSTONE_STAIRS);
			case BOGGED -> b(Blocks.MUD_BRICK_STAIRS);
			case FROSTBITE -> b(Blocks.PACKED_ICE_BRICK_STAIRS);
		};
	}

	/** Whether its lower rooms grow hanging roots from the ceiling. */
	public boolean roots() {
		return this == ZOMBIE || this == BOGGED;
	}

	/** A dungeon room's chest loot: the leader's hall a hoard (the full one three floors down, else the lesser), floor 1 the room tier, floor 2 the hall tier. */
	public net.minecraft.resources.ResourceKey<net.minecraft.world.level.storage.loot.LootTable> floorLoot(int floor, boolean hall) {
		if (hall) {
			return floor >= 3 ? Camps.CAMP_HOARD_LOOT : Camps.CAMP_HOARD_LESSER_LOOT;
		}
		return floor == 2 ? Camps.CAMP_HALL_LOOT : Camps.CAMP_ROOM_LOOT;
	}

	/** The loot of the chest by the fire, and of the room's. */
	public net.minecraft.resources.ResourceKey<net.minecraft.world.level.storage.loot.LootTable> loot(boolean room) {
		if (this == PIGLIN) {
			return room ? Camps.OUTPOST_ROOM_LOOT : Camps.OUTPOST_LOOT;
		}
		return room ? Camps.CAMP_ROOM_LOOT : Camps.CAMP_LOOT;
	}
}
