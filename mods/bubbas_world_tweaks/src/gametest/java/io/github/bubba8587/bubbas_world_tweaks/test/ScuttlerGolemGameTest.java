// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.test;

import java.util.List;

import io.github.bubba8587.bubbas_world_tweaks.golem.scuttler.ScuttlerGolem;
import io.github.bubba8587.bubbas_world_tweaks.golem.scuttler.ScuttlerGolems;
import io.github.bubba8587.bubbas_world_tweaks.golem.scuttler.ScuttlerTransit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityProcessor;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntitySpawnRequest;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

/** Scuttler Golem: build, carrying a barrel across rune stations, surviving a save, waiting at a blocked drop-off. */
public class ScuttlerGolemGameTest {
	/** Ground-level barrel spots (y 1 on stone floor y 0), ceiling rune blocks (y 4 = 3 above barrel), and 2x2 sculk patches (y 0). */
	static final BlockPos PICKUP = new BlockPos(1, 1, 1);
	static final BlockPos DROPOFF_SPOT = new BlockPos(6, 1, 6);
	static final BlockPos PICKUP_CEILING = PICKUP.above(3);
	static final BlockPos DROPOFF_CEILING = DROPOFF_SPOT.above(3);
	static final BlockPos PICKUP_PATCH = new BlockPos(2, 0, 1);
	static final BlockPos DROPOFF_PATCH = new BlockPos(4, 0, 6);

	/** Two rune-matched 2x2 sculk patches, ceiling rune over pickup & dropoff, full pickup barrel, and a golem on the pickup patch. */
	private static ScuttlerGolem station(GameTestHelper helper, int patchRune) {
		ServerLevel level = helper.getLevel();
		TestScuttlerRunes.clearArea(helper.absolutePos(BlockPos.ZERO), 8);
		for (int x = 0; x <= 7; x++) {
			for (int z = 0; z <= 7; z++) {
				helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
			}
		}
		helper.setBlock(PICKUP, Blocks.BARREL);
		helper.setBlock(PICKUP_CEILING, Blocks.STONE);
		helper.setBlock(DROPOFF_CEILING, Blocks.STONE);
		for (int dx = 0; dx <= 1; dx++) {
			for (int dz = 0; dz <= 1; dz++) {
				helper.setBlock(PICKUP_PATCH.offset(dx, 0, dz), Blocks.SCULK);
				helper.setBlock(DROPOFF_PATCH.offset(dx, 0, dz), Blocks.SCULK);
			}
		}
		TestScuttlerRunes.carvePatch(level, helper.absolutePos(PICKUP_PATCH), patchRune, patchRune + 1, patchRune + 2, patchRune + 3);
		TestScuttlerRunes.carvePatch(level, helper.absolutePos(DROPOFF_PATCH), patchRune + 3, patchRune + 2, patchRune + 1, patchRune);
		TestScuttlerRunes.carve(level, helper.absolutePos(PICKUP_CEILING), Direction.DOWN, 0);
		TestScuttlerRunes.carve(level, helper.absolutePos(DROPOFF_CEILING), Direction.DOWN, 0);

		BarrelBlockEntity barrel = helper.getBlockEntity(PICKUP, BarrelBlockEntity.class);
		for (int i = 0; i < barrel.getContainerSize(); i++) {
			barrel.setItem(i, new ItemStack(i == 0 ? Items.DIAMOND : Items.COBBLESTONE, 64));
		}
		ScuttlerGolem golem = helper.spawn(ScuttlerGolems.SCUTTLER_GOLEM, new BlockPos(2, 1, 1));
		golem.setNoAi(true);
		golem.assignHomePatch(level, helper.absolutePos(PICKUP_PATCH));
		return golem;
	}

	private static boolean fullBarrel(ItemContainerContents contents) {
		List<ItemStack> items = contents.itemCopies().toList();
		return items.size() == 27 && items.getFirst().is(Items.DIAMOND) && items.getFirst().getCount() == 64
				&& items.stream().skip(1).allMatch(s -> s.is(Items.COBBLESTONE) && s.getCount() == 64);
	}

	private static void assertBarrelDelivered(GameTestHelper helper) {
		helper.assertBlockPresent(Blocks.BARREL, DROPOFF_SPOT);
		BarrelBlockEntity barrel = helper.getBlockEntity(DROPOFF_SPOT, BarrelBlockEntity.class);
		helper.assertTrue(barrel.getItem(0).is(Items.DIAMOND) && barrel.getItem(0).getCount() == 64, "diamonds lost: " + barrel.getItem(0));
		for (int i = 1; i < barrel.getContainerSize(); i++) {
			helper.assertTrue(barrel.getItem(i).is(Items.COBBLESTONE) && barrel.getItem(i).getCount() == 64, "slot " + i + " lost");
		}
	}

	private static boolean inTransit(GameTestHelper helper, ScuttlerGolem golem) {
		return ScuttlerTransit.get(helper.getLevel()).find(golem.getUUID()) != null;
	}

	/** A full barrel under a ceiling rune is lifted whole, travels underground to the matching patch, and is set down under the matching ceiling rune. */
	public static void carriesFullBarrel(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ScuttlerGolem golem = station(helper, 1);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(golem.isCarrying(), "did not take the full barrel"))
				.thenExecute(() -> {
					helper.assertBlockPresent(Blocks.AIR, PICKUP);
					helper.assertTrue(fullBarrel(golem.carried().getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY)),
							"carried barrel lost items");
				})
				.thenWaitUntil(() -> helper.assertTrue(inTransit(helper, golem), "never went underground"))
				.thenExecute(() -> {
					helper.assertEntityNotPresent(ScuttlerGolems.SCUTTLER_GOLEM);
					ScuttlerTransit.get(level).arriveNow(level, golem.getUUID());
				})
				.thenWaitUntil(() -> assertBarrelDelivered(helper))
				.thenWaitUntil(() -> helper.assertTrue(inTransit(helper, golem), "did not head home"))
				.thenExecute(() -> ScuttlerTransit.get(level).arriveNow(level, golem.getUUID()))
				.thenWaitUntil(() -> {
					ScuttlerGolem home = helper.getLevel().getEntity(golem.getUUID()) instanceof ScuttlerGolem g ? g : null;
					helper.assertTrue(home != null && !home.isCarrying() && home.phase() == ScuttlerGolem.State.IDLE, "not home and idle");
					helper.assertTrue(home.distanceToSqr(helper.absoluteVec(Vec3.atCenterOf(PICKUP_PATCH.above()))) < 9.0, "surfaced away from home patch");
				})
				.thenSucceed();
	}

	/** The transit data, written out and read back the way a restart does, still holds the golem with the barrel and every item. */
	public static void transitSurvivesSaveLoad(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ScuttlerGolem golem = station(helper, 2);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(inTransit(helper, golem), "never went underground"))
				.thenExecute(() -> {
					var ops = level.registryAccess().createSerializationContext(NbtOps.INSTANCE);
					Tag saved = ScuttlerTransit.CODEC.encodeStart(ops, ScuttlerTransit.get(level)).getOrThrow();
					ScuttlerTransit reloaded = ScuttlerTransit.CODEC.parse(ops, saved).getOrThrow();
					ScuttlerTransit.Traveller t = reloaded.find(golem.getUUID());
					helper.assertTrue(t != null, "traveller lost in save/load");
					ScuttlerGolem copy = (ScuttlerGolem) EntityType.loadEntityRecursive(t.golem, level,
							new EntitySpawnRequest(EntitySpawnReason.LOAD, true), EntityProcessor.NOP);
					helper.assertTrue(copy != null && copy.isCarrying(), "reloaded golem lost its barrel");
					helper.assertTrue(fullBarrel(copy.carried().getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY)),
							"reloaded barrel lost items");
					level.getDataStorage().set(ScuttlerTransit.TYPE, reloaded);
					reloaded.arriveNow(level, golem.getUUID());
				})
				.thenWaitUntil(() -> assertBarrelDelivered(helper))
				.thenWaitUntil(() -> helper.assertTrue(inTransit(helper, golem), "did not head home"))
				.thenExecute(() -> ScuttlerTransit.get(level).forget(golem.getUUID()))
				.thenSucceed();
	}

	/** An occupied drop-off makes it wait there with the barrel until it's cleared. */
	public static void waitsAtBlockedDropoff(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ScuttlerGolem golem = station(helper, 3);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(golem.isCarrying(), "did not take the full barrel"))
				.thenExecute(() -> helper.setBlock(DROPOFF_SPOT, Blocks.BARREL))
				.thenWaitUntil(() -> helper.assertTrue(inTransit(helper, golem), "never went underground"))
				.thenExecute(() -> ScuttlerTransit.get(level).arriveNow(level, golem.getUUID()))
				.thenWaitUntil(() -> {
					ScuttlerGolem g = level.getEntity(golem.getUUID()) instanceof ScuttlerGolem s ? s : null;
					helper.assertTrue(g != null && g.phase() == ScuttlerGolem.State.WAITING && g.isCarrying(), "not waiting with the barrel");
				})
				.thenIdle(20)
				.thenExecute(() -> {
					ScuttlerGolem g = (ScuttlerGolem) level.getEntity(golem.getUUID());
					helper.assertTrue(g != null && g.phase() == ScuttlerGolem.State.WAITING && g.isCarrying(), "stopped waiting while blocked");
					helper.setBlock(DROPOFF_SPOT, Blocks.AIR);
				})
				.thenWaitUntil(() -> assertBarrelDelivered(helper))
				.thenWaitUntil(() -> helper.assertTrue(inTransit(helper, golem), "did not head home"))
				.thenExecute(() -> ScuttlerTransit.get(level).forget(golem.getUUID()))
				.thenSucceed();
	}

	/** A carved pumpkin in front of two sculk blocks in a line builds one scuttler golem facing the pumpkin and uses up all three; a pumpkin on top of sculk builds nothing. */
	public static void pumpkinOnSculkBuildsAGolem(GameTestHelper helper) {
		BlockPos head = new BlockPos(1, 1, 2);
		BlockPos middle = head.east();
		BlockPos tail = middle.east();
		for (BlockPos pos : new BlockPos[] {head, middle, tail}) {
			helper.setBlock(pos.below(), Blocks.STONE);
		}
		helper.setBlock(middle, Blocks.SCULK);
		helper.setBlock(tail, Blocks.SCULK);
		helper.setBlock(head, Blocks.CARVED_PUMPKIN);
		helper.assertEntitiesPresent(ScuttlerGolems.SCUTTLER_GOLEM, 1);
		helper.assertBlockPresent(Blocks.AIR, head);
		helper.assertBlockPresent(Blocks.AIR, middle);
		helper.assertBlockPresent(Blocks.AIR, tail);
		ScuttlerGolem golem = helper.getLevel().getEntities(ScuttlerGolems.SCUTTLER_GOLEM, e -> true).stream()
				.filter(e -> e.blockPosition().equals(helper.absolutePos(middle))).findFirst()
				.orElseThrow(() -> helper.assertionException("golem not on the middle block"));
		if (golem.getDirection() != Direction.WEST) {
			throw helper.assertionException("golem faces " + golem.getDirection() + ", not its pumpkin head (west)");
		}
		golem.discard();

		BlockPos stack = new BlockPos(1, 1, 4);
		helper.setBlock(stack.below(), Blocks.STONE);
		helper.setBlock(stack, Blocks.SCULK);
		helper.setBlock(stack.above(), Blocks.CARVED_PUMPKIN);
		helper.assertEntitiesPresent(ScuttlerGolems.SCUTTLER_GOLEM, 0);
		helper.assertBlockPresent(Blocks.CARVED_PUMPKIN, stack.above());
		helper.succeed();
	}

	// --- milestone tests (the core suite runs carriesFullBarrel) ---

	@GameTest
	public void pumpkinOnSculkBuildsAScuttler(GameTestHelper helper) {
		pumpkinOnSculkBuildsAGolem(helper);
	}

	@GameTest(maxTicks = 600)
	public void scuttlerTransitSurvivesSaveLoad(GameTestHelper helper) {
		transitSurvivesSaveLoad(helper);
	}

	@GameTest(maxTicks = 600)
	public void scuttlerWaitsAtBlockedDropoff(GameTestHelper helper) {
		waitsAtBlockedDropoff(helper);
	}
}
