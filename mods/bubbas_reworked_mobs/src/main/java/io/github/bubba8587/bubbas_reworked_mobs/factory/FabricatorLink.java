// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.factory;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;

/** The link to Reworked Beacons and Infused Gems: the floor beacon's item (specs/mob-factory/running.md). */
public final class FabricatorLink {
	/** The floor beacon's Infused Gems gem, named by id and component (specs/mob-factory/running.md). */
	public static final String BEACON_GEM = "bubbas_infused_gems:gem[bubbas_infused_gems:gem={effect:\"minecraft:mining_fatigue\",infusion:6,tier:3,main:1.0f,other:{effect:\"minecraft:slowness\",strength:0.6f}}]";
	private static final String HEART_KEY = "bubbas_reworked_mobs:fabricator_heart";

	private FabricatorLink() {
	}

	/** A Fabricator Heart: an echo shard named and marked as one. */
	public static ItemStack heart() {
		ItemStack stack = new ItemStack(Items.ECHO_SHARD);
		CompoundTag tag = new CompoundTag();
		tag.putBoolean(HEART_KEY, true);
		stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
		stack.set(DataComponents.ITEM_NAME, Component.translatable("item.bubbas_reworked_mobs.fabricator_heart"));
		return stack;
	}

	public static boolean isHeart(ItemStack stack) {
		CustomData data = stack.get(DataComponents.CUSTOM_DATA);
		return !stack.isEmpty() && data != null && data.copyTag().getBooleanOr(HEART_KEY, false);
	}

	/** What the floor beacon holds: the Infused Gems Mining Fatigue gem (a Fabricator Heart if it won't parse). */
	public static ItemStack beaconItem(ServerLevel level) {
		try {
			ItemStack stack = new net.minecraft.commands.arguments.item.ItemParser(level.registryAccess())
					.parse(new com.mojang.brigadier.StringReader(BEACON_GEM)).createItemStack(1);
			CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putBoolean(HEART_KEY, true));
			return stack;
		} catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
			io.github.bubba8587.bubbas_reworked_mobs.BubbasReworkedMobs.LOGGER.warn("Couldn't make the Fabricator's Infused Gems gem; using a Fabricator Heart", e);
			return heart();
		}
	}

	static void placeHeart(ServerLevel level, BlockPos floorBeacon) {
		io.github.bubba8587.bubbas_reworked_mobs.compat.FabricatorBeaconPayload.placeItem(level, floorBeacon, beaconItem(level));
	}
}
