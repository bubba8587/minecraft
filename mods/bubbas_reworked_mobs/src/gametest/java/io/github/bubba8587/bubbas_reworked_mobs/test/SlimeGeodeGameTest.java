// dte:C1,B15,B17
package io.github.bubba8587.bubbas_reworked_mobs.test;

import java.util.List;

import io.github.bubba8587.bubbas_reworked_mobs.registry.ModBlocks;
import io.github.bubba8587.bubbas_reworked_mobs.slime.SlimeAccess;
import io.github.bubba8587.bubbas_reworked_mobs.slime.SlimeCombat;
import io.github.bubba8587.bubbas_reworked_mobs.slime.SlimeGeodeFeature;
import io.github.bubba8587.bubbas_reworked_mobs.slime.BuddingSlimeBlock;
import io.github.bubba8587.bubbas_reworked_mobs.slime.SlimeGeodes;
import io.github.bubba8587.bubbas_reworked_mobs.slime.SlimeMind;
import io.github.bubba8587.bubbas_reworked_mobs.slime.SlimeTuning;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.bubba8587.bubbas_infused_gems.gem.SocketedGems;
import io.github.bubba8587.bubbas_infused_gems.registry.ModComponents;
import io.github.bubba8587.bubbas_reworked_mobs.factory.FabricatorLink;
import io.github.bubba8587.bubbas_reworked_mobs.spider.GiantSpider;
import io.github.bubba8587.bubbas_reworked_mobs.spider.Spiders;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.commands.arguments.item.ItemParser;
import net.minecraft.network.chat.Component;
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
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.projectile.arrow.Arrow;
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

	/** Geode builds its layers and buds, places its starting slimes, buds only under the cap and with a player near. */
	@GameTest(structure = FIELD, maxTicks = 80)
	public void geodeBuildsAndBudsUnderItsCap(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos centre = helper.absolutePos(new BlockPos(24, 12, 24));
		SlimeGeodeFeature.Built geode = SlimeGeodeFeature.buildGeode(level, centre, 8, Direction.SOUTH, level.getRandom());
		helper.assertTrue(geode != null, "geode should build on dry ground");
		helper.assertFalse(geode.buds().isEmpty(), "geode should contain Budding Slime blocks");
		helper.assertTrue(level.getBlockState(centre.offset(0, 0, 5)).isAir(), "geode mouth should be open");
		helper.assertTrue(geode.slimes().size() >= SlimeTuning.INITIAL_SLIME_MIN, "geode should start with slimes");
		helper.assertTrue(geode.slimes().stream().allMatch(Slime::isPersistenceRequired), "starting slimes wait for a player");

		BlockPos bud = geode.buds().get(0);
		helper.assertFalse(SlimeGeodes.budMaySpawn(level, bud), "no bud spawns without a player near");
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setPos(Vec3.atCenterOf(centre));
		for (Slime slime : geode.slimes()) {
			slime.discard();
		}
		int guard = 0;
		while (SlimeGeodes.budMaySpawn(level, bud) && guard++ < 32) {
			boolean spawned = false;
			for (BlockPos b : geode.buds()) {
				if (BuddingSlimeBlock.spawnSmallSlime(level, b, level.getRandom()) != null) {
					spawned = true;
					break;
				}
			}
			helper.assertTrue(spawned, "an open bud should spawn");
		}
		int weight = SlimeGeodes.weightedSlimesNear(level, bud, SlimeTuning.BUD_COUNT_RADIUS);
		helper.assertTrue(weight == SlimeTuning.MAX_WEIGHTED_SLIMES, "buds should stop at the cap, got weight " + weight);
		helper.succeed();
	}

	/** A Largest Slime near a geode keeps every bud quiet, and two Large slimes won't form a second one. */
	@GameTest(structure = FIELD, maxTicks = 40)
	public void oneLargestSlimeKeepsBudsAndMergesQuiet(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos bud = helper.absolutePos(new BlockPos(12, 8, 12));
		level.setBlockAndUpdate(bud, ModBlocks.BUDDING_SLIME.defaultBlockState());
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setPos(Vec3.atCenterOf(bud.above(2)));
		helper.assertTrue(SlimeGeodes.budMaySpawn(level, bud), "an empty geode with a player near should bud");
		Slime largest = helper.spawn(EntityTypes.SLIME, new BlockPos(30, 8, 30));
		largest.setSize(SlimeTuning.LARGEST_SIZE, true);
		largest.setNoAi(true);
		helper.assertFalse(SlimeGeodes.budMaySpawn(level, bud), "buds stay quiet while a Largest Slime lives near");

		Slime a = helper.spawn(EntityTypes.SLIME, new BlockPos(4, 8, 4));
		Slime b = helper.spawn(EntityTypes.SLIME, new BlockPos(5, 8, 4));
		a.setSize(4, true);
		b.setSize(4, true);
		a.tickCount = SlimeTuning.MERGE_MIN_AGE_TICKS;
		b.tickCount = SlimeTuning.MERGE_MIN_AGE_TICKS;
		((SlimeAccess) a).brm$slimeMind().startMerge(b);
		helper.runAfterDelay(20, () -> {
			helper.assertTrue(a.isAlive() && b.isAlive() && a.getSize() == 4 && b.getSize() == 4,
					"no second Largest Slime may form near the first");
			helper.succeed();
		});
	}

	/** Plain fists & swords bounce off Slimes; enchanted weapons, fire, water, and Splash Water Bottles deal damage. */
	@GameTest(structure = FIELD, maxTicks = 80)
	public void plainWeaponsBounceOffWhileFireWaterMagicAndEnchantsHurt(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Slime slime = helper.spawn(EntityTypes.SLIME, new BlockPos(12, 8, 12));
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
		Slime fireSlime = helper.spawn(EntityTypes.SLIME, new BlockPos(16, 8, 12));
		fireSlime.setSize(4, true);
		fireSlime.setNoAi(true);
		float fireStart = fireSlime.getHealth();
		helper.assertTrue(fireSlime.hurtServer(level, level.damageSources().inFire(), 2.0F), "fire should hurt Slime");
		helper.assertTrue(fireSlime.getHealth() < fireStart, "fire should reduce HP");

		// 5) Splash Water Bottle burst hurts!
		Slime waterSlime = helper.spawn(EntityTypes.SLIME, new BlockPos(20, 8, 12));
		waterSlime.setSize(4, true);
		waterSlime.setNoAi(true);
		float waterStart = waterSlime.getHealth();
		SlimeCombat.splashWater(level, Vec3.atCenterOf(waterSlime.blockPosition()), attacker, attacker);
		helper.assertTrue(waterSlime.getHealth() < waterStart, "splash water should reduce HP");
		helper.succeed();
	}

	/** Two Large (size 4) slimes in MERGING fuse into a single size 8 Largest Slime. */
	public void sameSizeSlimesMergeUpToLargestSlime(GameTestHelper helper) {
		Slime a = helper.spawn(EntityTypes.SLIME, new BlockPos(12, 8, 12));
		Slime b = helper.spawn(EntityTypes.SLIME, new BlockPos(14, 8, 12));
		a.setSize(4, true);
		b.setSize(4, true);
		a.tickCount = SlimeTuning.MERGE_MIN_AGE_TICKS;
		b.tickCount = SlimeTuning.MERGE_MIN_AGE_TICKS;
		((SlimeAccess) a).brm$slimeMind().startMerge(b);
		((SlimeAccess) b).brm$slimeMind().startMerge(a);

		helper.succeedWhen(() -> {
			boolean merged = (a.isAlive() && a.getSize() == SlimeTuning.LARGEST_SIZE && !b.isAlive())
					|| (b.isAlive() && b.getSize() == SlimeTuning.LARGEST_SIZE && !a.isAlive());
			helper.assertTrue(merged, "expected two size-4 slimes to merge into one size-8 Largest Slime");
		});
	}

	/** Absorb growth stops at 10 mobs: 2x scale and +80 max health. */
	@GameTest(structure = FIELD, maxTicks = 20)
	public void absorbGrowthIsCapped(GameTestHelper helper) {
		Slime largest = helper.spawn(EntityTypes.SLIME, new BlockPos(12, 8, 12));
		largest.setSize(SlimeTuning.LARGEST_SIZE, true);
		largest.setNoAi(true);
		double baseMaxHp = largest.getMaxHealth();
		SlimeMind.applyAbsorbModifiers(largest, 30);
		helper.assertTrue(Math.abs(largest.getMaxHealth() - (baseMaxHp + SlimeTuning.ABSORB_MAX_HEALTH_STACKS * SlimeTuning.ABSORB_HEALTH_STEP)) < 1e-4,
				"max health stops growing after 10 mobs, got " + largest.getMaxHealth());
		helper.succeed();
	}

	/** A merge that can't reach its partner gives up within its limit, and a hit cancels it at once. */
	@GameTest(structure = FIELD, maxTicks = SlimeTuning.MERGE_LIMIT_TICKS + 40)
	public void mergeGivesUpWhenBlockedAndOnAHit(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		for (int y = 8; y <= 11; y++) {
			for (int z = 8; z <= 16; z++) {
				helper.setBlock(new BlockPos(12, y, z), Blocks.GLASS);
			}
		}
		Slime a = helper.spawn(EntityTypes.SLIME, new BlockPos(10, 8, 12));
		Slime b = helper.spawn(EntityTypes.SLIME, new BlockPos(14, 8, 12));
		Slime c = helper.spawn(EntityTypes.SLIME, new BlockPos(4, 8, 20));
		Slime d = helper.spawn(EntityTypes.SLIME, new BlockPos(8, 8, 20));
		for (Slime s : List.of(a, b, c, d)) {
			s.setSize(2, true);
			s.tickCount = SlimeTuning.MERGE_MIN_AGE_TICKS;
		}
		SlimeMind mindA = ((SlimeAccess) a).brm$slimeMind();
		SlimeMind mindC = ((SlimeAccess) c).brm$slimeMind();
		mindA.startMerge(b);
		mindC.startMerge(d);
		c.hurtServer(level, level.damageSources().inFire(), 1.0F);
		helper.assertTrue(mindC.state() == SlimeMind.State.IDLE, "a hit should cancel merging");
		helper.succeedWhen(() -> helper.assertTrue(mindA.state() == SlimeMind.State.IDLE && b.isAlive(),
				"a blocked merge should give up within its limit"));
	}

	/** Bare hands and plain arrows bounce; the world (cactus, falling, explosions) and gemmed weapons hurt. */
	@GameTest(structure = FIELD, maxTicks = 20)
	public void worldAndGemsHurtPlainShotsBounce(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Slime slime = helper.spawn(EntityTypes.SLIME, new BlockPos(12, 8, 12));
		slime.setSize(4, true);
		slime.setNoAi(true);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		Arrow arrow = new Arrow(level, player, new ItemStack(Items.ARROW), new ItemStack(Items.BOW));
		helper.assertFalse(SlimeCombat.isVulnerableTo(level.damageSources().arrow(arrow, player)), "a plain arrow bounces");
		helper.assertTrue(SlimeCombat.isVulnerableTo(level.damageSources().cactus()), "cactus hurts as in vanilla");
		helper.assertTrue(SlimeCombat.isVulnerableTo(level.damageSources().inWall()), "suffocation hurts as in vanilla");
		helper.assertTrue(SlimeCombat.isVulnerableTo(level.damageSources().explosion(null, null)), "explosions hurt");
		ItemStack sword = new ItemStack(Items.IRON_SWORD);
		ItemStack gem = parse(level, FabricatorLink.BEACON_GEM);
		sword.set(ModComponents.SOCKETED_GEMS, SocketedGems.EMPTY.with(gem.get(ModComponents.GEM)));
		player.setItemInHand(InteractionHand.MAIN_HAND, sword);
		helper.assertTrue(SlimeCombat.isVulnerableTo(level.damageSources().playerAttack(player)), "a gemmed sword hurts");
		helper.succeed();
	}

	private static ItemStack parse(ServerLevel level, String item) {
		try {
			return new ItemParser(level.registryAccess()).parse(new StringReader(item)).createItemStack(1);
		} catch (CommandSyntaxException e) {
			throw new IllegalStateException(e);
		}
	}

	/** Largest Slime (size 8) absorbs a non-boss mob and gains +0.10 SCALE and +8 MAX_HEALTH; bosses are excluded. */
	@GameTest(structure = FIELD, maxTicks = 120)
	public void largestSlimeAbsorbsMobAndGrowsScaleAndHealth(GameTestHelper helper) {
		Slime largest = helper.spawn(EntityTypes.SLIME, new BlockPos(12, 8, 12));
		largest.setSize(SlimeTuning.LARGEST_SIZE, true);
		double baseScale = largest.getAttributeValue(Attributes.SCALE);
		double baseMaxHp = largest.getMaxHealth();

		Sheep sheep = helper.spawn(EntityTypes.SHEEP, new BlockPos(14, 8, 12));
		Warden warden = helper.spawn(EntityTypes.WARDEN, new BlockPos(28, 8, 28));
		warden.setNoAi(true);
		helper.assertTrue(SlimeMind.canAbsorb(sheep), "sheep should be absorbable");
		helper.assertFalse(SlimeMind.canAbsorb(warden), "Warden boss should not be absorbable");
		warden.discard();
		Wolf pet = helper.spawn(EntityTypes.WOLF, new BlockPos(28, 8, 4));
		pet.tame(helper.makeMockServerPlayerInLevel());
		Sheep named = helper.spawn(EntityTypes.SHEEP, new BlockPos(28, 8, 8));
		named.setCustomName(Component.literal("Dolly"));
		GiantSpider giant = helper.spawn(Spiders.GIANT_SPIDER, new BlockPos(4, 8, 28));
		helper.assertFalse(SlimeMind.canAbsorb(pet), "a tamed pet is never absorbed");
		helper.assertFalse(SlimeMind.canAbsorb(named), "a named mob is never absorbed");
		helper.assertFalse(SlimeMind.canAbsorb(giant), "the Giant Spider boss is never absorbed");
		pet.discard();
		named.discard();
		giant.discard();

		((SlimeAccess) largest).brm$slimeMind().startAbsorb(sheep);
		helper.succeedWhen(() -> {
			helper.assertTrue(sheep.isDeadOrDying(), "sheep should be killed by the absorb, not deleted");
			helper.assertTrue(largest.getAttributeValue(Attributes.SCALE) >= baseScale + SlimeTuning.ABSORB_SCALE_STEP - 1e-4,
					"Largest Slime scale should grow by +0.10");
			helper.assertTrue(largest.getMaxHealth() >= baseMaxHp + SlimeTuning.ABSORB_HEALTH_STEP - 1e-4,
					"Largest Slime max health should grow by +8");
		});
	}
}
