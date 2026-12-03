// dte:C8,B15,B17
package io.github.bubba8587.bubbas_world_tweaks.test;

import io.github.bubba8587.bubbas_world_tweaks.mixin.AbstractFurnaceStokerAccessor;
import io.github.bubba8587.bubbas_world_tweaks.soullava.SoulBubble;
import io.github.bubba8587.bubbas_world_tweaks.soullava.SoulBubbleGeysers;
import io.github.bubba8587.bubbas_world_tweaks.soullava.SoulfireLava;
import io.github.bubba8587.bubbas_world_tweaks.soullava.SoulfireLavaBucketItem;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.PointedDripstoneBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SpeleothemThickness;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Soulfire Lava mechanics (specs/world-tweaks/soulfire-lava.md). */
public class SoulfireLavaGameTest {
	private static final BlockPos SLOT = new BlockPos(2, 1, 2);

	/** Placing Soulfire Lava Bucket in the Overworld evaporates and leaves air. */
	@GameTest
	public void bucketEvaporatesInOverworld(GameTestHelper helper) {
		BlockPos target = helper.absolutePos(SLOT);
		helper.setBlock(SLOT, Blocks.AIR);
		SoulfireLavaBucketItem bucket = (SoulfireLavaBucketItem) SoulfireLava.BUCKET;
		boolean emptied = bucket.emptyContents(null, helper.getLevel(), target, null);
		helper.assertTrue(emptied, "bucket should report emptied (evaporated)");
		helper.assertBlockPresent(Blocks.AIR, SLOT);
		helper.succeed();
	}

	/** Cauldrons hold Soulfire Lava in any dimension, emit light 10, comparator 3, and scoop back out. */
	@GameTest
	public void cauldronWorksInOverworld(GameTestHelper helper) {
		helper.setBlock(SLOT, Blocks.CAULDRON);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(SoulfireLava.BUCKET));
		helper.useBlock(SLOT, player);
		helper.assertBlockPresent(SoulfireLava.CAULDRON, SLOT);
		helper.assertTrue(player.getMainHandItem().is(Items.BUCKET), "pouring should leave empty bucket");
		BlockState cauldron = helper.getBlockState(SLOT);
		helper.assertTrue(cauldron.getLightEmission() == 10, "light emission should be 10");
		helper.assertTrue(cauldron.getAnalogOutputSignal(helper.getLevel(), helper.absolutePos(SLOT), Direction.NORTH) == 3,
				"comparator output should be 3");

		helper.useBlock(SLOT, player);
		helper.assertBlockPresent(Blocks.CAULDRON, SLOT);
		helper.assertTrue(player.getMainHandItem().is(SoulfireLava.BUCKET), "scooping should return Soulfire Lava Bucket");
		helper.succeed();
	}

	/** Furnace fuel value is 40,000 ticks (2x vanilla lava bucket). */
	@GameTest
	public void furnaceFuelIs40000Ticks(GameTestHelper helper) {
		helper.setBlock(SLOT, Blocks.FURNACE);
		AbstractFurnaceBlockEntity furnace = helper.getBlockEntity(SLOT, AbstractFurnaceBlockEntity.class);
		int burn = ((AbstractFurnaceStokerAccessor) furnace).bubbas_world_tweaks$burnDuration(
				helper.getLevel(), new ItemStack(SoulfireLava.BUCKET));
		helper.assertTrue(burn == 40000, "expected 40000 burn ticks, got " + burn);
		helper.succeed();
	}

	/** Regular lava meeting a Soulfire Lava source converts the Soulfire Lava source to Crying Obsidian. */
	@GameTest
	public void regularLavaMeetsSoulfireSourceMakesCryingObsidian(GameTestHelper helper) {
		helper.setBlock(SLOT.below(), Blocks.STONE);
		helper.setBlock(SLOT.east().below(), Blocks.STONE);
		helper.setBlock(SLOT.east(), Blocks.LAVA.defaultBlockState().setValue(LiquidBlock.LEVEL, 1));
		helper.setBlock(SLOT, SoulfireLava.BLOCK.defaultBlockState().setValue(LiquidBlock.LEVEL, 0));
		helper.assertBlockPresent(Blocks.CRYING_OBSIDIAN, SLOT);
		helper.succeed();
	}

	/** Soulfire Lava meeting a regular lava source converts the regular lava source to Obsidian. */
	@GameTest
	public void soulfireMeetsRegularSourceMakesObsidian(GameTestHelper helper) {
		helper.setBlock(SLOT.below(), Blocks.STONE);
		helper.setBlock(SLOT.east().below(), Blocks.STONE);
		helper.setBlock(SLOT.east(), SoulfireLava.BLOCK.defaultBlockState().setValue(LiquidBlock.LEVEL, 1));
		helper.setBlock(SLOT, Blocks.LAVA.defaultBlockState().setValue(LiquidBlock.LEVEL, 0));
		helper.assertBlockPresent(Blocks.OBSIDIAN, SLOT);
		helper.succeed();
	}

	/** Flowing Soulfire Lava meeting flowing regular lava forms Magma Block. */
	@GameTest
	public void flowingMeetsFlowingMakesMagma(GameTestHelper helper) {
		helper.setBlock(SLOT.below(), Blocks.STONE);
		helper.setBlock(SLOT.east().below(), Blocks.STONE);
		helper.setBlock(SLOT.east(), Blocks.LAVA.defaultBlockState().setValue(LiquidBlock.LEVEL, 1));
		helper.setBlock(SLOT, SoulfireLava.BLOCK.defaultBlockState().setValue(LiquidBlock.LEVEL, 1));
		helper.assertBlockPresent(Blocks.MAGMA_BLOCK, SLOT);
		helper.succeed();
	}

	/** Dripstone under Soulfire Lava converts an already-full Lava Cauldron, but never fills an empty cauldron. */
	@GameTest(maxTicks = 120)
	public void dripstoneConvertsFullLavaCauldronOnly(GameTestHelper helper) {
		// Full lava cauldron setup at x=1
		BlockPos fullCauldron = new BlockPos(1, 1, 2);
		BlockPos fullTip = new BlockPos(1, 4, 2);
		helper.setBlock(fullCauldron, Blocks.LAVA_CAULDRON);
		helper.setBlock(fullTip, Blocks.POINTED_DRIPSTONE.defaultBlockState()
				.setValue(PointedDripstoneBlock.TIP_DIRECTION, Direction.DOWN)
				.setValue(PointedDripstoneBlock.THICKNESS, SpeleothemThickness.TIP));
		helper.setBlock(fullTip.above(), Blocks.STONE);
		helper.setBlock(fullTip.above(2), SoulfireLava.BLOCK);

		// Empty cauldron setup at x=3
		BlockPos emptyCauldron = new BlockPos(3, 1, 2);
		BlockPos emptyTip = new BlockPos(3, 4, 2);
		helper.setBlock(emptyCauldron, Blocks.CAULDRON);
		helper.setBlock(emptyTip, Blocks.POINTED_DRIPSTONE.defaultBlockState()
				.setValue(PointedDripstoneBlock.TIP_DIRECTION, Direction.DOWN)
				.setValue(PointedDripstoneBlock.THICKNESS, SpeleothemThickness.TIP));
		helper.setBlock(emptyTip.above(), Blocks.STONE);
		helper.setBlock(emptyTip.above(2), SoulfireLava.BLOCK);

		// Trigger transfer deterministically with chance = 0.0f
		PointedDripstoneBlock.maybeTransferFluid(helper.getBlockState(fullTip), helper.getLevel(), helper.absolutePos(fullTip), 0.0F);
		PointedDripstoneBlock.maybeTransferFluid(helper.getBlockState(emptyTip), helper.getLevel(), helper.absolutePos(emptyTip), 0.0F);

		helper.runAfterDelay(65, () -> {
			helper.assertBlockPresent(SoulfireLava.CAULDRON, fullCauldron);
			helper.assertBlockPresent(Blocks.CAULDRON, emptyCauldron);
			helper.succeed();
		});
	}

	/** A rising SoulBubble lifts a rider, lights its column, and cleans up its light block when it pops. */
	@GameTest(maxTicks = 120)
	public void soulBubbleRisesCarriesRiderAndCleansLight(GameTestHelper helper) {
		BlockPos surface = new BlockPos(2, 1, 2);
		helper.setBlock(surface.below(), Blocks.SOUL_SAND);
		helper.setBlock(surface, SoulfireLava.BLOCK);
		// Ceiling 4 blocks above surface so the bubble pops cleanly within the test
		BlockPos ceiling = surface.above(4);
		helper.setBlock(ceiling, Blocks.STONE);

		SoulBubble bubble = SoulBubbleGeysers.spawnBubble(helper.getLevel(), helper.absolutePos(surface));
		helper.assertTrue(bubble != null, "bubble should spawn");
		Pig rider = helper.spawn(EntityTypes.PIG, surface.above(2));
		double startY = rider.getY();
		rider.snapTo(bubble.getX(), bubble.getBoundingBox().maxY + 0.05, bubble.getZ(), 0.0F, 0.0F);

		helper.runAfterDelay(15, () -> {
			helper.assertTrue(rider.getY() > startY + 0.3 || rider.getY() > bubble.getY(), "rider should be lifted by bubble");
			boolean hasLight = false;
			for (int dy = 1; dy <= 3; dy++) {
				if (helper.getBlockState(surface.above(dy)).is(Blocks.LIGHT)) {
					hasLight = true;
				}
			}
			helper.assertTrue(hasLight, "rising bubble should place a light block in its column");
		});

		helper.runAfterDelay(70, () -> {
			helper.assertTrue(!bubble.isAlive(), "bubble should pop at ceiling");
			for (int dy = 1; dy <= 3; dy++) {
				helper.assertTrue(!helper.getBlockState(surface.above(dy)).is(Blocks.LIGHT),
						"light block must be cleaned up after bubble pops");
			}
			helper.succeed();
		});
	}

	/** When Reworked Mobs is loaded, a Blaze touching Soulfire Lava transforms into a Soulfire Blaze. */
	@GameTest(maxTicks = 40)
	public void blazeTransformsIntoSoulfireBlaze(GameTestHelper helper) {
		if (!FabricLoader.getInstance().isModLoaded("bubbas_reworked_mobs")) {
			helper.succeed();
			return;
		}
		helper.setBlock(SLOT, SoulfireLava.BLOCK);
		Blaze blaze = helper.spawn(EntityTypes.BLAZE, SLOT);
		EntityType<?> soulBlazeType = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.fromNamespaceAndPath("bubbas_reworked_mobs", "soulfire_blaze"));
		helper.succeedWhen(() -> {
			helper.assertTrue(!blaze.isAlive(), "regular blaze should be replaced");
			AABB area = AABB.ofSize(Vec3.atCenterOf(helper.absolutePos(SLOT)), 6, 6, 6);
			boolean found = !helper.getLevel().getEntities(soulBlazeType, area, e -> e.isAlive()).isEmpty();
			helper.assertTrue(found, "a Soulfire Blaze should spawn in its place");
		});
	}
}
