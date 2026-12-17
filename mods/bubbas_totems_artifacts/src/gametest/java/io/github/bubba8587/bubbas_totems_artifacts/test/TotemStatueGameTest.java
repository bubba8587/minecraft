// dte:C6,B15
package io.github.bubba8587.bubbas_totems_artifacts.test;

import java.util.List;

import io.github.bubba8587.bubbas_totems_artifacts.registry.ModBlocks;
import io.github.bubba8587.bubbas_totems_artifacts.registry.ModItems;
import io.github.bubba8587.bubbas_totems_artifacts.statue.TotemStatueBlock;
import io.github.bubba8587.bubbas_totems_artifacts.statue.TotemType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Totem statues (statue/TotemStatueBlock): placing one from a totem, and getting the totem back. */
public class TotemStatueGameTest {
	/**
	 * Core. Sneak-using a Totem of Warding on the floor sets down a warding statue facing the player and uses the
	 * totem up; using it without sneaking places nothing; breaking the statue drops the Totem of Warding.
	 */
	public void sneakPlacesStatueAndBreakingGivesTotemBack(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		BlockPos floor = new BlockPos(2, 0, 2);
		helper.setBlock(floor, Blocks.STONE);
		Vec3 at = helper.absoluteVec(new Vec3(2.5, 1.0, 5.5)); // south of the floor block, looking north at it
		player.snapTo(at.x, at.y, at.z, 180.0F, 45.0F);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.TOTEM_OF_WARDING));
		BlockHitResult hit = new BlockHitResult(helper.absoluteVec(new Vec3(2.5, 1.0, 2.5)), Direction.UP, helper.absolutePos(floor), false);

		player.setShiftKeyDown(false);
		ItemStack held = player.getMainHandItem();
		held.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
		helper.assertBlockPresent(Blocks.AIR, floor.above());

		player.setShiftKeyDown(true);
		held.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
		BlockState placed = helper.getBlockState(floor.above());
		helper.assertTrue(placed.is(ModBlocks.TOTEM_STATUE), "no statue placed: " + placed);
		helper.assertTrue(TotemStatueBlock.type(placed) == TotemType.WARDING, "statue type " + TotemStatueBlock.type(placed));
		helper.assertTrue(placed.getValue(TotemStatueBlock.FACING) == Direction.SOUTH, "statue faces " + placed.getValue(TotemStatueBlock.FACING));
		helper.assertTrue(player.getMainHandItem().isEmpty(), "the totem wasn't used up");

		helper.getLevel().getServer().getPlayerList().remove(player);
		helper.succeed();
	}

	/**
	 * A statue stands on a floor: sneak-using a totem on the side of a wall with nothing under the spot sets nothing down
	 * and keeps the totem; a statue whose floor is taken away pops off as its totem.
	 */
	@GameTest(structure = TestSupport.FIELD, maxTicks = 20)
	public void statueNeedsAFloor(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		BlockPos wall = new BlockPos(2, 3, 2);
		helper.setBlock(wall, Blocks.STONE);
		Vec3 at = helper.absoluteVec(new Vec3(2.5, 3.0, 5.5));
		player.snapTo(at.x, at.y, at.z, 180.0F, 0.0F);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.TOTEM_OF_WARDING));
		player.setShiftKeyDown(true);
		BlockHitResult side = new BlockHitResult(helper.absoluteVec(new Vec3(2.5, 3.5, 3.0)), Direction.SOUTH, helper.absolutePos(wall), false);
		player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, side));
		helper.assertBlockPresent(Blocks.AIR, wall.south());
		helper.assertTrue(player.getMainHandItem().getCount() == 1, "a refused statue used up the totem");

		BlockPos floor = new BlockPos(4, 1, 2);
		helper.setBlock(floor, Blocks.STONE);
		helper.setBlock(floor.above(), TotemStatueBlock.stateFor(TotemType.WARDING));
		helper.setBlock(floor, Blocks.AIR);
		helper.assertBlockPresent(Blocks.AIR, floor.above());
		helper.assertItemEntityPresent(ModItems.TOTEM_OF_WARDING, floor.above(), 2.0);
		helper.getLevel().getServer().getPlayerList().remove(player);
		helper.succeed();
	}

	/** A held Totem of Warding on its pulse cooldown still sets down a statue through the real block-use path. */
	@GameTest(structure = TestSupport.FIELD, maxTicks = 20)
	public void wardingStatuePlacesWhileOnCooldown(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		BlockPos floor = new BlockPos(2, 0, 2);
		helper.setBlock(floor, Blocks.STONE);
		Vec3 at = helper.absoluteVec(new Vec3(2.5, 1.0, 5.5));
		player.snapTo(at.x, at.y, at.z, 180.0F, 45.0F);
		ItemStack totem = new ItemStack(ModItems.TOTEM_OF_WARDING);
		player.setItemInHand(InteractionHand.MAIN_HAND, totem);
		player.getCooldowns().addCooldown(totem, 200);
		BlockHitResult hit = new BlockHitResult(helper.absoluteVec(new Vec3(2.5, 1.0, 2.5)), Direction.UP, helper.absolutePos(floor), false);
		player.setShiftKeyDown(true);
		player.gameMode.useItemOn(player, helper.getLevel(), totem, InteractionHand.MAIN_HAND, hit);
		BlockState placed = helper.getBlockState(floor.above());
		helper.assertTrue(placed.is(ModBlocks.TOTEM_STATUE) && TotemStatueBlock.type(placed) == TotemType.WARDING, "no statue placed on cooldown: " + placed);
		helper.getLevel().getServer().getPlayerList().remove(player);
		helper.succeed();
	}

	/**
	 * Core. Every totem has a statue now: sneak-using a Totem of the End on the floor sets down an End statue (and
	 * doesn't teleport the player), and breaking it gives the Totem of the End back.
	 */
	@GameTest(structure = TestSupport.FIELD, maxTicks = 20)
	public void endStatuePlacesWithoutTeleportingAndDropsItsTotem(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		BlockPos floor = new BlockPos(2, 0, 2);
		helper.setBlock(floor, Blocks.STONE);
		Vec3 at = helper.absoluteVec(new Vec3(2.5, 1.0, 5.5));
		player.snapTo(at.x, at.y, at.z, 180.0F, 45.0F);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.TOTEM_OF_THE_END));
		BlockHitResult hit = new BlockHitResult(helper.absoluteVec(new Vec3(2.5, 1.0, 2.5)), Direction.UP, helper.absolutePos(floor), false);
		player.setShiftKeyDown(true);
		player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
		BlockState placed = helper.getBlockState(floor.above());
		helper.assertTrue(placed.is(ModBlocks.TOTEM_STATUE) && TotemStatueBlock.type(placed) == TotemType.END, "no End statue placed: " + placed);
		helper.assertTrue(player.position().distanceTo(at) < 1.0E-6, "sneak-placing the statue teleported the player");
		helper.getLevel().getServer().getPlayerList().remove(player);
		helper.succeed();
	}

	/**
	 * Vanilla's Totem of Undying: right-clicking a floor with it does nothing new and keeps the totem; sneak-using it
	 * (through the real block-use path, where UndyingStatue's UseBlockCallback runs) sets down the undying statue and uses
	 * it up; breaking the statue drops the vanilla Totem of Undying.
	 */
	@GameTest(structure = TestSupport.FIELD, maxTicks = 20)
	public void undyingStatuePlacesFromVanillaTotemAndDropsIt(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		BlockPos floor = new BlockPos(2, 0, 2);
		helper.setBlock(floor, Blocks.STONE);
		Vec3 at = helper.absoluteVec(new Vec3(2.5, 1.0, 5.5));
		player.snapTo(at.x, at.y, at.z, 180.0F, 45.0F);
		ItemStack totem = new ItemStack(net.minecraft.world.item.Items.TOTEM_OF_UNDYING);
		player.setItemInHand(InteractionHand.MAIN_HAND, totem);
		BlockHitResult hit = new BlockHitResult(helper.absoluteVec(new Vec3(2.5, 1.0, 2.5)), Direction.UP, helper.absolutePos(floor), false);

		player.setShiftKeyDown(false);
		player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
		helper.assertBlockPresent(Blocks.AIR, floor.above());
		helper.assertTrue(player.getMainHandItem().is(net.minecraft.world.item.Items.TOTEM_OF_UNDYING), "a plain right-click used the totem");

		player.setShiftKeyDown(true);
		player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
		BlockState placed = helper.getBlockState(floor.above());
		helper.assertTrue(placed.is(ModBlocks.TOTEM_STATUE) && TotemStatueBlock.type(placed) == TotemType.UNDYING, "no undying statue placed: " + placed);
		helper.assertTrue(placed.getValue(TotemStatueBlock.FACING) == Direction.SOUTH, "statue faces " + placed.getValue(TotemStatueBlock.FACING));
		helper.assertTrue(player.getMainHandItem().isEmpty(), "the totem wasn't used up");
		List<ItemStack> drops = Block.getDrops(placed, helper.getLevel(), helper.absolutePos(floor.above()), null, null, ItemStack.EMPTY);
		helper.assertTrue(drops.size() == 1 && drops.getFirst().is(net.minecraft.world.item.Items.TOTEM_OF_UNDYING), "undying statue drops " + drops);
		helper.getLevel().getServer().getPlayerList().remove(player);
		helper.succeed();
	}

	/**
	 * Every totem's statue drops its own totem and pick block gives it, and a statue saved before the {@code totem} property existed (only its
	 * facing) loads as a warding statue.
	 */
	@net.fabricmc.fabric.api.gametest.v1.GameTest(maxTicks = 5)
	public void everyStatueDropsItsTotemAndOldOnesLoadAsWarding(GameTestHelper helper) {
		for (TotemType type : TotemType.values()) {
			BlockState state = TotemStatueBlock.stateFor(type);
			List<ItemStack> drops = Block.getDrops(state, helper.getLevel(), helper.absolutePos(new BlockPos(1, 1, 1)), null, null, ItemStack.EMPTY);
			helper.assertTrue(drops.size() == 1 && drops.getFirst().is(type.item()), type + " statue drops " + drops);
			ItemStack picked = state.getCloneItemStack(helper.getLevel(), helper.absolutePos(new BlockPos(1, 1, 1)), true);
			helper.assertTrue(picked.is(type.item()), type + " statue picks " + picked);
		}
		net.minecraft.nbt.CompoundTag old = new net.minecraft.nbt.CompoundTag();
		old.putString("id", "bubbas_totems_artifacts:totem_statue");
		net.minecraft.nbt.CompoundTag props = new net.minecraft.nbt.CompoundTag();
		props.putString("facing", "east");
		old.put("properties", props);
		BlockState loaded = net.minecraft.nbt.NbtUtils.readBlockState(helper.getLevel().holderLookup(net.minecraft.core.registries.Registries.BLOCK), old);
		helper.assertTrue(loaded.is(ModBlocks.TOTEM_STATUE) && TotemStatueBlock.type(loaded) == TotemType.WARDING
				&& loaded.getValue(TotemStatueBlock.FACING) == Direction.EAST, "an old statue loaded as " + loaded);
		helper.succeed();
	}

	/**
	 * Core. Three Warding statues 13 apart link into a closed triangle: a spot inside, out of every statue's own box, is
	 * warded (no monster spawns), a spot outside isn't; breaking one statue ends the loop's ward at once.
	 */
	public void linkedStatuesWardTheirLoop(GameTestHelper helper) {
		BlockState statue = TotemStatueBlock.stateFor(TotemType.WARDING);
		BlockPos[] corners = { new BlockPos(1, 1, 1), new BlockPos(14, 1, 1), new BlockPos(1, 1, 14) };
		for (BlockPos corner : corners) {
			helper.setBlock(corner, statue);
		}
		net.minecraft.server.level.ServerLevel level = helper.getLevel();
		BlockPos inside = helper.absolutePos(new BlockPos(6, 1, 8));
		BlockPos outside = helper.absolutePos(new BlockPos(12, 1, 12));
		helper.runAtTickTime(25, () -> {
			String statues = "statues at 25 ticks: " + java.util.Arrays.stream(corners).map(c -> c.toShortString() + " " + helper.getBlockState(c).getBlock()).toList();
			helper.assertTrue(io.github.bubba8587.bubbas_totems_artifacts.warding.Wards.blocksNaturalSpawn(level, net.minecraft.world.entity.EntityTypes.ZOMBIE, inside),
					"the triangle's inside isn't warded: warded " + io.github.bubba8587.bubbas_totems_artifacts.warding.Wards.isWarded(level, inside.getX() + 0.5, inside.getY(), inside.getZ() + 0.5) + ", " + statues);
			helper.assertFalse(io.github.bubba8587.bubbas_totems_artifacts.warding.Wards.isWarded(level, outside.getX() + 0.5, outside.getY(), outside.getZ() + 0.5),
					"outside the triangle is warded (a ward from another plot reaching in?): " + statues);
			helper.setBlock(corners[2], Blocks.AIR);
			helper.assertFalse(io.github.bubba8587.bubbas_totems_artifacts.warding.Wards.isWarded(level, inside.getX() + 0.5, inside.getY(), inside.getZ() + 0.5),
					"the loop's ward outlived a broken statue: corner " + corners[2].toShortString() + " now " + helper.getBlockState(corners[2]).getBlock());
			helper.succeed();
		});
	}
}
