// dte:C1,B15,B16,B17
package io.github.bubba8587.bubbas_reworked_mobs.test;

import java.util.List;
import java.util.function.Function;

import io.github.bubba8587.bubbas_reworked_mobs.bosspiglin.BossPiglins;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/**
 * The zombified Boss Piglin by eye (specs/boss-piglin.md; client part {@code zombifiedboss}). A row on a blackstone
 * platform in the sky: a vanilla zombified piglin, the zombified boss, the living Boss Piglin; behind them a zombified
 * boss with no armour (the bare skin and ragged cape). Shots: zombifiedboss-front, -side, -face, -angry, -skin-front,
 * -skin-back, each again with -32x, and zombifiedboss-egg (the spawn eggs in the hotbar).
 */
@SuppressWarnings("UnstableApiUsage")
public class ZombifiedBossPiglinClientGameTest implements FabricClientGameTest {
	private static final String PACK_32X = "bubbas_reworked_mobs:bubbas_reworked_mobs_32x";
	/** The side-view row stands this far east of the front row. */
	private static final int SIDE_ROW = 20;

	@Override
	public void runTest(ClientGameTestContext context) {
		if (!ClientTests.run("zombifiedboss")) {
			return;
		}
		try (TestSingleplayerContext sp = context.worldBuilder()
				.adjustSettings(s -> s.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE))
				.create()) {
			sp.getConnection().waitForChunksRender();
			TestServerContext server = sp.getServer();
			BlockPos base = context.computeOnClient(mc -> mc.player.blockPosition());
			int x = base.getX();
			int y = base.getY() + 20;
			int z = base.getZ();
			server.runCommand("gamerule send_command_feedback false");
			server.runCommand("gamerule spawn_mobs false");
			server.runCommand("gamerule advance_time false");
			server.runCommand("time set noon");
			server.runCommand("weather clear");
			server.runCommand("effect give @p minecraft:night_vision infinite 0 true");
			server.runCommand("tp @p %d %d %d".formatted(x, y + 2, z - 8));
			context.waitTicks(5);
			server.runCommand("fill %d %d %d %d %d %d minecraft:polished_blackstone".formatted(x - 12, y - 1, z - 12, x + 32, y - 1, z + 16));
			server.runCommand("gamemode spectator @p");
			context.waitTicks(5);

			// the row (facing the camera, north), the same row 20 east turned to show its left side, and the bare one behind
			onServer(server, level -> {
				for (int i = 0; i < 2; i++) {
					float yaw = i == 0 ? 180.0F : 90.0F;
					int dx = i * SIDE_ROW;
					place(level, EntityTypes.ZOMBIFIED_PIGLIN, x + dx - 3.0, y, z + 0.5, yaw, m -> { });
					place(level, BossPiglins.ZOMBIFIED_BOSS_PIGLIN, x + dx + 0.5, y, z + 0.5, yaw, m -> { });
					place(level, BossPiglins.BOSS_PIGLIN, x + dx + 4.5, y, z + 0.5, yaw, boss -> boss.setImmuneToZombification(true));
				}
				place(level, BossPiglins.ZOMBIFIED_BOSS_PIGLIN, x + 0.5, y, z + 9.5, 180.0F, bare -> {
					for (EquipmentSlot slot : EquipmentSlot.values()) {
						bare.setItemSlot(slot, ItemStack.EMPTY);
					}
				});
				return null;
			});
			context.waitTicks(30);
			shots(context, server, x, y, z, "");
			setPack(context, true);
			shots(context, server, x, y, z, "-32x");
			setPack(context, false);

			// the spawn eggs in the hotbar: the boss's, the zombified boss's, vanilla's zombified piglin
			server.runCommand("gamemode creative @p");
			server.runCommand("item replace entity @p hotbar.0 with bubbas_reworked_mobs:boss_piglin_spawn_egg");
			server.runCommand("item replace entity @p hotbar.1 with bubbas_reworked_mobs:zombified_boss_piglin_spawn_egg");
			server.runCommand("item replace entity @p hotbar.2 with minecraft:zombified_piglin_spawn_egg");
			context.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(1));
			tp(context, server, x + 0.5, y + 0.4, z - 8.5, 180.0F, 0.0F);
			context.waitTicks(5);
			context.takeScreenshot("zombifiedboss-egg");
		}
	}

	private static void shots(ClientGameTestContext context, TestServerContext server, int x, int y, int z, String suffix) {
		tp(context, server, x + 1.0, y + 0.8, z - 7.5, 0.0F, 6.0F);
		context.takeScreenshot("zombifiedboss-front" + suffix);
		tp(context, server, x + 0.5, y + 0.6, z - 3.0, 0.0F, 2.0F);
		context.takeScreenshot("zombifiedboss-face" + suffix);
		tp(context, server, x + SIDE_ROW + 1.0, y + 0.8, z - 7.5, 0.0F, 6.0F);
		context.takeScreenshot("zombifiedboss-side" + suffix);
		onServer(server, level -> {
			mobs(level, x, y, z).forEach(m -> m.setAggressive(true));
			return null;
		});
		context.waitTicks(5);
		tp(context, server, x + 1.0, y + 0.8, z - 7.5, 0.0F, 6.0F);
		context.takeScreenshot("zombifiedboss-angry" + suffix);
		onServer(server, level -> {
			mobs(level, x, y, z).forEach(m -> m.setAggressive(false));
			return null;
		});
		tp(context, server, x + 0.5, y + 0.6, z + 5.5, 0.0F, 6.0F);
		context.takeScreenshot("zombifiedboss-skin-front" + suffix);
		tp(context, server, x + 0.5, y + 0.6, z + 13.5, 180.0F, 6.0F);
		context.takeScreenshot("zombifiedboss-skin-back" + suffix);
	}

	/** A still, silent mob; {@code setup} runs before it is added (equipment changes after that aren't sent to a client already tracking it). */
	private static <T extends Mob> T place(ServerLevel level, EntityType<T> type, double x, double y, double z, float yaw, java.util.function.Consumer<T> setup) {
		T mob = type.create(level, EntitySpawnReason.COMMAND);
		mob.snapTo(x, y, z, yaw, 0.0F);
		mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), EntitySpawnReason.COMMAND, null);
		mob.setYHeadRot(yaw);
		mob.setYBodyRot(yaw);
		mob.setNoAi(true);
		mob.setSilent(true);
		mob.setPersistenceRequired();
		if (mob instanceof net.minecraft.world.entity.monster.zombie.Zombie zombie) {
			zombie.setBaby(false);
		}
		setup.accept(mob);
		level.addFreshEntity(mob);
		return mob;
	}

	private static List<Mob> mobs(ServerLevel level, int x, int y, int z) {
		return level.getEntitiesOfClass(Mob.class, new net.minecraft.world.phys.AABB(x - 8, y - 2, z - 4, x + 9, y + 5, z + 4), m -> true);
	}

	private static <T> T onServer(TestServerContext server, Function<ServerLevel, T> action) {
		return server.computeOnServer(s -> action.apply(s.overworld()));
	}

	private static void tp(ClientGameTestContext context, TestServerContext server, double x, double y, double z, float yaw, float pitch) {
		server.runCommand("tp @p %.2f %.2f %.2f %.1f %.1f".formatted(x, y, z, yaw, pitch));
		context.waitFor(mc -> Math.abs(mc.player.getX() - x) < 0.01 && Math.abs(mc.player.getZ() - z) < 0.01);
		context.waitTicks(3);
	}

	private static void setPack(ClientGameTestContext context, boolean on) {
		boolean changed = context.computeOnClient(mc -> {
			PackRepository repo = mc.getResourcePackRepository();
			if (!repo.getAvailableIds().contains(PACK_32X)) {
				throw new AssertionError("no resource pack " + PACK_32X + "; available: " + repo.getAvailableIds());
			}
			if (repo.getSelectedIds().contains(PACK_32X) == on) {
				return false;
			}
			if (on) {
				repo.addPack(PACK_32X);
			} else {
				repo.removePack(PACK_32X);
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
}
