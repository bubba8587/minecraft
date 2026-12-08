// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.test;

import io.github.bubba8587.bubbas_reworked_mobs.bogged.BoggedLurk;
import io.github.bubba8587.bubbas_reworked_mobs.creeper.CreeperAccess;
import io.github.bubba8587.bubbas_reworked_mobs.creeper.CreeperTuning;
import io.github.bubba8587.bubbas_reworked_mobs.mixin.MobGoalsAccessor;
import io.github.bubba8587.bubbas_reworked_mobs.undead.FireWard;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.skeleton.Bogged;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

/** Fire as a weak ward (specs/undead/README.md). Milestone. */
public class FireWardGameTest {
	private static final String FIELD = CreeperGameTest.FIELD;

	/** An idle zombie standing by a lit campfire walks off to a few blocks away. */
	@GameTest(environment = "bubbas_reworked_mobs-test:creeper_spawn", structure = FIELD, maxTicks = 200)
	public void idleMobsKeepAwayFromALitCampfire(GameTestHelper helper) {
		BlockPos fire = new BlockPos(12, 1, 8);
		helper.setBlock(fire, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
		Mob zombie = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(10, 1, 8));
		helper.succeedWhen(() -> {
			double d = zombie.position().distanceTo(Vec3.atBottomCenterOf(helper.absolutePos(fire)));
			helper.assertTrue(d >= 4.0, "the zombie should keep off the fire, it's " + d + " away");
			zombie.discard();
		});
	}

	/** A creeper hissing by a lit campfire keeps its hiss: the player who lit it can still sneak to defuse it. */
	@GameTest(environment = "bubbas_reworked_mobs-test:creeper_fuse", structure = FIELD, maxTicks = 80)
	public void aHissingCreeperByAFireCanStillBeDefused(GameTestHelper helper) {
		helper.setBlock(new BlockPos(12, 1, 7), Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
		Creeper creeper = CreeperGameTest.creeper(helper, 12.5, 8.5, true);
		ServerPlayer player = TestPlayers.survivalAt(helper, 12.5, 11.5);
		player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.RESISTANCE, 200, 4, false, false));
		helper.startSequence()
				.thenExecuteAfter(2, () -> CreeperAccess.mind(creeper).startle(CreeperTuning.METER_FULL, player))
				.thenExecuteAfter(15, () -> {
					helper.assertTrue(CreeperAccess.mind(creeper).isFusing() && creeper.getSwellDir() > 0, "it should be hissing by the fire");
					player.setShiftKeyDown(true);
				})
				.thenExecuteAfter(2, () -> helper.assertTrue(!CreeperAccess.mind(creeper).isFusing() && creeper.getSwellDir() < 0,
						"sneaking should defuse it by the fire: " + CreeperAccess.mind(creeper).phases()))
				.thenExecuteAfter(30, () -> {
					helper.assertTrue(creeper.isAlive(), "a defused creeper doesn't explode");
					TestPlayers.remove(helper, player);
					creeper.discard();
				})
				.thenSucceed();
	}

	/** A lurking bogged's mind is at work, so the ward waits; idle, it doesn't. */
	@GameTest(maxTicks = 20)
	public void aLurkingBoggedHoldsOffTheWard(GameTestHelper helper) {
		Bogged bogged = helper.spawn(EntityTypes.BOGGED, new BlockPos(2, 1, 2));
		GoalSelector goals = ((MobGoalsAccessor) bogged).brm$goalSelector();
		helper.assertTrue(!FireWard.atWork(bogged, goals), "an idle bogged's mind isn't at work");
		BoggedLurk.lurkAt(bogged, helper.absolutePos(new BlockPos(2, 1, 2)));
		helper.assertTrue(FireWard.atWork(bogged, goals), "a lurking bogged's mind is at work");
		bogged.discard();
		helper.succeed();
	}

	/**
	 * Every goal of ours that moves a fire-fearing mob below the ward's priority tells the ward when its mind is at work,
	 * unless it is idle-time movement the ward may steer (wandering, picking up loot, drifting to a horde) or a wrapper that
	 * switches a vanilla goal on and off.
	 */
	@GameTest(structure = FIELD)
	public void everyMindGoalTellsTheWardWhenItIsAtWork(GameTestHelper helper) {
		java.util.Set<Class<?>> steerable = java.util.Set.of(io.github.bubba8587.bubbas_reworked_mobs.loot.GrabLootGoal.class,
				io.github.bubba8587.bubbas_reworked_mobs.undead.entity.DriftToHordeGoal.class,
				io.github.bubba8587.bubbas_reworked_mobs.creeper.ChargedOnlyGoal.class,
				io.github.bubba8587.bubbas_reworked_mobs.drowned.VanillaOnlyGoal.class);
		java.util.List<String> blind = new java.util.ArrayList<>();
		int checked = 0;
		for (EntityType<?> type : net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE) {
			if (!(type.create(helper.getLevel(), EntitySpawnReason.COMMAND) instanceof Mob mob)) {
				continue;
			}
			if (FireWard.fearsFire(mob)) {
				checked++;
				for (WrappedGoal wrapped : ((MobGoalsAccessor) mob).brm$goalSelector().getAvailableGoals()) {
					Goal goal = wrapped.getGoal();
					if (wrapped.getPriority() > FireWard.PRIORITY && wrapped.getFlags().contains(Goal.Flag.MOVE)
							&& goal.getClass().getName().startsWith("io.github.bubba8587.") && !(goal instanceof RandomStrollGoal)
							&& !(goal instanceof FireWard.MindAtWork) && !steerable.contains(goal.getClass())) {
						blind.add(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(type) + ": " + goal.getClass().getName());
					}
				}
			}
			mob.discard();
		}
		helper.assertTrue(checked > 10, "only " + checked + " fire-fearing mobs found");
		helper.assertTrue(blind.isEmpty(), "goals the ward would cut off mid-work: " + blind);
		helper.succeed();
	}

	/** Lit campfires, soul campfires and fire repel; an unlit campfire doesn't. */
	@GameTest(structure = FIELD)
	public void onlyLitFireRepels(GameTestHelper helper) {
		helper.assertTrue(FireWard.repels(Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true)), "lit campfire");
		helper.assertTrue(FireWard.repels(Blocks.SOUL_CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true)), "lit soul campfire");
		helper.assertTrue(FireWard.repels(Blocks.FIRE.defaultBlockState()) && FireWard.repels(Blocks.SOUL_FIRE.defaultBlockState()), "fire");
		helper.assertTrue(!FireWard.repels(Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, false)), "an unlit campfire doesn't");
		helper.succeed();
	}

	/** Only hostile mobs that fear fire: no fire-immune or Nether mobs, no warden. */
	@GameTest(structure = FIELD)
	public void onlyFireFearingMobs(GameTestHelper helper) {
		for (EntityType<? extends Mob> type : java.util.List.of(EntityTypes.ZOMBIE, EntityTypes.SKELETON, EntityTypes.CREEPER, EntityTypes.SPIDER)) {
			helper.assertTrue(FireWard.fearsFire(type.create(helper.getLevel(), EntitySpawnReason.COMMAND)), type + " fears fire");
		}
		for (EntityType<? extends Mob> type : java.util.List.of(EntityTypes.BLAZE, EntityTypes.WITHER_SKELETON, EntityTypes.PIGLIN, EntityTypes.HOGLIN,
				EntityTypes.ZOMBIFIED_PIGLIN, EntityTypes.MAGMA_CUBE, EntityTypes.WARDEN, EntityTypes.COW)) {
			helper.assertTrue(!FireWard.fearsFire(type.create(helper.getLevel(), EntitySpawnReason.COMMAND)), type + " doesn't");
		}
		helper.succeed();
	}
}
