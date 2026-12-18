// dte:C6,B22
package io.github.bubba8587.bubbas_totems_artifacts.test;

import java.util.List;

import io.github.bubba8587.bubbas_totems_artifacts.BubbasTotemsArtifacts;
import io.github.bubba8587.bubbas_totems_artifacts.mixin.LivingEntityAccessor;
import io.github.bubba8587.bubbas_totems_artifacts.registry.ModItems;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.EchoArmor;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.EchoArmorTuning;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.EchoEntity;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.EchoReturn;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.EchoSpawner;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

/** Echo Armour (specs/totems-artifacts/echo-armor.md, "Tests"). */
public class EchoArmorGameTest {
	private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
	private static final Item[] DIAMOND = {Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS};

	private static Item[] echo() {
		return new Item[] {ModItems.ECHO_HELMET, ModItems.ECHO_CHESTPLATE, ModItems.ECHO_LEGGINGS, ModItems.ECHO_BOOTS};
	}

	private static Item template(GameTestHelper helper) {
		Item template = BuiltInRegistries.ITEM.getValue(BubbasTotemsArtifacts.id("echo_upgrade_smithing_template"));
		helper.assertTrue(template != Items.AIR, "the Echo upgrade smithing template isn't registered");
		return template;
	}

	/** Each diamond piece, smithed with the Echo upgrade template and an echo shard, becomes its Echo piece, keeping its enchantments. */
	@GameTest(maxTicks = 20)
	public void smithingUpgradesEachDiamondPiece(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Item template = template(helper);
		Item[] echo = echo();
		var protection = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.PROTECTION).value();
		for (int i = 0; i < DIAMOND.length; i++) {
			ItemStack base = new ItemStack(DIAMOND[i]);
			base.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
			SmithingRecipeInput input = new SmithingRecipeInput(new ItemStack(template), base, new ItemStack(Items.ECHO_SHARD));
			var recipe = level.recipeAccess().getRecipeFor(RecipeType.SMITHING, input, level);
			helper.assertTrue(recipe.isPresent(), "no smithing recipe for " + DIAMOND[i]);
			ItemStack out = recipe.get().value().assemble(input);
			helper.assertTrue(out.is(echo[i]), DIAMOND[i] + " should become " + echo[i] + ", got " + out);
			helper.assertTrue(Boolean.TRUE.equals(out.get(DataComponents.ENCHANTMENT_GLINT_OVERRIDE)), "the upgrade keeps the piece's components");
			helper.assertTrue(out.is(ItemTags.TRIMMABLE_ARMOR), echo[i] + " must be trimmable");
			helper.assertTrue(protection.canEnchant(out), echo[i] + " must accept Protection");
			helper.assertTrue(out.isValidRepairItem(new ItemStack(Items.ECHO_SHARD)), echo[i] + " repairs with Echo Shard");
			helper.assertFalse(out.isValidRepairItem(new ItemStack(Items.DIAMOND)), echo[i] + " repairs with Echo Shard, not diamond");
			helper.assertTrue(level.recipeAccess().getRecipeFor(RecipeType.SMITHING,
					new SmithingRecipeInput(new ItemStack(template), new ItemStack(Items.IRON_HELMET), new ItemStack(Items.ECHO_SHARD)), level).isEmpty(),
					"iron doesn't upgrade");
		}
		helper.succeed();
	}

	/** A full-set wearer hit by a zombie: a third of the hit comes back as true damage and the wearer is pushed clear. */
	public void fullSetEchoesAThirdAndPushesTheWearerAway(GameTestHelper helper) {
		hitAndCheck(helper, 4);
	}

	/** One piece: a quarter of the full set's echo and push. */
	@GameTest(structure = TestSupport.FIELD, maxTicks = 20)
	public void onePieceGivesAQuarter(GameTestHelper helper) {
		hitAndCheck(helper, 1);
	}

	private static void hitAndCheck(GameTestHelper helper, int pieces) {
		ServerLevel level = helper.getLevel();
		ServerPlayer wearer = wearer(helper, new BlockPos(8, 1, 8), pieces);
		Zombie zombie = zombie(helper, new BlockPos(8, 1, 6));
		float hit = 9.0F;
		float base = scaled(level.getDifficulty(), hit);
		wearer.setDeltaMovement(Vec3.ZERO);
		wearer.hurtServer(level, level.damageSources().mobAttack(zombie), hit);
		float lost = zombie.getMaxHealth() - zombie.getHealth();
		float want = EchoReturn.returned(base, pieces, true);
		helper.assertTrue(Math.abs(lost - want) < 0.01F, pieces + " piece(s): the zombie should lose " + want + " (true damage, its armour ignored), lost " + lost);
		helper.assertTrue(zombie.getLastDamageSource() != null && zombie.getLastDamageSource().is(EchoArmor.ECHO_RETURN), "the echo is echo_return damage");
		Vec3 push = wearer.getDeltaMovement();
		double want2 = 0.4 + EchoReturn.extraKnockback(pieces);
		helper.assertTrue(push.z > 0.0, "the wearer is pushed away from the zombie (north of them), got " + push);
		helper.assertTrue(Math.abs(push.horizontalDistance() - want2) < 0.02, "push " + want2 + " (vanilla 0.4), got " + push.horizontalDistance());
		zombie.discard();
		helper.succeed();
	}

	/**
	 * Two wearers: an echo bypasses armour, so the other wearer's armour never answers it. Checked both ways: a zombie's hit on a
	 * wearer echoes back once, and an echo landing on a wearer (who isn't in hurt cooldown) sends nothing back.
	 */
	@GameTest(structure = TestSupport.FIELD, maxTicks = 20)
	public void twoWearersDontBounceAHit(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer wearer = wearer(helper, new BlockPos(8, 1, 8), 4);
		Zombie zombie = zombie(helper, new BlockPos(8, 1, 6));
		dress(zombie, 4);
		float hit = 9.0F;
		wearer.hurtServer(level, level.damageSources().mobAttack(zombie), hit);
		float lost = zombie.getMaxHealth() - zombie.getHealth();
		helper.assertTrue(Math.abs(lost - EchoReturn.returned(scaled(level.getDifficulty(), hit), 4, true)) < 0.01F, "the zombie takes the echo, lost " + lost);
		helper.assertTrue(!wearer.getLastDamageSource().is(EchoArmor.ECHO_RETURN), "the wearer took no echo of the echo");
		ServerPlayer second = wearer(helper, new BlockPos(4, 1, 8), 4);
		Zombie other = zombie(helper, new BlockPos(4, 1, 6));
		dress(other, 4);
		DamageSource echo = new DamageSource(level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(EchoArmor.ECHO_RETURN), second);
		other.hurtServer(level, echo, 3.0F);
		helper.assertTrue(Math.abs(other.getMaxHealth() - other.getHealth() - 3.0F) < 0.01F, "the echo lands in full, through armour");
		helper.assertTrue(second.getHealth() == second.getMaxHealth(), "an echo on a wearer sends nothing back, wearer at " + second.getHealth());
		zombie.discard();
		other.discard();
		helper.succeed();
	}

	/** An Echo in its carrier's copied full set echoes the carrier's hits back, capped at half a heart. */
	@GameTest(structure = TestSupport.FIELD, maxTicks = 20)
	public void anEchoInCopiedArmourEchoesLittle(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer carrier = wearer(helper, new BlockPos(8, 1, 4), 4);
		carrier.getInventory().setItem(8, new ItemStack(ModItems.TOTEM_OF_UNENDING));
		EchoEntity echo = EchoSpawner.spawnAt(level, helper.absolutePos(new BlockPos(8, 1, 6)), carrier);
		helper.assertTrue(echo != null && EchoArmor.pieces(echo) == 4, "the Echo copies the full set");
		float before = carrier.getHealth();
		echo.hurtServer(level, level.damageSources().playerAttack(carrier), 16.5F);
		float lost = before - carrier.getHealth();
		float want = scaled(level.getDifficulty(), (float) EchoArmorTuning.MAX_RETURN_NON_PLAYER);
		helper.assertTrue(Math.abs(lost - want) < 0.01F, "the carrier takes the capped echo " + want + ", lost " + lost);
		echo.discard();
		helper.succeed();
	}

	/** Echo return ignores an attacker's active hurt cooldown and preserves it so the wearer's next swing still lands in full. */
	@GameTest(structure = TestSupport.FIELD, maxTicks = 20)
	public void echoReturnIgnoresAndPreservesHurtCooldown(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer wearer = wearer(helper, new BlockPos(8, 1, 8), 4);
		float hit = 9.0F;
		float want = EchoReturn.returned(scaled(level.getDifficulty(), hit), 4, true);

		Zombie cooled = zombie(helper, new BlockPos(8, 1, 6));
		LivingEntityAccessor cooledAccess = (LivingEntityAccessor) cooled;
		cooled.damageCooldownTime = 20;
		cooledAccess.bta$setLastHurt(100.0F);
		wearer.hurtServer(level, level.damageSources().mobAttack(cooled), hit);
		float cooledLost = cooled.getMaxHealth() - cooled.getHealth();
		helper.assertTrue(Math.abs(cooledLost - want) < 0.01F, "echo return ignores active hurt cooldown: want " + want + ", lost " + cooledLost);
		helper.assertTrue(cooled.damageCooldownTime == 20, "existing cooldown time preserved, got " + cooled.damageCooldownTime);
		helper.assertTrue(Math.abs(cooledAccess.bta$lastHurt() - 100.0F) < 0.01F, "existing lastHurt preserved, got " + cooledAccess.bta$lastHurt());

		Zombie ready = zombie(helper, new BlockPos(8, 1, 10));
		LivingEntityAccessor readyAccess = (LivingEntityAccessor) ready;
		wearer.damageCooldownTime = 0;
		((LivingEntityAccessor) wearer).bta$setLastHurt(0.0F);
		wearer.hurtServer(level, level.damageSources().mobAttack(ready), hit);
		float afterEcho = ready.getHealth();
		helper.assertTrue(Math.abs((ready.getMaxHealth() - afterEcho) - want) < 0.01F, "echo return landed on ready attacker, lost " + (ready.getMaxHealth() - afterEcho));
		helper.assertTrue(ready.damageCooldownTime == 0, "echo return leaves ready attacker with no hurt cooldown, got " + ready.damageCooldownTime);
		helper.assertTrue(Math.abs(readyAccess.bta$lastHurt()) < 0.01F, "echo return leaves ready attacker lastHurt at 0, got " + readyAccess.bta$lastHurt());
		ready.hurtServer(level, level.damageSources().playerAttack(wearer), 7.0F);
		float followUp = afterEcho - ready.getHealth();
		helper.assertTrue(followUp > 5.0F, "wearer's immediate follow-up lands in full (past zombie's 2 armour), dealt " + followUp);

		cooled.discard();
		ready.discard();
		helper.succeed();
	}

	/** Holding all four pieces earns Cool Kids. */
	@GameTest(structure = TestSupport.FIELD, maxTicks = 40)
	public void aFullSetEarnsCoolKids(GameTestHelper helper) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		AdvancementHolder coolKids = helper.getLevel().getServer().getAdvancements().get(BubbasTotemsArtifacts.id("cool_kids"));
		helper.assertTrue(coolKids != null, "cool_kids missing");
		Item[] echo = echo();
		for (int i = 0; i < 3; i++) {
			player.getInventory().add(new ItemStack(echo[i]));
		}
		helper.runAfterDelay(3, () -> {
			helper.assertFalse(player.getAdvancements().getOrStartProgress(coolKids).isDone(), "three pieces aren't a set");
			player.getInventory().add(new ItemStack(echo[3]));
			helper.succeedWhen(() -> helper.assertTrue(player.getAdvancements().getOrStartProgress(coolKids).isDone(), "waiting for Cool Kids"));
		});
	}

	private static ServerPlayer wearer(GameTestHelper helper, BlockPos rel, int pieces) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		Vec3 at = Vec3.atBottomCenterOf(helper.absolutePos(rel));
		player.snapTo(at.x, at.y, at.z, 180.0F, 0.0F);
		dress(player, pieces);
		return player;
	}

	private static void dress(LivingEntity entity, int pieces) {
		Item[] echo = echo();
		for (int i = 0; i < pieces; i++) {
			entity.setItemSlot(SLOTS[i], new ItemStack(echo[i]));
		}
	}

	private static Zombie zombie(GameTestHelper helper, BlockPos rel) {
		Zombie zombie = EntityTypes.ZOMBIE.create(helper.getLevel(), EntitySpawnReason.COMMAND);
		Vec3 at = Vec3.atBottomCenterOf(helper.absolutePos(rel));
		zombie.snapTo(at.x, at.y, at.z, 0.0F, 0.0F);
		zombie.setNoAi(true);
		helper.getLevel().addFreshEntity(zombie);
		return zombie;
	}

	/** Vanilla's difficulty scaling of a mob's hit on a player (Player.hurtServer). */
	private static float scaled(Difficulty difficulty, float damage) {
		return switch (difficulty) {
			case PEACEFUL -> 0.0F;
			case EASY -> Math.min(damage / 2.0F + 1.0F, damage);
			case HARD -> damage * 3.0F / 2.0F;
			default -> damage;
		};
	}

	static List<Item> pieces() {
		return List.of(echo());
	}
}
