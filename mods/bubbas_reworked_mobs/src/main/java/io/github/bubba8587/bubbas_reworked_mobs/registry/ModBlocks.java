// dte:C1,B15
package io.github.bubba8587.bubbas_reworked_mobs.registry;

import java.util.EnumMap;
import java.util.Map;

import io.github.bubba8587.bubbas_reworked_mobs.BubbasReworkedMobs;
import io.github.bubba8587.bubbas_reworked_mobs.display.LootDisplayBlock;
import io.github.bubba8587.bubbas_reworked_mobs.undead.UndeadVariant;
import io.github.bubba8587.bubbas_reworked_mobs.undead.sleeper.SleeperBlock;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/** Registered blocks. Sleepers are the owner-approved B15 exception (specs/undead/README.md). */
public final class ModBlocks {
	public static final Map<UndeadVariant, SleeperBlock> SLEEPERS = new EnumMap<>(UndeadVariant.class);

	/** Loot on display: one item shown with its own model (owner-approved B15 exception, specs/undead/loot-displays.md "Loot on display"). */
	public static final LootDisplayBlock LOOT_DISPLAY;
	/** Gravestone (grave/GravestoneBlock): a standing sign in stone (specs/graveyards.md; B15, owner-approved). */
	public static final io.github.bubba8587.bubbas_reworked_mobs.grave.GravestoneBlock GRAVESTONE;
	/** Budding Slime (slime/BuddingSlimeBlock): unmovable geode spawner block that drops nothing (specs/slimes.md). */
	public static final io.github.bubba8587.bubbas_reworked_mobs.slime.BuddingSlimeBlock BUDDING_SLIME;

	static {
		for (UndeadVariant variant : UndeadVariant.values()) {
			ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, BubbasReworkedMobs.id(variant.sleeperId()));
			BlockBehaviour.Properties props = BlockBehaviour.Properties.of().setId(key)
					.mapColor(variant.mapColor()).sound(variant.sound()).strength(1.5F)
					.noOcclusion().pushReaction(PushReaction.POPPED)
					.isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p, box) -> false);
			SLEEPERS.put(variant, Registry.register(BuiltInRegistries.BLOCK, key, new SleeperBlock(variant, props)));
		}
		ResourceKey<Block> displayKey = ResourceKey.create(Registries.BLOCK, BubbasReworkedMobs.id("loot_display"));
		// No loot table and no item: the block entity drops the displayed item whenever the block goes.
		LOOT_DISPLAY = Registry.register(BuiltInRegistries.BLOCK, displayKey, new LootDisplayBlock(BlockBehaviour.Properties.of().setId(displayKey)
				.mapColor(MapColor.NONE).strength(0.2F).noCollision().noOcclusion().noLootTable().pushReaction(PushReaction.POPPED)
				.isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p, box) -> false)));
		ResourceKey<Block> graveKey = ResourceKey.create(Registries.BLOCK, BubbasReworkedMobs.id("gravestone"));
		GRAVESTONE = Registry.register(BuiltInRegistries.BLOCK, graveKey, new io.github.bubba8587.bubbas_reworked_mobs.grave.GravestoneBlock(
				BlockBehaviour.Properties.of().setId(graveKey).mapColor(MapColor.STONE).strength(1.5F, 6.0F).requiresCorrectToolForDrops()
						.noOcclusion().isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p, box) -> false)));
		ResourceKey<Block> budKey = ResourceKey.create(Registries.BLOCK, BubbasReworkedMobs.id("budding_slime"));
		BUDDING_SLIME = Registry.register(BuiltInRegistries.BLOCK, budKey, new io.github.bubba8587.bubbas_reworked_mobs.slime.BuddingSlimeBlock(
				BlockBehaviour.Properties.of().setId(budKey).mapColor(MapColor.GRASS)
						.sound(net.minecraft.world.level.block.sounds.BlockSoundSets.SLIME_BLOCK)
						.strength(1.5F).noLootTable().pushReaction(PushReaction.POPPED)));
	}

	private ModBlocks() {
	}

	public static SleeperBlock sleeper(UndeadVariant variant) {
		return SLEEPERS.get(variant);
	}

	public static void initialize() {
	}
}
