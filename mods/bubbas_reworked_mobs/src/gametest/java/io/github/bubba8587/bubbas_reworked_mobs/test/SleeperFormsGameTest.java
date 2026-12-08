// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.test;

import java.util.List;

import io.github.bubba8587.bubbas_reworked_mobs.registry.ModBlocks;
import io.github.bubba8587.bubbas_reworked_mobs.registry.ModItems;
import io.github.bubba8587.bubbas_reworked_mobs.undead.SleeperPose;
import io.github.bubba8587.bubbas_reworked_mobs.undead.UndeadVariant;
import io.github.bubba8587.bubbas_reworked_mobs.undead.sleeper.SleeperBells;
import io.github.bubba8587.bubbas_reworked_mobs.undead.sleeper.SleeperBlock;
import io.github.bubba8587.bubbas_reworked_mobs.undead.sleeper.SleeperBlockEntity;
import io.github.bubba8587.bubbas_reworked_mobs.undead.sleeper.SleeperItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

/** Sleeper item forms (specs/undead/robbing-and-mining.md "Sleeper items"): the clicked face picks the pose; pick-block and Silk Touch keep the statue flag. Milestone. */
public class SleeperFormsGameTest {
	private static final BlockPos POS = new BlockPos(2, 1, 2);

	private static void place(GameTestHelper helper, ServerPlayer player, ItemStack stack) {
		helper.setBlock(POS, Blocks.AIR);
		helper.setBlock(POS.below(), Blocks.STONE);
		player.setItemInHand(InteractionHand.MAIN_HAND, stack.copy());
		BlockPos abs = helper.absolutePos(POS.below());
		player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
				new BlockHitResult(Vec3.atCenterOf(abs).relative(Direction.UP, 0.5), Direction.UP, abs, false));
	}

	private static void assertForm(GameTestHelper helper, UndeadVariant variant, SleeperPose pose, boolean statue, String how) {
		BlockState state = helper.getBlockState(POS);
		helper.assertTrue(state.is(ModBlocks.sleeper(variant)) && state.getValue(SleeperBlock.POSE) == pose && SleeperBlock.isResting(state) == statue,
				how + ": expected " + variant + " " + pose + (statue ? " statue" : "") + ", got " + state);
	}

	private static void use(GameTestHelper helper, ServerPlayer player, ItemStack stack, BlockPos against, Direction face) {
		player.setItemInHand(InteractionHand.MAIN_HAND, stack.copy());
		BlockPos abs = helper.absolutePos(against);
		player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
				new BlockHitResult(Vec3.atCenterOf(abs).relative(face, 0.5), face, abs, false));
	}

	private static ItemStack silkDrop(GameTestHelper helper, ServerPlayer player) {
		ServerLevel level = helper.getLevel();
		BlockPos abs = helper.absolutePos(POS);
		ItemStack pick = new ItemStack(Items.IRON_PICKAXE);
		pick.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH), 1);
		List<ItemStack> drops = Block.getDrops(level.getBlockState(abs), level, abs, level.getBlockEntity(abs), player, pick);
		return drops.stream().filter(d -> d.getItem() instanceof SleeperItem).findFirst().orElse(ItemStack.EMPTY);
	}

	/** Every kind, pose and statue: pick block and Silk Touch keep the statue flag but not the pose, so a floor placement lies on its back. */
	@GameTest
	public void everyFormSurvivesPickUpAndPlace(GameTestHelper helper) {
		ServerPlayer player = TestPlayers.survival(helper);
		for (UndeadVariant variant : UndeadVariant.values()) {
			for (boolean statue : new boolean[] {false, true}) {
				ItemStack form = SleeperItem.form(ModItems.sleeper(variant), statue);
				helper.assertTrue(SleeperItem.isStatue(form) == statue && SleeperItem.forcedPose(form) == null, "creative stack " + form);
				String name = form.getHoverName().getString();
				helper.assertTrue(!name.contains("(") && name.contains(statue ? "Statue" : "Sleeping"), "name of " + variant + (statue ? " statue" : "") + ": " + name);
				if (variant == UndeadVariant.SKELETON) {
					helper.assertTrue(name.equals(statue ? "Skeleton Statue" : "Sleeping Skeleton"), "skeleton name: " + name);
				}
				place(helper, player, form);
				assertForm(helper, variant, SleeperPose.LYING, statue, "placed from the creative stack");
				for (SleeperPose pose : variant.poses()) {
					helper.setBlock(POS, ModBlocks.sleeper(variant).defaultBlockState().setValue(SleeperBlock.POSE, pose).setValue(SleeperBlock.RESTING, statue));
					BlockPos abs = helper.absolutePos(POS);
					ItemStack picked = helper.getLevel().getBlockState(abs).getCloneItemStack(helper.getLevel(), abs, true);
					helper.assertTrue(SleeperItem.forcedPose(picked) == null && SleeperItem.isStatue(picked) == statue, "pick-block stack " + picked);
					helper.setBlock(POS, ModBlocks.sleeper(variant).defaultBlockState().setValue(SleeperBlock.POSE, pose).setValue(SleeperBlock.RESTING, statue));
					ItemStack mined = silkDrop(helper, player);
					helper.assertFalse(mined.isEmpty(), "no Silk Touch drop for " + variant);
					helper.assertTrue(SleeperItem.forcedPose(mined) == null && SleeperItem.isStatue(mined) == statue, "Silk Touch stack " + mined);
					helper.assertTrue(mined.getHoverName().getString().equals(name), "Silk Touch name " + mined.getHoverName().getString() + " vs " + name);
					helper.assertTrue(ItemStack.isSameItemSameComponents(mined, form), "Silk Touch drop does not stack with the creative item: " + mined);
					place(helper, player, picked);
					assertForm(helper, variant, SleeperPose.LYING, statue, "placed from the pick-block stack");
				}
			}
		}
		TestPlayers.remove(helper, player);
		helper.succeed();
	}

	/** An item with a pose in its block_state component (/give, older items) keeps forcing that pose and its name suffix. */
	@GameTest
	public void explicitPoseItemsKeepForcingThePose(GameTestHelper helper) {
		ServerPlayer player = TestPlayers.survival(helper);
		for (SleeperPose pose : SleeperPose.values()) {
			ItemStack forced = SleeperItem.form(ModItems.sleeper(UndeadVariant.HUSK), pose, true);
			place(helper, player, forced);
			assertForm(helper, UndeadVariant.HUSK, pose, true, "placed on a floor from a forced " + pose + " item");
			String name = forced.getHoverName().getString();
			helper.assertTrue(name.startsWith("Husk Statue (") && name.endsWith(")"), "forced-pose name: " + name);
		}
		TestPlayers.remove(helper, player);
		helper.succeed();
	}

	/** The real item-use path: a wall side seats it back to the wall, a floor lays it on its back facing the player, a ceiling face down in the cell below. */
	@GameTest(maxTicks = 40)
	public void clickedFacePicksThePose(GameTestHelper helper) {
		ServerPlayer player = TestPlayers.survivalAt(helper, 6.5, 6.5, 180.0F); // yaw 180: looking north
		BlockPos wall = new BlockPos(3, 2, 3);
		helper.setBlock(wall, Blocks.STONE);
		for (Direction side : Direction.Plane.HORIZONTAL) {
			BlockPos at = wall.relative(side);
			helper.setBlock(at, Blocks.AIR);
			use(helper, player, new ItemStack(ModItems.sleeper(UndeadVariant.SKELETON)), wall, side);
			BlockState state = helper.getBlockState(at);
			helper.assertTrue(state.is(ModBlocks.sleeper(UndeadVariant.SKELETON)) && state.getValue(SleeperBlock.POSE) == SleeperPose.SITTING
					&& state.getValue(SleeperBlock.FACING) == side, "against the " + side + " side of a wall: " + state);
			helper.setBlock(at, Blocks.AIR);
		}
		helper.setBlock(wall, Blocks.AIR);
		BlockPos floor = new BlockPos(1, 1, 1);
		helper.setBlock(floor, Blocks.STONE);
		use(helper, player, new ItemStack(ModItems.sleeper(UndeadVariant.ZOMBIE)), floor, Direction.UP);
		BlockState lying = helper.getBlockState(floor.above());
		helper.assertTrue(lying.is(ModBlocks.sleeper(UndeadVariant.ZOMBIE)) && lying.getValue(SleeperBlock.POSE) == SleeperPose.LYING
				&& lying.getValue(SleeperBlock.FACING) == Direction.SOUTH, "on a floor: " + lying);
		BlockPos ceiling = new BlockPos(5, 4, 1);
		helper.setBlock(ceiling, Blocks.STONE);
		use(helper, player, SleeperItem.form(ModItems.sleeper(UndeadVariant.STRAY), true), ceiling, Direction.DOWN);
		BlockPos below = ceiling.below();
		BlockState prone = helper.getBlockState(below);
		helper.assertTrue(prone.is(ModBlocks.sleeper(UndeadVariant.STRAY)) && prone.getValue(SleeperBlock.POSE) == SleeperPose.PRONE
				&& prone.getValue(SleeperBlock.FACING) == Direction.SOUTH && SleeperBlock.isResting(prone), "under a ceiling: " + prone);
		helper.runAfterDelay(20, () -> {
			helper.assertBlockPresent(ModBlocks.sleeper(UndeadVariant.STRAY), below);
			TestPlayers.remove(helper, player);
			helper.succeed();
		});
	}

	/** Every kind lies face down: a face-down item is named so, and a face-down sleeper hears an explosion and wakes like any other. */
	@GameTest(maxTicks = 100)
	public void faceDownSleepersAreNamedAndWake(GameTestHelper helper) {
		for (UndeadVariant variant : UndeadVariant.values()) {
			helper.assertTrue(variant.poses().contains(SleeperPose.PRONE), variant + " has no face-down pose");
		}
		String name = SleeperItem.form(ModItems.sleeper(UndeadVariant.SKELETON), SleeperPose.PRONE, false).getHoverName().getString();
		helper.assertTrue(name.equals("Sleeping Skeleton (Face Down)"), "face-down item name: " + name);
		String statue = SleeperItem.form(ModItems.sleeper(UndeadVariant.ZOMBIE), SleeperPose.PRONE, true).getHoverName().getString();
		helper.assertTrue(statue.contains("Statue") && statue.endsWith("(Face Down)"), "face-down statue name: " + statue);
		helper.setBlock(POS.below(), Blocks.STONE);
		helper.setBlock(POS, ModBlocks.sleeper(UndeadVariant.ZOMBIE).defaultBlockState().setValue(SleeperBlock.POSE, SleeperPose.PRONE));
		SleeperBlockEntity sleeper = helper.getBlockEntity(POS, SleeperBlockEntity.class);
		sleeper.setSensitivity(1000.0F);
		helper.getLevel().gameEvent(GameEvent.EXPLODE, helper.absoluteVec(Vec3.atCenterOf(POS.east(2))), GameEvent.Context.of((net.minecraft.world.entity.Entity) null));
		helper.assertTrue(sleeper.isWakePending(), "a face-down sleeper did not hear the explosion");
		helper.succeedWhen(() -> {
			helper.assertBlockPresent(Blocks.AIR, POS);
			helper.assertEntityPresent(io.github.bubba8587.bubbas_reworked_mobs.registry.ModEntities.woken(UndeadVariant.ZOMBIE), POS, 1.5);
		});
	}

	/** A statue picked up and placed again stays asleep through an explosion and a bell; a plain old-id item still places a wakeable sleeper. */
	@GameTest(maxTicks = 40)
	public void statueStaysInertAfterReplaceAndOldItemsPlace(GameTestHelper helper) {
		ServerPlayer player = TestPlayers.survival(helper);
		helper.setBlock(POS, ModBlocks.sleeper(UndeadVariant.SKELETON).defaultBlockState().setValue(SleeperBlock.POSE, SleeperPose.LYING)
				.setValue(SleeperBlock.RESTING, true));
		BlockPos abs = helper.absolutePos(POS);
		ItemStack picked = helper.getLevel().getBlockState(abs).getCloneItemStack(helper.getLevel(), abs, true);
		place(helper, player, picked);
		assertForm(helper, UndeadVariant.SKELETON, SleeperPose.LYING, true, "statue re-placed");
		SleeperBlockEntity statue = helper.getBlockEntity(POS, SleeperBlockEntity.class);
		statue.setSensitivity(10.0F);
		helper.getLevel().gameEvent(GameEvent.EXPLODE, helper.absoluteVec(Vec3.atCenterOf(POS.east(2))), GameEvent.Context.of((net.minecraft.world.entity.Entity) null));
		SleeperBells.rang(helper.getLevel(), helper.absolutePos(POS.east()), null);
		helper.assertFalse(statue.isWakePending(), "a re-placed statue woke");
		helper.assertTrue(statue.disturb(helper.getLevel().getGameTime(), 1000.0F) == 0.0F, "a re-placed statue hears noise");
		// Plain items (no form component) place a sleeper posed by the clicked face, not a statue.
		for (UndeadVariant variant : UndeadVariant.values()) {
			place(helper, player, new ItemStack(ModItems.sleeper(variant)));
			assertForm(helper, variant, SleeperPose.LYING, false, "placed on a floor from a plain " + variant + " item");
		}
		helper.succeed();
	}
}
