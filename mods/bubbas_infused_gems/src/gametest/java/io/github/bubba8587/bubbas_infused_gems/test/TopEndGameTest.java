// dte:C4
package io.github.bubba8587.bubbas_infused_gems.test;

import static io.github.bubba8587.bubbas_infused_gems.test.GemKit.check;

import java.util.Optional;

import io.github.bubba8587.bubbas_infused_gems.balance.Balance;
import io.github.bubba8587.bubbas_infused_gems.effect.GemTotals;
import io.github.bubba8587.bubbas_infused_gems.effect.WornEffects;
import io.github.bubba8587.bubbas_infused_gems.gem.Gem;
import io.github.bubba8587.bubbas_infused_gems.gem.GemText;
import io.github.bubba8587.bubbas_infused_gems.registry.ModCommands;
import io.github.bubba8587.bubbas_infused_gems.registry.ModComponents;
import io.github.bubba8587.bubbas_infused_gems.gem.SocketedGems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

/** The new top end: chance gems are certain at the perfect set. */
public class TopEndGameTest {
	private static final String[] PIECES = {"helmet", "chestplate", "leggings", "boots"};

	private static ServerPlayer kit(GameTestHelper helper, String effect) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		try {
			ModCommands.kit(player.createCommandSourceStack(), effect, "netherite");
		} catch (Exception e) {
			throw new RuntimeException(e);
		}
		WornEffects.tick(helper.getLevel(), player, WornEffects.of(player));
		return player;
	}

	/** A perfect Ender set always blinks away from a projectile that would hurt. */
	@GameTest
	public void perfectEnderAlwaysBlinks(GameTestHelper helper) {
		net.minecraft.world.entity.Mob pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, new BlockPos(1, 1, 1));
		Gem perfect = GemKit.gem("ender", 1.0);
		for (int i = 0; i < 4; i++) {
			pig.setItemSlot(GemTotals.ARMOR[i], GemKit.socketed(BalanceGameTest.armor("netherite", PIECES[i]), perfect, perfect, perfect));
		}
		WornEffects.refresh(pig);
		check(helper, Math.abs(WornEffects.of(pig).value("ender") - Balance.get().cap) < 1e-9, "not the perfect Ender set: " + WornEffects.of(pig).value("ender"));
		Zombie shooter = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, new BlockPos(3, 1, 1));
		Arrow arrow = (Arrow) ((ArrowItem) Items.ARROW).createArrow(helper.getLevel(), new ItemStack(Items.ARROW), shooter, null);
		Vec3 home = helper.absoluteVec(new Vec3(1.5, 1, 1.5));
		int blinked = 0;
		for (int i = 0; i < 200; i++) {
			pig.teleportTo(home.x, home.y, home.z);
			pig.setHealth(pig.getMaxHealth());
			pig.damageCooldownTime = 0;
			boolean hurt = pig.hurtServer(helper.getLevel(), pig.damageSources().arrow(arrow, shooter), 4.0F);
			if (!hurt && pig.getHealth() == pig.getMaxHealth()) {
				blinked++;
			}
		}
		check(helper, blinked >= 190, "a perfect Ender set blinked away from " + blinked + " of 200 arrows (only a spot-less try lets one hit)");
		pig.teleportTo(home.x, home.y, home.z);
		pig.damageCooldownTime = 0;
		check(helper, pig.hurtServer(helper.getLevel(), pig.damageSources().generic(), 2.0F), "a perfect Ender set dodged non-projectile damage");
		shooter.discard();
		pig.discard();
		helper.succeed();
	}

	/** A wearer the arrow couldn't hurt stays put: creative players and invulnerable mobs. */
	@GameTest
	public void perfectEnderNeverBlinksTheUnhurtable(GameTestHelper helper) {
		ServerPlayer player = kit(helper, "ender");
		check(helper, Math.abs(WornEffects.of(player).value("ender") - Balance.get().cap) < 1e-9, "not the perfect Ender set: " + WornEffects.of(player).value("ender"));
		player.setGameMode(GameType.CREATIVE);
		net.minecraft.world.entity.Mob pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, new BlockPos(1, 1, 3));
		Gem perfect = GemKit.gem("ender", 1.0);
		for (int i = 0; i < 4; i++) {
			pig.setItemSlot(GemTotals.ARMOR[i], GemKit.socketed(BalanceGameTest.armor("netherite", PIECES[i]), perfect, perfect, perfect));
		}
		WornEffects.refresh(pig);
		pig.setPermanentlyInvulnerable(true);
		Zombie shooter = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, new BlockPos(3, 1, 1));
		Arrow arrow = (Arrow) ((ArrowItem) Items.ARROW).createArrow(helper.getLevel(), new ItemStack(Items.ARROW), shooter, null);
		for (net.minecraft.world.entity.LivingEntity wearer : java.util.List.<net.minecraft.world.entity.LivingEntity>of(player, pig)) {
			Vec3 at = wearer.position();
			for (int i = 0; i < 50; i++) {
				wearer.hurtServer(helper.getLevel(), wearer.damageSources().arrow(arrow, shooter), 4.0F);
				check(helper, wearer.position().equals(at), "a perfect Ender set blinked an unhurtable " + wearer.getType().getDescriptionId() + " away from an arrow");
			}
		}
		pig.setPermanentlyInvulnerable(false);
		player.setGameMode(GameType.SURVIVAL);
		int blinked = 0;
		for (net.minecraft.world.entity.LivingEntity wearer : java.util.List.<net.minecraft.world.entity.LivingEntity>of(player, pig)) {
			Vec3 at = wearer.position();
			wearer.hurtServer(helper.getLevel(), wearer.damageSources().arrow(arrow, shooter), 4.0F);
			blinked += wearer.position().equals(at) ? 0 : 1;
		}
		check(helper, blinked >= 1, "the same wearers, hurtable again, never blinked: the check above proves nothing");
		shooter.discard();
		pig.discard();
		helper.succeed();
	}

	private static boolean hidden(ItemStack stack) {
		var eq = stack.get(net.minecraft.core.component.DataComponents.EQUIPPABLE);
		return io.github.bubba8587.bubbas_infused_gems.effect.HiddenArmor.isHidden(stack) && eq != null
				&& eq.assetId().orElseThrow().equals(io.github.bubba8587.bubbas_infused_gems.effect.HiddenArmor.EMPTY);
	}

	private static boolean shown(ItemStack stack, String asset) {
		var eq = stack.get(net.minecraft.core.component.DataComponents.EQUIPPABLE);
		return !io.github.bubba8587.bubbas_infused_gems.effect.HiddenArmor.isHidden(stack) && eq != null
				&& eq.assetId().orElseThrow().identifier().getPath().equals(asset);
	}

	/** The perfect Invisibility set hides its armor by pointing each piece at an empty. */
	@GameTest(maxTicks = 100)
	public void perfectInvisibilityHidesArmorAndEveryExitRestoresIt(GameTestHelper helper) {
		ServerPlayer player = kit(helper, "invisibility");
		for (var slot : GemTotals.ARMOR) {
			check(helper, hidden(player.getItemBySlot(slot)), "perfect Invisibility set: " + slot + " not hidden");
		}
		var eq = player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).get(net.minecraft.core.component.DataComponents.EQUIPPABLE);
		check(helper, eq.slot() == net.minecraft.world.entity.EquipmentSlot.CHEST && eq.damageOnHurt(), "the hidden equippable lost its other fields");
		ItemStack helmet = player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD);
		player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, ItemStack.EMPTY);
		WornEffects.refresh(player);
		check(helper, shown(player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST), "netherite"), "chestplate still hidden after the helmet came off");
		player.getInventory().setItem(9, helmet);
		player.getInventory().tick();
		check(helper, shown(player.getInventory().getItem(9), "netherite"), "the removed helmet stayed hidden in the inventory");
		// Back on: hidden again
		player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, player.getInventory().removeItemNoUpdate(9));
		WornEffects.refresh(player);
		check(helper, hidden(player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD)), "helmet not hidden when the set completed again");
		ItemStack marked = player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.LEGS).copy();
		helper.setBlock(new BlockPos(2, 1, 2), net.minecraft.world.level.block.Blocks.CHEST);
		var chest = (net.minecraft.world.level.block.entity.ChestBlockEntity) helper.getBlockEntity(new BlockPos(2, 1, 2), net.minecraft.world.level.block.entity.ChestBlockEntity.class);
		chest.setItem(0, marked.copy());
		ItemStack picked = chest.removeItemNoUpdate(0);
		player.getInventory().setItem(10, picked);
		player.getInventory().tick();
		check(helper, shown(player.getInventory().getItem(10), "netherite"), "a marked piece from a chest stayed hidden after pickup");
		player.getInventory().removeItemNoUpdate(10);
		var item = new net.minecraft.world.entity.item.ItemEntity(helper.getLevel(), player.getX(), player.getY(), player.getZ(), marked.copy());
		helper.getLevel().addFreshEntity(item);
		item.tick();
		check(helper, shown(item.getItem(), "netherite"), "a marked piece on the ground stayed hidden");
		item.discard();
		var result = new net.minecraft.world.inventory.ResultContainer();
		result.setItem(0, marked.copy());
		check(helper, shown(result.getItem(0), "netherite"), "a crafting output kept the hidden marker");
		GemKit.remove(helper, player);
		helper.succeed();
	}

	/** A mob in the perfect Invisibility set drops its armor visible again. */
	@GameTest(maxTicks = 100)
	public void hiddenArmorDropsVisibleOnDeath(GameTestHelper helper) {
		Zombie zombie = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, new BlockPos(1, 1, 1));
		Gem perfect = GemKit.gem("invisibility", 1.0);
		for (int i = 0; i < 4; i++) {
			zombie.setItemSlot(GemTotals.ARMOR[i], GemKit.socketed(BalanceGameTest.armor("netherite", PIECES[i]), perfect, perfect, perfect));
			zombie.setGuaranteedDrop(GemTotals.ARMOR[i]);
		}
		WornEffects.refresh(zombie);
		check(helper, hidden(zombie.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.FEET)), "the zombie's perfect set is not hidden");
		zombie.hurtServer(helper.getLevel(), zombie.damageSources().genericKill(), Float.MAX_VALUE);
		helper.runAfterDelay(5, () -> {
			var drops = helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, zombie.getBoundingBox().inflate(4));
			int armor = 0;
			for (var d : drops) {
				if (d.getItem().has(net.minecraft.core.component.DataComponents.EQUIPPABLE)) {
					armor++;
					check(helper, shown(d.getItem(), "netherite"), "dropped " + d.getItem() + " still hidden");
				}
				d.discard();
			}
			check(helper, armor == 4, "dropped armor pieces: " + armor);
			helper.succeed();
		});
	}
}
