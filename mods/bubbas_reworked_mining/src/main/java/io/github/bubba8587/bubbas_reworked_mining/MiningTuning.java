// dte:C7
package io.github.bubba8587.bubbas_reworked_mining;

import java.util.Map;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.storage.loot.LootTable;

/** Every number the owner tunes by playing. */
public final class MiningTuning {
	private MiningTuning() {
	}

	/** A tool material's share of the block's extra slowdown (1 = the plateau, 0 = vanilla) and its wear per deepslate block. */
	public record Tier(float share, int deepslateWear) {
	}

	/** Below iron, every material shares the plateau, keeping vanilla's strength relative to iron and to each other. */
	public static final Tier WOOD = new Tier(1.0F, 2);
	public static final Tier GOLD = new Tier(1.0F, 2);
	public static final Tier STONE = new Tier(1.0F, 2);
	public static final Tier COPPER = new Tier(1.0F, 2);
	public static final Tier IRON = new Tier(0.75F, 2);
	public static final Tier QUARTZ = new Tier(0.75F, 2);
	public static final Tier DIAMOND = new Tier(0.0F, 1);
	public static final Tier NETHERITE = new Tier(0.0F, 1);
	/** Bare hands, non-tools and tools on blocks they aren't made for (vanilla speed 1) sit on the plateau too. */
	public static final float HAND_SHARE = 1.0F;

	/** The plateau: how many times vanilla's time a tool below iron takes on each kind of block. */
	public static final float SOFT_PLATEAU = 1.3F;
	public static final float STONE_PLATEAU = 1.6F;
	public static final float DEEPSLATE_PLATEAU = 3.2F;
	/** Netherite's speed over vanilla on each kind of block. */
	public static final float NETHERITE_SOFT_BONUS = 1.1F;
	public static final float NETHERITE_HARSH_BONUS = 1.2F;
	/** Quartz tools on the Nether's natural blocks. */
	public static final float QUARTZ_NETHER_SPEED = 1.6F;
	/** Durability a tool loses per stone block (vanilla 1); deepslate wear is per tier. */
	public static final int STONE_WEAR = 1;

	// The quartz set
	/** Tool durability. */
	public static final int QUARTZ_TOOL_DURABILITY = 220;
	public static final float QUARTZ_TOOL_SPEED = 6.0F;
	public static final float QUARTZ_TOOL_DAMAGE_BONUS = 2.0F;
	/** Enchantability. */
	public static final int QUARTZ_TOOL_ENCHANTABILITY = 14;
	/** Armor durability multiplier and protection per piece: boots, legs, chest, helmet. */
	public static final int QUARTZ_ARMOR_DURABILITY = 13;
	public static final int QUARTZ_ARMOR_BOOTS = 2;
	public static final int QUARTZ_ARMOR_LEGGINGS = 5;
	public static final int QUARTZ_ARMOR_CHESTPLATE = 6;
	public static final int QUARTZ_ARMOR_HELMET = 2;
	public static final int QUARTZ_ARMOR_ENCHANTABILITY = 9;
	/** World Tweaks' lava and Soulfire Lava fishing treasure, which gets a piece of quartz gear. */
	public static final java.util.Set<Identifier> LAVA_FISHING_TREASURE = java.util.Set.of(
			Identifier.fromNamespaceAndPath("bubbas_world_tweaks", "gameplay/fishing/lava/treasure"),
			Identifier.fromNamespaceAndPath("bubbas_world_tweaks", "gameplay/fishing/soulfire_lava/treasure"));
	/** Weight of the quartz gear entry in each lava treasure table (each vanilla item there is 1). */
	public static final int LAVA_FISHING_QUARTZ_GEAR_WEIGHT = 2;
	/** That gear comes worn up to this share of its durability and enchanted at this level: vanilla's fishing treasure gear. */
	public static final float LAVA_FISHING_QUARTZ_GEAR_MAX_WEAR = 0.25F;
	public static final int LAVA_FISHING_QUARTZ_GEAR_ENCHANT_LEVELS = 30;

	/** Efficiency multiplies the tool's speed instead of vanilla's flat bonus. */
	public static final float[] EFFICIENCY_MULTIPLIER = {1.0F, 1.6F, 2.3F, 3.2F, 4.3F, 5.75F};

	// Won't drop

	/** The tink-and-sparks cue: first hit tick, then the interval while the hold goes on. */
	public static final int NO_DROP_CUE_FIRST_TICK = 4;
	public static final int NO_DROP_CUE_INTERVAL = 20;
	public static final float NO_DROP_CUE_VOLUME = 0.3F;
	public static final float NO_DROP_CUE_PITCH_MIN = 1.6F;
	public static final float NO_DROP_CUE_PITCH_MAX = 1.8F;
	/** The cue's particle, how many, scatter across the face, launch speed. */
	public static final SimpleParticleType NO_DROP_PARTICLE = ParticleTypes.ANGRY_VILLAGER;
	public static final int NO_DROP_SPARKS = 1;
	public static final double NO_DROP_SPARK_SPREAD = 0.0;
	public static final double NO_DROP_SPARK_SPEED = 0.08;

	/** Stronger Unbreaking: extra cancel chance per level. */
	public static final float[] UNBREAKING_EXTRA_CANCEL = {0.333F, 0.40F, 0.43F};

	// Rare finds

	/** Find chance per stone-type block, by Fortune level. */
	public static final float[] STONE_FIND_CHANCE = {0.005F, 0.010F, 0.020F, 0.040F};
	/** Find chance per deepslate block, by Fortune level. */
	public static final float[] DEEPSLATE_FIND_CHANCE = {0.008F, 0.016F, 0.032F, 0.064F};

	/** What a find is: relative weights. */
	public static final int FIND_IRON_NUGGET = 60;
	public static final int FIND_GOLD_NUGGET = 30;
	public static final int FIND_LAPIS = 7;
	public static final int FIND_EMERALD = 3;
	/** Deepslate's weights plus a tiny diamond weight. */
	public static final int DEEPSLATE_FIND_IRON_NUGGET = 50;
	public static final int DEEPSLATE_FIND_GOLD_NUGGET = 35;
	public static final int DEEPSLATE_FIND_LAPIS = 10;
	public static final int DEEPSLATE_FIND_EMERALD = 4;
	public static final int DEEPSLATE_FIND_DIAMOND = 1;
	public static final int NUGGET_MAX = 3;

	/** True Unbreaking books: chance of one in each chest table. */
	public static final Map<ResourceKey<LootTable>, Float> TRUE_UNBREAKING_LOOT = Map.of(
			chest("chests/ancient_city"), 0.04F,
			chest("chests/end_city_treasure"), 0.03F,
			chest("chests/bastion_treasure"), 0.05F,
			chest("chests/trial_chambers/reward_ominous_rare"), 0.05F,
			ResourceKey.create(Registries.LOOT_TABLE, Identifier.fromNamespaceAndPath("bubbas_reworked_mobs", "chests/crypt_noble")), 0.20F);

	private static ResourceKey<LootTable> chest(String path) {
		return ResourceKey.create(Registries.LOOT_TABLE, Identifier.withDefaultNamespace(path));
	}

	/** The Efficiency multiplier for a level. */
	public static float efficiency(int level) {
		if (level <= 0) {
			return 1.0F;
		}
		int last = EFFICIENCY_MULTIPLIER.length - 1;
		if (level <= last) {
			return EFFICIENCY_MULTIPLIER[level];
		}
		float step = EFFICIENCY_MULTIPLIER[last] - EFFICIENCY_MULTIPLIER[last - 1];
		return EFFICIENCY_MULTIPLIER[last] + step * (level - last);
	}
}
