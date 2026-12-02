// dte:C4
package io.github.bubba8587.bubbas_infused_gems.test;

import static io.github.bubba8587.bubbas_infused_gems.test.GemKit.check;
import static io.github.bubba8587.bubbas_infused_gems.test.GemKit.close;

import io.github.bubba8587.bubbas_infused_gems.BubbasInfusedGems;
import io.github.bubba8587.bubbas_infused_gems.balance.Balance;
import io.github.bubba8587.bubbas_infused_gems.effect.GemTotals;
import io.github.bubba8587.bubbas_infused_gems.effect.WornEffects;
import io.github.bubba8587.bubbas_infused_gems.gem.Gem;
import io.github.bubba8587.bubbas_infused_gems.test.mixin.ArrowInvoker;
import io.github.bubba8587.bubbas_infused_gems.test.mixin.LivingEntityInvoker;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

/** A gem and a vanilla effect of the same kind don't add. */
public class GemVsPotionGameTest {
	private static final String[] PIECES = {"helmet", "chestplate", "leggings", "boots"};

	private static void wear(LivingEntity e, String key) {
		Gem g = GemKit.gem(key, 1.0);
		for (int i = 0; i < 4; i++) {
			e.setItemSlot(GemTotals.ARMOR[i], GemKit.socketed(BalanceGameTest.armor("netherite", PIECES[i]), g, g, g));
		}
		WornEffects.refresh(e);
	}

	private static void strip(LivingEntity e) {
		for (EquipmentSlot slot : GemTotals.ARMOR) {
			e.setItemSlot(slot, ItemStack.EMPTY);
		}
		WornEffects.refresh(e);
	}

	private static double gemSpeed(LivingEntity e) {
		AttributeModifier m = e.getAttribute(Attributes.MOVEMENT_SPEED).getModifier(BubbasInfusedGems.id("worn/speed/0"));
		return m == null ? 0.0 : m.amount();
	}

	/** Health Boost gems carry the stronger-applies tests: +8 x s max health. */
	private static double gemBoost(LivingEntity e) {
		AttributeModifier m = e.getAttribute(Attributes.MAX_HEALTH).getModifier(BubbasInfusedGems.id("worn/health_boost/0"));
		return m == null ? 0.0 : m.amount();
	}

	/** Max health above the base: what actually applies. */
	private static double boost(LivingEntity e) {
		AttributeInstance a = e.getAttribute(Attributes.MAX_HEALTH);
		return a.getValue() - a.getBaseValue();
	}

	private static void noGemModifiersLeft(GameTestHelper helper, LivingEntity e, String when) {
		for (var attribute : new net.minecraft.core.Holder[] {Attributes.MOVEMENT_SPEED, Attributes.MAX_HEALTH, Attributes.MAX_ABSORPTION, Attributes.BURNING_TIME}) {
			@SuppressWarnings("unchecked")
			AttributeInstance a = e.getAttribute(attribute);
			if (a != null) {
				for (AttributeModifier m : a.getModifiers()) {
					check(helper, !m.id().getNamespace().equals(BubbasInfusedGems.MOD_ID), when + ": gem modifier left behind " + m.id());
				}
			}
		}
	}

	private static Mob pig(GameTestHelper helper) {
		return helper.spawnWithNoFreeWill(EntityTypes.PIG, new BlockPos(1, 1, 1));
	}

	private static final double S = 1.00;

	@GameTest(maxTicks = 100)
	public void strongerPotionRunsOutAndTheGemTakesOverAtOnce(GameTestHelper helper) {
		Mob pig = pig(helper);
		wear(pig, "health_boost");
		pig.addEffect(new MobEffectInstance(MobEffects.HEALTH_BOOST, 10, 1));
		close(gemBoost(pig), 0.0, 1e-9, helper, "Health Boost II on: gems off");
		close(boost(pig), 8.0, 1e-6, helper, "Health Boost II alone applies");
		helper.succeedWhen(() -> {
			check(helper, !pig.hasEffect(MobEffects.HEALTH_BOOST), "potion still running");
			close(boost(pig), 8 * S, 1e-6, helper, "the gem took over the tick the potion ended");
		});
	}

	/** Gems past the potion (Slow Falling and Dolphin's Grace at 1.8) stay past it with the potion on. */
	@GameTest
	public void aGemStrongerThanThePotionKeepsWinningWithItOn(GameTestHelper helper) {
		Mob pig = pig(helper);
		LivingEntityInvoker moves = (LivingEntityInvoker) pig;
		wear(pig, "slow_falling");
		check(helper, WornEffects.of(pig).value("slow_falling") > 1.0, "not a set past the potion: " + WornEffects.of(pig).value("slow_falling"));
		pig.setDeltaMovement(0.0, -0.1, 0.0);
		double gems = moves.bubbas$effectiveGravity();
		pig.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 600, 0));
		pig.setDeltaMovement(0.0, -0.1, 0.0);
		double both = moves.bubbas$effectiveGravity();
		check(helper, gems < 0.01, "the best Slow Falling set falls no slower than the potion: gravity " + gems);
		close(both, gems, 1e-9, helper, "Slow Falling potion on the best set: the set's slower fall");
		pig.removeAllEffects();

		wear(pig, "dolphins_grace");
		double gemDrag = swimDrag(pig);
		pig.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, 600, 0));
		double bothDrag = swimDrag(pig);
		check(helper, gemDrag > 0.96, "the best Dolphin's Grace set keeps no more speed than the potion: drag " + gemDrag);
		close(bothDrag, gemDrag, 1e-6, helper, "Dolphin's Grace potion on the best set: the set's drag");
		strip(pig);
		close(swimDrag(pig), 0.96, 1e-6, helper, "the potion alone: vanilla's drag");
		pig.discard();
		helper.succeed();
	}

	/** One step of vanilla's swimming from a known speed: the share of it kept. */
	private static double swimDrag(Mob mob) {
		mob.setDeltaMovement(0.5, 0.0, 0.0);
		((LivingEntityInvoker) mob).bubbas$travelInWater(Vec3.ZERO, 0.0, false, mob.getY());
		double kept = mob.getDeltaMovement().x / 0.5;
		mob.setDeltaMovement(Vec3.ZERO);
		return kept;
	}

	@GameTest
	public void weakerPotionKeepsItsTimerAndTheGemTopsUp(GameTestHelper helper) {
		Mob pig = pig(helper);
		wear(pig, "health_boost");
		pig.addEffect(new MobEffectInstance(MobEffects.HEALTH_BOOST, 600, 0));
		check(helper, pig.getEffect(MobEffects.HEALTH_BOOST).getDuration() == 600, "the potion's timer is gone");
		close(boost(pig), 8 * S, 1e-6, helper, "Health Boost I + gems: the gems' value, not the sum");
		strip(pig);
		close(boost(pig), 4.0, 1e-6, helper, "gear off: Health Boost I alone");
		pig.removeAllEffects();
		noGemModifiersLeft(helper, pig, "gear off and potion gone");
		close(boost(pig), 0.0, 1e-9, helper, "nothing left");
		helper.succeed();
	}

	@GameTest
	public void beaconsAndConduitsFollowTheSameRule(GameTestHelper helper) {
		Mob pig = pig(helper);
		wear(pig, "health_boost");
		pig.addEffect(new MobEffectInstance(MobEffects.HEALTH_BOOST, 260, 1, true, true));
		close(boost(pig), 8.0, 1e-6, helper, "Health Boost II alone");
		pig.addEffect(new MobEffectInstance(MobEffects.HEALTH_BOOST, 260, 1, true, true));
		close(boost(pig), 8.0, 1e-6, helper, "refreshed: still Health Boost II alone");
		strip(pig);
		pig.removeAllEffects();
		wear(pig, "water_breathing");
		pig.addEffect(new MobEffectInstance(MobEffects.CONDUIT_POWER, 260, 0, true, true));
		pig.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 260, 0, true, true));
		AttributeModifier air = pig.getAttribute(Attributes.OXYGEN_BONUS).getModifier(BubbasInfusedGems.id("worn/water_breathing/0"));
		check(helper, air == null, "real Water Breathing on: the gem's air bonus should be off");
		helper.succeed();
	}

	@GameTest
	public void goldenAppleAbsorptionAndTotemEffectsCombine(GameTestHelper helper) {
		Mob pig = pig(helper);
		wear(pig, "absorption");
		double gemMax = 16 * S;
		close(pig.getMaxAbsorption(), gemMax, 1e-4, helper, "gem shield size");
		pig.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 2400, 0));
		close(pig.getMaxAbsorption(), gemMax, 1e-4, helper, "golden apple + gems: the gems' size, not the sum");
		pig.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 2400, 3));
		close(pig.getMaxAbsorption(), 16.0, 1e-4, helper, "enchanted apple is stronger: its 16 alone");
		pig.removeAllEffects();
		close(pig.getMaxAbsorption(), gemMax, 1e-4, helper, "apple over: the gems again");
		strip(pig);
		noGemModifiersLeft(helper, pig, "absorption gear off");
		wear(pig, "fire_resistance");
		pig.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 800, 0));
		AttributeModifier burn = pig.getAttribute(Attributes.BURNING_TIME).getModifier(BubbasInfusedGems.id("worn/fire_resistance/0"));
		check(helper, burn == null, "totem Fire Resistance on: the gem's shorter burning should step aside");
		helper.succeed();
	}

	@GameTest
	public void splashCloudsAndTippedArrowsUseTheSamePath(GameTestHelper helper) {
		Mob pig = pig(helper);
		wear(pig, "speed");
		Mob shooter = helper.spawnWithNoFreeWill(EntityTypes.SKELETON, new BlockPos(3, 1, 1));
		Arrow arrow = (Arrow) ((ArrowItem) Items.TIPPED_ARROW).createArrow(helper.getLevel(),
				PotionContents.createItemStack(Items.TIPPED_ARROW, Potions.STRONG_SWIFTNESS), shooter, null);
		((ArrowInvoker) arrow).bubbas$hit(pig);
		check(helper, pig.hasEffect(MobEffects.SPEED), "tipped arrow gave no Speed");
		double sp = Balance.get().effect("speed").wornCap();
		close(gemSpeed(pig), (1 + 0.4 * sp) / 1.4 - 1, 1e-6, helper, "Speed II arrow: the gems only add their part above it (raised Speed cap)");
		pig.removeAllEffects();
		close(gemSpeed(pig), 0.4 * sp, 1e-6, helper, "arrow's effect gone: gems back");
		helper.succeed();
	}

	@GameTest
	public void deathOrReloadLeavesNoModifierBehind(GameTestHelper helper) {
		Mob pig = pig(helper);
		wear(pig, "health_boost");
		pig.addEffect(new MobEffectInstance(MobEffects.HEALTH_BOOST, 600, 0));
		// Saved and loaded again
		TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
		pig.saveWithoutId(out);
		Mob copy = helper.spawnWithNoFreeWill(EntityTypes.PIG, new BlockPos(2, 1, 2));
		copy.load(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), out.buildResult()));
		close(gemBoost(copy), 0.0, 1e-9, helper, "a gem modifier survived a save");
		WornEffects.refresh(copy);
		close(boost(copy), 8 * S, 1e-6, helper, "after reload: gems over Health Boost I, not added");
		strip(copy);
		copy.removeAllEffects();
		noGemModifiersLeft(helper, copy, "after death");
		close(Balance.get().effect("health_boost").wornCap(), S, 1e-9, helper, "Health Boost worn cap");
		helper.succeed();
	}

	/** Sneaking with Turtle Master gems and a Slowness potion takes the stronger slowness rather than stacking both. */
	@GameTest
	public void turtleMasterSlownessFollowsStrongerApplies(GameTestHelper helper) {
		Mob mob = helper.spawnWithNoFreeWill(EntityTypes.PIG, new BlockPos(1, 1, 1));
		double base = mob.getAttribute(Attributes.MOVEMENT_SPEED).getBaseValue();
		wear(mob, "turtle_master");
		mob.setShiftKeyDown(true);
		WornEffects.refresh(mob);
		double gemOnly = mob.getAttribute(Attributes.MOVEMENT_SPEED).getValue();
		helper.assertTrue(gemOnly < base * 0.2, "perfect Turtle Master while sneaking should strongly slow: " + gemOnly + " vs " + base);

		// Slowness I (-15%) is weaker than perfect Turtle Master (-90%): total speed must not drop further.
		mob.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 200, 0));
		double withWeakerPotion = mob.getAttribute(Attributes.MOVEMENT_SPEED).getValue();
		close(withWeakerPotion, gemOnly, 1e-6, helper, "weaker Slowness I stacked on top of Turtle Master");

		// Stand up: Turtle Master shell turns off, leaving only Slowness I (-15%).
		mob.setShiftKeyDown(false);
		WornEffects.refresh(mob);
		close(mob.getAttribute(Attributes.MOVEMENT_SPEED).getValue(), base * 0.85, 1e-6, helper, "standing up should leave only Slowness I");

		strip(mob);
		mob.removeAllEffects();
		noGemModifiersLeft(helper, mob, "after strip");
		helper.succeed();
	}
}
