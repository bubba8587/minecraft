// dte:C6,B16
package io.github.bubba8587.bubbas_totems_artifacts.test;

import java.util.Locale;

import io.github.bubba8587.bubbas_reworked_mobs.api.Ghostly;
import io.github.bubba8587.bubbas_totems_artifacts.registry.ModItems;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.EchoEntity;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.EchoSpawner;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.EchoTuning;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.UnendingCharge;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.equipment.trim.ArmorTrim;
import net.minecraft.world.item.equipment.trim.TrimMaterials;
import net.minecraft.world.item.equipment.trim.TrimPatterns;
import net.minecraft.world.level.block.Blocks;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/**
 * Echoes and Echo gear by eye (client part {@code echo}): plain Echo Armor, gold-trimmed Echo Armor, and a bare Echo beside a ghostly vanilla husk;
 * player wearing plain Echo Armor (front and back third-person) and trimmed Echo Armor (front); all Echo icons in the hotbar; smithing table GUI showing
 * the empty echo shard slot icon and result; each at 16x and 32x (-32x).
 */
@SuppressWarnings("UnstableApiUsage")
public class EchoClientGameTest implements FabricClientGameTest {

	@Override
	public void runTest(ClientGameTestContext context) {
		if (!ClientTests.run("echo")) {
			return;
		}
		try (TestSingleplayerContext sp = context.worldBuilder()
				.adjustSettings(s -> s.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE))
				.create()) {
			sp.getConnection().waitForChunksRender();
			TestServerContext server = sp.getServer();
			BlockPos base = context.computeOnClient(mc -> mc.player.blockPosition());
			int x = base.getX();
			int y = base.getY();
			int z = base.getZ();
			server.runCommand("gamerule send_command_feedback false");
			server.runCommand("gamerule spawn_mobs false");
			server.runCommand("gamerule advance_time false");
			server.runCommand("difficulty normal");
			server.runCommand("time set noon");
			server.runCommand("weather clear");
			server.runCommand("fill %d %d %d %d %d %d minecraft:air".formatted(x - 10, y, z - 10, x + 10, y + 6, z + 10));
			server.runCommand("fill %d %d %d %d %d %d minecraft:grass_block".formatted(x - 10, y - 1, z - 10, x + 10, y - 1, z + 10));
			BlockPos tablePos = new BlockPos(x, y, z + 3);
			server.runOnServer(s -> {
				ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
				ServerLevel level = (ServerLevel) p.level();
				level.setBlockAndUpdate(tablePos, Blocks.SMITHING_TABLE.defaultBlockState());
				dressEchoArmor(p, level, false);
				EchoEntity plainArmoured = EchoSpawner.spawnAt(level, new BlockPos(x, y, z - 4), p);
				dressEchoArmor(p, level, true);
				EchoEntity trimmedArmoured = EchoSpawner.spawnAt(level, new BlockPos(x - 2, y, z - 4), p);
				for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
					p.setItemSlot(slot, ItemStack.EMPTY);
				}
				EchoEntity bare = EchoSpawner.spawnAt(level, new BlockPos(x + 2, y, z - 4), p);
				Husk zombie = EntityTypes.HUSK.create(level, EntitySpawnReason.COMMAND);
				zombie.snapTo(x + 4.5, y, z - 3.5, 0.0F, 0.0F);
				zombie.setYHeadRot(0.0F);
				zombie.setYBodyRot(0.0F);
				zombie.setNoAi(true);
				Ghostly.mark(zombie);
				level.addFreshEntity(zombie);
				for (EchoEntity echo : new EchoEntity[] {plainArmoured, trimmedArmoured, bare}) {
					echo.setNoAi(true);
					echo.snapTo(echo.getX(), echo.getY(), echo.getZ(), 0.0F, 0.0F);
					echo.setYHeadRot(0.0F);
					echo.setYBodyRot(0.0F);
				}
				ItemStack totem = new ItemStack(ModItems.TOTEM_OF_UNENDING);
				UnendingCharge.set(totem, EchoTuning.CHARGE_CAPACITY * 2 / 3);
				p.getInventory().setItem(0, totem);
				p.getInventory().setItem(1, EchoEntity.sword());
				p.getInventory().setItem(2, new ItemStack(ModItems.ECHO_UPGRADE_SMITHING_TEMPLATE));
				p.getInventory().setItem(3, new ItemStack(ModItems.ECHO_HELMET));
				p.getInventory().setItem(4, new ItemStack(ModItems.ECHO_CHESTPLATE));
				p.getInventory().setItem(5, new ItemStack(ModItems.ECHO_LEGGINGS));
				p.getInventory().setItem(6, new ItemStack(ModItems.ECHO_BOOTS));
				p.getInventory().setItem(7, new ItemStack(Items.ECHO_SHARD));
				p.getInventory().setItem(8, new ItemStack(Items.STONE_BRICKS, 64));
			});
			context.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(1));
			context.waitTicks(20);
			shots(context, server, x, y, z, tablePos, "");
			effects(context, server, x, y, z);
			ClientTests.setPack32x(context, true);
			shots(context, server, x, y, z, tablePos, "-32x");
			ClientTests.setPack32x(context, false);
		}
	}

	private static void dressEchoArmor(ServerPlayer player, ServerLevel level, boolean trimmed) {
		ArmorTrim trim = trimmed ? new ArmorTrim(
				level.registryAccess().lookupOrThrow(Registries.TRIM_MATERIAL).getOrThrow(TrimMaterials.GOLD),
				level.registryAccess().lookupOrThrow(Registries.TRIM_PATTERN).getOrThrow(TrimPatterns.COAST)) : null;
		ItemStack head = new ItemStack(ModItems.ECHO_HELMET);
		ItemStack chest = new ItemStack(ModItems.ECHO_CHESTPLATE);
		ItemStack legs = new ItemStack(ModItems.ECHO_LEGGINGS);
		ItemStack feet = new ItemStack(ModItems.ECHO_BOOTS);
		if (trim != null) {
			head.set(DataComponents.TRIM, trim);
			chest.set(DataComponents.TRIM, trim);
			legs.set(DataComponents.TRIM, trim);
			feet.set(DataComponents.TRIM, trim);
		}
		player.setItemSlot(EquipmentSlot.HEAD, head);
		player.setItemSlot(EquipmentSlot.CHEST, chest);
		player.setItemSlot(EquipmentSlot.LEGS, legs);
		player.setItemSlot(EquipmentSlot.FEET, feet);
	}

	private static void shots(ClientGameTestContext context, TestServerContext server, int x, int y, int z, BlockPos tablePos, String suffix) {
		server.runCommand("time set noon");
		server.runCommand("gamemode creative @p");
		context.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
		tp(context, server, x + 0.5, y, z + 1.5, 180, 25);
		context.takeScreenshot("echo-hotbar" + suffix);

		// Worn Echo Armor on player (plain front/back + gold-trimmed front)
		server.runOnServer(s -> {
			ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
			dressEchoArmor(p, (ServerLevel) p.level(), false);
		});
		context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
		tp(context, server, x + 0.5, y, z + 1.5, 180, 8);
		context.takeScreenshot("echo-armor-player-front" + suffix);
		context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
		context.waitTicks(10);
		context.takeScreenshot("echo-armor-player-back" + suffix);
		server.runOnServer(s -> {
			ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
			dressEchoArmor(p, (ServerLevel) p.level(), true);
		});
		context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
		context.waitTicks(10);
		context.takeScreenshot("echo-armor-player-trimmed" + suffix);

		// Smithing table GUI (empty echo shard slot icon, then result)
		context.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
		tp(context, server, x + 0.5, y, z + 1.5, 0, 25);
		server.runOnServer(s -> {
			ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
			ServerLevel level = (ServerLevel) p.level();
			p.openMenu(level.getBlockState(tablePos).getMenuProvider(level, tablePos));
		});
		context.waitTicks(10);
		server.runOnServer(s -> {
			ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
			if (p.containerMenu instanceof SmithingMenu menu) {
				menu.getSlot(SmithingMenu.TEMPLATE_SLOT).set(new ItemStack(ModItems.ECHO_UPGRADE_SMITHING_TEMPLATE));
				menu.getSlot(SmithingMenu.BASE_SLOT).set(new ItemStack(Items.DIAMOND_SWORD));
				menu.getSlot(SmithingMenu.ADDITIONAL_SLOT).set(ItemStack.EMPTY);
				menu.broadcastChanges();
			}
		});
		context.waitTicks(10);
		context.takeScreenshot("echo-smithing-empty-slot" + suffix);
		server.runOnServer(s -> {
			ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
			if (p.containerMenu instanceof SmithingMenu menu) {
				menu.getSlot(SmithingMenu.ADDITIONAL_SLOT).set(new ItemStack(Items.ECHO_SHARD));
				menu.broadcastChanges();
			}
		});
		context.waitTicks(10);
		context.takeScreenshot("echo-smithing-result" + suffix);
		context.runOnClient(mc -> mc.player.closeContainer());
		context.waitTicks(5);

		// Echoes + ghostly husk lineup
		server.runCommand("gamemode spectator @p");
		tp(context, server, x + 0.5, y + 0.6, z + 0.5, 180, 4);
		context.takeScreenshot("echo-front" + suffix);
		tp(context, server, x + 0.5, y + 0.9, z - 2.2, 180, 12);
		context.takeScreenshot("echo-close" + suffix);
		tp(context, server, x - 0.5, y + 0.8, z - 8.0, -20, 6);
		context.takeScreenshot("echo-back" + suffix);
		server.runCommand("time set midnight");
		tp(context, server, x + 0.5, y + 0.6, z + 0.5, 180, 4);
		context.waitTicks(10);
		context.takeScreenshot("echo-night" + suffix);
	}

	/** The Unending glints over a block placed with a full bar's cost, and an echo strike's sonic boom line, a few ticks in. */
	private static void effects(ClientGameTestContext context, TestServerContext server, int x, int y, int z) {
		server.runCommand("time set noon");
		server.runCommand("gamemode spectator @p");
		tp(context, server, x + 0.5, y + 1.0, z + 4.5, 180, 10);
		server.runOnServer(s -> {
			ServerLevel level = s.overworld();
			BlockPos block = new BlockPos(x - 1, y, z + 1);
			level.setBlockAndUpdate(block, Blocks.DIAMOND_BLOCK.defaultBlockState());
			io.github.bubba8587.bubbas_totems_artifacts.thebeginning.UnendingParticles.placed(level, block, EchoTuning.CHARGE_CAPACITY);
			io.github.bubba8587.bubbas_totems_artifacts.thebeginning.EchoStrike.boom(level,
					new net.minecraft.world.phys.Vec3(x + 0.5, y + 1.5, z + 0.5), new net.minecraft.world.phys.Vec3(x + 5.5, y + 1.5, z + 0.5));
		});
		context.waitTicks(4);
		context.takeScreenshot("echo-effects");
		server.runCommand("setblock %d %d %d minecraft:air".formatted(x - 1, y, z + 1));
	}

	private static void tp(ClientGameTestContext context, TestServerContext server, double x, double y, double z, float yaw, float pitch) {
		server.runCommand(String.format(Locale.ROOT, "tp @p %.2f %.2f %.2f %.1f %.1f", x, y, z, yaw, pitch));
		context.waitTicks(15);
	}
}
