// dte:C6,B16
package io.github.bubba8587.bubbas_totems_artifacts.test;

import java.util.Locale;

import io.github.bubba8587.bubbas_reworked_mobs.api.Ghostly;
import io.github.bubba8587.bubbas_totems_artifacts.registry.ModItems;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.EchoEntity;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.EchoSpawner;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.EchoTuning;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.UnendingCharge;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.equipment.trim.ArmorTrim;
import net.minecraft.world.item.equipment.trim.TrimMaterials;
import net.minecraft.world.item.equipment.trim.TrimPatterns;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/**
 * Echoes by eye (client part {@code echo}): an armoured Echo (enchanted chestplate, gold-trimmed leggings) and a bare one beside a ghostly vanilla husk (the shared
 * look) from the front (echo-front), the side (echo-side), behind (echo-back), close (echo-close) and the armoured Echo's gear up close (echo-gear), at night
 * (echo-night), and the Totem of Unending's charge bar and the Echo Sword in the hotbar (echo-hotbar); each at
 * 32x too (-32x). The Echoes have no AI here, so they stand still for the camera.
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
			server.runOnServer(s -> {
				ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
				ServerLevel level = (ServerLevel) p.level();
				ItemStack chest = new ItemStack(Items.DIAMOND_CHESTPLATE);
				chest.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
				p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.NETHERITE_HELMET));
				p.setItemSlot(EquipmentSlot.CHEST, chest);
				ItemStack legs = new ItemStack(Items.IRON_LEGGINGS);
				legs.set(DataComponents.TRIM, new ArmorTrim(level.registryAccess().lookupOrThrow(Registries.TRIM_MATERIAL).getOrThrow(TrimMaterials.GOLD),
						level.registryAccess().lookupOrThrow(Registries.TRIM_PATTERN).getOrThrow(TrimPatterns.COAST)));
				p.setItemSlot(EquipmentSlot.LEGS, legs);
				p.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.DIAMOND_BOOTS));
				EchoEntity armoured = EchoSpawner.spawnAt(level, new BlockPos(x, y, z - 4), p);
				for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
					p.setItemSlot(slot, ItemStack.EMPTY);
				}
				EchoEntity bare = EchoSpawner.spawnAt(level, new BlockPos(x - 2, y, z - 4), p);
				Husk zombie = EntityTypes.HUSK.create(level, EntitySpawnReason.COMMAND);
				zombie.snapTo(x + 2.5, y, z - 3.5, 0.0F, 0.0F);
				zombie.setYHeadRot(0.0F);
				zombie.setYBodyRot(0.0F);
				zombie.setNoAi(true);
				Ghostly.mark(zombie);
				level.addFreshEntity(zombie);
				for (EchoEntity echo : new EchoEntity[] {armoured, bare}) {
					echo.setNoAi(true);
					echo.snapTo(echo.getX(), echo.getY(), echo.getZ(), 0.0F, 0.0F);
					echo.setYHeadRot(0.0F);
					echo.setYBodyRot(0.0F);
				}
				ItemStack totem = new ItemStack(ModItems.TOTEM_OF_UNENDING);
				UnendingCharge.set(totem, EchoTuning.CHARGE_CAPACITY * 2 / 3);
				p.getInventory().setItem(0, totem);
				p.getInventory().setItem(1, EchoEntity.sword());
				p.getInventory().setItem(2, new ItemStack(Items.STONE_BRICKS, 64));
			});
			context.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(1));
			context.waitTicks(20);
			shots(context, server, x, y, z, "");
			ClientTests.setPack32x(context, true);
			shots(context, server, x, y, z, "-32x");
			ClientTests.setPack32x(context, false);
		}
	}

	private static void shots(ClientGameTestContext context, TestServerContext server, int x, int y, int z, String suffix) {
		server.runCommand("time set noon");
		server.runCommand("gamemode creative @p");
		tp(context, server, x + 0.5, y, z + 1.5, 180, 25);
		context.takeScreenshot("echo-hotbar" + suffix);
		server.runCommand("gamemode spectator @p");
		tp(context, server, x + 0.5, y + 0.6, z + 0.5, 180, 4);
		context.takeScreenshot("echo-front" + suffix);
		tp(context, server, x + 4.0, y + 0.8, z - 3.5, 90, 6);
		context.takeScreenshot("echo-side" + suffix);
		tp(context, server, x - 0.5, y + 0.8, z - 8.0, -20, 6);
		context.takeScreenshot("echo-back" + suffix);
		tp(context, server, x + 0.5, y + 0.9, z - 2.2, 180, 12);
		context.takeScreenshot("echo-close" + suffix);
		tp(context, server, x + 0.5, y + 0.3, z - 1.6, 180, 0);
		context.takeScreenshot("echo-gear" + suffix);
		server.runCommand("time set midnight");
		tp(context, server, x + 0.5, y + 0.6, z + 0.5, 180, 4);
		context.waitTicks(10);
		context.takeScreenshot("echo-night" + suffix);
	}

	private static void tp(ClientGameTestContext context, TestServerContext server, double x, double y, double z, float yaw, float pitch) {
		server.runCommand(String.format(Locale.ROOT, "tp @p %.2f %.2f %.2f %.1f %.1f", x, y, z, yaw, pitch));
		context.waitTicks(15);
	}
}
