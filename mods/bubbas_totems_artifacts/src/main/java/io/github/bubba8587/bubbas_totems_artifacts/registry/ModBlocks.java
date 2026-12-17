// dte:C6,B15
package io.github.bubba8587.bubbas_totems_artifacts.registry;

import io.github.bubba8587.bubbas_totems_artifacts.BubbasTotemsArtifacts;
import io.github.bubba8587.bubbas_totems_artifacts.statue.TotemStatueBlock;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/** Registered blocks: the totem statue only, placed by the totems (specs/totems-artifacts/statues.md). */
public final class ModBlocks {
	private static final ResourceKey<Block> STATUE_KEY = ResourceKey.create(Registries.BLOCK, BubbasTotemsArtifacts.id("totem_statue"));
	public static final TotemStatueBlock TOTEM_STATUE = Registry.register(BuiltInRegistries.BLOCK, STATUE_KEY,
			new TotemStatueBlock(BlockBehaviour.Properties.of().setId(STATUE_KEY).mapColor(MapColor.STONE).sound(BlockSoundSets.STONE)
					.strength(1.0F).noOcclusion().pushReaction(PushReaction.POPPED)));

	private static final ResourceKey<Block> BEGINNING_PORTAL_KEY = ResourceKey.create(Registries.BLOCK, BubbasTotemsArtifacts.id("beginning_portal"));
	public static final io.github.bubba8587.bubbas_totems_artifacts.nexus.BeginningPortalBlock BEGINNING_PORTAL = Registry.register(BuiltInRegistries.BLOCK,
			BEGINNING_PORTAL_KEY,
			new io.github.bubba8587.bubbas_totems_artifacts.nexus.BeginningPortalBlock(
					BlockBehaviour.Properties.of().setId(BEGINNING_PORTAL_KEY).mapColor(MapColor.QUARTZ).sound(BlockSoundSets.GLASS)
							.noCollision().strength(-1.0F, 3600000.0F).lightLevel(s -> 15).noLootTable()));

	private ModBlocks() {
	}

	public static void initialize() {
	}
}
