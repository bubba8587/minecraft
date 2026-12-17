// dte:C8,B17
package io.github.bubba8587.bubbas_world_tweaks.test;

import io.github.bubba8587.bubbas_world_tweaks.client.brewing.BrewingBookClient;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;

/** Visual check of the Brewing Stand recipe book open alongside the Brewing Stand ({@code -PclientTests=brewing_book}). */
@SuppressWarnings("UnstableApiUsage")
public class BrewingBookClientGameTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		if (!ClientTests.run("brewing_book")) {
			return;
		}
		try (TestSingleplayerContext sp = context.worldBuilder().create()) {
			sp.getServer().runOnServer(s -> {
				ServerLevel level = s.overworld();
				var player = s.getPlayerList().getPlayers().getFirst();
				BlockPos standPos = player.blockPosition().north();
				level.setBlockAndUpdate(standPos, Blocks.BREWING_STAND.defaultBlockState());
				player.getInventory().add(PotionContents.createItemStack(Items.POTION, Potions.WATER));
				player.getInventory().add(PotionContents.createItemStack(Items.POTION, Potions.AWKWARD));
				player.getInventory().add(new ItemStack(Items.NETHER_WART, 8));
				player.getInventory().add(new ItemStack(Items.BLAZE_POWDER, 8));
				player.getInventory().add(new ItemStack(Items.GLOWSTONE_DUST, 8));
				player.getInventory().add(new ItemStack(Items.REDSTONE, 8));
				BrewingBookClient.setOpen(true);
				if (level.getBlockEntity(standPos) instanceof BrewingStandBlockEntity be) {
					player.openMenu(be);
				}
			});
			context.waitTicks(15);
			context.takeScreenshot("brewing-book-open");
		}
	}
}
