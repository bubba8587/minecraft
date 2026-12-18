// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.test;

import io.github.bubba8587.bubbas_totems_artifacts.registry.ModItems;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.UnendingCharge;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

/** What the Unending charge pays for: plain building blocks only. */
public class UnendingChargeGameTest {
	/** Building blocks are paid with charge; containers, storage blocks, ores and rare blocks use up the stack. */
	@GameTest(structure = TestSupport.FIELD, maxTicks = 20)
	public void chargePaysOnlyForBuildingBlocks(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		ItemStack totem = new ItemStack(ModItems.TOTEM_OF_UNENDING);
		UnendingCharge.set(totem, 100);
		player.setItemInHand(InteractionHand.OFF_HAND, totem);
		Item[] paid = {Items.COBBLESTONE, Items.OAK_PLANKS, Items.STONE_BRICK_STAIRS, Items.GLASS, Items.TERRACOTTA, Items.QUARTZ_BLOCK};
		Item[] unpaid = {Items.SHULKER_BOX, Items.CHEST, Items.NETHERITE_BLOCK, Items.DIAMOND_BLOCK, Items.IRON_BLOCK, Items.BEACON,
				Items.DIAMOND_ORE, Items.ANCIENT_DEBRIS, Items.BEEHIVE, Items.DRAGON_EGG, Items.SPAWNER};
		int x = 1;
		for (Item item : paid) {
			helper.assertTrue(place(helper, player, item, x++) == 2, item + " should be paid with charge");
		}
		for (Item item : unpaid) {
			helper.assertTrue(place(helper, player, item, x++) == 1, item + " should use up the stack");
		}
		helper.assertTrue(UnendingCharge.get(player.getOffhandItem()) == 100 - paid.length, "one charge per paid block");
		helper.succeed();
	}

	/** Places one {@code item} from a stack of 2 at column {@code x}; returns how many are left. */
	private static int place(GameTestHelper helper, ServerPlayer player, Item item, int x) {
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item, 2));
		BlockPos rel = new BlockPos(x, 0, 2);
		BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(helper.absolutePos(rel)).add(0, 0.5, 0), Direction.UP, helper.absolutePos(rel), false);
		player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
		helper.assertBlockPresent(net.minecraft.world.level.block.Block.byItem(item), rel.above());
		return player.getMainHandItem().getCount();
	}
}
