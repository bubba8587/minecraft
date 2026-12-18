// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.test;

import java.util.List;

import io.github.bubba8587.bubbas_totems_artifacts.registry.ModItems;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.EchoTuning;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.UnendingCharge;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

/** What the Unending charge pays for: anything, at a cost by kind; contents never copy. */
public class UnendingChargeGameTest {
	/** Each kind of block costs its tier; a cost the bar can't cover spends nothing and uses up the block. */
	@GameTest(structure = TestSupport.FIELD, maxTicks = 20)
	public void eachBlockCostsItsTier(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		record Case(Item item, int cost) {
		}
		List<Case> cases = List.of(new Case(Items.COBBLESTONE, EchoTuning.COST_BUILDING), new Case(Items.OAK_PLANKS, EchoTuning.COST_BUILDING),
				new Case(Items.CHEST, EchoTuning.COST_DEFAULT), new Case(Items.FURNACE, EchoTuning.COST_DEFAULT),
				new Case(Items.IRON_ORE, EchoTuning.COST_VALUABLE), new Case(Items.IRON_BLOCK, EchoTuning.COST_VALUABLE),
				new Case(Items.SHULKER_BOX, EchoTuning.COST_VALUABLE), new Case(Items.DIAMOND_BLOCK, EchoTuning.COST_PRECIOUS),
				new Case(Items.ANCIENT_DEBRIS, EchoTuning.COST_PRECIOUS), new Case(Items.NETHERITE_BLOCK, EchoTuning.COST_PRICELESS),
				new Case(Items.BEACON, EchoTuning.COST_PRICELESS), new Case(Items.DRAGON_EGG, EchoTuning.COST_UNIQUE));
		int x = 1;
		for (Case c : cases) {
			helper.assertTrue(UnendingCharge.cost(new ItemStack(c.item())) == c.cost(), c.item() + " should cost " + c.cost() + ", not "
					+ UnendingCharge.cost(new ItemStack(c.item())));
			// exactly enough: paid, the stack keeps its count and the bar empties
			holdTotem(player, c.cost());
			helper.assertTrue(place(helper, player, new ItemStack(c.item(), 2), x++) == 2, c.item() + " with " + c.cost() + " charge should be paid");
			helper.assertTrue(UnendingCharge.get(player.getOffhandItem()) == 0, c.item() + " should spend all " + c.cost());
			// one short: nothing spent, the block is used up
			if (c.cost() > 1) {
				holdTotem(player, c.cost() - 1);
				helper.assertTrue(place(helper, player, new ItemStack(c.item(), 2), x++) == 1, c.item() + " one charge short should use up the stack");
				helper.assertTrue(UnendingCharge.get(player.getOffhandItem()) == c.cost() - 1, c.item() + " one short should spend nothing");
			}
		}
		helper.succeed();
	}

	/** A full shulker box paid with charge is placed full, and the one left in hand is empty. */
	@GameTest(structure = TestSupport.FIELD, maxTicks = 20)
	public void contentsNeverCopy(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		holdTotem(player, EchoTuning.CHARGE_CAPACITY);
		ItemStack box = new ItemStack(Items.SHULKER_BOX);
		box.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(new ItemStack(Items.DIAMOND, 64))));
		helper.assertTrue(place(helper, player, box, 1) == 1, "the box stays in hand");
		ItemStack left = player.getMainHandItem();
		helper.assertTrue(left.is(Items.SHULKER_BOX) && left.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyItems().iterator().hasNext() == false, "the copy in hand is empty: " + left.getComponents());
		helper.assertTrue(helper.getBlockEntity(new BlockPos(1, 1, 2), ShulkerBoxBlockEntity.class).getItem(0).is(Items.DIAMOND), "the placed box is full");
		helper.succeed();
	}

	private static void holdTotem(ServerPlayer player, int charge) {
		ItemStack totem = new ItemStack(ModItems.TOTEM_OF_UNENDING);
		UnendingCharge.set(totem, charge);
		player.setItemInHand(InteractionHand.OFF_HAND, totem);
	}

	/** Places one of {@code stack} at column {@code x}; returns how many are left in hand. */
	private static int place(GameTestHelper helper, ServerPlayer player, ItemStack stack, int x) {
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		BlockPos rel = new BlockPos(x, 0, 2);
		BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(helper.absolutePos(rel)).add(0, 0.5, 0), Direction.UP, helper.absolutePos(rel), false);
		player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
		helper.assertBlockPresent(Block.byItem(stack.getItem()), rel.above());
		return player.getMainHandItem().getCount();
	}
}
