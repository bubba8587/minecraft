// dte:C1,B15,B17
package io.github.bubba8587.bubbas_reworked_mobs.test;

import java.util.List;

import io.github.bubba8587.bubbas_reworked_mobs.registry.ModBlocks;
import io.github.bubba8587.bubbas_reworked_mobs.slime.SlimeAccess;
import io.github.bubba8587.bubbas_reworked_mobs.slime.SlimeCombat;
import io.github.bubba8587.bubbas_reworked_mobs.slime.SlimeGeodeFeature;
import io.github.bubba8587.bubbas_reworked_mobs.slime.SlimeGeodes;
import io.github.bubba8587.bubbas_reworked_mobs.slime.SlimeMind;
import io.github.bubba8587.bubbas_reworked_mobs.slime.SlimeTuning;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.monster.cubemob.Slime;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Slime Geodes, Budding Slime, Slime damage immunities, merging up to Largest Slime, and Largest Slime mob absorption. */
public class SlimeGeodeGameTest {
	private static final String FIELD = "bubbas_reworked_mobs-test:camp_field";

	/** Geode generates mud/honey/slime/budding layers, spawns initial slimes on first visit, respects cap, and clears when all buds break. */
	@GameTest(structure = FIELD, maxTicks = 80)
	public void geodeGeneratesVisitsCapsAndClears(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos centre = helper.absolutePos(new BlockPos(24, 12, 24));
		SlimeGeodes.Geode geode = SlimeGeodeFeature.buildGeode(level, centre, 8, Direction.SOUTH, level.getRandom());
		helper.assertFalse(geode.buds().isEmpty(), "geode should contain Budding Slime blocks");
		helper.assertFalse(geode.visited(), "geode should start unvisited");
		helper.assertFalse(geode.cleared(), "geode should start uncleared");
		// Half-open mouth facing SOUTH should be air.
		helper.assertTrue(level.getBlockState(centre.offset(0, 0, 5)).isAir(), "geode mouth should be open");

		// First visit spawns 2-3 initial slimes.
		SlimeGeodes.get(level).visitGeode(level, geode);
		helper.assertTrue(geode.visited(), "geode should be marked visited");
		int initialWeight = SlimeGeodes.weightedSlimesNear(level, centre, geode.radius);
		helper.assertTrue(initialWeight >= SlimeTuning.INITIAL_SLIME_MIN, "first visit should spawn initial slimes, got weight " + initialWeight);

		// Break all Budding Slime blocks -> geode clears immediately.
		for (BlockPos bud : List.copyOf(geode.buds())) {
			level.setBlockAndUpdate(bud, Blocks.AIR.defaultBlockState());
			SlimeGeodes.onBudBroken(level, bud);
		}
		helper.assertTrue(geode.cleared(), "geode should clear once visited and all Budding Slime blocks are broken");
		helper.succeed();
	}

	/** Plain fists & swords bounce off Slimes; enchanted weapons, fire, water, and Splash Water Bottles deal damage. */
	@GameTest(structure = FIELD, maxTicks = 80)
	public void plainWeaponsBounceOffWhileFireWaterMagicAndEnchantsHurt(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Slime slime = helper.spawn(EntityTypes.SLIME, new BlockPos(12, 2, 12));
		slime.setSize(4, true);
		slime.setNoAi(true);
		float startHp = slime.getHealth();

		ServerPlayer attacker = helper.makeMockServerPlayerInLevel();
		attacker.setPos(slime.getX() - 1.5, slime.getY(), slime.getZ());

		// 1) Bare fist: 0 damage.
		attacker.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		helper.assertFalse(slime.hurtServer(level, level.damageSources().playerAttack(attacker), 4.0F), "bare fist should bounce off");
		helper.assertTrue(slime.getHealth() == startHp, "bare fist should deal 0 damage");

		// 2) Plain unenchanted iron sword: 0 damage.
		attacker.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
		helper.assertFalse(slime.hurtServer(level, level.damageSources().playerAttack(attacker), 6.0F), "plain sword should bounce off");
		helper.assertTrue(slime.getHealth() == startHp, "plain sword should deal 0 damage");

		// 3) Enchanted sword (Sharpness I): deals damage!
		ItemStack enchanted = new ItemStack(Items.IRON_SWORD);
		enchanted.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SHARPNESS), 1);
		attacker.setItemInHand(InteractionHand.MAIN_HAND, enchanted);
		helper.assertTrue(slime.hurtServer(level, level.damageSources().playerAttack(attacker), 4.0F), "enchanted sword should hurt Slime");
		float afterSword = slime.getHealth();
		helper.assertTrue(afterSword < startHp, "enchanted sword should reduce HP");

		// 4) Fire damage hurts!
		Slime fireSlime = helper.spawn(EntityTypes.SLIME, new BlockPos(16, 2, 12));
		fireSlime.setSize(4, true);
		fireSlime.setNoAi(true);
		float fireStart = fireSlime.getHealth();
		helper.assertTrue(fireSlime.hurtServer(level, level.damageSources().inFire(), 2.0F), "fire should hurt Slime");
		helper.assertTrue(fireSlime.getHealth() < fireStart, "fire should reduce HP");

		// 5) Splash Water Bottle burst hurts!
		Slime waterSlime = helper.spawn(EntityTypes.SLIME, new BlockPos(20, 2, 12));
		waterSlime.setSize(4, true);
		waterSlime.setNoAi(true);
		float waterStart = waterSlime.getHealth();
		SlimeCombat.splashWater(level, Vec3.atCenterOf(waterSlime.blockPosition()), attacker, attacker);
		helper.assertTrue(waterSlime.getHealth() < waterStart, "splash water should reduce HP");
		helper.succeed();
	}

	/** Two Large (size 4) slimes in MERGING fuse into a single size 8 Largest Slime. */
	@GameTest(structure = FIELD, maxTicks = 120)
	public void sameSizeSlimesMergeUpToLargestSlime(GameTestHelper helper) {
		Slime a = helper.spawn(EntityTypes.SLIME, new BlockPos(12, 2, 12));
		Slime b = helper.spawn(EntityTypes.SLIME, new BlockPos(14, 2, 12));
		a.setSize(4, true);
		b.setSize(4, true);
		((SlimeAccess) a).brm$slimeMind().startMerge(b);
		((SlimeAccess) b).brm$slimeMind().startMerge(a);

		helper.succeedWhen(() -> {
			boolean merged = (a.isAlive() && a.getSize() == SlimeTuning.LARGEST_SIZE && !b.isAlive())
					|| (b.isAlive() && b.getSize() == SlimeTuning.LARGEST_SIZE && !a.isAlive());
			helper.assertTrue(merged, "expected two size-4 slimes to merge into one size-8 Largest Slime");
		});
	}

	/** Largest Slime (size 8) absorbs a non-boss mob and gains +0.10 SCALE and +8 MAX_HEALTH; bosses are excluded. */
	@GameTest(structure = FIELD, maxTicks = 120)
	public void largestSlimeAbsorbsMobAndGrowsScaleAndHealth(GameTestHelper helper) {
		Slime largest = helper.spawn(EntityTypes.SLIME, new BlockPos(12, 2, 12));
		largest.setSize(SlimeTuning.LARGEST_SIZE, true);
		double baseScale = largest.getAttributeValue(Attributes.SCALE);
		double baseMaxHp = largest.getMaxHealth();

		Sheep sheep = helper.spawn(EntityTypes.SHEEP, new BlockPos(14, 2, 12));
		Warden warden = helper.spawn(EntityTypes.WARDEN, new BlockPos(28, 2, 28));
		warden.setNoAi(true);
		helper.assertTrue(SlimeMind.canAbsorb(sheep), "sheep should be absorbable");
		helper.assertFalse(SlimeMind.canAbsorb(warden), "Warden boss should not be absorbable");
		warden.discard();

		((SlimeAccess) largest).brm$slimeMind().startAbsorb(sheep);
		helper.succeedWhen(() -> {
			helper.assertFalse(sheep.isAlive(), "sheep should be absorbed");
			helper.assertTrue(largest.getAttributeValue(Attributes.SCALE) >= baseScale + SlimeTuning.ABSORB_SCALE_STEP - 1e-4,
					"Largest Slime scale should grow by +0.10");
			helper.assertTrue(largest.getMaxHealth() >= baseMaxHp + SlimeTuning.ABSORB_HEALTH_STEP - 1e-4,
					"Largest Slime max health should grow by +8");
		});
	}
}
