// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.test;

import java.util.function.Predicate;

import io.github.bubba8587.bubbas_world_tweaks.golem.stoker.StokerGolem;
import io.github.bubba8587.bubbas_world_tweaks.golem.stoker.StokerGolems;
import io.github.bubba8587.bubbas_world_tweaks.golem.stoker.StokerWork;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.ChestBlockEntity;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/** Stoker Golem and its spawn egg by eye, at 16x and 32x, then its working states (client test part "stoker"). */
@SuppressWarnings("UnstableApiUsage")
public class StokerGolemClientGameTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		if (!ClientTests.run("stoker")) {
			return;
		}
		try (TestSingleplayerContext sp = context.worldBuilder()
				.adjustSettings(s -> s.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE))
				.create()) {
			sp.getConnection().waitForChunksRender();
			TestServerContext server = sp.getServer();
			BlockPos base = context.computeOnClient(mc -> mc.player.blockPosition());
			int x = base.getX();
			int y = base.getY() + 12;
			int z = base.getZ();
			server.runCommand("gamerule send_command_feedback false");
			server.runCommand("gamerule spawn_mobs false");
			server.runCommand("gamerule advance_time false");
			server.runCommand("time set 6000");
			server.runCommand("weather clear");
			server.runCommand("gamemode spectator @p");
			server.runCommand("tp @p %d %d %d".formatted(x, y + 2, z - 3));
			context.waitTicks(5);
			server.runCommand("fill %d %d %d %d %d %d minecraft:air".formatted(x - 7, y, z - 7, x + 7, y + 6, z + 7));
			server.runCommand("fill %d %d %d %d %d %d minecraft:polished_andesite".formatted(x - 6, y - 1, z - 6, x + 6, y - 1, z + 6));

			// Built from the blocks the vanilla way, then held still facing the camera
			server.runCommand("setblock %d %d %d minecraft:chiseled_polished_blackstone".formatted(x, y, z));
			server.runCommand("setblock %d %d %d minecraft:carved_pumpkin".formatted(x, y + 1, z));
			context.waitTicks(5);
			int built = server.computeOnServer(s -> s.overworld().getEntities(StokerGolems.STOKER_GOLEM, e -> true).size());
			if (built != 1) {
				throw new AssertionError("expected 1 built stoker golem, found " + built);
			}
			server.runCommand("execute as @e[type=bubbas_world_tweaks:stoker_golem] run data merge entity @s {NoAI:1b}");
			server.runCommand("tp @e[type=bubbas_world_tweaks:stoker_golem] %.1f %d %.1f 180 0".formatted(x + 0.5, y, z + 0.5));
			context.waitTicks(40);

			double gx = x + 0.5;
			double gz = z + 0.5;
			for (boolean x32 : new boolean[] {false, true}) {
				BubbasWorldTweaksClientGameTest.setPack(context, x32);
				String sfx = x32 ? "-32x" : "";
				BubbasWorldTweaksClientGameTest.hud(context, false);
				shot(context, gx, y, gz, 0.0F, 3.0, 1.0, 6.0F, "stoker-front" + sfx);
				shot(context, gx, y, gz, -40.0F, 3.0, 1.3, 14.0F, "stoker-side" + sfx);
				shot(context, gx, y, gz, 25.0F, 1.5, 1.25, 12.0F, "stoker-close" + sfx);
				shot(context, gx, y, gz, 160.0F, 3.0, 1.3, 14.0F, "stoker-back" + sfx);
				// Art shots: profile, from above, the face up close, and far off
				shot(context, gx, y, gz, -90.0F, 3.0, 1.0, 6.0F, "stoker-profile" + sfx);
				shot(context, gx, y, gz, 35.0F, 2.6, 2.6, 42.0F, "stoker-above" + sfx);
				shot(context, gx, y, gz, 10.0F, 1.1, 1.1, 5.0F, "stoker-face" + sfx);
				shot(context, gx, y, gz, -30.0F, 8.0, 1.6, 4.0F, "stoker-far" + sfx);
				BubbasWorldTweaksClientGameTest.hud(context, true);
			}
			BubbasWorldTweaksClientGameTest.setPack(context, false);

			// Spawn egg in hand and in the hotbar
			server.runCommand("gamemode creative @p");
			server.runCommand("item replace entity @p hotbar.0 with bubbas_world_tweaks:stoker_golem_spawn_egg");
			server.runCommand("tp @p %.1f %d %.1f 0 20".formatted(gx, y, gz - 3.0));
			context.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(0));
			for (boolean x32 : new boolean[] {false, true}) {
				BubbasWorldTweaksClientGameTest.setPack(context, x32);
				context.waitTicks(10);
				context.takeScreenshot("stoker-egg" + (x32 ? "-32x" : ""));
			}
			BubbasWorldTweaksClientGameTest.setPack(context, false);
			server.runCommand("item replace entity @p hotbar.0 with minecraft:air");
			server.runCommand("gamemode spectator @p");

			states(context, server, x, y, z);
		}
	}

	/** Lit vs unlit, the held poses, then the real thing: walking to a furnace carrying, and loading it (16x only). */
	private static void states(ClientGameTestContext context, TestServerContext server, int x, int y, int z) {
		double gx = x + 0.5;
		double gz = z + 0.5;
		BubbasWorldTweaksClientGameTest.hud(context, false);

		// Lit (worked a furnace recently) against unlit, in a dim spot so the glow reads
		server.runCommand("time set 18000");
		context.waitTicks(10);
		shot(context, gx, y, gz, 0.0F, 3.0, 1.0, 6.0F, "stoker-unlit");
		server.runOnServer(s -> golem(s).kindle(s.overworld()));
		context.waitTicks(15);
		if (!context.computeOnClient(mc -> clientGolem(mc, StokerGolem::isLit))) {
			throw new AssertionError("kindled stoker golem is not lit on the client");
		}
		shot(context, gx, y, gz, 0.0F, 3.0, 1.0, 6.0F, "stoker-lit");
		shot(context, gx, y, gz, 25.0F, 1.5, 1.25, 12.0F, "stoker-lit-close");

		// Art shots: the glow at night at both resolutions, and the door swung open while it stokes
		for (boolean x32 : new boolean[] {false, true}) {
			BubbasWorldTweaksClientGameTest.setPack(context, x32);
			String sfx = x32 ? "-32x" : "";
			server.runOnServer(s -> golem(s).showAction(StokerGolem.ACTION_NONE));
			context.waitTicks(15);
			shot(context, gx, y, gz, -35.0F, 3.0, 1.3, 12.0F, "stoker-night-lit" + sfx);
			server.runOnServer(s -> golem(s).showAction(StokerGolem.ACTION_STOKING));
			context.waitTicks(17);
			shot(context, gx, y, gz, -20.0F, 2.4, 0.9, 8.0F, "stoker-door-open-night" + sfx);
			server.runCommand("time set 6000");
			context.waitTicks(5);
			shot(context, gx, y, gz, -20.0F, 2.4, 0.9, 8.0F, "stoker-door-open" + sfx);
			server.runCommand("time set 18000");
		}
		BubbasWorldTweaksClientGameTest.setPack(context, false);
		server.runOnServer(s -> golem(s).showAction(StokerGolem.ACTION_NONE));
		server.runCommand("time set 6000");

		// Held poses: carrying, stoking, rummaging
		server.runOnServer(s -> golem(s).setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.RAW_IRON, 8)));
		context.waitTicks(10);
		shot(context, gx, y, gz, -40.0F, 3.0, 1.3, 14.0F, "stoker-carry-pose");
		shot(context, gx, y, gz, -90.0F, 3.0, 1.0, 6.0F, "stoker-carry-profile");
		shot(context, gx, y, gz, 0.0F, 2.2, 1.2, 12.0F, "stoker-carry-front");
		server.runOnServer(s -> {
			golem(s).setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
			golem(s).showAction(StokerGolem.ACTION_STOKING);
		});
		context.waitTicks(17);
		shot(context, gx, y, gz, -60.0F, 3.0, 1.3, 14.0F, "stoker-stoke-pose");
		server.runOnServer(s -> golem(s).showAction(StokerGolem.ACTION_RUMMAGING));
		context.waitTicks(15);
		shot(context, gx, y, gz, -60.0F, 3.0, 1.3, 14.0F, "stoker-rummage-pose");
		server.runOnServer(s -> golem(s).showAction(StokerGolem.ACTION_NONE));

		// Working for real: a chest of raw iron and coal to its left, a furnace to its right
		BlockPos chestPos = new BlockPos(x - 3, y, z + 2);
		BlockPos furnacePos = new BlockPos(x + 3, y, z + 2);
		server.runCommand("setblock %d %d %d minecraft:chest[facing=north]".formatted(chestPos.getX(), chestPos.getY(), chestPos.getZ()));
		server.runCommand("setblock %d %d %d minecraft:furnace[facing=north]".formatted(furnacePos.getX(), furnacePos.getY(), furnacePos.getZ()));
		server.runOnServer(s -> {
			if (s.overworld().getBlockEntity(chestPos) instanceof ChestBlockEntity chest) {
				chest.setItem(0, new ItemStack(Items.RAW_IRON, 8));
				chest.setItem(1, new ItemStack(Items.COAL, 4));
			}
			StokerGolem golem = golem(s);
			golem.setWorkRange(8);
			golem.setNoAi(false);
		});
		freezeWhen(context, server, g -> g.task() != null && g.task().transfer() == StokerWork.Transfer.LOAD && !g.getMainHandItem().isEmpty()
				&& g.getX() > x + 0.5);
		shotAt(context, x + 0.5, y, z - 2.0, 0.0F, 1.6, 15.0F, "stoker-walking-carrying");
		server.runOnServer(s -> s.tickRateManager().setFrozen(false));
		freezeWhen(context, server, g -> g.action() == StokerGolem.ACTION_STOKING);
		shotAt(context, furnacePos.getX() - 1.5, y, furnacePos.getZ() - 2.5, -35.0F, 1.6, 15.0F, "stoker-loading");
		server.runOnServer(s -> s.tickRateManager().setFrozen(false));
		freezeWhen(context, server, g -> g.isLit() && g.action() == StokerGolem.ACTION_NONE);
		server.runOnServer(s -> s.tickRateManager().setFrozen(false));
		BubbasWorldTweaksClientGameTest.hud(context, true);
	}

	/** Runs the server until the golem matches, then freezes it there. */
	private static void freezeWhen(ClientGameTestContext context, TestServerContext server, Predicate<StokerGolem> when) {
		for (int i = 0; i < 1200; i++) {
			if (server.computeOnServer(s -> {
				if (!when.test(golem(s))) {
					return false;
				}
				s.tickRateManager().setFrozen(true);
				return true;
			})) {
				context.waitTicks(3);
				return;
			}
			context.waitTick();
		}
		throw new AssertionError("stoker golem never got to the expected state");
	}

	private static boolean clientGolem(net.minecraft.client.Minecraft mc, Predicate<StokerGolem> test) {
		return mc.level.getEntitiesOfClass(StokerGolem.class, mc.player.getBoundingBox().inflate(16)).stream().anyMatch(test);
	}

	private static StokerGolem golem(MinecraftServer server) {
		return server.overworld().getEntities(StokerGolems.STOKER_GOLEM, e -> true).getFirst();
	}

	/** Camera at a yaw around the golem, dist blocks away, eye height above its feet. */
	private static void shot(ClientGameTestContext context, double gx, int gy, double gz, float yaw, double dist, double eye, float pitch,
			String name) {
		double rad = Math.toRadians(yaw);
		shotAt(context, gx + Math.sin(rad) * dist, gy, gz - Math.cos(rad) * dist, yaw, eye, pitch, name);
	}

	/** Camera at a fixed spot. */
	private static void shotAt(ClientGameTestContext context, double cx, int gy, double cz, float yaw, double eye, float pitch, String name) {
		context.runOnClient(mc -> mc.player.snapTo(cx, gy + eye - mc.player.getEyeHeight(), cz, yaw, pitch));
		context.waitTicks(4);
		context.takeScreenshot(name);
	}
}
