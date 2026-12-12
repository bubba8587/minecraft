// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.test;

import io.github.bubba8587.bubbas_world_tweaks.test.mixin.CreativeTabAccess;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/** Extra inventory rows ("inventory"): the player inventory and every kind of container screen, plus creative. */
@SuppressWarnings("UnstableApiUsage")
public class InventoryRowsClientGameTest implements FabricClientGameTest {
	private static final String[] BLOCKS = {"chest", "barrel", "furnace", "crafting_table", "hopper", "dispenser", "brewing_stand",
			"enchanting_table", "anvil", "smithing_table", "grindstone", "stonecutter", "loom", "cartography_table", "shulker_box",
			"beacon", "crafter", "smoker"};

	@Override
	public void runTest(ClientGameTestContext context) {
		if (!ClientTests.run("inventory")) {
			return;
		}
		try (TestSingleplayerContext sp = context.worldBuilder()
				.adjustSettings(s -> s.setGameMode(WorldCreationUiState.SelectedGameMode.SURVIVAL))
				.create()) {
			sp.getConnection().waitForChunksRender();
			TestServerContext server = sp.getServer();
			server.runCommand("gamerule send_command_feedback false");
			server.runCommand("gamerule spawn_mobs false");
			BlockPos base = context.computeOnClient(mc -> mc.player.blockPosition());
			// Every slot full, a different item per slot, so a misplaced or hidden slot shows
			server.runOnServer(s -> {
				ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
				Inventory inv = p.getInventory();
				for (int i = 0; i < inv.getNonEquipmentItems().size(); i++) {
					Item item = BuiltInRegistries.ITEM.byId(10 + i * 7);
					inv.setItem(i, new ItemStack(item, 1 + i % 64));
				}
				p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new ItemStack(net.minecraft.world.item.Items.IRON_HELMET));
				p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.OFFHAND, new ItemStack(net.minecraft.world.item.Items.SHIELD));
			});
			context.waitTicks(5);
			context.runOnClient(mc -> mc.gui.setScreen(new InventoryScreen(mc.player)));
			context.waitTicks(5);
			context.takeScreenshot("inv-player");

			for (int b = 0; b < BLOCKS.length; b++) {
				String block = BLOCKS[b];
				BlockPos at = base.offset(0, 0, 2);
				server.runCommand("setblock %d %d %d minecraft:air".formatted(at.getX(), at.getY(), at.getZ()));
				server.runCommand("setblock %d %d %d minecraft:%s".formatted(at.getX(), at.getY(), at.getZ(), block));
				context.waitTicks(2);
				server.runOnServer(s -> {
					ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
					var state = s.overworld().getBlockState(at);
					MenuProvider provider = state.getMenuProvider(s.overworld(), at);
					if (provider != null) {
						p.openMenu(provider);
					}
				});
				context.waitTicks(5);
				context.takeScreenshot("inv-" + block);
				context.runOnClient(mc -> mc.player.closeContainer());
				context.waitTicks(2);
			}
			// Large chest
			BlockPos c = base.offset(0, 0, 2);
			server.runCommand("setblock %d %d %d minecraft:air".formatted(c.getX(), c.getY(), c.getZ()));
			server.runCommand("setblock %d %d %d minecraft:chest[type=left,facing=north]".formatted(c.getX(), c.getY(), c.getZ()));
			server.runCommand("setblock %d %d %d minecraft:chest[type=right,facing=north]".formatted(c.getX() + 1, c.getY(), c.getZ()));
			context.waitTicks(2);
			server.runOnServer(s -> {
				ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
				MenuProvider provider = s.overworld().getBlockState(c).getMenuProvider(s.overworld(), c);
				if (provider != null) {
					p.openMenu(provider);
				}
			});
			context.waitTicks(5);
			context.takeScreenshot("inv-large-chest");
			context.runOnClient(mc -> mc.player.closeContainer());
			// Villager trading and a horse
			server.runOnServer(s -> {
				ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
				Villager v = EntityTypes.VILLAGER.create(s.overworld(), EntitySpawnReason.COMMAND);
				v.snapTo(base.getX() + 0.5, base.getY(), base.getZ() - 3.5, 0, 0);
				s.overworld().addFreshEntity(v);
				v.setTradingPlayer(p);
				v.openTradingScreen(p, Component.literal("Villager"), 1);
			});
			context.waitTicks(5);
			context.takeScreenshot("inv-villager");
			context.runOnClient(mc -> mc.player.closeContainer());
			server.runCommand("summon horse %d %d %d {Tame:1b}".formatted(base.getX(), base.getY(), base.getZ() + 3));
			context.waitTicks(5);
			server.runOnServer(s -> {
				ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
				var horse = s.overworld().getEntities(EntityTypes.HORSE, h -> true).getFirst();
				horse.openCustomInventoryScreen(p);
			});
			context.waitTicks(5);
			context.takeScreenshot("inv-horse");
			context.runOnClient(mc -> mc.player.closeContainer());

			// Creative: the Inventory tab grows; an item tab stays vanilla
			server.runCommand("gamemode creative @p");
			context.waitTicks(5);
			context.runOnClient(mc -> mc.gui.setScreen(new CreativeModeInventoryScreen(mc.player, mc.player.connection.enabledFeatures(), false)));
			context.waitTicks(3);
			context.runOnClient(mc -> ((CreativeTabAccess) mc.gui.screen()).bwtTest$selectTab(BuiltInRegistries.CREATIVE_MODE_TAB.getValueOrThrow(CreativeModeTabs.INVENTORY)));
			context.waitTicks(3);
			context.takeScreenshot("inv-creative-inventory");
			context.runOnClient(mc -> ((CreativeTabAccess) mc.gui.screen()).bwtTest$selectTab(BuiltInRegistries.CREATIVE_MODE_TAB.getValueOrThrow(CreativeModeTabs.BUILDING_BLOCKS)));
			context.waitTicks(3);
			context.takeScreenshot("inv-creative-items");
			context.runOnClient(mc -> mc.gui.setScreen(null));
		}
	}
}
