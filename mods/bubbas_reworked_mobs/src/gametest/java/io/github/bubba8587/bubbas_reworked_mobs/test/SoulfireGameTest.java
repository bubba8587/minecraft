// dte:C1,B15,B17
package io.github.bubba8587.bubbas_reworked_mobs.test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import io.github.bubba8587.bubbas_reworked_mobs.BubbasReworkedMobs;
import io.github.bubba8587.bubbas_reworked_mobs.captain.Captains;
import io.github.bubba8587.bubbas_reworked_mobs.captain.SoulfireBlaze;
import io.github.bubba8587.bubbas_reworked_mobs.registry.ModItems;
import io.github.bubba8587.bubbas_reworked_mobs.soulfire.SoulBurning;
import io.github.bubba8587.bubbas_reworked_mobs.soulfire.Soulfire;
import io.github.bubba8587.bubbas_reworked_mobs.soulfire.SoulfireTuning;
import io.github.bubba8587.shared.test.LootLook;
import io.github.bubba8587.shared.test.TestCleanup;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.BrewingInput;
import net.minecraft.world.item.crafting.BrewingRecipe;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

/** Soulfire burning, Soulguard and the soul blaze items (specs/soulfire.md). Milestone; one core smoke test. */
public class SoulfireGameTest {
	/** A pig penned in glass on (x, 1, z), standing in or on {@code block}. */
	private static Pig penned(GameTestHelper helper, int x, int z, Block floor, net.minecraft.world.level.block.state.BlockState block) {
		helper.setBlock(x, 0, z, floor);
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				if (dx != 0 || dz != 0) {
					helper.setBlock(x + dx, 1, z + dz, Blocks.GLASS);
					helper.setBlock(x + dx, 2, z + dz, Blocks.GLASS);
				}
			}
		}
		helper.setBlock(new BlockPos(x, 1, z), block);
		return helper.spawn(EntityTypes.PIG, new Vec3(x + 0.5, 1.0, z + 0.5));
	}

	private static net.minecraft.world.level.block.state.BlockState litSoulCampfire() {
		return Blocks.SOUL_CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true);
	}

	private static Holder<Enchantment> soulguard(GameTestHelper helper) {
		return helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Soulfire.SOULGUARD_ENCHANTMENT);
	}

	/** Gives an entity Soulguard the only way there is: Soulguard boots. */
	static void wearSoulguard(LivingEntity entity) {
		ItemStack boots = new ItemStack(Items.LEATHER_BOOTS);
		boots.enchant(entity.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Soulfire.SOULGUARD_ENCHANTMENT), 1);
		entity.setItemSlot(EquipmentSlot.FEET, boots);
	}

	// --- Soulfire burning ------------------------------------------------------------------------------

	/** Core: a mob on a lit soul campfire becomes Soulfire-burning (registered by ReworkedMobsCoreGameTest). */
	public void soulCampfireSetsSoulBurning(GameTestHelper helper) {
		TestFloors.stone(helper);
		Pig pig = penned(helper, 2, 2, Blocks.STONE, litSoulCampfire());
		helper.succeedWhen(() -> helper.assertTrue(pig.isOnFire() && SoulBurning.isSoulBurning(pig), "not soul-burning yet: on fire " + pig.isOnFire()
				+ ", soul " + SoulBurning.isSoulBurning(pig) + ", " + io.github.bubba8587.shared.test.Explain.entity(helper, pig)));
	}

	/** Soul fire sets Soulfire burning; walking into ordinary fire keeps it Soulfire. */
	@GameTest(maxTicks = 100)
	public void normalFireKeepsSoulBurning(GameTestHelper helper) {
		TestFloors.stone(helper);
		Pig pig = penned(helper, 2, 2, Blocks.SOUL_SAND, Blocks.SOUL_FIRE.defaultBlockState());
		penned(helper, 6, 6, Blocks.NETHERRACK, Blocks.FIRE.defaultBlockState()).discard();
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(SoulBurning.isSoulBurning(pig), "not soul-burning in soul fire"))
				.thenExecute(() -> {
					Vec3 at = helper.absoluteVec(new Vec3(6.5, 1.0, 6.5));
					pig.teleportTo(at.x, at.y, at.z);
				})
				.thenIdle(30)
				.thenExecute(() -> helper.assertTrue(pig.isOnFire() && SoulBurning.isSoulBurning(pig), "ordinary fire turned Soulfire back to normal burning"))
				.thenSucceed();
	}

	/** Soulfire burning against the living: normal burn damage plus the soul bonus; undead take normal burn damage. */
	/** A Soulfire-burning zombie's punch passes on Soulfire; a plainly burning one's passes on ordinary fire. */
	@GameTest(maxTicks = 5)
	public void burningZombiePunchPassesItsFireOn(GameTestHelper helper) {
		TestFloors.stone(helper);
		ServerLevel level = helper.getLevel();
		for (boolean soul : new boolean[] { true, false }) {
			Zombie zombie = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, new Vec3(soul ? 1.5 : 5.5, 1.0, 1.5));
			if (soul) {
				SoulBurning.igniteForSeconds(zombie, 10.0F);
			} else {
				zombie.igniteForSeconds(10.0F);
			}
			Pig pig = null;
			for (int i = 0; i < 60 && (pig == null || !pig.isOnFire()); i++) {
				if (pig != null) {
					pig.discard();
				}
				pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, new Vec3(soul ? 1.5 : 5.5, 1.0, 2.5));
				zombie.doHurtTarget(level, pig);
			}
			helper.assertTrue(pig.isOnFire(), "the burning zombie's punches never set the pig alight");
			helper.assertTrue(SoulBurning.isSoulBurning(pig) == soul, soul ? "a Soulfire zombie's punch gave ordinary fire" : "an ordinary burning zombie's punch gave Soulfire");
		}
		helper.succeed();
	}

	@GameTest(maxTicks = 80)
	public void undeadTakeNormalBurnDamageTheLivingMore(GameTestHelper helper) {
		TestFloors.stone(helper);
		Pig pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, new Vec3(1.5, 1.0, 1.5));
		Zombie zombie = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, new Vec3(5.5, 1.0, 5.5));
		zombie.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
		Pig plain = helper.spawnWithNoFreeWill(EntityTypes.PIG, new Vec3(1.5, 1.0, 5.5));
		SoulBurning.igniteForSeconds(pig, 10.0F);
		SoulBurning.igniteForSeconds(zombie, 10.0F);
		plain.igniteForSeconds(10.0F);
		helper.assertTrue(SoulBurning.isSoulBurning(pig) && SoulBurning.isSoulBurning(zombie) && !SoulBurning.isSoulBurning(plain), "set up");
		helper.runAfterDelay(70, () -> {
			float living = pig.getMaxHealth() - pig.getHealth();
			float undead = zombie.getMaxHealth() - zombie.getHealth();
			float normal = plain.getMaxHealth() - plain.getHealth();
			helper.assertTrue(normal > 0.0F && Math.abs(undead - normal) < 0.01F, "undead " + undead + " vs normal burning " + normal);
			helper.assertTrue(Math.abs(living - normal * SoulfireTuning.SOUL_BONUS) < 0.01F, "living " + living + " vs normal burning " + normal);
			helper.succeed();
		});
	}

	/** Fire Resistance blocks the fire part of Soulfire burning; the soul bonus still hurts. */
	@GameTest(maxTicks = 80)
	public void fireResistanceLeavesTheSoulPart(GameTestHelper helper) {
		TestFloors.stone(helper);
		Pig soul = helper.spawnWithNoFreeWill(EntityTypes.PIG, new Vec3(1.5, 1.0, 1.5));
		Pig plain = helper.spawnWithNoFreeWill(EntityTypes.PIG, new Vec3(5.5, 1.0, 5.5));
		for (Pig pig : new Pig[] { soul, plain }) {
			pig.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE, 400));
		}
		SoulBurning.igniteForSeconds(soul, 10.0F);
		plain.igniteForSeconds(10.0F);
		helper.runAfterDelay(70, () -> {
			float soulHurt = soul.getMaxHealth() - soul.getHealth();
			float plainHurt = plain.getMaxHealth() - plain.getHealth();
			helper.assertTrue(plainHurt == 0.0F, "normal burning under Fire Resistance hurt " + plainHurt);
			float perSecond = SoulfireTuning.BURN_DAMAGE * (SoulfireTuning.SOUL_BONUS - 1.0F);
			helper.assertTrue(soulHurt >= perSecond * 2 - 0.01F && soulHurt <= perSecond * 4 + 0.01F, "soul part under Fire Resistance " + soulHurt);
			helper.succeed();
		});
	}

	/** Full diamond armour with Fire Protection IV on every piece. */
	private static LivingEntity armoured(GameTestHelper helper, double x, double z, boolean fireResistance) {
		LivingEntity mob = helper.spawnWithNoFreeWill(EntityTypes.VINDICATOR, new Vec3(x, 1.0, z));
		var fireProtection = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
				.getOrThrow(net.minecraft.world.item.enchantment.Enchantments.FIRE_PROTECTION);
		var pieces = java.util.Map.of(EquipmentSlot.HEAD, Items.DIAMOND_HELMET, EquipmentSlot.CHEST, Items.DIAMOND_CHESTPLATE,
				EquipmentSlot.LEGS, Items.DIAMOND_LEGGINGS, EquipmentSlot.FEET, Items.DIAMOND_BOOTS);
		pieces.forEach((slot, item) -> {
			ItemStack stack = new ItemStack(item);
			stack.enchant(fireProtection, 4);
			mob.setItemSlot(slot, stack);
		});
		if (fireResistance) {
			mob.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE, 400));
		}
		return mob;
	}

	/** In Fire Protection IV diamond armour, Fire Resistance lowers soul fire contact and Soulfire burn damage, never raises it. */
	@GameTest(maxTicks = 20)
	public void fireResistanceNeverWorseInArmour(GameTestHelper helper) {
		TestFloors.stone(helper);
		ServerLevel level = helper.getLevel();
		LivingEntity contact = armoured(helper, 1.5, 1.5, false);
		LivingEntity contactResistant = armoured(helper, 3.5, 1.5, true);
		LivingEntity burn = armoured(helper, 5.5, 1.5, false);
		LivingEntity burnResistant = armoured(helper, 7.5, 1.5, true);
		helper.runAfterDelay(2, () -> {
			helper.assertTrue(contact.getArmorValue() == 20, "armour not applied: " + contact.getArmorValue());
			float soulFireDamage = 2.0F;
			SoulBurning.hurtByContact(contact, false, soulFireDamage);
			SoulBurning.hurtByContact(contactResistant, false, soulFireDamage);
			SoulBurning.hurtByBurn(level, burn);
			SoulBurning.hurtByBurn(level, burnResistant);
			float c = contact.getMaxHealth() - contact.getHealth();
			float cr = contactResistant.getMaxHealth() - contactResistant.getHealth();
			float b = burn.getMaxHealth() - burn.getHealth();
			float br = burnResistant.getMaxHealth() - burnResistant.getHealth();
			helper.assertTrue(c > 0.0F && cr > 0.0F && cr < c, "contact: " + c + " bare, " + cr + " under Fire Resistance");
			helper.assertTrue(b > 0.0F && br > 0.0F && br < b, "burn: " + b + " bare, " + br + " under Fire Resistance");
			float keep = 1.0F - 20.0F / 25.0F;
			float burnExpected = SoulfireTuning.BURN_DAMAGE * SoulfireTuning.SOUL_BONUS * keep;
			float burnResistantExpected = SoulfireTuning.BURN_DAMAGE * (SoulfireTuning.SOUL_BONUS - 1.0F) * keep;
			helper.assertTrue(Math.abs(b - burnExpected) < 0.01F && Math.abs(br - burnResistantExpected) < 0.01F,
					"burn " + b + " / " + br + ", expected " + burnExpected + " / " + burnResistantExpected);
			helper.succeed();
		});
	}

	// --- totems -------------------------------------------------------------------------------------

	/**
	 * A Soulfire death isn't saved by a Totem of Undying; an ordinary fire death is; with Soulguard soul fire doesn't hurt.
	 * Zombies, since test players are invulnerable until their client has loaded.
	 */
	@GameTest(maxTicks = 5)
	public void soulfireDeathBypassesTheTotem(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Zombie burned = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, new Vec3(1.5, 1.0, 1.5));
		Zombie guarded = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, new Vec3(3.5, 1.0, 1.5));
		Zombie plain = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, new Vec3(5.5, 1.0, 1.5));
		for (Zombie z : List.of(burned, guarded, plain)) {
			z.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.TOTEM_OF_UNDYING));
			z.setHealth(2.0F);
		}
		wearSoulguard(guarded);
		burned.hurtServer(level, level.damageSources().source(Soulfire.SOUL_BURN), 50.0F);
		plain.hurtServer(level, level.damageSources().onFire(), 50.0F);
		guarded.hurtServer(level, level.damageSources().source(Soulfire.SOUL_FIRE), 50.0F);
		helper.assertTrue(burned.isDeadOrDying(), "a totem saved a Soulfire death");
		helper.assertTrue(!plain.isDeadOrDying() && plain.getMainHandItem().isEmpty(), "the totem didn't save an ordinary fire death");
		helper.assertTrue(!guarded.isDeadOrDying() && guarded.getHealth() == 2.0F, "Soulguard didn't stop soul fire damage");
		helper.succeed();
	}

	/** Soulfire Lava: the living take lava's damage and half again, Fire Resistance leaves the soul part, a totem doesn't save, Soulguard does. */
	@GameTest(maxTicks = 5)
	public void soulfireLavaSearsThroughFireResistanceAndTotems(GameTestHelper helper) {
		Pig bare = helper.spawnWithNoFreeWill(EntityTypes.PIG, new Vec3(1.5, 1.0, 1.5));
		Pig resistant = helper.spawnWithNoFreeWill(EntityTypes.PIG, new Vec3(3.5, 1.0, 1.5));
		resistant.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE, 400));
		net.minecraft.world.entity.animal.cow.Cow saved = helper.spawnWithNoFreeWill(EntityTypes.COW, new Vec3(5.5, 1.0, 1.5));
		saved.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.TOTEM_OF_UNDYING));
		saved.setHealth(2.0F);
		Zombie guarded = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, new Vec3(5.5, 1.0, 5.5));
		wearSoulguard(guarded);
		for (net.minecraft.world.entity.LivingEntity e : List.of(bare, resistant, saved, guarded)) {
			SoulBurning.hurtBySoulLava(e);
		}
		float lava = SoulfireTuning.LAVA_CONTACT_DAMAGE;
		helper.assertTrue(bare.getMaxHealth() - bare.getHealth() == lava * SoulfireTuning.SOUL_BONUS, "bare took " + (bare.getMaxHealth() - bare.getHealth()));
		helper.assertTrue(resistant.getMaxHealth() - resistant.getHealth() == lava * (SoulfireTuning.SOUL_BONUS - 1.0F),
				"under Fire Resistance took " + (resistant.getMaxHealth() - resistant.getHealth()));
		helper.assertTrue(saved.isDeadOrDying(), "a totem saved a Soulfire Lava death");
		helper.assertTrue(guarded.getHealth() == guarded.getMaxHealth(), "Soulguard didn't stop Soulfire Lava");
		helper.succeed();
	}

	// --- Soulguard ----------------------------------------------------------------------------------

	/** The enchantment (on any armour piece) and the Captain's Helm each make a mob immune to soul fire and soul campfires. */
	@GameTest(maxTicks = 100)
	public void soulguardMakesImmuneToSoulFire(GameTestHelper helper) {
		TestFloors.stone(helper);
		ItemStack boots = new ItemStack(Items.IRON_BOOTS);
		boots.enchant(soulguard(helper), 1);
		Pig enchanted = penned(helper, 2, 2, Blocks.SOUL_SAND, Blocks.SOUL_FIRE.defaultBlockState());
		enchanted.setItemSlot(EquipmentSlot.FEET, boots);
		Pig campfire = penned(helper, 6, 2, Blocks.SOUL_SAND, litSoulCampfire());
		wearSoulguard(campfire);
		Pig helm = penned(helper, 2, 6, Blocks.SOUL_SAND, Blocks.SOUL_FIRE.defaultBlockState());
		helm.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.CAPTAINS_HELM));
		Pig fire = penned(helper, 6, 6, Blocks.NETHERRACK, Blocks.FIRE.defaultBlockState());
		wearSoulguard(fire);
		helper.runAfterDelay(80, () -> {
			for (Pig pig : List.of(enchanted, campfire, helm)) {
				helper.assertTrue(pig.getHealth() == pig.getMaxHealth() && !SoulBurning.isSoulBurning(pig), "hurt or soul-burning with Soulguard: " + pig);
			}
			helper.assertTrue(fire.getHealth() < fire.getMaxHealth(), "Soulguard stopped ordinary fire");
			helper.succeed();
		});
	}

	/** The Captain's Helm carries the Soulguard enchantment; the enchantment is a treasure: never at the table or from villagers. */
	@GameTest(maxTicks = 5)
	public void helmCarriesSoulguardAndItIsTreasure(GameTestHelper helper) {
		Holder<Enchantment> soulguard = soulguard(helper);
		helper.assertTrue(EnchantmentHelper.getItemEnchantmentLevel(soulguard, new ItemStack(ModItems.CAPTAINS_HELM)) == 1, "the helm has no Soulguard");
		helper.assertTrue(soulguard.is(EnchantmentTags.TREASURE), "not a treasure enchantment");
		helper.assertTrue(!soulguard.is(EnchantmentTags.IN_ENCHANTING_TABLE) && !soulguard.is(EnchantmentTags.TRADEABLE)
				&& !soulguard.is(EnchantmentTags.ON_RANDOM_LOOT), "Soulguard is in a vanilla random pool");
		helper.assertTrue(soulguard.value().canEnchant(new ItemStack(Items.LEATHER_CHESTPLATE)) && soulguard.value().canEnchant(new ItemStack(Items.GOLDEN_BOOTS)),
				"not on any armour");
		helper.succeed();
	}

	/** Every listed Nether chest holds a Soulguard, a Soulflame and a Soulfire Aspect book entry, each at BOOK_CHANCE, and a Soulguard fishing rod at SOULGUARD_ROD_CHANCE. */
	@GameTest(maxTicks = 5)
	public void soulguardBooksInNetherChests(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		for (ResourceKey<Enchantment> book : Soulfire.BOOK_ENCHANTMENTS) {
			String name = book.identifier().toString();
			for (Identifier id : SoulfireTuning.BOOK_CHESTS) {
				var books = LootLook.of(level, ResourceKey.create(Registries.LOOT_TABLE, id), Items.BOOK).stream()
						.filter(e -> LootLook.mentions(e, name)).toList();
				helper.assertTrue(books.stream().anyMatch(e -> Math.abs(e.chance() - SoulfireTuning.BOOK_CHANCE) < 1.0E-4F),
						id + ": " + name + " book entries " + books.stream().map(LootLook.Entry::chance).toList());
			}
		}
		for (Identifier id : SoulfireTuning.BOOK_CHESTS) {
			var rods = LootLook.of(level, ResourceKey.create(Registries.LOOT_TABLE, id), Items.FISHING_ROD).stream()
					.filter(e -> LootLook.mentions(e, Soulfire.SOULGUARD_ENCHANTMENT.identifier().toString())).toList();
			helper.assertTrue(rods.stream().anyMatch(e -> Math.abs(e.chance() - SoulfireTuning.SOULGUARD_ROD_CHANCE) < 1.0E-4F),
					id + ": Soulguard rod entries " + rods.stream().map(LootLook.Entry::chance).toList());
		}
		helper.succeed();
	}

	/** Soulflame and Soulfire Aspect: treasure, incompatible with Flame and Fire Aspect, and they set Soulfire where those set fire. */
	@GameTest(maxTicks = 5)
	public void soulflameAndSoulfireAspect(GameTestHelper helper) {
		TestFloors.stone(helper);
		ServerLevel level = helper.getLevel();
		var enchantments = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
		Holder<Enchantment> soulflame = enchantments.getOrThrow(Soulfire.SOULFLAME);
		Holder<Enchantment> aspect = enchantments.getOrThrow(Soulfire.SOULFIRE_ASPECT);
		helper.assertFalse(Enchantment.areCompatible(soulflame, enchantments.getOrThrow(net.minecraft.world.item.enchantment.Enchantments.FLAME)), "Soulflame goes with Flame");
		helper.assertFalse(Enchantment.areCompatible(aspect, enchantments.getOrThrow(net.minecraft.world.item.enchantment.Enchantments.FIRE_ASPECT)), "Soulfire Aspect goes with Fire Aspect");
		for (Holder<Enchantment> e : List.of(soulflame, aspect)) {
			helper.assertTrue(e.is(EnchantmentTags.TREASURE) && !e.is(EnchantmentTags.IN_ENCHANTING_TABLE) && !e.is(EnchantmentTags.TRADEABLE)
					&& !e.is(EnchantmentTags.ON_RANDOM_LOOT), e.getRegisteredName() + " is in a vanilla random pool");
		}
		helper.assertTrue(soulflame.value().canEnchant(new ItemStack(Items.BOW)) && aspect.value().canEnchant(new ItemStack(Items.IRON_SWORD)), "wrong items");

		Zombie zombie = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, new Vec3(1.5, 1.0, 1.5));
		ItemStack sword = new ItemStack(Items.IRON_SWORD);
		sword.enchant(aspect, 2);
		zombie.setItemSlot(EquipmentSlot.MAINHAND, sword);
		Pig pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, new Vec3(1.5, 1.0, 2.5));
		zombie.doHurtTarget(level, pig);
		helper.assertTrue(pig.isOnFire() && SoulBurning.isSoulBurning(pig), "a Soulfire Aspect hit didn't set Soulfire");
		helper.assertTrue(pig.getRemainingFireTicks() >= 150, "Soulfire Aspect II should burn about 8 s, got " + pig.getRemainingFireTicks() + " ticks");

		ItemStack bow = new ItemStack(Items.BOW);
		bow.enchant(soulflame, 1);
		var arrow = new net.minecraft.world.entity.projectile.arrow.Arrow(level, zombie, new ItemStack(Items.ARROW), bow);
		EnchantmentHelper.onProjectileSpawned(level, bow, arrow, item -> {});
		helper.assertTrue(arrow.isOnFire() && SoulBurning.isSoulBurning(arrow), "a Soulflame arrow isn't soul-burning");
		arrow.discard();
		helper.succeed();
	}

	/** Soulfire Blazes (natural and summoned) drop soul blaze rods, never blaze rods. */
	@GameTest(maxTicks = 5)
	public void soulfireBlazesDropSoulRods(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer killer = helper.makeMockServerPlayerInLevel();
		ResourceKey<LootTable> table = ResourceKey.create(Registries.LOOT_TABLE, BubbasReworkedMobs.id("entities/soulfire_blaze"));
		for (boolean summoned : new boolean[] {false, true}) {
			SoulfireBlaze blaze = Captains.SOULFIRE_BLAZE.create(level, EntitySpawnReason.COMMAND);
			blaze.snapTo(helper.absoluteVec(new Vec3(2.5, 1.0, 2.5)));
			if (summoned) {
				blaze.linkTo(Captains.WITHER_CAPTAIN.create(level, EntitySpawnReason.COMMAND));
			}
			blaze.setLastHurtByPlayer(killer, 100);
			int rods = 0;
			int rolls = 100;
			for (int i = 0; i < rolls; i++) {
				List<ItemStack> drops = new ArrayList<>();
				blaze.dropFromLootTable(level, level.damageSources().playerAttack(killer), true, table, drops::add);
				helper.assertTrue(drops.stream().noneMatch(s -> s.is(Items.BLAZE_ROD)), "a blaze rod");
				rods += drops.stream().filter(s -> s.is(Soulfire.SOUL_BLAZE_ROD)).mapToInt(ItemStack::getCount).sum();
			}
			helper.assertTrue(rods > 0, (summoned ? "summoned: " : "natural: ") + "no rods in " + rolls);
		}
		helper.succeed();
	}

	/** A rod crafts two powder; powder, gunpowder and coal or charcoal craft three Soul Fire Charges. */
	@GameTest(maxTicks = 5)
	public void soulBlazeItemsCraft(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ItemStack powder = craft(helper, CraftingInput.of(1, 1, List.of(new ItemStack(Soulfire.SOUL_BLAZE_ROD))));
		helper.assertTrue(powder.is(Soulfire.SOUL_BLAZE_POWDER) && powder.getCount() == 2, "rod made " + powder);
		for (net.minecraft.world.item.Item coal : List.of(Items.COAL, Items.CHARCOAL)) {
			ItemStack charges = craft(helper, CraftingInput.of(3, 1, List.of(new ItemStack(Items.GUNPOWDER), new ItemStack(Soulfire.SOUL_BLAZE_POWDER), new ItemStack(coal))));
			helper.assertTrue(charges.is(Soulfire.SOUL_FIRE_CHARGE) && charges.getCount() == 3, "made " + charges);
		}
		helper.succeed();
	}

	private static ItemStack craft(GameTestHelper helper, CraftingInput input) {
		var holder = helper.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel()).orElse(null);
		helper.assertTrue(holder != null, "no recipe for " + input);
		@SuppressWarnings("unchecked")
		ItemStack out = ((Recipe<CraftingInput>) holder.value()).assemble(input);
		return out;
	}

	/** Soul blaze powder fuels a brewing stand for 40 brews; a soul blaze rod burns 24 items' worth in a furnace. */
	@GameTest(maxTicks = 20)
	public void soulBlazeFuels(GameTestHelper helper) {
		BlockPos standPos = new BlockPos(1, 1, 1);
		helper.setBlock(standPos, Blocks.BREWING_STAND);
		BrewingStandBlockEntity stand = helper.getBlockEntity(standPos, BrewingStandBlockEntity.class);
		stand.setItem(4, new ItemStack(Soulfire.SOUL_BLAZE_POWDER));
		BlockPos furnacePos = new BlockPos(3, 1, 1);
		helper.setBlock(furnacePos, Blocks.FURNACE);
		FurnaceBlockEntity furnace = helper.getBlockEntity(furnacePos, FurnaceBlockEntity.class);
		furnace.setItem(0, new ItemStack(Items.COBBLESTONE, 64));
		furnace.setItem(1, new ItemStack(Soulfire.SOUL_BLAZE_ROD));
		helper.runAfterDelay(5, () -> {
			var registries = helper.getLevel().registryAccess();
			var standData = stand.saveWithoutMetadata(registries);
			helper.assertTrue(standData.getIntOr("Fuel", 0) == 40, "brewing fuel " + standData.getIntOr("Fuel", 0));
			var furnaceData = furnace.saveWithoutMetadata(registries);
			int total = furnaceData.getIntOr("lit_total_time", 0);
			helper.assertTrue(total == 24 * 200, "furnace burn time " + total + " " + furnaceData);
			helper.succeed();
		});
	}

	/** Thrown and dispensed Soul Fire Charges place soul fire on soul sand and fire on netherrack. */
	@GameTest(maxTicks = 80)
	public void soulFireChargesThrownAndDispensed(GameTestHelper helper) {
		TestFloors.stone(helper);
		helper.setBlock(1, 0, 1, Blocks.SOUL_SAND);
		helper.setBlock(5, 0, 1, Blocks.NETHERRACK);
		for (int x : new int[] {1, 5}) {
			BlockPos at = new BlockPos(x, 4, 1);
			helper.setBlock(at, Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, Direction.DOWN));
			helper.getBlockEntity(at, DispenserBlockEntity.class).setItem(0, new ItemStack(Soulfire.SOUL_FIRE_CHARGE));
			helper.setBlock(at.above(), Blocks.REDSTONE_BLOCK);
		}
		// Thrown by a player, straight down onto soul sand
		helper.setBlock(1, 0, 6, Blocks.SOUL_SAND);
		ServerPlayer player = TestPlayers.survivalAt(helper, 1.5, 6.5);
		TestCleanup.whenDone(helper, () -> TestPlayers.remove(helper, player));
		Vec3 above = helper.absoluteVec(new Vec3(1.5, 4.0, 6.5));
		player.snapTo(above.x, above.y, above.z, 0.0F, 90.0F);
		player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Soulfire.SOUL_FIRE_CHARGE));
		player.getMainHandItem().use(helper.getLevel(), player, net.minecraft.world.InteractionHand.MAIN_HAND);
		helper.succeedWhen(() -> {
			helper.assertBlockPresent(Blocks.SOUL_FIRE, 1, 1, 1);
			helper.assertBlockPresent(Blocks.FIRE, 5, 1, 1);
			helper.assertBlockPresent(Blocks.SOUL_FIRE, 1, 1, 6);
		});
	}

	/**
	 * A charge's hit is Soulfire: the living take fire and soul parts and no totem saves them; Fire Resistance lets the soul part
	 * through and still sets Soulfire burning; undead and Soulguard take only the fire part, a fireball's.
	 */
	@GameTest(maxTicks = 60)
	public void chargeHitSearsThroughFireResistanceAndTotems(GameTestHelper helper) {
		TestFloors.stone(helper);
		ServerLevel level = helper.getLevel();
		Pig bare = helper.spawnWithNoFreeWill(EntityTypes.PIG, new Vec3(1.5, 1.0, 1.5));
		Pig resistant = helper.spawnWithNoFreeWill(EntityTypes.PIG, new Vec3(4.5, 1.0, 1.5));
		resistant.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE, 400));
		net.minecraft.world.entity.animal.cow.Cow saved = helper.spawnWithNoFreeWill(EntityTypes.COW, new Vec3(7.5, 1.0, 1.5));
		saved.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.TOTEM_OF_UNDYING));
		saved.setHealth(2.0F);
		LivingEntity undead = helper.spawnWithNoFreeWill(EntityTypes.HUSK, new Vec3(1.5, 1.0, 5.5));
		Pig guarded = helper.spawnWithNoFreeWill(EntityTypes.PIG, new Vec3(4.5, 1.0, 5.5));
		wearSoulguard(guarded);
		for (LivingEntity target : List.of(bare, resistant, saved, undead, guarded)) {
			var charge = Captains.SOULFIRE_CHARGE.create(level, EntitySpawnReason.TRIGGERED);
			Vec3 at = target.position().add(0.0, 3.0, 0.0);
			charge.snapTo(at.x, at.y, at.z, 0.0F, 90.0F);
			charge.setDeltaMovement(0.0, -charge.accelerationPower, 0.0);
			level.addFreshEntity(charge);
		}
		float whole = io.github.bubba8587.bubbas_reworked_mobs.captain.CaptainTuning.CHARGE_DAMAGE;
		float fire = io.github.bubba8587.bubbas_reworked_mobs.captain.CaptainTuning.CHARGE_FIRE_DAMAGE;
		// each one's damage the tick it is first hurt (before any burn)
		java.util.Map<LivingEntity, Float> took = new java.util.HashMap<>();
		helper.onEachTick(() -> {
			for (LivingEntity e : List.of(bare, resistant, undead, guarded)) {
				if (!took.containsKey(e) && e.getHealth() < e.getMaxHealth()) {
					took.put(e, e.getMaxHealth() - e.getHealth());
				}
			}
		});
		helper.succeedWhen(() -> {
			helper.assertTrue(took.size() == 4, "not all hit yet: " + took);
			helper.assertTrue(Math.abs(took.get(bare) - whole) < 0.01F, "bare took " + took.get(bare));
			helper.assertTrue(Math.abs(took.get(resistant) - (whole - fire)) < 0.01F, "under Fire Resistance took " + took.get(resistant));
			helper.assertTrue(SoulBurning.isSoulBurning(resistant), "Fire Resistance stopped the Soulfire burning");
			helper.assertTrue(saved.isDeadOrDying(), "a totem saved a Soulfire charge death");
			helper.assertTrue(took.get(undead) <= fire + 0.01F && took.get(undead) > fire * 0.9F, "undead (a husk's armour of 2) took " + took.get(undead));
			helper.assertTrue(took.get(guarded) <= fire + 0.01F && took.get(guarded) > fire * 0.9F, "Soulguard (leather boots) took " + took.get(guarded));
		});
	}

	/** A Soulfire charge's hit sets Soulfire burning, except with Soulguard. */
	@GameTest(maxTicks = 60)
	public void chargeHitSetsSoulBurning(GameTestHelper helper) {
		TestFloors.stone(helper);
		ServerLevel level = helper.getLevel();
		Pig pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, new Vec3(1.5, 1.0, 1.5));
		Pig guarded = helper.spawnWithNoFreeWill(EntityTypes.PIG, new Vec3(5.5, 1.0, 1.5));
		wearSoulguard(guarded);
		for (LivingEntity target : List.of(pig, guarded)) {
			var charge = Captains.SOULFIRE_CHARGE.create(level, EntitySpawnReason.TRIGGERED);
			Vec3 at = target.position().add(0.0, 3.0, 0.0);
			charge.snapTo(at.x, at.y, at.z, 0.0F, 90.0F);
			charge.setDeltaMovement(0.0, -charge.accelerationPower, 0.0);
			level.addFreshEntity(charge);
		}
		helper.succeedWhen(() -> {
			helper.assertTrue(pig.getHealth() < pig.getMaxHealth() && SoulBurning.isSoulBurning(pig), "the pig isn't soul-burning");
			helper.assertTrue(guarded.getHealth() < guarded.getMaxHealth() && !guarded.isOnFire(), "the guarded pig wasn't hit or is burning");
		});
	}
}
