// dte:B15
package io.github.bubba8587.bubbas_wanderings.test;

import java.util.List;

import io.github.bubba8587.bubbas_wanderings.registry.ModItems;
import io.github.bubba8587.bubbas_wanderings.wanderer.Wanderers;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import net.minecraft.world.item.ItemStack;

/**
 * Client parts: "wanderers", the vanilla Trader, Explorer, Apothecary and Drover side by side; "wanderitetrades", each
 * trader's trade screen scrolled to its Wanderite trades (the last three) with the last one's tooltip, the vanilla trader's at
 * 16x and 32x.
 */
@SuppressWarnings("UnstableApiUsage")
public class WanderersClientGameTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		boolean lineup = ClientTests.run("wanderers");
		boolean trades = ClientTests.run("wanderitetrades");
		boolean herd = ClientTests.run("wanderersherd");
		if (!lineup && !trades && !herd) {
			return;
		}
		try (TestSingleplayerContext sp = context.worldBuilder()
				.adjustSettings(s -> s.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE))
				.create()) {
			sp.getConnection().waitForChunksRender();
			TestServerContext server = sp.getServer();
			server.runCommand("gamerule send_command_feedback false");
			server.runCommand("gamerule spawn_mobs false");
			server.runCommand("gamerule advance_time false");
			server.runCommand("time set 6000");
			server.runCommand("weather clear");
			if (lineup) {
				lineup(context, server);
			}
			if (trades) {
				trades(context, server, sp);
			}
			if (herd) {
				herd(context, server);
			}
		}
	}

	private static void lineup(ClientGameTestContext context, TestServerContext server) {
		server.runCommand("gamemode spectator @p");
		BlockPos origin = context.computeOnClient(mc -> mc.player.blockPosition());
		int x = origin.getX();
		int y = origin.getY() + 10;
		int z = origin.getZ();

		// Clean wooden Trader Post boardwalk platform
		server.runCommand("fill %d %d %d %d %d %d minecraft:air".formatted(x - 6, y, z - 6, x + 6, y + 8, z + 6));
		server.runCommand("fill %d %d %d %d %d %d minecraft:spruce_planks".formatted(x - 4, y - 1, z - 2, x + 4, y - 1, z + 3));
		server.runCommand("fill %d %d %d %d %d %d minecraft:oak_fence".formatted(x - 4, y, z + 3, x + 4, y, z + 3));
		server.runCommand("setblock %d %d %d minecraft:lantern".formatted(x - 4, y + 1, z + 3));
		server.runCommand("setblock %d %d %d minecraft:lantern".formatted(x + 4, y + 1, z + 3));

		server.runOnServer(s -> {
			var level = s.overworld();
			placeNpc(EntityTypes.WANDERING_TRADER.create(level, EntitySpawnReason.COMMAND), level, x - 3.0, y, z + 1.0);
			placeNpc(Wanderers.WANDERING_EXPLORER.create(level, EntitySpawnReason.COMMAND), level, x - 1.0, y, z + 1.0);
			placeNpc(Wanderers.WANDERING_APOTHECARY.create(level, EntitySpawnReason.COMMAND), level, x + 1.0, y, z + 1.0);
			placeNpc(Wanderers.WANDERING_DROVER.create(level, EntitySpawnReason.COMMAND), level, x + 3.0, y, z + 1.0);
		});

		aimAt(context, x, y + 1.15, z + 1.0, x, y + 1.65, z - 4.4);
		context.waitTicks(10);
		context.takeScreenshot("wanderers-lineup");
	}

	/** Each wanderer as it arrives: its two animals on leads behind it (trader llamas, the Explorer's chested mules, the Drover's goat and frog), on a grass field; one shot each and all four. */
	private static void herd(ClientGameTestContext context, TestServerContext server) {
		server.runCommand("gamemode spectator @p");
		BlockPos origin = context.computeOnClient(mc -> mc.player.blockPosition());
		int x = origin.getX();
		int y = origin.getY() + 20;
		int z = origin.getZ() + 20;
		server.runCommand("fill %d %d %d %d %d %d minecraft:air".formatted(x - 24, y, z - 10, x + 24, y + 10, z + 10));
		server.runCommand("fill %d %d %d %d %d %d minecraft:grass_block".formatted(x - 24, y - 1, z - 10, x + 24, y - 1, z + 10));
		List<EntityType<? extends WanderingTrader>> types = List.of(EntityTypes.WANDERING_TRADER, Wanderers.WANDERING_EXPLORER, Wanderers.WANDERING_APOTHECARY,
				Wanderers.WANDERING_DROVER);
		String[] names = {"trader", "explorer", "apothecary", "drover"};
		server.runOnServer(s -> {
			ServerLevel level = s.overworld();
			for (int i = 0; i < types.size(); i++) {
				double gx = x - 15 + i * 10;
				WanderingTrader trader = types.get(i).create(level, EntitySpawnReason.EVENT);
				trader.snapTo(gx + 0.5, y, z + 0.5, 180.0F, 0.0F);
				trader.setYHeadRot(180.0F);
				trader.setNoAi(true);
				trader.setDespawnDelay(48000);
				level.addFreshEntity(trader);
				for (int k = 0; k < 2; k++) {
					BlockPos spot = BlockPos.containing(gx + 0.5 + (k == 0 ? -2.4 : 2.4), y, z + 1.8);
					net.minecraft.world.entity.Mob animal = io.github.bubba8587.bubbas_wanderings.wanderer.WandererCompanions.spawn(level, trader, spot, k);
					if (animal == null) {
						animal = EntityTypes.TRADER_LLAMA.create(level, EntitySpawnReason.EVENT);
						animal.snapTo(spot.getX() + 0.5, y, spot.getZ() + 0.5, 180.0F, 0.0F);
						level.addFreshEntity(animal);
						animal.setLeashedTo(trader, true);
					}
					animal.setYRot(180.0F);
					animal.setYHeadRot(180.0F);
					animal.setNoAi(true);
				}
			}
		});
		context.waitTicks(20);
		for (int i = 0; i < names.length; i++) {
			double gx = x - 15 + i * 10 + 0.5;
			aimAt(context, gx, y + 0.9, z + 1.2, gx + 2.5, y + 2.2, z - 5.0);
			context.waitTicks(10);
			context.takeScreenshot("wanderersherd-" + names[i]);
		}
		aimAt(context, x, y + 0.5, z + 1.5, x, y + 7.0, z - 16.0);
		context.waitTicks(10);
		context.takeScreenshot("wanderersherd-all");
	}

	/** Opens each trader's trade screen, scrolled to the bottom (its Wanderite trades), with the last one picked. */
	private static void trades(ClientGameTestContext context, TestServerContext server, TestSingleplayerContext sp) {
		server.runCommand("gamemode survival @p");
		shootTrades(context, server, EntityTypes.WANDERING_TRADER, "wanderitetrades-trader", false);
		shootTrades(context, server, EntityTypes.WANDERING_TRADER, "wanderitetrades-trader-32x", true);
		shootTrades(context, server, Wanderers.WANDERING_EXPLORER, "wanderitetrades-explorer", false);
		shootTrades(context, server, Wanderers.WANDERING_APOTHECARY, "wanderitetrades-apothecary", false);
		shootTrades(context, server, Wanderers.WANDERING_DROVER, "wanderitetrades-drover", false);
	}

	private static void shootTrades(ClientGameTestContext context, TestServerContext server, EntityType<? extends WanderingTrader> type, String shot, boolean big) {
		setPack(context, big);
		server.runOnServer(s -> {
			ServerLevel level = s.overworld();
			var player = s.getPlayerList().getPlayers().getFirst();
			player.getInventory().clearContent();
			player.getInventory().setItem(0, new ItemStack(ModItems.WANDERITE, 12));
			WanderingTrader trader = type.create(level, EntitySpawnReason.COMMAND);
			trader.snapTo(player.getX(), player.getY(), player.getZ() + 2, 180.0F, 0.0F);
			trader.setNoAi(true);
			level.addFreshEntity(trader);
			trader.setTradingPlayer(player);
			trader.openTradingScreen(player, trader.getDisplayName(), 1);
		});
		context.waitFor(mc -> mc.gui.screen() instanceof MerchantScreen, 100);
		context.waitTicks(5);
		context.runOnClient(mc -> mc.gui.screen().mouseScrolled(0, 0, 0, -20));
		context.waitTicks(2);
		// hover the last trade's goods (the window is 854 by 480 at GUI scale 2), so its tooltip names it
		context.getInput().setCursorPos(310, 370);
		context.waitTicks(2);
		context.takeScreenshot(shot);
		context.runOnClient(mc -> mc.player.closeContainer());
		context.waitTicks(2);
		server.runCommand("kill @e[type=!player]");
		setPack(context, false);
	}

	/** Turns the built-in 32x pack on or off and waits for the reload. */
	private static void setPack(ClientGameTestContext context, boolean on) {
		String pack = "bubbas_wanderings:bubbas_wanderings_32x";
		boolean changed = context.computeOnClient(mc -> {
			PackRepository repo = mc.getResourcePackRepository();
			if (repo.getSelectedIds().contains(pack) == on) {
				return false;
			}
			if (on) {
				repo.addPack(pack);
			} else {
				repo.removePack(pack);
			}
			mc.options.updateResourcePacks(repo);
			return true;
		});
		if (changed) {
			context.waitTicks(2);
			context.waitFor(mc -> mc.gui.overlay() == null, 1200);
			context.waitTicks(5);
		}
	}

	private static void placeNpc(WanderingTrader npc, ServerLevel level, double x, double y, double z) {
		if (npc == null) {
			return;
		}
		npc.snapTo(x + 0.5, y, z + 0.5, 180.0F, 0.0F);
		npc.setYHeadRot(180.0F);
		npc.setYBodyRot(180.0F);
		npc.setNoAi(true);
		level.addFreshEntity(npc);
	}

	private static void aimAt(ClientGameTestContext context, double tx, double ty, double tz, double px, double py, double pz) {
		double dx = tx - px;
		double dy = ty - py;
		double dz = tz - pz;
		double horiz = Math.sqrt(dx * dx + dz * dz);
		float yaw = (float) (Math.atan2(-dx, dz) * (180.0 / Math.PI));
		float pitch = (float) (-Math.atan2(dy, horiz) * (180.0 / Math.PI));
		context.runOnClient(mc -> mc.player.snapTo(px, py - 1.62, pz, yaw, pitch));
	}
}
