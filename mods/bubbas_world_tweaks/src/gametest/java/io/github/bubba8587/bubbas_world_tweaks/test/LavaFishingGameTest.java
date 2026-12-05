// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.test;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import io.github.bubba8587.bubbas_world_tweaks.WorldTweaksTuning;
import io.github.bubba8587.bubbas_world_tweaks.fishing.IgniteConsumeEffect;
import io.github.bubba8587.bubbas_world_tweaks.fishing.LavaFish;
import io.github.bubba8587.bubbas_world_tweaks.fishing.LavaFishing;
import io.github.bubba8587.bubbas_world_tweaks.fishing.PhasingConsumeEffect;
import io.github.bubba8587.bubbas_world_tweaks.soullava.SoulfireHook;
import io.github.bubba8587.bubbas_world_tweaks.soullava.SoulfireLava;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.BrewingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Lava fishing (specs/world-tweaks/lava-fishing.md): a real hook in a 7x7, 2-deep pool, caught with the rod. */
public class LavaFishingGameTest {
	/** Every item the lava tables can give (catch, junk, treasure). */
	static final Set<Item> LAVA_ITEMS = withModded(Set.of(LavaFish.MAGMA_COD, LavaFish.EMBER_SALMON, LavaFish.BLAZE_PUFFER,
			Items.CHARCOAL, Items.COAL, Items.NETHERRACK, Items.BASALT, Items.IRON_NUGGET, Items.GOLD_NUGGET, Items.MAGMA_CREAM, Items.BLAZE_POWDER,
			Items.GHAST_TEAR, Items.BLAZE_ROD, Items.GOLD_INGOT, Items.GILDED_BLACKSTONE, Items.ENCHANTED_BOOK), "bubbas_extra_recipes:quartz_shard");
	static final Set<Item> SOUL_LAVA_ITEMS = withModded(withModded(withModded(Set.of(LavaFish.BONEFISH, LavaFish.SOUL_SALMON, LavaFish.GHOST_PUFFER,
			Items.BONE, Items.BONE_MEAL, Items.CHARCOAL, Items.BASALT,
			Items.GHAST_TEAR, Items.GOLD_INGOT, Items.EXPERIENCE_BOTTLE, Items.ENCHANTED_BOOK), "bubbas_reworked_mobs:soul_blaze_powder"), "bubbas_reworked_mobs:soul_blaze_rod"),
			"bubbas_extra_recipes:quartz_shard");
	private static final int SURFACE = 2;
	private static final BlockPos CENTER = new BlockPos(3, SURFACE, 3);

	/** A hook floats on lava, bites, counts as open lava, and its catch comes from the lava table and clears the lava. */
	@GameTest(maxTicks = 600)
	public void hookFloatsAndCatchesInLava(GameTestHelper helper) {
		fish(helper, Blocks.LAVA, LAVA_ITEMS);
	}

	/** The same in Soulfire Lava, from the Soulfire Lava table. */
	@GameTest(maxTicks = 600)
	public void hookFloatsAndCatchesInSoulfireLava(GameTestHelper helper) {
		fish(helper, SoulfireLava.BLOCK, SOUL_LAVA_ITEMS);
	}

	/** With Reworked Mobs (-PwithMobs): Soulguard, Soulflame and Soulfire Aspect books and Soul Blaze Rods are in the Soulfire Lava treasure. */
	@GameTest
	public void soulBooksInSoulfireLavaTreasure(GameTestHelper helper) {
		if (!FabricLoader.getInstance().isModLoaded("bubbas_reworked_mobs")) {
			helper.succeed();
			return;
		}
		LootTable table = helper.getLevel().getServer().reloadableRegistries().getLootTable(LavaFishing.SOULFIRE_LAVA_TREASURE);
		LootParams params = new LootParams.Builder(helper.getLevel())
				.withParameter(LootContextParams.ORIGIN, helper.absoluteVec(Vec3.ZERO))
				.withParameter(LootContextParams.TOOL, new ItemStack(Items.FISHING_ROD))
				.create(LootContextParamSets.FISHING);
		Set<String> found = new HashSet<>();
		for (int i = 0; i < 400; i++) {
			for (ItemStack stack : table.getRandomItems(params)) {
				ItemEnchantments stored = stack.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY);
				stored.keySet().forEach(e -> found.add(e.unwrapKey().orElseThrow().identifier().toString()));
				found.add(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
				if (stack.is(Items.FISHING_ROD) && stack.getEnchantments().keySet().stream().anyMatch(e -> e.is(LavaFishing.SOULGUARD))) {
					found.add("soulguard_rod");
				}
			}
		}
		for (String id : List.of("bubbas_reworked_mobs:soulguard", "bubbas_reworked_mobs:soulflame", "bubbas_reworked_mobs:soulfire_aspect",
				"bubbas_reworked_mobs:soul_blaze_rod", "soulguard_rod")) {
			helper.assertTrue(found.contains(id), id + " never came out of 400 treasure rolls; found " + found);
		}
		helper.succeed();
	}

	/** Lava fish: fireproof, food like their cooked vanilla twins, and no furnace, smoker or campfire takes them. */
	@GameTest
	public void lavaFishAreCookedFireproofAndUncookable(GameTestHelper helper) {
		var recipes = helper.getLevel().recipeAccess();
		for (Item fish : LavaFish.ALL) {
			ItemStack stack = new ItemStack(fish);
			helper.assertTrue(stack.has(DataComponents.DAMAGE_RESISTANT), fish + " should not burn");
			helper.assertTrue(stack.is(LavaFish.LAVA_FISHES), fish + " should be in #lava_fishes");
			for (var type : List.of(RecipeType.SMELTING, RecipeType.SMOKING, RecipeType.CAMPFIRE_COOKING)) {
				helper.assertTrue(recipes.getRecipeFor(type, new SingleRecipeInput(stack), helper.getLevel()).isEmpty(), fish + " can be cooked by " + type);
			}
		}
		helper.assertTrue(food(LavaFish.MAGMA_COD) == 5 && food(LavaFish.EMBER_SALMON) == 6 && food(LavaFish.SOUL_SALMON) == 6,
				"cod and salmon should feed like cooked cod (5) and cooked salmon (6)");
		puffer(helper, LavaFish.BLAZE_PUFFER, false);
		puffer(helper, LavaFish.GHOST_PUFFER, true);
		ItemStack bonefish = new ItemStack(LavaFish.BONEFISH);
		helper.assertTrue(food(LavaFish.BONEFISH) == 0 && bonefish.get(DataComponents.FOOD).saturation() == 0.0F && bonefish.get(DataComponents.FOOD).canAlwaysEat(),
				"bonefish can always be eaten and feeds nothing");
		helper.assertTrue(bonefish.get(DataComponents.CONSUMABLE).onConsumeEffects().stream()
				.anyMatch(e -> e instanceof io.github.bubba8587.bubbas_world_tweaks.fishing.BoneChokeConsumeEffect c && c.damage() == WorldTweaksTuning.BONEFISH_EAT_DAMAGE),
				"eating a bonefish should hurt");
		helper.succeed();
	}

	/** A Blaze Puffer burns, a Ghost Puffer starts Phasing (with Reworked Mobs); both keep the pufferfish's Hunger and Nausea, with no Poison. */
	private static void puffer(GameTestHelper helper, Item item, boolean soul) {
		var effects = new ItemStack(item).get(DataComponents.CONSUMABLE).onConsumeEffects();
		helper.assertTrue(effects.stream().anyMatch(e -> e instanceof IgniteConsumeEffect) != soul,
				soul ? "a Ghost Puffer's only fire is its Phasing's" : "a Blaze Puffer should set its eater burning");
		List<MobEffectInstance> statuses = effects.stream()
				.filter(e -> e instanceof ApplyStatusEffectsConsumeEffect)
				.flatMap(e -> ((ApplyStatusEffectsConsumeEffect) e).effects().stream()).toList();
		helper.assertTrue(statuses.stream().noneMatch(s -> s.is(MobEffects.POISON)), item + " should not poison");
		helper.assertTrue(soul ? statuses.stream().noneMatch(s -> s.is(MobEffects.HUNGER) || s.is(MobEffects.NAUSEA))
				: statuses.stream().anyMatch(s -> s.is(MobEffects.HUNGER)) && statuses.stream().anyMatch(s -> s.is(MobEffects.NAUSEA)),
				soul ? "a Ghost Puffer should have no Hunger or Nausea" : item + " should keep the pufferfish's Hunger and Nausea");
		helper.assertTrue(effects.stream().anyMatch(e -> e instanceof PhasingConsumeEffect) == soul,
				soul ? "a Ghost Puffer should start Phasing" : "a Blaze Puffer shouldn't start Phasing");
		ServerPlayer eater = helper.makeMockServerPlayerInLevel();
		Vec3 at = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5));
		eater.snapTo(at.x, at.y, at.z, 0.0F, 0.0F);
		eater.getFoodData().setFoodLevel(10);
		new ItemStack(item).finishUsingItem(helper.getLevel(), eater);
		helper.assertTrue(soul || eater.getRemainingFireTicks() > 0, item + " didn't set its eater on fire");
		boolean phasing = eater.getActiveEffects().stream().anyMatch(e -> e.getEffect().is(Identifier.parse("bubbas_reworked_mobs:phasing")));
		helper.assertTrue(phasing == (soul && SoulfireHook.mobsLoaded()), item + (phasing ? " started" : " didn't start") + " Phasing");
		helper.getLevel().getServer().getPlayerList().remove(eater);
	}

	/** The set, plus an item another of our mods adds to these tables when it is loaded. */
	private static Set<Item> withModded(Set<Item> items, String modded) {
		Set<Item> all = new HashSet<>(items);
		BuiltInRegistries.ITEM.getOptional(Identifier.parse(modded)).ifPresent(all::add);
		return all;
	}

	/** With Reworked Mining (-PwithMining): both lava treasures give enchanted quartz gear; with Extra Recipes (-PwithRecipes), both junks give quartz shards. */
	@GameTest
	public void moddedLavaFishingLoot(GameTestHelper helper) {
		LootParams params = new LootParams.Builder(helper.getLevel())
				.withParameter(LootContextParams.ORIGIN, helper.absoluteVec(Vec3.ZERO))
				.withParameter(LootContextParams.TOOL, new ItemStack(Items.FISHING_ROD))
				.create(LootContextParamSets.FISHING);
		var tables = helper.getLevel().getServer().reloadableRegistries();
		var quartz = BuiltInRegistries.ITEM.getOptional(Identifier.parse("bubbas_reworked_mining:quartz_sword"));
		var shard = BuiltInRegistries.ITEM.getOptional(Identifier.parse("bubbas_extra_recipes:quartz_shard"));
		for (var pair : List.of(List.of(LavaFishing.LAVA_TREASURE, LavaFishing.LAVA_JUNK), List.of(LavaFishing.SOULFIRE_LAVA_TREASURE, LavaFishing.SOULFIRE_LAVA_JUNK))) {
			boolean gear = false, shards = false;
			for (int i = 0; i < 400; i++) {
				for (ItemStack st : tables.getLootTable(pair.get(0)).getRandomItems(params)) {
					gear |= BuiltInRegistries.ITEM.getKey(st.getItem()).toString().startsWith("bubbas_reworked_mining:quartz_") && st.isEnchanted();
				}
				for (ItemStack st : tables.getLootTable(pair.get(1)).getRandomItems(params)) {
					shards |= shard.isPresent() && st.is(shard.get());
				}
			}
			helper.assertTrue(gear == quartz.isPresent(), pair.get(0).identifier() + ": enchanted quartz gear " + gear);
			helper.assertTrue(shards == shard.isPresent(), pair.get(1).identifier() + ": quartz shards " + shards);
		}
		helper.succeed();
	}

	/** Nether fortress chests hold lava fish often and soul fish rarely. */
	@GameTest
	public void lavaFishInNetherChests(GameTestHelper helper) {
		LootParams chest = new LootParams.Builder(helper.getLevel()).withParameter(LootContextParams.ORIGIN, helper.absoluteVec(Vec3.ZERO))
				.create(LootContextParamSets.CHEST);
		var table = helper.getLevel().getServer().reloadableRegistries().getLootTable(BuiltInLootTables.NETHER_BRIDGE);
		Set<Item> lava = Set.of(LavaFish.MAGMA_COD, LavaFish.EMBER_SALMON, LavaFish.BLAZE_PUFFER);
		Set<Item> soul = Set.of(LavaFish.BONEFISH, LavaFish.SOUL_SALMON, LavaFish.GHOST_PUFFER);
		int lavaChests = 0, soulChests = 0;
		for (int i = 0; i < 1000; i++) {
			List<ItemStack> items = table.getRandomItems(chest);
			lavaChests += items.stream().anyMatch(st -> lava.contains(st.getItem())) ? 1 : 0;
			soulChests += items.stream().anyMatch(st -> soul.contains(st.getItem())) ? 1 : 0;
		}
		helper.assertTrue(lavaChests > 200 && soulChests > 20 && lavaChests > 3 * soulChests,
				"of 1000 fortress chests, " + lavaChests + " had lava fish and " + soulChests + " soul fish");
		helper.succeed();
	}

	/** A Blaze Puffer brews an awkward potion into Fire Resistance, as magma cream does. */
	@GameTest
	public void blazePufferBrewsFireResistance(GameTestHelper helper) {
		ItemStack awkward = PotionContents.createItemStack(Items.POTION, Potions.AWKWARD);
		BrewingInput input = new BrewingInput(awkward, new ItemStack(LavaFish.BLAZE_PUFFER));
		var recipe = helper.getLevel().recipeAccess().getRecipeFor(RecipeType.BREWING, input, helper.getLevel());
		helper.assertTrue(recipe.isPresent(), "no brewing recipe takes a Blaze Puffer");
		ItemStack out = recipe.get().value().assemble(input);
		helper.assertTrue(out.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).is(Potions.FIRE_RESISTANCE),
				"a Blaze Puffer should brew Fire Resistance, got " + out);
		helper.succeed();
	}

	/** Lava treasure has a Flame bow and an enchanted rod; Soulfire Lava treasure an enchanted rod. */
	@GameTest
	public void lavaTreasureHasEnchantedGear(GameTestHelper helper) {
		LootParams params = new LootParams.Builder(helper.getLevel())
				.withParameter(LootContextParams.ORIGIN, helper.absoluteVec(Vec3.ZERO))
				.withParameter(LootContextParams.TOOL, new ItemStack(Items.FISHING_ROD))
				.create(LootContextParamSets.FISHING);
		var tables = helper.getLevel().getServer().reloadableRegistries();
		var flame = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.FLAME);
		boolean flameBow = false, lavaRod = false, soulRod = false;
		for (int i = 0; i < 400; i++) {
			for (ItemStack st : tables.getLootTable(LavaFishing.LAVA_TREASURE).getRandomItems(params)) {
				flameBow |= st.is(Items.BOW) && EnchantmentHelper.getItemEnchantmentLevel(flame, st) == 1;
				lavaRod |= st.is(Items.FISHING_ROD) && st.isEnchanted();
			}
			for (ItemStack st : tables.getLootTable(LavaFishing.SOULFIRE_LAVA_TREASURE).getRandomItems(params)) {
				soulRod |= st.is(Items.FISHING_ROD) && st.isEnchanted();
				helper.assertTrue(!st.is(Items.BOW), "the Flame bow is fire treasure, not soul");
			}
		}
		helper.assertTrue(flameBow && lavaRod && soulRod, "flame bow " + flameBow + ", lava rod " + lavaRod + ", soul rod " + soulRod);
		helper.succeed();
	}

	/** Soul Salmon drops experience when eaten. */
	@GameTest
	public void soulSalmonGivesExperience(GameTestHelper helper) {
		ServerPlayer eater = helper.makeMockServerPlayerInLevel();
		Vec3 at = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5));
		eater.snapTo(at.x, at.y, at.z, 0.0F, 0.0F);
		eater.getFoodData().setFoodLevel(10);
		new ItemStack(LavaFish.SOUL_SALMON).finishUsingItem(helper.getLevel(), eater);
		int xp = helper.getLevel().getEntitiesOfClass(ExperienceOrb.class, eater.getBoundingBox().inflate(2.0)).stream()
				.mapToInt(ExperienceOrb::getValue).sum();
		helper.getLevel().getServer().getPlayerList().remove(eater);
		helper.assertTrue(xp >= WorldTweaksTuning.SOUL_SALMON_XP_MIN && xp <= WorldTweaksTuning.SOUL_SALMON_XP_MAX, "soul salmon gave " + xp + " xp");
		helper.succeed();
	}

	/** With Reworked Mobs: Soulfire Lava junk holds Soul Blaze Powder, and neither junk table holds the other's powder. */
	@GameTest
	public void soulBlazePowderInSoulfireLavaJunk(GameTestHelper helper) {
		if (!FabricLoader.getInstance().isModLoaded("bubbas_reworked_mobs")) {
			helper.succeed();
			return;
		}
		Item soulPowder = BuiltInRegistries.ITEM.getValue(Identifier.parse("bubbas_reworked_mobs:soul_blaze_powder"));
		LootParams params = new LootParams.Builder(helper.getLevel())
				.withParameter(LootContextParams.ORIGIN, helper.absoluteVec(Vec3.ZERO))
				.withParameter(LootContextParams.TOOL, new ItemStack(Items.FISHING_ROD))
				.create(LootContextParamSets.FISHING);
		var tables = helper.getLevel().getServer().reloadableRegistries();
		Set<Item> soul = new HashSet<>();
		Set<Item> lava = new HashSet<>();
		for (int i = 0; i < 300; i++) {
			tables.getLootTable(LavaFishing.SOULFIRE_LAVA_JUNK).getRandomItems(params).forEach(st -> soul.add(st.getItem()));
			tables.getLootTable(LavaFishing.LAVA_JUNK).getRandomItems(params).forEach(st -> lava.add(st.getItem()));
		}
		helper.assertTrue(soul.contains(soulPowder) && !soul.contains(Items.BLAZE_POWDER), "soul junk: " + soul);
		helper.assertTrue(!lava.contains(soulPowder) && lava.contains(Items.BLAZE_POWDER), "lava junk: " + lava);
		helper.succeed();
	}

	private static int food(Item item) {
		return new ItemStack(item).get(DataComponents.FOOD).nutrition();
	}

	/** A bare rod, or one with the other lava's enchantment, can't fish: its line burns up in the lava. */
	@GameTest(maxTicks = 100)
	public void lineBurnsWithoutTheRightEnchantment(GameTestHelper helper) {
		pool(helper, Blocks.LAVA);
		ServerPlayer player = angler(helper, new ItemStack(Items.FISHING_ROD));
		FishingHook hook = cast(helper, player);
		helper.runAfterDelay(40, () -> {
			helper.assertTrue(hook.isRemoved(), "an unenchanted rod's line should burn up in lava");
			if (SoulfireHook.mobsLoaded()) {
				pool(helper, SoulfireLava.BLOCK);
				player.setItemInHand(InteractionHand.MAIN_HAND, rodFor(helper, Blocks.LAVA.defaultBlockState().getFluidState()));
				FishingHook soul = cast(helper, player);
				helper.runAfterDelay(40, () -> {
					helper.assertTrue(soul.isRemoved(), "Fire Fishing alone shouldn't fish Soulfire Lava; it needs Soulguard");
					helper.getLevel().getServer().getPlayerList().remove(player);
					helper.succeed();
				});
			} else {
				helper.getLevel().getServer().getPlayerList().remove(player);
				helper.succeed();
			}
		});
	}

	/** Fire Fishing is treasure, from piglins and Nether chests; with Reworked Mobs, Soulguard goes on a rod too (from a book). */
	@GameTest
	public void lavaEnchantmentsFitRods(GameTestHelper helper) {
		var enchantments = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
		var fire = enchantments.getOrThrow(LavaFishing.FIRE_FISHING);
		ItemStack rod = new ItemStack(Items.FISHING_ROD);
		helper.assertTrue(fire.value().canEnchant(rod), "Fire Fishing should go on a rod");
		helper.assertTrue(fire.is(EnchantmentTags.TREASURE) && !fire.is(EnchantmentTags.IN_ENCHANTING_TABLE) && !fire.is(EnchantmentTags.TRADEABLE)
				&& !fire.is(EnchantmentTags.ON_RANDOM_LOOT), "Fire Fishing should be treasure only");
		var tables = helper.getLevel().getServer().reloadableRegistries();
		var piglin = EntityTypes.PIGLIN.create(helper.getLevel(), EntitySpawnReason.LOAD);
		LootParams barter = new LootParams.Builder(helper.getLevel()).withParameter(LootContextParams.THIS_ENTITY, piglin)
				.create(LootContextParamSets.PIGLIN_BARTER);
		LootParams chest = new LootParams.Builder(helper.getLevel()).withParameter(LootContextParams.ORIGIN, helper.absoluteVec(Vec3.ZERO))
				.create(LootContextParamSets.CHEST);
		boolean barterBook = false, barterRod = false, chestBook = false;
		for (int i = 0; i < 3000; i++) {
			for (ItemStack st : tables.getLootTable(BuiltInLootTables.PIGLIN_BARTERING).getRandomItems(barter)) {
				barterBook |= st.is(Items.ENCHANTED_BOOK) && st.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY).getLevel(fire) > 0;
				barterRod |= st.is(Items.FISHING_ROD) && EnchantmentHelper.getItemEnchantmentLevel(fire, st) > 0;
			}
		}
		for (int i = 0; i < 300; i++) {
			for (ItemStack st : tables.getLootTable(BuiltInLootTables.NETHER_BRIDGE).getRandomItems(chest)) {
				chestBook |= st.is(Items.ENCHANTED_BOOK) && st.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY).getLevel(fire) > 0;
			}
		}
		helper.assertTrue(barterBook && barterRod && chestBook, "Fire Fishing: barter book " + barterBook + ", barter rod " + barterRod + ", fortress chest book " + chestBook);
		if (SoulfireHook.mobsLoaded()) {
			var soulguard = enchantments.getOrThrow(LavaFishing.SOULGUARD);
			helper.assertTrue(soulguard.value().canEnchant(rod), "Soulguard should go on a rod");
			helper.assertTrue(!soulguard.value().isPrimaryItem(rod), "Soulguard on rods is anvil-only (it's treasure anyway)");
		}
		helper.succeed();
	}

	/** A fishing rod with the enchantment this lava needs (Fire Fishing, or Soulguard for Soulfire Lava with Reworked Mobs). */
	static ItemStack rodFor(GameTestHelper helper, FluidState lava) {
		ItemStack rod = new ItemStack(Items.FISHING_ROD);
		rod.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(LavaFishing.needs(lava)), 1);
		return rod;
	}

	private static void pool(GameTestHelper helper, Block lava) {
		for (int x = 0; x <= 6; x++) {
			for (int z = 0; z <= 6; z++) {
				helper.setBlock(new BlockPos(x, 1, z), Blocks.AIR);
				helper.setBlock(new BlockPos(x, SURFACE, z), Blocks.AIR);
			}
		}
		for (int x = 0; x <= 6; x++) {
			for (int z = 0; z <= 6; z++) {
				helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
				helper.setBlock(new BlockPos(x, 1, z), lava);
				helper.setBlock(new BlockPos(x, SURFACE, z), lava);
			}
		}
		for (int i = 0; i <= 7; i++) {
			for (int y = 1; y <= SURFACE; y++) {
				helper.setBlock(new BlockPos(7, y, i), Blocks.STONE);
				helper.setBlock(new BlockPos(i, y, 7), Blocks.STONE);
			}
		}
	}

	private static ServerPlayer angler(GameTestHelper helper, ItemStack rod) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		Vec3 stand = helper.absoluteVec(new Vec3(3.5, SURFACE + 1.0, 7.5));
		player.snapTo(stand.x, stand.y, stand.z, 180.0F, 30.0F);
		player.setItemInHand(InteractionHand.MAIN_HAND, rod);
		return player;
	}

	private static FishingHook cast(GameTestHelper helper, ServerPlayer player) {
		FishingHook hook = new FishingHook(player, helper.getLevel(), 0, 450);
		Vec3 start = helper.absoluteVec(Vec3.atBottomCenterOf(CENTER).add(0.0, 1.2, 0.0));
		hook.snapTo(start.x, start.y, start.z, 0.0F, 0.0F);
		hook.setDeltaMovement(Vec3.ZERO);
		helper.getLevel().addFreshEntity(hook);
		return hook;
	}

	static void fish(GameTestHelper helper, Block lava, Set<Item> allowed) {
		pool(helper, lava);
		ItemStack rod = rodFor(helper, lava.defaultBlockState().getFluidState());
		ServerPlayer player = angler(helper, rod);
		FishingHook hook = cast(helper, player);
		List<ItemEntity> caught = new ArrayList<>();
		long[] caughtAt = {-1};
		helper.onEachTick(() -> {
			if (caughtAt[0] < 0 && nibble(hook) > 0) {
				int surfaceBlock = helper.absolutePos(CENTER).getY();
				helper.assertTrue(hook.getY() > surfaceBlock && hook.getY() < surfaceBlock + 1.3,
						"the hook isn't floating in the surface block (a bite dips it): y " + hook.getY() + ", surface block " + surfaceBlock);
				helper.assertTrue(hook.isOpenWaterFishing(), "a 7x7, 2-deep pool should count as open lava");
				hook.retrieve(rod);
				int orbs = helper.getLevel().getEntitiesOfClass(ExperienceOrb.class, player.getBoundingBox().inflate(2.0)).size();
				int expected = lava == SoulfireLava.BLOCK ? WorldTweaksTuning.SOULFIRE_LAVA_CATCH_XP_MULTIPLIER : 1;
				helper.assertTrue(orbs == expected, "a catch here should give " + expected + " experience orbs, gave " + orbs);
				AABB around = AABB.ofSize(hook.position(), 3.0, 3.0, 3.0);
				caught.addAll(helper.getLevel().getEntitiesOfClass(ItemEntity.class, around));
				helper.assertTrue(!caught.isEmpty(), "nothing was caught");
				for (ItemEntity item : caught) {
					helper.assertTrue(allowed.contains(item.getItem().getItem()),
							"caught " + BuiltInRegistries.ITEM.getKey(item.getItem().getItem()) + ", not from this lava's table");
				}
				caughtAt[0] = helper.getTick();
			}
			if (caughtAt[0] >= 0 && helper.getTick() >= caughtAt[0] + 40) {
				for (ItemEntity item : caught) {
					helper.assertTrue(item.getRemovalReason() != Entity.RemovalReason.KILLED, "the catch burned in the lava: " + item.getItem());
					helper.assertTrue(!item.isAlive() || !item.isInLava(), "the catch fell back into the lava: " + item.getItem() + " at " + item.position());
				}
				helper.getLevel().getServer().getPlayerList().remove(player);
				helper.succeed();
			}
		});
	}

	private static int nibble(FishingHook hook) {
		try {
			Field field = FishingHook.class.getDeclaredField("nibble");
			field.setAccessible(true);
			return field.getInt(hook);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}
}
