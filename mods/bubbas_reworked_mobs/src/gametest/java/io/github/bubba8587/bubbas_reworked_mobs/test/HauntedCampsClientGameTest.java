// dte:C1,C6,B22
package io.github.bubba8587.bubbas_reworked_mobs.test;

import io.github.bubba8587.bubbas_reworked_mobs.camp.CampCommand;
import io.github.bubba8587.bubbas_reworked_mobs.camp.CampKind;
import io.github.bubba8587.bubbas_reworked_mobs.camp.CampPiece;
import io.github.bubba8587.bubbas_reworked_mobs.camp.CampSite;
import io.github.bubba8587.bubbas_reworked_mobs.camp.CampSites;
import io.github.bubba8587.bubbas_reworked_mobs.camp.CampTuning;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/**
 * Haunted camps by eye (specs/monster-camps/haunted.md; client part {@code hauntedcamps}): a normal and a haunted
 * skeleton camp side by side from above (haunted-camps-above), the haunted one close with its ghostly roster by a lit
 * fire (haunted-camp-close), a white banner up close (haunted-banner), and the roster at night (haunted-camp-night).
 */
@SuppressWarnings("UnstableApiUsage")
public class HauntedCampsClientGameTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		if (ClientTests.run("hauntedirregular")) {
			irregular(context);
		}
		if (!ClientTests.run("hauntedcamps")) {
			return;
		}
		try (TestSingleplayerContext sp = context.worldBuilder().adjustSettings(s -> s.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE)).create()) {
			sp.getConnection().waitForChunksRender();
			TestServerContext server = sp.getServer();
			server.runCommand("gamerule send_command_feedback false");
			server.runCommand("gamerule spawn_mobs false");
			server.runCommand("gamerule advance_time false");
			server.runCommand("time set 2000");
			server.runCommand("weather clear");
			server.runCommand("gamemode spectator @p");
			BlockPos base = context.computeOnClient(mc -> mc.player.blockPosition());
			BlockPos normalAt = base.offset(0, 0, 0);
			BlockPos hauntedAt = base.offset(30, 0, 0);
			tp(context, server, base.getX() + 15.5, base.getY() + 30, base.getZ() - 20.5, 0, 50);
			sp.getConnection().waitForChunksRender();
			CampPiece normal = server.computeOnServer(s -> CampCommand.build(s.overworld(), normalAt, CampKind.SKELETON, CampTuning.Size.MEDIUM, 301L));
			CampPiece haunted = server.computeOnServer(s -> CampCommand.build(s.overworld(), hauntedAt, CampKind.SKELETON, CampTuning.Size.MEDIUM, 301L));
			BlockPos hc = haunted.centre();
			BlockPos banner = server.computeOnServer(s -> {
				var level = s.overworld();
				for (CampSite site : CampSites.all(level)) {
					if (site.centre().equals(hc)) {
						CampSites.recheck(level, site);
						CampSites.haunt(level, site);
						level.setBlock(hc.offset(-3, 1, 2), Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true), 3);
						return site.keys().stream().filter(k -> k.state().getBlock() instanceof net.minecraft.world.level.block.BannerBlock).map(CampSite.Key::pos)
								.findFirst().orElse(hc);
					}
				}
				return hc;
			});
			BlockPos nc = normal.centre();
			tp(context, server, (nc.getX() + hc.getX()) / 2.0 + 0.5, nc.getY() + 7, nc.getZ() - 20.5, 0, 14);
			sp.getConnection().waitForChunksRender();
			context.takeScreenshot("haunted-camps-above");
			tp(context, server, banner.getX() + 3.5, banner.getY() + 1.0, banner.getZ() + 0.5, 90, 0);
			context.takeScreenshot("haunted-banner");
			tp(context, server, banner.getX() + 0.5, banner.getY() + 1.0, banner.getZ() - 2.5, 0, 0);
			context.takeScreenshot("haunted-banner-front");
			// A survival player (unseen, unhurt) near the haunted camp brings its roster out, ghostly, though its fire burns.
			server.runCommand("time set 13000");
			server.runCommand("gamemode survival @p");
			server.runCommand("effect give @p minecraft:invisibility infinite 0 true");
			server.runCommand("effect give @p minecraft:resistance infinite 4 true");
			tp(context, server, hc.getX() + 8.5, hc.getY() + 2.5, hc.getZ() - 8.5, 45, 12);
			context.waitTicks(80);
			context.takeScreenshot("haunted-camp-close");
			server.runCommand("time set midnight");
			tp(context, server, hc.getX() + 8.5, hc.getY() + 2.5, hc.getZ() - 8.5, 45, 12);
			context.waitTicks(40);
			context.takeScreenshot("haunted-camp-night");
		}
	}

	/**
	 * The haunted versions that aren't a plain camp roster (client part {@code hauntedirregular}): a lineup of a pillager
	 * captain with the white banner, a pillager, a vindicator, a piglin brute, a skeleton on a zombie horse and a Boss Piglin,
	 * by day and night (haunted-lineup, haunted-lineup-night); and a Nether outpost whose boss was slain before it turned,
	 * his ghost back on the throne among the ghostly roster (haunted-outpost, haunted-outpost-throne).
	 */
	private static void irregular(ClientGameTestContext context) {
		try (TestSingleplayerContext sp = context.worldBuilder().adjustSettings(s -> s.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE)).create()) {
			sp.getConnection().waitForChunksRender();
			TestServerContext server = sp.getServer();
			server.runCommand("gamerule send_command_feedback false");
			server.runCommand("gamerule spawn_mobs false");
			server.runCommand("gamerule advance_time false");
			server.runCommand("time set 2000");
			server.runCommand("weather clear");
			server.runCommand("gamemode spectator @p");
			BlockPos base = context.computeOnClient(mc -> mc.player.blockPosition());
			server.runOnServer(s -> {
				var level = s.overworld();
				net.minecraft.world.entity.EntityType<?>[] kinds = {net.minecraft.world.entity.EntityTypes.PILLAGER, net.minecraft.world.entity.EntityTypes.PILLAGER,
						net.minecraft.world.entity.EntityTypes.VINDICATOR, net.minecraft.world.entity.EntityTypes.PIGLIN_BRUTE,
						net.minecraft.world.entity.EntityTypes.ZOMBIE_HORSE, io.github.bubba8587.bubbas_reworked_mobs.bosspiglin.BossPiglins.BOSS_PIGLIN};
				for (int i = 0; i < kinds.length; i++) {
					var mob = (net.minecraft.world.entity.Mob) kinds[i].create(level, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
					mob.snapTo(base.getX() - 7.5 + i * 3.0, base.getY(), base.getZ() + 6.5, 180.0F, 0.0F);
					mob.setYHeadRot(180.0F);
					mob.setYBodyRot(180.0F);
					mob.setNoAi(true);
					mob.setPersistenceRequired();
					if (mob instanceof net.minecraft.world.entity.monster.piglin.AbstractPiglin piglin) {
						piglin.setImmuneToZombification(true);
					}
					if (i == 0) {
						mob.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, io.github.bubba8587.bubbas_reworked_mobs.camp.CampHaunting.banner(level.registryAccess()));
						mob.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.CROSSBOW));
					} else if (i == 1) {
						mob.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.CROSSBOW));
					} else if (i == 2) {
						mob.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_AXE));
					} else if (i == 3) {
						mob.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.GOLDEN_AXE));
					}
					level.addFreshEntity(mob);
					io.github.bubba8587.bubbas_reworked_mobs.camp.CampHaunting.mark(mob);
					if (i == 4) {
						var rider = net.minecraft.world.entity.EntityTypes.SKELETON.create(level, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
						rider.snapTo(mob.getX(), mob.getY(), mob.getZ(), 180.0F, 0.0F);
						rider.setNoAi(true);
						rider.setPersistenceRequired();
						rider.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BOW));
						level.addFreshEntity(rider);
						rider.startRiding(mob, true, true);
						io.github.bubba8587.bubbas_reworked_mobs.camp.CampHaunting.mark(rider);
					}
				}
			});
			tp(context, server, base.getX() + 0.5, base.getY() + 1.4, base.getZ() + 0.5, 0, 8);
			context.waitTicks(20);
			context.takeScreenshot("haunted-lineup");
			server.runCommand("time set midnight");
			context.waitTicks(10);
			context.takeScreenshot("haunted-lineup-night");
			server.runCommand("time set 2000");
			// A Nether outpost (built in the Overworld, its piglins kept from zombifying) whose boss was slain, then haunted
			BlockPos outpostAt = base.offset(60, 0, 0);
			tp(context, server, outpostAt.getX() + 0.5, outpostAt.getY() + 30, outpostAt.getZ() - 30.5, 0, 40);
			sp.getConnection().waitForChunksRender();
			CampPiece outpost = server.computeOnServer(s -> CampCommand.build(s.overworld(), outpostAt, CampKind.PIGLIN, CampTuning.Size.MEDIUM, 5L));
			BlockPos oc = outpost.centre();
			net.minecraft.world.phys.Vec3 seat = server.computeOnServer(s -> {
				var level = s.overworld();
				for (CampSite site : CampSites.all(level)) {
					if (site.centre().equals(oc)) {
						CampSites.recheck(level, site);
						io.github.bubba8587.bubbas_reworked_mobs.camp.CampRoster.spawn(level, site);
						io.github.bubba8587.bubbas_reworked_mobs.bosspiglin.BossPiglin.of(level, site).forEach(net.minecraft.world.entity.Entity::discard);
						CampSites.haunt(level, site);
						for (var mob : io.github.bubba8587.bubbas_reworked_mobs.camp.CampRoster.spawn(level, site)) {
							if (mob instanceof net.minecraft.world.entity.monster.piglin.AbstractPiglin piglin) {
								piglin.setImmuneToZombification(true);
							}
						}
						io.github.bubba8587.bubbas_reworked_mobs.bosspiglin.BossPiglins.seat(level, site);
						return site.throne() != null ? site.throne().seat() : net.minecraft.world.phys.Vec3.atCenterOf(oc);
					}
				}
				return net.minecraft.world.phys.Vec3.atCenterOf(oc);
			});
			tp(context, server, oc.getX() + 9.5, oc.getY() + 7.0, oc.getZ() - 9.5, 45, 28);
			context.waitTicks(40);
			context.takeScreenshot("haunted-outpost");
			tp(context, server, seat.x + 3.0, seat.y + 2.0, seat.z - 3.0, 45, 22);
			context.waitTicks(20);
			context.takeScreenshot("haunted-outpost-throne");
		}
	}

	private static void tp(ClientGameTestContext context, TestServerContext server, double x, double y, double z, float yaw, float pitch) {
		server.runCommand(String.format(java.util.Locale.ROOT, "tp @p %.2f %.2f %.2f %.1f %.1f", x, y, z, yaw, pitch));
		context.waitTicks(15);
	}
}
