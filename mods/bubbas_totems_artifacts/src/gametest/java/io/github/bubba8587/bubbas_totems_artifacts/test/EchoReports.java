// dte:C6,B17
package io.github.bubba8587.bubbas_totems_artifacts.test;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.EchoArmorTuning;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.EchoDamage;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.EchoEntity;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.EchoMind;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.EchoReturn;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.EchoSpawner;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.EchoTuning;
import io.github.bubba8587.bubbas_totems_artifacts.registry.ModItems;
import io.github.bubba8587.shared.test.MobTrace;
import io.github.bubba8587.shared.test.Report;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

/** Echo reports (`python3 tools/report.py totems echoStare`, `echoStareCone`, `echoGear`). */
public class EchoReports {
	/** The stare cone next to the Enderman's, by distance. */
	@GameTest(maxTicks = 20)
	public void echoStareCone(GameTestHelper helper) {
		Report report = Report.named("totems-echo-stare-cone");
		report.line("Vanilla isLookingAtMe, distance-scaled: a look counts within acos(1 - cone / distance) of the eyes or chest.");
		report.blank();
		List<List<String>> rows = new ArrayList<>();
		for (double d : new double[] {2, 4, 8, 16, 32}) {
			double echo = EchoMind.stareHalfAngleDegrees(d);
			double ender = Math.toDegrees(Math.acos(1.0 - 0.025 / d));
			rows.add(List.of(Report.num(d), String.format(Locale.ROOT, "%.1f", echo), String.format(Locale.ROOT, "%.1f", ender),
					String.format(Locale.ROOT, "%.2f", d * Math.tan(Math.toRadians(echo))), String.format(Locale.ROOT, "%.2f", d * Math.tan(Math.toRadians(ender)))));
		}
		report.table(List.of("Blocks away", "Echo (degrees)", "Enderman (degrees)", "Echo (blocks off its body)", "Enderman (blocks off)"), rows);
		report.write();
		helper.succeed();
	}

	/** Echo Sword and Echo Armor next to vanilla diamond/netherite gear, Thorns III, and knockback. */
	@GameTest(maxTicks = 20)
	public void echoGear(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		DamageSource src = level.damageSources().generic();
		LivingEntity dummy = EntityTypes.ZOMBIE.create(level, EntitySpawnReason.COMMAND);
		Report report = Report.named("totems-echo-gear");
		report.line("Full-strength swings to kill, unenchanted unless named: Diamond Sword 7, Netherite Sword 8, Netherite Sword with Sharpness V 11,"
				+ " Echo Sword 7 plus its echo (a third of the hit before armor, as true damage, 10 ticks later). An Echo takes "
				+ Report.num(EchoTuning.PHYSICAL_DAMAGE_TAKEN) + " of physical damage after its armor and 3x of an echo; it copies its carrier's armor"
				+ " without Protection-family enchantments, its gems doing nothing. Protection IV on every piece is 16 enchantment points (64% off).");
		report.blank();
		record Target(String name, double hp, float armor, float toughness, float protection, boolean isEcho) {}
		List<Target> targets = List.of(
				new Target("Zombie", 20.0, 2.0F, 0.0F, 0.0F, false),
				new Target("Wither Skeleton", 20.0, 0.0F, 0.0F, 0.0F, false),
				new Target("Piglin Brute", 50.0, 0.0F, 0.0F, 0.0F, false),
				new Target("Vindicator (full diamond)", 24.0, 20.0F, 8.0F, 0.0F, false),
				new Target("Zombie (full netherite, Protection IV)", 20.0, 20.0F, 12.0F, 16.0F, false),
				new Target("Echo (bare)", EchoTuning.HEALTH, 0.0F, 0.0F, 0.0F, true),
				new Target("Echo (full iron)", EchoTuning.HEALTH, 15.0F, 0.0F, 0.0F, true),
				new Target("Echo (full diamond)", EchoTuning.HEALTH, 20.0F, 8.0F, 0.0F, true),
				new Target("Echo (full netherite)", EchoTuning.HEALTH, 20.0F, 12.0F, 0.0F, true),
				new Target("Finality Echo (carrier in full netherite, Protection IV: left off)", EchoTuning.HEALTH, 20.0F, 12.0F, 0.0F, true),
				new Target("Echo (full netherite, if Protection IV were copied)", EchoTuning.HEALTH, 20.0F, 12.0F, 16.0F, true));
		List<List<String>> swordRows = new ArrayList<>();
		for (Target t : targets) {
			float diaAfter = after(dummy, src, 7.0F, t.armor(), t.toughness(), t.protection());
			float nethAfter = after(dummy, src, 8.0F, t.armor(), t.toughness(), t.protection());
			float sharpAfter = after(dummy, src, 11.0F, t.armor(), t.toughness(), t.protection());
			int nethHits = EchoDamage.hitsToKill(t.hp(), nethAfter, 8.0F, t.isEcho(), false);
			swordRows.add(List.of(t.name(), Report.num(t.hp()), Report.num(t.armor()) + " / " + Report.num(t.toughness()),
					String.valueOf(EchoDamage.hitsToKill(t.hp(), diaAfter, 7.0F, t.isEcho(), false)),
					String.valueOf(nethHits),
					String.format(Locale.ROOT, "%.1f", nethHits * NETHERITE_SWING_SECONDS),
					String.valueOf(EchoDamage.hitsToKill(t.hp(), sharpAfter, 11.0F, t.isEcho(), false)),
					String.valueOf(EchoDamage.hitsToKill(t.hp(), diaAfter, 7.0F, t.isEcho(), true))));
		}
		report.table(List.of("Target", "HP", "Armor / Toughness", "Diamond", "Netherite", "Netherite (s, every swing full)", "Netherite Sharpness V", "Echo Sword"), swordRows);
		report.blank();
		report.line("Echo Armor (diamond stats, 0 knockback resistance, cap " + Report.num(EchoArmorTuning.MAX_RETURN) + " player / "
				+ Report.num(EchoArmorTuning.MAX_RETURN_NON_PLAYER) + " non-player) vs Thorns III (full set avg ~1.5 dmg/hit, costs durability) and vanilla knockback (0.4 bare, 0.7 KB I, 1.2 KB II).");
		report.blank();
		List<List<String>> armorRows = new ArrayList<>();
		for (int pieces = 0; pieces <= EchoArmorTuning.FULL_SET; pieces++) {
			double kb = 0.4 + EchoReturn.extraKnockback(pieces);
			armorRows.add(List.of(String.valueOf(pieces),
					String.format(Locale.ROOT, "%.1f%%", EchoReturn.share(pieces) * 100.0),
					String.format(Locale.ROOT, "%.2f", EchoReturn.returned(3.0F, pieces, true)),
					String.format(Locale.ROOT, "%.2f", EchoReturn.returned(9.0F, pieces, true)),
					String.format(Locale.ROOT, "%.2f", EchoReturn.returned(13.0F, pieces, true)),
					String.format(Locale.ROOT, "%.2f", EchoReturn.returned(50.0F, pieces, true)),
					String.format(Locale.ROOT, "%.2f", kb)));
		}
		report.table(List.of("Pieces", "Return %", "Zombie (3)", "Echo (9)", "Vindicator (13)", "Mace (50)", "Wearer push"), armorRows);
		report.write();
		dummy.discard();
		helper.succeed();
	}

	/** A sword's full swing: 1.6 swings a second (attack speed 4 - 2.4). */
	private static final double NETHERITE_SWING_SECONDS = 1.0 / 1.6;

	/** A hit after armor, then Protection's enchantment points (vanilla's two steps). */
	private static float after(LivingEntity dummy, DamageSource src, float hit, float armor, float toughness, float protection) {
		return CombatRules.getDamageAfterMagicAbsorb(CombatRules.getDamageAfterAbsorb(dummy, hit, src, armor, toughness), protection);
	}

	/** A carrier looks away, then stares: the Echo stalks, freezes, vanishes, comes back behind and fights. */
	@GameTest(structure = TestSupport.FIELD, maxTicks = 200)
	public void echoStare(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		Vec3 at = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(8, 1, 4)));
		float[] yaw = {180.0F};
		player.getInventory().setItem(8, new ItemStack(ModItems.TOTEM_OF_UNENDING));
		helper.onEachTick(() -> {
			player.snapTo(at.x, at.y, at.z, yaw[0], 0.0F);
			player.setYHeadRot(yaw[0]);
		});
		EchoEntity echo = EchoSpawner.spawnAt(helper.getLevel(), helper.absolutePos(new BlockPos(8, 1, 14)), player);
		MobTrace trace = MobTrace.start(helper, "totems-echo-stare", "Carrier at (8, 1, 4) facing away (north), the Echo 10 blocks south. Stare cone "
				+ EchoTuning.STARE_CONE + ".", echo, player, 5);
		trace.at(40, "carrier turns to face it (south)", () -> yaw[0] = 0.0F);
		helper.runAtTickTime(190, () -> {
			trace.write();
			echo.discard();
			helper.succeed();
		});
	}
}
