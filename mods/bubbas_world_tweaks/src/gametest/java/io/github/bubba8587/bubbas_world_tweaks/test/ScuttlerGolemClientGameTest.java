// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.test;

import java.util.function.Predicate;

import io.github.bubba8587.bubbas_world_tweaks.golem.scuttler.ScuttlerGolem;
import io.github.bubba8587.bubbas_world_tweaks.golem.scuttler.ScuttlerGolems;
import io.github.bubba8587.bubbas_world_tweaks.golem.scuttler.ScuttlerTransit;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/** Scuttler Golem and its spawn egg by eye, at 16x and 32x, plus carrying, sinking and surfacing (client test part "scuttler"). */
@SuppressWarnings("UnstableApiUsage")
public class ScuttlerGolemClientGameTest implements FabricClientGameTest {
	/** Ticks into sinking or surfacing for the mid-way shots. */
	private static final int MID_TICKS = 14;

	@Override
	public void runTest(ClientGameTestContext context) {
		if (!ClientTests.run("scuttler")) {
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
			server.runCommand("fill %d %d %d %d %d %d minecraft:air".formatted(x - 6, y, z - 6, x + 6, y + 6, z + 6));
			server.runCommand("fill %d %d %d %d %d %d minecraft:polished_andesite".formatted(x - 5, y - 1, z - 5, x + 5, y - 1, z + 5));

			// Built from the blocks the vanilla way, then held still facing the camera
			server.runCommand("setblock %d %d %d minecraft:sculk".formatted(x, y, z));
			server.runCommand("setblock %d %d %d minecraft:sculk".formatted(x, y, z + 1));
			server.runCommand("setblock %d %d %d minecraft:carved_pumpkin".formatted(x, y, z - 1));
			context.waitTicks(5);
			int built = server.computeOnServer(s -> s.overworld().getEntities(ScuttlerGolems.SCUTTLER_GOLEM, e -> true).size());
			if (built != 1) {
				throw new AssertionError("expected 1 built scuttler golem, found " + built);
			}
			server.runCommand("execute as @e[type=bubbas_world_tweaks:scuttler_golem] run data merge entity @s {NoAI:1b}");
			server.runCommand("tp @e[type=bubbas_world_tweaks:scuttler_golem] %.1f %d %.1f 180 0".formatted(x + 0.5, y, z + 0.5));
			context.waitTicks(40);

			double gx = x + 0.5;
			double gz = z + 0.5;
			for (boolean x32 : new boolean[] {false, true}) {
				BubbasWorldTweaksClientGameTest.setPack(context, x32);
				String sfx = x32 ? "-32x" : "";
				BubbasWorldTweaksClientGameTest.hud(context, false);
				shot(context, gx, y, gz, 0.0F, 2.6, 0.9, 15.0F, "scuttler-front" + sfx);
				shot(context, gx, y, gz, -60.0F, 2.6, 1.0, 18.0F, "scuttler-side" + sfx);
				shot(context, gx, y, gz, 25.0F, 1.5, 1.0, 30.0F, "scuttler-close" + sfx);
				shot(context, gx, y, gz, 160.0F, 2.6, 1.0, 18.0F, "scuttler-back" + sfx);
				BubbasWorldTweaksClientGameTest.hud(context, true);
			}
			BubbasWorldTweaksClientGameTest.setPack(context, false);

			// Spawn egg in hand and in the hotbar
			server.runCommand("gamemode creative @p");
			server.runCommand("item replace entity @p hotbar.0 with bubbas_world_tweaks:scuttler_golem_spawn_egg");
			server.runCommand("tp @p %.1f %d %.1f 0 20".formatted(gx, y, gz - 3.0));
			context.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(0));
			for (boolean x32 : new boolean[] {false, true}) {
				BubbasWorldTweaksClientGameTest.setPack(context, x32);
				context.waitTicks(10);
				context.takeScreenshot("scuttler-egg" + (x32 ? "-32x" : ""));
			}
			BubbasWorldTweaksClientGameTest.setPack(context, false);

			art(context, server, x, y, z);
			states(context, server, x, y, z);
		}
	}

	/** The final design by eye: carrying from every side, close face, top, far, night, walking, empty. */
	private static void art(ClientGameTestContext context, TestServerContext server, int x, int y, int z) {
		double gx = x + 0.5;
		double gz = z + 0.5;
		server.runCommand("item replace entity @p hotbar.0 with minecraft:air");
		server.runCommand("gamemode spectator @p");
		BubbasWorldTweaksClientGameTest.hud(context, false);
		server.runOnServer(s -> golem(s).setCarried(new ItemStack(Items.BARREL)));
		context.waitTicks(5);
		for (boolean x32 : new boolean[] {false, true}) {
			BubbasWorldTweaksClientGameTest.setPack(context, x32);
			String sfx = x32 ? "-32x" : "";
			shot(context, gx, y, gz, 0.0F, 4.2, 1.5, 12.0F, "scuttler-art-front" + sfx);
			shot(context, gx, y, gz, -90.0F, 4.2, 1.5, 12.0F, "scuttler-art-side" + sfx);
			shot(context, gx, y, gz, 180.0F, 4.2, 1.5, 12.0F, "scuttler-art-back" + sfx);
			shot(context, gx, y, gz, 180.0F, 2.6, 1.0, 12.0F, "scuttler-art-rear" + sfx);
			shot(context, gx, y, gz, 140.0F, 3.0, 1.4, 18.0F, "scuttler-art-rear34" + sfx);
			shot(context, gx, y, gz, -90.0F, 2.8, 0.8, 8.0F, "scuttler-art-side-close" + sfx);
			shot(context, gx, y, gz, -40.0F, 4.2, 2.3, 22.0F, "scuttler-art-34" + sfx);
			shot(context, gx, y, gz, 15.0F, 2.0, 0.9, 12.0F, "scuttler-art-face" + sfx);
			shot(context, gx, y, gz, 0.0F, 0.8, 4.6, 80.0F, "scuttler-art-top" + sfx);
			shot(context, gx, y, gz, -30.0F, 9.0, 2.6, 14.0F, "scuttler-art-far" + sfx);
		}
		BubbasWorldTweaksClientGameTest.setPack(context, false);
		shot(context, gx, y, gz, 30.0F, 2.6, 0.4, -5.0F, "scuttler-art-low");

		// Night
		server.runCommand("time set 18000");
		context.waitTicks(5);
		shot(context, gx, y, gz, -40.0F, 4.2, 2.3, 22.0F, "scuttler-art-night");
		server.runCommand("time set 6000");

		// Walking: moved a little every tick so the client runs its gait
		for (int i = 0; i < 24; i++) {
			double px = gx - 1.5 + i * 0.12;
			server.runCommand("tp @e[type=bubbas_world_tweaks:scuttler_golem] %.2f %d %.1f -90 0".formatted(px, y, gz));
			if (i == 0) {
				context.runOnClient(mc -> mc.player.snapTo(gx + 2.6, y + 1.8 - mc.player.getEyeHeight(), gz - 3.4, 37.0F, 18.0F));
			}
			if (i == 14 || i == 19) {
				context.takeScreenshot("scuttler-art-walk-" + (i == 14 ? "a" : "b"));
			}
			if (i == 20) {
				context.runOnClient(mc -> mc.player.snapTo(px - 2.4, y + 1.5 - mc.player.getEyeHeight(), gz + 1.9, -129.0F, 18.0F));
			}
			if (i == 23) {
				context.takeScreenshot("scuttler-art-walk-rear");
			}
			context.waitTick();
		}
		server.runCommand("tp @e[type=bubbas_world_tweaks:scuttler_golem] %.1f %d %.1f 180 0".formatted(gx, y, gz));
		context.waitTicks(30);

		// Empty: the tray with nothing on it
		server.runOnServer(s -> golem(s).setCarried(ItemStack.EMPTY));
		context.waitTicks(5);
		for (boolean x32 : new boolean[] {false, true}) {
			BubbasWorldTweaksClientGameTest.setPack(context, x32);
			String sfx = x32 ? "-32x" : "";
			shot(context, gx, y, gz, -40.0F, 3.6, 2.2, 28.0F, "scuttler-art-empty-34" + sfx);
		}
		BubbasWorldTweaksClientGameTest.setPack(context, false);
		BubbasWorldTweaksClientGameTest.hud(context, true);
	}

	/** Behaviour states (16x): carrying a barrel, sinking in mid-way, surfacing at the drop-off mid-way, the barrel set down. */
	private static void states(ClientGameTestContext context, TestServerContext server, int x, int y, int z) {
		double gx = x + 0.5;
		double gz = z + 0.5;
		server.runCommand("item replace entity @p hotbar.0 with minecraft:air");
		server.runCommand("gamemode spectator @p");
		BubbasWorldTweaksClientGameTest.hud(context, false);

		// Carrying a barrel on its back
		server.runOnServer(s -> golem(s).setCarried(new ItemStack(Items.BARREL)));
		context.waitTicks(5);
		if (!context.computeOnClient(mc -> mc.level.getEntitiesOfClass(ScuttlerGolem.class, mc.player.getBoundingBox().inflate(16))
				.stream().anyMatch(ScuttlerGolem::isCarrying))) {
			throw new AssertionError("client golem is not carrying the barrel");
		}
		shot(context, gx, y, gz, 0.0F, 2.6, 1.1, 18.0F, "scuttler-carrying");
		shot(context, gx, y, gz, -60.0F, 2.6, 1.2, 22.0F, "scuttler-carrying-side");
		shot(context, gx, y, gz, 140.0F, 2.2, 1.6, 35.0F, "scuttler-carrying-back");

		// Two rune-matched 2x2 sculk patches and ceiling rune blocks over pickup and drop-off spots
		BlockPos pickup = new BlockPos(x - 3, y, z);
		BlockPos dropoff = new BlockPos(x + 3, y, z);
		BlockPos patch1 = new BlockPos(x - 1, y - 1, z - 1);
		BlockPos patch2 = new BlockPos(x + 1, y - 1, z + 1);
		server.runCommand("setblock %d %d %d minecraft:barrel[facing=up]".formatted(pickup.getX(), pickup.getY(), pickup.getZ()));
		server.runCommand("setblock %d %d %d minecraft:stone".formatted(pickup.getX(), pickup.getY() + 3, pickup.getZ()));
		server.runCommand("setblock %d %d %d minecraft:stone".formatted(dropoff.getX(), dropoff.getY() + 3, dropoff.getZ()));
		server.runCommand("fill %d %d %d %d %d %d minecraft:sculk".formatted(patch1.getX(), patch1.getY(), patch1.getZ(), patch1.getX() + 1, patch1.getY(), patch1.getZ() + 1));
		server.runCommand("fill %d %d %d %d %d %d minecraft:sculk".formatted(patch2.getX(), patch2.getY(), patch2.getZ(), patch2.getX() + 1, patch2.getY(), patch2.getZ() + 1));
		server.runOnServer(s -> {
			net.minecraft.server.level.ServerLevel level = s.overworld();
			TestScuttlerRunes.carve(level, patch1, net.minecraft.core.Direction.UP, 1);
			TestScuttlerRunes.carve(level, patch2, net.minecraft.core.Direction.UP, 1);
			TestScuttlerRunes.carve(level, pickup.above(3), net.minecraft.core.Direction.DOWN, 0);
			TestScuttlerRunes.carve(level, dropoff.above(3), net.minecraft.core.Direction.DOWN, 0);
			if (level.getBlockEntity(pickup) instanceof net.minecraft.world.Container barrel) {
				for (int i = 0; i < barrel.getContainerSize(); i++) {
					barrel.setItem(i, new ItemStack(net.minecraft.world.item.Items.COBBLESTONE, 64));
				}
			}
			ScuttlerGolem g = golem(s);
			g.setCarried(ItemStack.EMPTY);
			g.assignHomePatch(level, patch1);
		});
		waitFor(context, server, g -> g.phase() == ScuttlerGolem.State.SINKING && g.sunk(0.0F) > 0.0F, "never started sinking");
		context.waitTicks(MID_TICKS);
		server.runOnServer(s -> s.tickRateManager().setFrozen(true));
		context.waitTicks(3);
		shot(context, gx, y, gz, -60.0F, 2.6, 1.0, 20.0F, "scuttler-sinking");
		shot(context, gx, y, gz, 0.0F, 2.6, 1.0, 20.0F, "scuttler-sinking-front");
		server.runOnServer(s -> s.tickRateManager().setFrozen(false));

		// Underground, then due: it climbs out beside the drop-off
		for (int i = 0; i < 200 && !server.computeOnServer(s -> golemOrNull(s) == null); i++) {
			context.waitTick();
		}
		server.runOnServer(s -> {
			ScuttlerTransit transit = ScuttlerTransit.get(s.overworld());
			if (transit.travellers().isEmpty()) {
				throw new AssertionError("golem vanished without going into transit");
			}
			transit.arriveNow(s.overworld(), transit.travellers().getFirst().id);
		});
		waitFor(context, server, g -> g.phase() == ScuttlerGolem.State.SURFACING, "never surfaced");
		context.waitTicks(MID_TICKS);
		server.runOnServer(s -> s.tickRateManager().setFrozen(true));
		context.waitTicks(3);
		Vec3 at = server.computeOnServer(s -> golem(s).position());
		shot(context, at.x, (int) Math.floor(at.y), at.z, -60.0F, 2.6, 1.0, 20.0F, "scuttler-surfacing");
		shot(context, at.x, (int) Math.floor(at.y), at.z, 30.0F, 2.6, 1.0, 20.0F, "scuttler-surfacing-front");
		server.runOnServer(s -> s.tickRateManager().setFrozen(false));

		// Barrel set down on the drop-off, golem digging back in
		BlockPos spot = dropoff.above();
		for (int i = 0; i < 200 && !server.computeOnServer(s -> s.overworld().getBlockState(spot).is(Blocks.BARREL)); i++) {
			context.waitTick();
		}
		if (!server.computeOnServer(s -> s.overworld().getBlockState(spot).is(Blocks.BARREL))) {
			throw new AssertionError("barrel was not set down on the drop-off");
		}
		context.waitTicks(4);
		shot(context, spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, -30.0F, 3.0, 1.4, 22.0F, "scuttler-delivered");
		BubbasWorldTweaksClientGameTest.hud(context, true);
	}

	private static void waitFor(ClientGameTestContext context, TestServerContext server, Predicate<ScuttlerGolem> test, String failure) {
		for (int i = 0; i < 400; i++) {
			if (server.computeOnServer(s -> {
				ScuttlerGolem g = golemOrNull(s);
				return g != null && test.test(g);
			})) {
				return;
			}
			context.waitTick();
		}
		throw new AssertionError(failure);
	}

	private static @Nullable ScuttlerGolem golemOrNull(MinecraftServer server) {
		var all = server.overworld().getEntities(ScuttlerGolems.SCUTTLER_GOLEM, e -> true);
		return all.isEmpty() ? null : all.getFirst();
	}

	private static ScuttlerGolem golem(MinecraftServer server) {
		ScuttlerGolem golem = golemOrNull(server);
		if (golem == null) {
			throw new AssertionError("no scuttler golem in the world");
		}
		return golem;
	}

	/** Camera at a yaw around a point, dist blocks away, eye height above its feet. */
	private static void shot(ClientGameTestContext context, double gx, int gy, double gz, float yaw, double dist, double eye, float pitch,
			String name) {
		double rad = Math.toRadians(yaw);
		double cx = gx + Math.sin(rad) * dist;
		double cz = gz - Math.cos(rad) * dist;
		context.runOnClient(mc -> mc.player.snapTo(cx, gy + eye - mc.player.getEyeHeight(), cz, yaw, pitch));
		context.waitTicks(4);
		context.takeScreenshot(name);
	}
}
