// dte:C4
package io.github.bubba8587.bubbas_infused_gems.test;

import static io.github.bubba8587.bubbas_infused_gems.test.GemKit.check;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import io.github.bubba8587.bubbas_infused_gems.balance.Balance;
import io.github.bubba8587.bubbas_infused_gems.gem.Gem;
import io.github.bubba8587.bubbas_infused_gems.loot.GemLoot;
import io.github.bubba8587.bubbas_infused_gems.registry.ModComponents;
import io.github.bubba8587.bubbas_infused_gems.station.Sockets;
import io.github.bubba8587.bubbas_infused_gems.test.mixin.MobEquipmentInvoker;
import io.github.bubba8587.shared.test.LootLook;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.util.context.ContextKey;
import net.minecraft.util.context.ContextKeySet;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.monster.skeleton.Skeleton;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;

/** Gems as loot: vanilla tables keep their loot and get one extra roll of gems or gemmed. */
public class LootGameTest {
	private static LootTable table(GameTestHelper helper, String id) {
		return helper.getLevel().getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, Identifier.parse(id)));
	}

	/** Loot params for a table's own context type, from a few stand-ins. */
	private static LootParams params(GameTestHelper helper, LootTable table, Entity self, ServerPlayer killer) {
		ContextKeySet set = table.getParamSet();
		LootParams.Builder b = new LootParams.Builder(helper.getLevel());
		for (ContextKey<?> key : set.allowed()) {
			boolean required = set.required().contains(key);
			if (key == LootContextParams.ORIGIN) {
				b.withParameter(LootContextParams.ORIGIN, net.minecraft.world.phys.Vec3.atCenterOf(helper.absolutePos(new BlockPos(1, 1, 1))));
			} else if (key == LootContextParams.THIS_ENTITY && self != null) {
				b.withParameter(LootContextParams.THIS_ENTITY, self);
			} else if (key == LootContextParams.TOOL) {
				b.withParameter(LootContextParams.TOOL, new ItemStack(Items.FISHING_ROD));
			} else if (key == LootContextParams.DAMAGE_SOURCE) {
				b.withParameter(LootContextParams.DAMAGE_SOURCE, killer != null ? helper.getLevel().damageSources().playerAttack(killer)
						: helper.getLevel().damageSources().generic());
			} else if (key == LootContextParams.LAST_DAMAGE_PLAYER && killer != null) {
				b.withParameter(LootContextParams.LAST_DAMAGE_PLAYER, killer);
			} else if (key == LootContextParams.ATTACKING_ENTITY && killer != null) {
				b.withParameter(LootContextParams.ATTACKING_ENTITY, killer);
			} else if (required) {
				throw new IllegalStateException("test can't fill " + key);
			}
		}
		return b.create(set);
	}

	private static List<ItemStack> roll(GameTestHelper helper, String id, int times, Entity self, ServerPlayer killer) {
		LootTable t = table(helper, id);
		LootParams p = params(helper, t, self, killer);
		List<ItemStack> out = new ArrayList<>();
		for (int seed = 1; seed <= times; seed++) {
			out.addAll(t.getRandomItems(p, (long) seed * 7919L));
		}
		return out;
	}

	/** Every gem in these items: loose gems and gems in gear. */
	private static List<Gem> gems(List<ItemStack> items) {
		List<Gem> out = new ArrayList<>();
		for (ItemStack s : items) {
			Gem g = s.get(ModComponents.GEM);
			if (g != null) {
				out.add(g);
			}
			out.addAll(Sockets.list(s));
		}
		return out;
	}

	private static Set<String> keys(List<Gem> gems) {
		Set<String> out = new HashSet<>();
		gems.forEach(g -> out.add(g.key()));
		return out;
	}

	private static Entity standIn(GameTestHelper helper, String table) {
		if (table.contains("elder_guardian")) {
			return EntityTypes.ELDER_GUARDIAN.create(helper.getLevel(), EntitySpawnReason.COMMAND);
		}
		if (table.contains("hero_of_the_village")) {
			return EntityTypes.VILLAGER.create(helper.getLevel(), EntitySpawnReason.COMMAND);
		}
		return null;
	}

	/** Core smoke test: every place in the model holds gem entries in its loaded vanilla table, and the table keeps its own loot. */
	// Core test: registered by InfusedGemsCoreGameTest
	public void listedTablesKeepTheirLootAndHoldGems(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		int places = Balance.get().raw.getAsJsonObject("loot_inject").size();
		check(helper, GemLoot.injected().size() == places && places >= 40, "listed tables " + GemLoot.injected().size() + " of " + places);
		for (Map.Entry<Identifier, ResourceKey<LootTable>> place : GemLoot.injected().entrySet()) {
			String id = place.getKey().toString();
			var gemEntries = LootLook.matching(helper.getLevel(), ResourceKey.create(Registries.LOOT_TABLE, place.getKey()),
					e -> e.item().startsWith("bubbas_infused_gems:") || e.json().toString().contains("\"bubbas_infused_gems:"));
			check(helper, !gemEntries.isEmpty(), id + ": no gem entries");
			LootTable t = table(helper, id);
			LootParams p = params(helper, t, standIn(helper, id), player);
			int vanillaItems = 0;
			for (int seed = 1; seed <= 8; seed++) {
				vanillaItems += (int) t.getRandomItems(p, (long) seed * 7919L).stream().filter(st -> !st.has(ModComponents.GEM) && !st.has(ModComponents.SOCKETED_GEMS)).count();
			}
			check(helper, vanillaItems > 0 || id.contains("elder_guardian"), id + ": vanilla loot gone");
		}
		GemKit.remove(helper, player);
		helper.succeed();
	}

	/** Every listed place's gem pool carries the model's chance. */
	@GameTest(maxTicks = 20)
	public void everyListedTableHoldsGemsAtItsChance(GameTestHelper helper) {
		Map<String, Double> chance = new HashMap<>();
		for (JsonElement e : placeList()) {
			chance.put(e.getAsJsonObject().get("table").getAsString(), e.getAsJsonObject().get("chance").getAsDouble());
		}
		for (Map.Entry<Identifier, ResourceKey<LootTable>> place : GemLoot.injected().entrySet()) {
			JsonObject inject = LootLook.json(helper.getLevel(), place.getValue());
			check(helper, inject != null, place.getValue().identifier() + " not loaded");
			float c = 1.0F;
			for (JsonElement pool : inject.getAsJsonArray("pools")) {
				c *= LootLook.chanceOf(pool.getAsJsonObject().get("condition"));
			}
			double want = chance.get(place.getKey().getPath());
			check(helper, Math.abs(c - want) < 1.0E-4, place.getKey() + ": gem pool chance " + c + ", model " + want);
		}
		helper.succeed();
	}

	private static Iterable<JsonElement> placeList() {
		List<JsonElement> out = new ArrayList<>();
		JsonObject inject = Balance.get().raw.getAsJsonObject("loot_inject");
		JsonObject chances = Balance.get().raw.getAsJsonObject("loot_chance");
		for (String k : inject.keySet()) {
			JsonObject o = new JsonObject();
			o.addProperty("table", Identifier.parse(k).getPath());
			o.addProperty("chance", chances.get(k).getAsDouble());
			out.add(o);
		}
		return out;
	}

	/** Each level's gems: within its Infusion and tier lists, no found-only gems, a better best gem than the level below. */
	@GameTest(maxTicks = 200)
	public void levelTablesMakeWeakRareGems(GameTestHelper helper) {
		Balance b = Balance.get();
		JsonObject loot = b.raw.getAsJsonObject("loot");
		int previousBest = 0;
		for (String level : loot.keySet()) {
			List<ItemStack> items = roll(helper, "bubbas_infused_gems:gems/" + level, 600, null, null);
			List<Gem> gems = gems(items);
			check(helper, items.size() == 600, level + ": " + items.size() + " items from 600 rolls");
			for (ItemStack s : items) {
				if (s.has(ModComponents.SOCKETED_GEMS)) {
					check(helper, Sockets.list(s).size() >= 1 && Sockets.list(s).size() <= Sockets.slots(s), level + ": gear with " + Sockets.list(s).size() + " gems");
				}
			}
			Set<Integer> infusions = new HashSet<>();
			loot.getAsJsonObject(level).getAsJsonArray("bases").forEach(x -> b.infusions.stream()
					.filter(i -> i.base().equals(x.getAsString())).forEach(i -> infusions.add(i.level())));
			Set<Integer> tiers = new HashSet<>();
			loot.getAsJsonObject(level).getAsJsonArray("tiers").forEach(x -> tiers.add(x.getAsInt()));
			int best = 0;
			boolean perfectLevel = level.equals("ominous");
			for (Gem g : gems) {
				check(helper, !"found".equals(b.effect(g.key()).source()), level + ": found-only " + g.key() + " in the general pool");
				check(helper, infusions.contains(g.infusion()) && (g.infusion() < 6 || perfectLevel), level + ": Infusion " + g.infusion());
				if (g.infusion() == 6) {
					check(helper, g.tier() == 3 && g.main() >= 0.999F, level + ": an Infusion VI gem that isn't perfect: " + g);
				} else {
					check(helper, tiers.contains(g.tier()), level + ": tier " + g.tier());
					check(helper, g.main() < 1.0F, level + ": a perfect gem below Infusion VI");
				}
				best = Math.max(best, Math.round(g.main() * 100));
			}
			check(helper, keys(gems).size() >= 20, level + ": only " + keys(gems).size() + " gem effects");
			check(helper, best > previousBest, level + ": best gem " + best + "% not above the level below (" + previousBest + "%)");
			previousBest = best;
		}
		List<Gem> perfect = gems(roll(helper, "bubbas_infused_gems:gems/ominous", 1000, null, null)).stream().filter(g -> g.infusion() == 6).toList();
		check(helper, perfect.stream().anyMatch(g -> !"found".equals(b.effect(g.key()).source()) && g.drawback().isPresent()), "no perfect craftable gem with a drawback");
		// Fixed seed, same loot
		LootTable t = table(helper, "bubbas_infused_gems:gems/common");
		LootParams p = params(helper, t, null, null);
		check(helper, ItemStack.matches(t.getRandomItems(p, 42L).getFirst(), t.getRandomItems(p, 42L).getFirst()), "same seed, different loot");
		helper.succeed();
	}

	/** Found-only gems come from their places. */
	@GameTest(maxTicks = 400)
	public void foundOnlyGemsHaveSources(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		Set<String> ominous = keys(gems(roll(helper, "minecraft:chests/trial_chambers/reward_ominous", 1500, null, player)));
		for (String k : List.of("haste", "luck", "health_boost", "hero_of_the_village", "mining_fatigue", "resistance")) {
			check(helper, ominous.contains(k), "ominous vaults never gave " + k);
		}
		// Only ominous vaults reach a perfect found-only gem
		List<Gem> ancient = gems(roll(helper, "minecraft:chests/ancient_city", 800, null, player));
		check(helper, keys(ancient).contains("haste") && keys(ancient).contains("health_boost"), "ancient city found-only gems: " + keys(ancient));
		check(helper, ancient.stream().noneMatch(g -> g.main() >= 1.0F), "a perfect gem from an ancient city");
		check(helper, keys(gems(roll(helper, "minecraft:chests/abandoned_mineshaft", 1500, null, player))).contains("haste"), "no Haste from mineshafts");
		check(helper, keys(gems(roll(helper, "minecraft:gameplay/fishing/treasure", 1500, null, player))).contains("luck"), "no Luck from fishing treasure");
		check(helper, keys(gems(roll(helper, "minecraft:chests/woodland_mansion", 800, null, player))).contains("resistance"), "no Resistance from mansions");
		Entity villager = standIn(helper, "hero_of_the_village");
		check(helper, keys(gems(roll(helper, "minecraft:gameplay/hero_of_the_village/farmer_gift", 1500, villager, player))).contains("hero_of_the_village"),
				"no Hero of the Village from hero gifts");
		Entity elder = standIn(helper, "elder_guardian");
		List<Gem> byPlayer = gems(roll(helper, "minecraft:entities/elder_guardian", 300, elder, player));
		check(helper, !byPlayer.isEmpty() && keys(byPlayer).equals(Set.of("mining_fatigue")), "elder guardian gems: " + keys(byPlayer));
		check(helper, gems(roll(helper, "minecraft:entities/elder_guardian", 300, elder, null)).isEmpty(), "elder guardian gave a gem without a player kill");
		GemKit.remove(helper, player);
		helper.succeed();
	}

	/** An armor slot or a hand slot. */
	private static boolean gearSlot(EquipmentSlot slot, String gearKind) {
		return gearKind.equals("armor") ? slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR : slot.getType() == EquipmentSlot.Type.HAND;
	}

	private static int gemmedPieces(Mob mob, String gearKind) {
		int n = 0;
		for (EquipmentSlot slot : EquipmentSlot.values()) {
			if (gearSlot(slot, gearKind) && Sockets.hasGems(mob.getItemBySlot(slot))) {
				n++;
			}
		}
		return n;
	}

	private static int pieces(Mob mob, String gearKind) {
		int n = 0;
		for (EquipmentSlot slot : EquipmentSlot.values()) {
			if (gearSlot(slot, gearKind) && Sockets.slots(mob.getItemBySlot(slot)) > 0) {
				n++;
			}
		}
		return n;
	}

	/** Spawn gear sometimes gets gems; piglins' stay at the rare level; trial chamber gear keeps its trims. */
	@GameTest(maxTicks = 300)
	public void spawnGearSometimesHasGems(GameTestHelper helper) {
		DifficultyInstance hard = new DifficultyInstance(Difficulty.HARD, 3_600_000L, 3_600_000L, 1.0F);
		// No drowned: Reworked Mobs' drowned spawn without a trident (specs/drowned/mind.md), so their weapon roll never runs.
		for (String key : List.of("zombie/armor", "piglin/armor", "skeleton/weapon", "piglin/weapon", "vindicator/weapon")) {
			String who = key.split("/")[0];
			String gearKind = key.split("/")[1];
			Mob mob = switch (who) {
				case "zombie" -> helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, new BlockPos(1, 1, 1));
				case "skeleton" -> helper.spawnWithNoFreeWill(EntityTypes.SKELETON, new BlockPos(1, 1, 1));
				case "vindicator" -> helper.spawnWithNoFreeWill(EntityTypes.VINDICATOR, new BlockPos(1, 1, 1));
				default -> helper.spawnWithNoFreeWill(EntityTypes.PIGLIN, new BlockPos(2, 1, 1));
			};
			int total = 0;
			int gemmed = 0;
			for (int i = 0; i < 60000 && gemmed < 3; i++) {
				for (EquipmentSlot slot : EquipmentSlot.values()) {
					mob.setItemSlot(slot, ItemStack.EMPTY);
				}
				if (who.equals("piglin")) {
					mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(i % 2 == 0 ? Items.GOLDEN_SWORD : Items.CROSSBOW));
				}
				((MobEquipmentInvoker) mob).bubbas$populate(RandomSource.create(i), hard);
				total += pieces(mob, gearKind);
				gemmed += gemmedPieces(mob, gearKind);
				if (who.equals("piglin")) {
					for (EquipmentSlot slot : EquipmentSlot.values()) {
						for (Gem g : Sockets.list(mob.getItemBySlot(slot))) {
							check(helper, g.infusion() <= 3, "piglin gem above the rare level: Infusion " + g.infusion());
						}
					}
				}
			}
			check(helper, gemmed > 0, key + ": no gemmed piece of " + total);
			mob.discard();
		}
		// Ominous trial spawner mobs
		Zombie wearer = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, new BlockPos(3, 1, 1));
		List<ItemStack> trial = new ArrayList<>(roll(helper, "minecraft:equipment/trial_chamber_melee", 500, wearer, null));
		trial.addAll(roll(helper, "minecraft:equipment/trial_chamber_ranged", 500, wearer, null));
		for (boolean weapon : new boolean[] {false, true}) {
			List<ItemStack> part = trial.stream().filter(s -> s.is(Sockets.WEAPONS) == weapon && Sockets.slots(s) > 0).toList();
			long gemmedTrial = part.stream().filter(Sockets::hasGems).count();
			check(helper, gemmedTrial > 0 && gemmedTrial < part.size(),
					"trial chamber " + (weapon ? "weapons" : "armor") + ": " + gemmedTrial + " gemmed of " + part.size());
		}
		check(helper, trial.stream().filter(s -> !s.has(ModComponents.SOCKETED_GEMS)).anyMatch(s -> s.has(net.minecraft.core.component.DataComponents.TRIM)),
				"trial chamber armor lost its vanilla trims");
		helper.succeed();
	}

	/**
	 * A mob equipped during world generation (a mansion's vindicators, a bastion's piglins) is equipped on a worker thread: its
	 * gems wait until it loads into the world on the server thread, so the hard-area structure check never loads chunks off it.
	 */
	@GameTest(maxTicks = 100)
	public void worldGenSpawnGearWaitsForTheServerThread(GameTestHelper helper) throws InterruptedException {
		var level = helper.getLevel();
		check(helper, level.getServer().reloadableRegistries().lookup().lookup(Registries.ITEM_MODIFIER)
				.flatMap(r -> r.get(ResourceKey.create(Registries.ITEM_MODIFIER, Identifier.parse("bubbas_infused_gems:mob_gear")))).isPresent(),
				"the mob gear modifier did not load");
		var hardAreas = level.registryAccess().lookupOrThrow(Registries.STRUCTURE)
				.get(net.minecraft.tags.TagKey.create(Registries.STRUCTURE, Identifier.parse("bubbas_infused_gems:gem_hard_areas")));
		check(helper, hardAreas.isPresent() && hardAreas.get().size() >= 8 && hardAreas.get().stream().anyMatch(h -> h.is(Identifier.parse("minecraft:ancient_city"))), "the hard-area structure tag did not load: " + hardAreas);
		Zombie zombie = EntityTypes.ZOMBIE.create(level, EntitySpawnReason.STRUCTURE);
		BlockPos at = helper.absolutePos(new BlockPos(1, 1, 1));
		zombie.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
		zombie.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
		Thread worker = new Thread(() -> GemLoot.gemSpawnGear(zombie), "gem test world-gen worker");
		worker.start();
		worker.join(3000);
		check(helper, !worker.isAlive(), "equipping on a world-gen thread waited on the server thread");
		check(helper, zombie.hasAttached(io.github.bubba8587.bubbas_infused_gems.registry.ModAttachments.PENDING_SPAWN_GEMS),
				"a mob equipped during world generation was not marked to roll its gems later");
		level.addFreshEntity(zombie);
		check(helper, !zombie.hasAttached(io.github.bubba8587.bubbas_infused_gems.registry.ModAttachments.PENDING_SPAWN_GEMS),
				"the mob loaded into the world without rolling its gems");
		zombie.discard();
		helper.succeed();
	}

	/** A mob in gemmed armor gets the gems' effects. */
	@GameTest(maxTicks = 200)
	public void mobsInGemmedArmorGetTheirEffects(GameTestHelper helper) {
		Zombie zombie = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, new BlockPos(1, 1, 1));
		double baseSpeed = zombie.getAttributeValue(Attributes.MOVEMENT_SPEED);
		zombie.setItemSlot(EquipmentSlot.CHEST, GemKit.socketed(Items.IRON_CHESTPLATE, GemKit.gem("speed", 0.6), GemKit.gem("glowing", 0.4)));
		Piglin piglin = helper.spawnWithNoFreeWill(EntityTypes.PIGLIN, new BlockPos(3, 1, 1));
		piglin.setImmuneToZombification(true);
		piglin.setItemSlot(EquipmentSlot.HEAD, GemKit.socketed(Items.GOLDEN_HELMET, GemKit.gem("regeneration", 0.8)));
		Skeleton skeleton = helper.spawnWithNoFreeWill(EntityTypes.SKELETON, new BlockPos(1, 1, 3));
		skeleton.setItemSlot(EquipmentSlot.HEAD, GemKit.socketed(Items.IRON_HELMET, GemKit.gem("regeneration", 0.8)));
		helper.runAfterDelay(2, () -> {
			piglin.setHealth(8.0F);
			skeleton.setHealth(8.0F);
		});
		helper.succeedWhen(() -> {
			check(helper, zombie.getAttributeValue(Attributes.MOVEMENT_SPEED) > baseSpeed * 1.01, "zombie not faster: " + zombie.getAttributeValue(Attributes.MOVEMENT_SPEED));
			check(helper, zombie.hasEffect(MobEffects.GLOWING), "zombie not glowing");
			check(helper, piglin.getHealth() > 8.2F, "piglin not regenerating: " + piglin.getHealth());
			check(helper, skeleton.getHealth() <= 8.0F, "undead skeleton regenerated: " + skeleton.getHealth());
			check(helper, helper.getTick() > 60, "waiting");
		});
	}

	/** Vanilla throws away mob gear that would drop with no durability left; its gems still drop. */
	@GameTest
	public void wornOutMobArmorDropsItsGems(GameTestHelper helper) {
		Zombie zombie = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, new BlockPos(1, 1, 1));
		ItemStack helmet = GemKit.socketed(Items.IRON_HELMET, GemKit.gem("speed", 0.3));
		helmet.setDamageValue(helmet.getMaxDamage());
		check(helper, zombie.spawnAtLocation(helper.getLevel(), helmet) == null, "vanilla drops worn-out gear now: this rule can go");
		List<ItemEntity> gems = helper.getLevel().getEntitiesOfClass(ItemEntity.class, zombie.getBoundingBox().inflate(3),
				e -> e.getItem().is(io.github.bubba8587.bubbas_infused_gems.registry.ModItems.GEM));
		check(helper, gems.size() == 1, "gems dropped: " + gems.size());
		gems.forEach(ItemEntity::discard);
		zombie.discard();
		helper.succeed();
	}

	/** Gemmed mob armor drops with vanilla's drop chance and keeps its gems (worn out, 3 % of the time, only the gem drops). */
	@GameTest(maxTicks = 100)
	public void droppedMobArmorKeepsItsGems(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		Zombie zombie = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, new BlockPos(1, 1, 1));
		zombie.setItemSlot(EquipmentSlot.HEAD, GemKit.socketed(Items.IRON_HELMET, GemKit.gem("speed", 0.3)));
		zombie.setDropChance(EquipmentSlot.HEAD, 1.0F);
		zombie.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(player), 1000.0F);
		helper.runAfterDelay(2, () -> {
			AABB box = new AABB(helper.absolutePos(new BlockPos(1, 1, 1))).inflate(3);
			List<ItemEntity> drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, box, e -> e.getItem().is(Items.IRON_HELMET));
			if (drops.isEmpty()) {
				check(helper, !helper.getLevel().getEntitiesOfClass(ItemEntity.class, box,
						e -> e.getItem().is(io.github.bubba8587.bubbas_infused_gems.registry.ModItems.GEM)).isEmpty(), "neither the helmet nor its gem dropped");
				GemKit.remove(helper, player);
				helper.succeed();
				return;
			}
			check(helper, drops.size() == 1 && Sockets.list(drops.getFirst().getItem()).size() == 1
					&& Sockets.list(drops.getFirst().getItem()).getFirst().key().equals("speed"), "helmet dropped without its gem: " + drops);
			GemKit.remove(helper, player);
			helper.succeed();
		});
	}
}
