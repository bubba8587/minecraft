// dte:C8,B15,B17
package io.github.bubba8587.bubbas_world_tweaks.test;

import io.github.bubba8587.bubbas_world_tweaks.BubbasWorldTweaks;
import io.github.bubba8587.bubbas_world_tweaks.mixin.AbstractFurnaceStokerAccessor;
import io.github.bubba8587.bubbas_world_tweaks.soullava.SoulfireLava;
import io.github.bubba8587.bubbas_world_tweaks.soullava.SoulfireLavaBucketItem;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.monster.Strider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.PointedDripstoneBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SpeleothemThickness;
import net.minecraft.world.level.pathfinder.PathComputationType;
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

	/** Vanilla treats Soulfire Lava as lava: entities are in lava, its current pushes as Nether lava's does, and mobs don't path into it. */
	@GameTest(maxTicks = 40)
	public void soulfireLavaIsLavaToVanilla(GameTestHelper helper) {
		helper.setBlock(SLOT.below(), Blocks.STONE);
		helper.setBlock(SLOT, SoulfireLava.BLOCK);
		helper.assertTrue(helper.getLevel().getFluidState(helper.absolutePos(SLOT)).is(FluidTags.LAVA), "Soulfire Lava should be in #minecraft:lava");
		helper.assertFalse(helper.getBlockState(SLOT).isPathfindable(PathComputationType.LAND), "mobs should not path into Soulfire Lava");
		var nether = helper.getLevel().getServer().getLevel(net.minecraft.world.level.Level.NETHER);
		helper.assertTrue(nether != null && SoulfireLava.STILL.getFlowScale(helper.getLevel()) == net.minecraft.world.level.material.Fluids.LAVA.getFlowScale(nether),
				"Soulfire Lava's current should push as hard as Nether lava's");
		Strider strider = helper.spawn(EntityTypes.STRIDER, SLOT);
		helper.runAfterDelay(10, () -> {
			helper.assertTrue(strider.isInLava(), "a strider in Soulfire Lava should be in lava");
			helper.assertBlockPresent(SoulfireLava.BLOCK, SLOT);
			helper.succeed();
		});
	}

	/** Soulfire Lava meeting blue ice forms Soul Sand over a soul sand floor and Soul Soil over any other, source or flowing; a player nearby earns Floor Plan. */
	@GameTest
	public void soulfireLavaMeetsBlueIce(GameTestHelper helper) {
		ServerPlayer witness = helper.makeMockServerPlayerInLevel();
		Vec3 near = helper.absoluteVec(new Vec3(3.5, 2.0, 5.5));
		witness.snapTo(near.x, near.y, near.z, 0.0F, 0.0F);
		var floorPlan = helper.getLevel().getServer().getAdvancements().get(BubbasWorldTweaks.id("floor_plan"));
		int x = 0;
		for (Block floor : new Block[] { Blocks.SOUL_SAND, Blocks.STONE }) {
			for (int level : new int[] { 0, 1 }) {
				BlockPos at = new BlockPos(x, 1, 2);
				x += 2;
				helper.setBlock(at.below(), floor);
				helper.setBlock(at.north(), Blocks.BLUE_ICE);
				helper.setBlock(at, SoulfireLava.BLOCK.defaultBlockState().setValue(LiquidBlock.LEVEL, level));
				helper.assertBlockPresent(floor == Blocks.SOUL_SAND ? Blocks.SOUL_SAND : Blocks.SOUL_SOIL, at);
			}
		}
		helper.assertTrue(witness.getAdvancements().getOrStartProgress(floorPlan).isDone(), "a soul generator nearby didn't award Floor Plan");
		helper.getLevel().getServer().getPlayerList().remove(witness);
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

	/** A Blaze touching Soulfire Lava transforms into Reworked Mobs' Soulfire Blaze. */
	@GameTest(maxTicks = 40)
	public void blazeTransformsIntoSoulfireBlaze(GameTestHelper helper) {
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

	/** Reworked Mobs' Soulguard makes Soulfire Lava harmless (no fire, no damage); without it a pig burns. */
	@GameTest(maxTicks = 80)
	public void soulguardSwimsInSoulfireLava(GameTestHelper helper) {
		BlockPos guardedAt = SLOT;
		BlockPos bareAt = SLOT.east(2);
		helper.setBlock(guardedAt, SoulfireLava.BLOCK);
		helper.setBlock(bareAt, SoulfireLava.BLOCK);
		var enchantments = helper.getLevel().registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT);
		var soulguard = enchantments.getOrThrow(net.minecraft.resources.ResourceKey.create(
				net.minecraft.core.registries.Registries.ENCHANTMENT, Identifier.fromNamespaceAndPath("bubbas_reworked_mobs", "soulguard")));
		Pig guarded = helper.spawn(EntityTypes.PIG, guardedAt);
		ItemStack boots = new ItemStack(Items.LEATHER_BOOTS);
		boots.enchant(soulguard, 1);
		guarded.setItemSlot(EquipmentSlot.FEET, boots);
		Pig bare = helper.spawn(EntityTypes.PIG, bareAt);
		helper.runAfterDelay(60, () -> {
			helper.assertTrue(bare.getHealth() < bare.getMaxHealth() || !bare.isAlive(), "the bare pig should be hurt by Soulfire Lava");
			helper.assertTrue(guarded.isAlive() && guarded.getHealth() == guarded.getMaxHealth(),
					"the Soulguard pig took damage: " + guarded.getHealth() + "/" + guarded.getMaxHealth());
			helper.assertTrue(guarded.getRemainingFireTicks() <= 0, "the Soulguard pig is on fire: " + guarded.getRemainingFireTicks());
			helper.succeed();
		});
	}
}
