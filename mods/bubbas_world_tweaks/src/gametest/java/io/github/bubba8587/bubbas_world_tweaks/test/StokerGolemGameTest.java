// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.test;

import io.github.bubba8587.bubbas_world_tweaks.golem.stoker.StokerGolem;
import io.github.bubba8587.bubbas_world_tweaks.golem.stoker.StokerGolems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

/** Stoker Golem: building, and moving items between its chests and furnaces. */
public class StokerGolemGameTest {
	private static final BlockPos CHEST = new BlockPos(1, 1, 1);
	private static final BlockPos FURNACE = new BlockPos(5, 1, 1);
	private static final BlockPos SMOKER = new BlockPos(5, 1, 5);

	private static void floor(GameTestHelper helper) {
		for (int x = 0; x <= 6; x++) {
			for (int z = 0; z <= 6; z++) {
				helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
			}
		}
	}

	private static ChestBlockEntity chest(GameTestHelper helper, ItemStack... items) {
		helper.setBlock(CHEST, Blocks.CHEST);
		ChestBlockEntity chest = helper.getBlockEntity(CHEST, ChestBlockEntity.class);
		for (int i = 0; i < items.length; i++) {
			chest.setItem(i, items[i]);
		}
		return chest;
	}

	private static StokerGolem golem(GameTestHelper helper) {
		StokerGolem golem = helper.spawn(StokerGolems.STOKER_GOLEM, new BlockPos(3, 1, 3));
		golem.setWorkRange(8);
		golem.setHomeTo(helper.absolutePos(new BlockPos(3, 1, 3)), 4);
		return golem;
	}

	private static int count(Container container, Item item) {
		return container.countItem(item);
	}

	/** A carved pumpkin on chiseled polished blackstone builds one stoker golem and uses up both blocks. */
	public static void pumpkinOnBlackstoneBuilds(GameTestHelper helper) {
		BlockPos block = new BlockPos(2, 1, 2);
		helper.setBlock(block.below(), Blocks.STONE);
		helper.setBlock(block, Blocks.CHISELED_POLISHED_BLACKSTONE);
		helper.setBlock(block.above(), Blocks.CARVED_PUMPKIN);
		helper.assertEntitiesPresent(StokerGolems.STOKER_GOLEM, 1);
		helper.assertBlockPresent(Blocks.AIR, block);
		helper.assertBlockPresent(Blocks.AIR, block.above());
		helper.succeed();
	}

	/** Raw iron and coal from a chest go into a furnace, and the iron ingot ends up back in a chest. */
	public static void smeltsIronChestToChest(GameTestHelper helper) {
		floor(helper);
		ChestBlockEntity chest = chest(helper, new ItemStack(Items.RAW_IRON), new ItemStack(Items.COAL));
		helper.setBlock(FURNACE, Blocks.FURNACE);
		StokerGolem golem = golem(helper);
		helper.succeedWhen(() -> {
			helper.assertTrue(count(chest, Items.IRON_INGOT) == 1, "no iron ingot in the chest yet");
			helper.assertTrue(count(chest, Items.RAW_IRON) == 0 && count(chest, Items.COAL) == 0, "raw iron or coal left in the chest");
			helper.assertTrue(golem.getMainHandItem().isEmpty(), "still carrying " + golem.getMainHandItem());
			helper.assertTrue(ChestBlockEntity.getOpenCount(helper.getLevel(), helper.absolutePos(CHEST)) == 0, "chest left open");
		});
	}

	/** Logs are cooked, never burned: with only logs there is no fire; once coal comes, they become charcoal in the chest. */
	public static void logBecomesCharcoal(GameTestHelper helper) {
		floor(helper);
		ChestBlockEntity chest = chest(helper, new ItemStack(Items.OAK_LOG, 2));
		helper.setBlock(FURNACE, Blocks.FURNACE);
		AbstractFurnaceBlockEntity furnace = helper.getBlockEntity(FURNACE, AbstractFurnaceBlockEntity.class);
		golem(helper);
		helper.onEachTick(() -> helper.assertTrue(!furnace.getItem(1).is(Items.OAK_LOG), "a log was put in as fuel"));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(furnace.getItem(0).is(Items.OAK_LOG), "logs not loaded to cook"))
				.thenIdle(100)
				.thenExecute(() -> {
					helper.assertTrue(furnace.getItem(1).isEmpty() && count(chest, Items.OAK_LOG) == 0, "fuel slot or chest not as expected");
					chest.setItem(5, new ItemStack(Items.COAL));
				})
				.thenWaitUntil(() -> helper.assertTrue(count(chest, Items.CHARCOAL) == 2, "no charcoal in the chest yet"))
				.thenSucceed();
	}

	/** Food goes to a smoker even when a plain furnace is nearer. */
	public static void foodGoesToSmoker(GameTestHelper helper) {
		floor(helper);
		chest(helper, new ItemStack(Items.BEEF), new ItemStack(Items.COAL));
		helper.setBlock(new BlockPos(2, 1, 1), Blocks.FURNACE);
		helper.setBlock(SMOKER, Blocks.SMOKER);
		AbstractFurnaceBlockEntity furnace = helper.getBlockEntity(new BlockPos(2, 1, 1), AbstractFurnaceBlockEntity.class);
		AbstractFurnaceBlockEntity smoker = helper.getBlockEntity(SMOKER, AbstractFurnaceBlockEntity.class);
		golem(helper);
		helper.onEachTick(() -> helper.assertTrue(furnace.getItem(0).isEmpty(), "beef went into the plain furnace"));
		helper.succeedWhen(() -> helper.assertTrue(smoker.getItem(0).is(Items.BEEF) || smoker.getItem(2).is(Items.COOKED_BEEF),
				"no beef in the smoker yet"));
	}

	// --- milestone tests (the core suite runs smeltsIronChestToChest) ---

	@GameTest
	public void pumpkinOnBlackstoneBuildsAStoker(GameTestHelper helper) {
		pumpkinOnBlackstoneBuilds(helper);
	}

	@GameTest(maxTicks = 2000)
	public void stokerLogBecomesCharcoal(GameTestHelper helper) {
		logBecomesCharcoal(helper);
	}

	@GameTest(maxTicks = 800)
	public void stokerFoodGoesToSmoker(GameTestHelper helper) {
		foodGoesToSmoker(helper);
	}
}
