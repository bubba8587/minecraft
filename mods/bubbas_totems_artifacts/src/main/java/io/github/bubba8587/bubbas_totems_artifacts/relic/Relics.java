// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.relic;

import io.github.bubba8587.bubbas_totems_artifacts.BubbasTotemsArtifacts;
import io.github.bubba8587.bubbas_totems_artifacts.compat.SleeperHook;
import io.github.bubba8587.bubbas_totems_artifacts.registry.ModCreativeTabs;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.levelgen.RandomSupport;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;

import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;

/** Wiring for relic maps and vaults (specs/totems-artifacts/relics.md, "Relic maps"). */
public final class Relics {
	public static final DataComponentType<RelicShred> SHRED = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
			BubbasTotemsArtifacts.id("relic_shred"),
			DataComponentType.<RelicShred>builder().persistent(RelicShred.CODEC).networkSynchronized(RelicShred.STREAM_CODEC).build());

	/** On a finished relic map: its relic's rune code (RelicRunes), drawn over the map when held. */
	public static final DataComponentType<java.util.List<Integer>> RUNES = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
			BubbasTotemsArtifacts.id("relic_runes"),
			DataComponentType.<java.util.List<Integer>>builder().persistent(com.mojang.serialization.Codec.INT.listOf())
					.networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.VAR_INT.apply(net.minecraft.network.codec.ByteBufCodecs.list())).build());

	public static final Item RELIC_MAP_SHRED = item();

	public static final StructureType<RelicVaultStructure> VAULT_TYPE = Registry.register(BuiltInRegistries.STRUCTURE_TYPE,
			BubbasTotemsArtifacts.id("relic_vault"), () -> RelicVaultStructure.CODEC);
	public static final StructurePieceType VAULT_PIECE = Registry.register(BuiltInRegistries.STRUCTURE_PIECE,
			BubbasTotemsArtifacts.id("relic_vault"), (StructurePieceType.ContextlessType) RelicVaultPiece::new);

	/** The named vaults' structure (worldgen, and command-built vaults recorded as one). */
	public static final ResourceKey<net.minecraft.world.level.levelgen.structure.Structure> VAULT_STRUCTURE = ResourceKey.create(Registries.STRUCTURE,
			BubbasTotemsArtifacts.id("relic_vault"));

	private Relics() {
	}

	private static Item item() {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, BubbasTotemsArtifacts.id("relic_map_shred"));
		return Registry.register(BuiltInRegistries.ITEM, key, new RelicMapShredItem(new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON).setId(key)));
	}

	public static void initialize() {
		Registry.register(BuiltInRegistries.STRUCTURE_PLACEMENT, BubbasTotemsArtifacts.id("relic_sites"), RelicVaultPlacement.CODEC);
		Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, BubbasTotemsArtifacts.id("relic_shreds"), RelicShredRecipe.SERIALIZER);
		Registry.register(BuiltInRegistries.LOOT_FUNCTION_TYPE, BubbasTotemsArtifacts.id("random_relic_shred"), RelicShredFunction.MAP_CODEC);
		Registry.register(BuiltInRegistries.LOOT_FUNCTION_TYPE, BubbasTotemsArtifacts.id("random_relic_map"), RelicMapFunction.MAP_CODEC);
		Registry.register(BuiltInRegistries.LOOT_CONDITION_TYPE, BubbasTotemsArtifacts.id("in_relic_vault"), InRelicVault.MAP_CODEC);
		RelicLoot.initialize();
		RelicCommand.initialize();
		net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.register((player, level, hand, hit) ->
				level instanceof net.minecraft.server.level.ServerLevel server && !player.isSpectator() && hand == net.minecraft.world.InteractionHand.MAIN_HAND
						&& level.getBlockState(hit.getBlockPos()).getBlock() instanceof net.minecraft.world.level.block.VaultBlock
						&& RunePanel.used(server, player, hit.getBlockPos())
						? net.minecraft.world.InteractionResult.SUCCESS : net.minecraft.world.InteractionResult.PASS);
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(server -> RelicSites.clear());
		CreativeModeTabEvents.modifyOutputEvent(ModCreativeTabs.MAIN_KEY).register(output -> {
			for (int size : RelicNames.SIZES) {
				output.accept(RelicMaps.shred("", size, 1));
			}
		});
		SleeperHook.get().attachToNobleCrypts((cryptSeed, farWall) -> {
			RandomSource random = RandomSource.create(RandomSupport.mixStafford13(cryptSeed) ^ 0x7A017L);
			return random.nextFloat() < RelicTuning.NOBLE_CRYPT_VAULT_CHANCE ? RelicVaultPiece.behindCrypt(farWall, random.nextLong()) : null;
		});
	}
}
