// dte:C6,B17,B22
package io.github.bubba8587.bubbas_totems_artifacts.test;

import java.util.List;

import io.github.bubba8587.bubbas_reworked_mobs.undead.UndeadCombat;
import io.github.bubba8587.bubbas_totems_artifacts.mixin.LivingEntityAccessor;
import io.github.bubba8587.bubbas_totems_artifacts.registry.ModItems;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.EchoEntity;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.EchoSpawner;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.EchoStrike;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.EchoTuning;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

/** The Echo Sword and Echoes' damage rules (specs/totems-artifacts/echoes.md, "The Echo Sword"). */
public class EchoSwordGameTest {
	private static final float DIAMOND_SWORD = 7.0F;
	private static final float EPS = 0.01F;

	/** A full-swing survival player at {@code rel}, facing +x, holding {@code weapon} with its attack modifiers on (a test player doesn't tick its equipment). */
	private static ServerPlayer fighter(GameTestHelper helper, BlockPos rel, ItemStack weapon) {
		ServerPlayer player = TestSupport.survivalPlayer(helper, true);
		Vec3 at = Vec3.atBottomCenterOf(helper.absolutePos(rel));
		player.snapTo(at.x, at.y, at.z, -90.0F, 0.0F);
		player.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000.0);
		player.setHealth(1000.0F);
		hold(player, weapon);
		return player;
	}

	private static void hold(ServerPlayer player, ItemStack weapon) {
		player.getMainHandItem().forEachModifier(EquipmentSlot.MAINHAND, (attribute, modifier) -> player.getAttribute(attribute).removeModifier(modifier));
		player.setItemInHand(InteractionHand.MAIN_HAND, weapon);
		weapon.forEachModifier(EquipmentSlot.MAINHAND, (attribute, modifier) -> player.getAttribute(attribute).addOrUpdateTransientModifier(modifier));
	}

	private static ItemStack echoSword() {
		return new ItemStack(ModItems.ECHO_SWORD);
	}

	/** An Echo of {@code carrier} at {@code rel} that fights rather than vanishing when hit (the Finality Echo's way outside The Beginning). */
	private static EchoEntity fightingEcho(GameTestHelper helper, ServerPlayer carrier, BlockPos rel) {
		EchoEntity echo = EchoSpawner.spawnAt(helper.getLevel(), helper.absolutePos(rel), carrier);
		helper.assertTrue(echo != null, "no Echo spawned");
		echo.waitAt(carrier.position());
		return echo;
	}

	private static float lastHurt(LivingEntity entity) {
		return ((LivingEntityAccessor) entity).bta$lastHurt();
	}

	/** Template + diamond sword + echo shard makes the Echo Sword (enchantments kept); 7 diamonds, a template and a shard make two templates. */
	@GameTest(maxTicks = 5)
	public void smithingMakesTheEchoSword(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ItemStack diamond = new ItemStack(Items.DIAMOND_SWORD);
		diamond.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SHARPNESS), 3);
		SmithingRecipeInput input = new SmithingRecipeInput(new ItemStack(ModItems.ECHO_UPGRADE_SMITHING_TEMPLATE), diamond, new ItemStack(Items.ECHO_SHARD));
		var recipe = level.recipeAccess().getRecipeFor(RecipeType.SMITHING, input, level).orElse(null);
		helper.assertTrue(recipe != null, "no smithing recipe for template + diamond sword + echo shard");
		ItemStack result = recipe.value().assemble(input);
		helper.assertTrue(result.is(ModItems.ECHO_SWORD), "smithing should make the Echo Sword, made " + result);
		helper.assertTrue(result.isEnchanted(), "the diamond sword's enchantments carry over");
		SmithingRecipeInput noTemplate = new SmithingRecipeInput(ItemStack.EMPTY, new ItemStack(Items.DIAMOND_SWORD), new ItemStack(Items.ECHO_SHARD));
		helper.assertTrue(level.recipeAccess().getRecipeFor(RecipeType.SMITHING, noTemplate, level).isEmpty(), "no template, no upgrade");

		ItemStack d = new ItemStack(Items.DIAMOND);
		CraftingInput grid = CraftingInput.of(3, 3, List.of(d, new ItemStack(ModItems.ECHO_UPGRADE_SMITHING_TEMPLATE), d,
				d, new ItemStack(Items.ECHO_SHARD), d, d, d, d));
		var copy = level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, grid, level).orElse(null);
		helper.assertTrue(copy != null, "no duplication recipe");
		ItemStack copies = copy.value().assemble(grid);
		helper.assertTrue(copies.is(ModItems.ECHO_UPGRADE_SMITHING_TEMPLATE) && copies.getCount() == 2, "duplication makes 2 templates, made " + copies);
		ItemStack echoSword = echoSword();
		helper.assertTrue(echoSword.is(net.minecraft.tags.ItemTags.SWORDS), "Echo Sword must be in #minecraft:swords");
		helper.assertTrue(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SHARPNESS).value().canEnchant(echoSword),
				"Echo Sword can take Sharpness");
		helper.assertTrue(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SMITE).value().canEnchant(echoSword),
				"Echo Sword can take Smite");
		helper.assertTrue(echoSword.isValidRepairItem(new ItemStack(Items.ECHO_SHARD)), "Echo Sword repairs with Echo Shard");
		helper.assertFalse(echoSword.isValidRepairItem(new ItemStack(Items.DIAMOND)), "Echo Sword repairs with Echo Shard, not diamond");
		helper.succeed();
	}

	/**
	 * A hit on an armoured target echoes {@link EchoTuning#STRIKE_DELAY_TICKS} later: a third of the hit, through armour, as
	 * our damage type, pulling it toward the attacker; the echo doesn't echo, and the next swing still lands in full.
	 */
	public void echoStrikeFollowsThroughArmourAndPulls(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer player = fighter(helper, new BlockPos(4, 1, 8), echoSword());
		Mob target = helper.spawnWithNoFreeWill(EntityTypes.VINDICATOR, new BlockPos(6, 1, 8));
		for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
			target.setItemSlot(slot, new ItemStack(switch (slot) {
				case HEAD -> Items.DIAMOND_HELMET;
				case CHEST -> Items.DIAMOND_CHESTPLATE;
				case LEGS -> Items.DIAMOND_LEGGINGS;
				default -> Items.DIAMOND_BOOTS;
			}));
		}
		target.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200.0);
		target.setHealth(200.0F);
		helper.runAfterDelay(2, () -> {
			helper.assertTrue(target.getArmorValue() >= 20, "the target should wear full diamond, armour " + target.getArmorValue());
			float before = target.getHealth();
			player.attack(target);
			float hit = lastHurt(target);
			float firstDrop = before - target.getHealth();
			helper.assertTrue(Math.abs(hit - DIAMOND_SWORD) < EPS, "a full diamond-sword swing deals 7, dealt " + hit);
			float armoured = CombatRules.getDamageAfterAbsorb(target, hit / 3.0F, level.damageSources().playerAttack(player), target.getArmorValue(),
					(float) target.getAttributeValue(Attributes.ARMOR_TOUGHNESS));
			float[] health = {target.getHealth()};
			double[] gap = {0.0};
			helper.runAfterDelay(EchoTuning.STRIKE_DELAY_TICKS - 1, () -> {
				helper.assertTrue(Math.abs(target.getHealth() - health[0]) < EPS, "no echo before its beat");
				gap[0] = target.position().subtract(player.position()).horizontalDistance();
			});
			helper.runAfterDelay(EchoTuning.STRIKE_DELAY_TICKS + 1, () -> {
				float echo = health[0] - target.getHealth();
				helper.assertTrue(Math.abs(echo - hit / 3.0F) < EPS, "the echo should deal a third of " + hit + " (" + hit / 3.0F + "), dealt " + echo);
				helper.assertTrue(echo > armoured + 0.3F, "the echo ignores armour: " + echo + " against " + armoured + " through it");
				DamageSource last = target.getLastDamageSource();
				helper.assertTrue(last != null && last.is(EchoStrike.ECHO_STRIKE) && last.getEntity() == player, "the echo is ours, by the player: " + last);
				health[0] = target.getHealth();
			});
			helper.runAfterDelay(EchoTuning.STRIKE_DELAY_TICKS + 3, () -> {
				double now = target.position().subtract(player.position()).horizontalDistance();
				helper.assertTrue(now < gap[0] - 0.05, "the echo pulls toward the attacker: " + gap[0] + " -> " + now);
				float swingBefore = target.getHealth();
				player.attack(target);
				float drop = swingBefore - target.getHealth();
				helper.assertTrue(Math.abs(drop - firstDrop) < EPS, "the next swing lands in full (" + firstDrop + "), dealt " + drop);
				health[0] = target.getHealth();
			});
			// The second swing came inside the cooldown: no echo, and the sword shows the cooldown; nothing echoes an echo either
			helper.runAfterDelay(2 * EchoTuning.STRIKE_DELAY_TICKS + 8, () -> {
				float second = health[0] - target.getHealth();
				helper.assertTrue(Math.abs(second) < EPS, "a swing inside the cooldown echoed, dealt " + second);
				helper.assertTrue(player.getCooldowns().isOnCooldown(player.getMainHandItem()), "the sword doesn't show its echo cooldown");
				health[0] = target.getHealth();
			});
			helper.runAfterDelay(3 * EchoTuning.STRIKE_DELAY_TICKS + 20, () -> {
				helper.assertTrue(Math.abs(target.getHealth() - health[0]) < EPS, "an echo doesn't echo");
				target.discard();
				helper.succeed();
			});
		});
	}

	/** An Echo takes two thirds of a diamond sword's hit and triple of the Echo Sword's echo. */
	@GameTest(structure = TestSupport.FIELD, maxTicks = 60)
	public void echoesShrugOffSwordsButNotEchoes(GameTestHelper helper) {
		ServerPlayer player = fighter(helper, new BlockPos(4, 1, 8), new ItemStack(Items.DIAMOND_SWORD));
		EchoEntity plain = fightingEcho(helper, player, new BlockPos(6, 1, 5));
		EchoEntity echoed = fightingEcho(helper, player, new BlockPos(6, 1, 11));
		helper.runAfterDelay(2, () -> {
			float before = plain.getHealth();
			player.attack(plain);
			float took = before - plain.getHealth();
			float physical = DIAMOND_SWORD * EchoTuning.PHYSICAL_DAMAGE_TAKEN;
			helper.assertTrue(Math.abs(took - physical) < EPS, "a diamond sword's 7 should do " + physical + " to an Echo, did " + took);
			hold(player, echoSword());
			float start = echoed.getHealth();
			player.attack(echoed);
			float hit = start - echoed.getHealth();
			helper.assertTrue(Math.abs(hit - physical) < EPS, "the Echo Sword's own hit does " + physical + " to an Echo, did " + hit);
			float[] after = {echoed.getHealth()};
			helper.runAfterDelay(EchoTuning.STRIKE_DELAY_TICKS + 1, () -> {
				helper.assertTrue(!echoed.isHidden(), "a fighting Echo stays out");
				float echo = after[0] - echoed.getHealth();
				helper.assertTrue(Math.abs(echo - DIAMOND_SWORD) < EPS, "its echo (7/3) does triple to an Echo: 7, did " + echo);
				plain.discard();
				echoed.discard();
				helper.succeed();
			});
		});
	}

	/** Smite's purge still kills an Echo outright: its third-of-physical rule doesn't touch it. */
	@GameTest(structure = TestSupport.FIELD, maxTicks = 20)
	public void smiteKillsAnEchoOutright(GameTestHelper helper) {
		ItemStack smite = new ItemStack(Items.DIAMOND_SWORD);
		smite.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SMITE), 100);
		ServerPlayer player = fighter(helper, new BlockPos(4, 1, 8), smite);
		EchoEntity echo = fightingEcho(helper, player, new BlockPos(6, 1, 8));
		echo.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200.0);
		echo.setHealth(200.0F);
		helper.runAfterDelay(2, () -> {
			player.attack(echo);
			helper.assertTrue(echo.isDeadOrDying(), "Smite C (a certain purge) should kill an Echo, health " + echo.getHealth());
			DamageSource last = echo.getLastDamageSource();
			helper.assertTrue(last != null && UndeadCombat.isPurge(last), "killed by " + last);
			helper.succeed();
		});
	}

	/**
	 * The Finality Echo, slain by a player, puts the Echo Upgrade template in their inventory; with it full, the template
	 * lands at their feet and never despawns (an ordinary Echo never leaves one: slainEchoDropsShardsAndChargesTheTotem).
	 */
	@GameTest(structure = TestSupport.FIELD, maxTicks = 20)
	public void finalityEchoLeavesTheTemplate(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer player = fighter(helper, new BlockPos(4, 1, 8), echoSword());
		EchoEntity echo = fightingEcho(helper, player, new BlockPos(10, 1, 8));
		echo.hurtServer(level, level.damageSources().playerAttack(player), 10000.0F);
		helper.assertTrue(echo.isDeadOrDying(), "it should die");
		helper.assertTrue(player.getInventory().countItem(ModItems.ECHO_UPGRADE_SMITHING_TEMPLATE) == 1, "the template goes straight into the killer's inventory");
		ServerPlayer full = fighter(helper, new BlockPos(4, 1, 12), echoSword());
		for (int i = 0; i < full.getInventory().getContainerSize(); i++) {
			if (full.getInventory().getItem(i).isEmpty()) {
				full.getInventory().setItem(i, new ItemStack(Items.DIRT, 64));
			}
		}
		EchoEntity second = fightingEcho(helper, full, new BlockPos(10, 1, 12));
		second.hurtServer(level, level.damageSources().playerAttack(full), 10000.0F);
		helper.runAfterDelay(3, () -> {
			AABB box = new AABB(Vec3.atCenterOf(helper.absolutePos(new BlockPos(0, 0, 0))), Vec3.atCenterOf(helper.absolutePos(new BlockPos(23, 3, 15))));
			List<ItemEntity> templates = level.getEntitiesOfClass(ItemEntity.class, box, e -> e.getItem().is(ModItems.ECHO_UPGRADE_SMITHING_TEMPLATE));
			helper.assertTrue(templates.size() == 1, "a full inventory: one template on the ground, found " + templates.size());
			helper.assertTrue(templates.getFirst().distanceTo(full) < 3.0, "at the killer's feet, " + templates.getFirst().distanceTo(full) + " away");
			helper.assertTrue(templates.getFirst().getAge() == -32768, "it never despawns (vanilla's unlimited lifetime), age " + templates.getFirst().getAge());
			templates.forEach(ItemEntity::discard);
			helper.succeed();
		});
	}

	/** Reworked Mobs' slimes bounce plain weapons, but a plain Echo Sword hurts them and its echo follows. */
	@GameTest(structure = TestSupport.FIELD, maxTicks = 40)
	public void plainEchoSwordHurtsASlime(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer player = fighter(helper, new BlockPos(4, 1, 8), echoSword());
		net.minecraft.world.entity.monster.cubemob.Slime slime = helper.spawn(EntityTypes.SLIME, new BlockPos(6, 1, 8));
		slime.setSize(4, true);
		slime.setNoAi(true);
		helper.runAfterDelay(2, () -> {
			float before = slime.getHealth();
			player.attack(slime);
			float afterHit = slime.getHealth();
			helper.assertTrue(afterHit < before, "a plain Echo Sword should hurt a slime: " + before + " -> " + afterHit);
			helper.runAfterDelay(EchoTuning.STRIKE_DELAY_TICKS + 2, () -> {
				helper.assertTrue(slime.getHealth() < afterHit, "its echo should follow: " + afterHit + " -> " + slime.getHealth());
				slime.discard();
				helper.succeed();
			});
		});
	}

	/** Hitting a stalking Echo makes it vanish before the delayed echo strike lands: no catch while vanished. */
	@GameTest(structure = TestSupport.FIELD, maxTicks = 60)
	public void stalkingEchoVanishesBeforeEchoStrikeLands(GameTestHelper helper) {
		ServerPlayer player = fighter(helper, new BlockPos(4, 1, 8), echoSword());
		player.setYRot(90.0F);
		player.setYHeadRot(90.0F);
		EchoEntity echo = EchoSpawner.spawnAt(helper.getLevel(), helper.absolutePos(new BlockPos(8, 1, 8)), player);
		helper.assertTrue(echo != null, "no Echo spawned");
		helper.runAfterDelay(2, () -> {
			float before = echo.getHealth();
			player.attack(echo);
			float afterHit = echo.getHealth();
			helper.assertTrue(afterHit < before, "the first swing lands on the stalking Echo");
			helper.runAfterDelay(EchoTuning.STRIKE_DELAY_TICKS + 3, () -> {
				helper.assertTrue(echo.isHidden(), "the Echo vanished before the delayed echo strike landed, state=" + echo.mind().state());
				helper.assertTrue(Math.abs(echo.getHealth() - afterHit) < EPS,
						"the delayed echo strike must not catch a vanished Echo: " + afterHit + " -> " + echo.getHealth());
				echo.discard();
				helper.succeed();
			});
		});
	}

	/** The Finality Echo returns until defeated once per world, and drops its template on solid ground if killed over the void. */
	@GameTest(environment = TestSupport.NS + ":finality_echo", structure = TestSupport.FIELD, maxTicks = 200)
	public void finalityEchoRetriesUntilDefeatedAndDropsSafely(GameTestHelper helper) {
		var server = helper.getLevel().getServer();
		ServerLevel overworld = server.overworld();
		ServerLevel beginning = io.github.bubba8587.bubbas_totems_artifacts.thebeginning.BeginningSanctuary.level(server);
		if (beginning == null) {
			throw helper.assertionException("The Beginning isn't loaded");
		}
		var state = io.github.bubba8587.bubbas_totems_artifacts.thebeginning.BeginningState.get(server);
		var metKey = io.github.bubba8587.bubbas_totems_artifacts.registry.ModAttachments.FINALITY_ECHO_MET;
		Boolean wasMet = overworld.getAttached(metKey);
		boolean wasFinality = state.isFinalityUnlocked();
		List<EchoEntity> spawned = new java.util.ArrayList<>();
		io.github.bubba8587.shared.test.TestCleanup.whenDone(helper, () -> {
			if (wasMet == null) {
				overworld.removeAttached(metKey);
			} else {
				overworld.setAttached(metKey, wasMet);
			}
			if (!wasFinality) {
				state.lockFinality();
			}
			spawned.forEach(net.minecraft.world.entity.Entity::discard);
			BlockPos spawn = io.github.bubba8587.bubbas_totems_artifacts.thebeginning.BeginningSanctuaryBuilder.PLAZA_SPAWN;
			AABB clearBox = new AABB(spawn).inflate(6.0);
			beginning.getEntitiesOfClass(ItemEntity.class, clearBox, e -> e.getItem().is(ModItems.ECHO_UPGRADE_SMITHING_TEMPLATE))
					.forEach(net.minecraft.world.entity.Entity::discard);
			AABB voidClear = new AABB(0.5, 65.0, 45.5, 0.5, 65.0, 45.5).inflate(6.0);
			beginning.getEntitiesOfClass(ItemEntity.class, voidClear, e -> e.getItem().is(ModItems.ECHO_UPGRADE_SMITHING_TEMPLATE))
					.forEach(net.minecraft.world.entity.Entity::discard);
		});

		overworld.removeAttached(metKey);
		state.unlockFinality();
		io.github.bubba8587.bubbas_totems_artifacts.thebeginning.BeginningSanctuary.ensureReady(beginning);

		BlockPos spawn = io.github.bubba8587.bubbas_totems_artifacts.thebeginning.BeginningSanctuaryBuilder.PLAZA_SPAWN;
		BlockPos pedestal = io.github.bubba8587.bubbas_totems_artifacts.thebeginning.BeginningSanctuaryBuilder.FINALITY_PEDESTAL;
		java.util.Set<net.minecraft.world.level.ChunkPos> chunks = new java.util.LinkedHashSet<>(io.github.bubba8587.shared.test.TickingChunks.of(new AABB(spawn).inflate(6.0)));
		chunks.addAll(io.github.bubba8587.shared.test.TickingChunks.of(new AABB(pedestal).inflate(6.0)));
		io.github.bubba8587.shared.test.TickingChunks.thenStart(helper, beginning, chunks, () -> finalityRetries(helper, beginning, metKey, spawned));
	}

	private static void finalityRetries(GameTestHelper helper, ServerLevel beginning,
			net.fabricmc.fabric.api.attachment.v1.AttachmentType<Boolean> metKey, List<EchoEntity> spawned) {
		ServerLevel overworld = beginning.getServer().overworld();
		BlockPos spawn = io.github.bubba8587.bubbas_totems_artifacts.thebeginning.BeginningSanctuaryBuilder.PLAZA_SPAWN;
		BlockPos pedestal = io.github.bubba8587.bubbas_totems_artifacts.thebeginning.BeginningSanctuaryBuilder.FINALITY_PEDESTAL;
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.TOTEM_OF_UNENDING));
		// An Unending save lands a carrier on the plaza, far from the pedestal: no Finality Echo there
		player.teleportTo(beginning, spawn.getX() + 0.5, spawn.getY() + 0.1, spawn.getZ() + 0.5, java.util.Set.of(), 0.0F, 0.0F, false);
		helper.assertTrue(EchoSpawner.trySpawnFinality(beginning) == null, "a carrier arriving on the plaza (an Unending save) must not meet the Finality Echo");
		player.teleportTo(beginning, pedestal.getX() + 0.5, pedestal.getY() + 0.1, pedestal.getZ() + 2.5, java.util.Set.of(), 180.0F, 0.0F, false);

		EchoEntity first = EchoSpawner.trySpawnFinality(beginning);
		helper.assertTrue(first != null && first.isFinality(), "Finality Echo did not spawn");
		spawned.add(first);
		helper.assertFalse(Boolean.TRUE.equals(overworld.getAttached(metKey)), "FINALITY_ECHO_MET should not be set on spawn");
		helper.assertTrue(EchoSpawner.trySpawnFinality(beginning) == null, "a second Finality Echo should not spawn while one is alive");

		first.discard();
		EchoEntity retry = EchoSpawner.trySpawnFinality(beginning);
		helper.assertTrue(retry != null && retry.isFinality(), "Finality Echo should respawn after leaving or dying before defeating it");
		spawned.add(retry);

		BlockPos voidPos = new BlockPos(0, 65, 45);
		for (int dy = 0; dy <= 4; dy++) {
			helper.assertTrue(beginning.getBlockState(voidPos.below(dy)).isAir(), "expected open void at " + voidPos.below(dy));
		}
		retry.snapTo(voidPos.getX() + 0.5, voidPos.getY(), voidPos.getZ() + 0.5, 0.0F, 0.0F);
		retry.hurtServer(beginning, beginning.damageSources().playerAttack(player), 10000.0F);
		helper.assertTrue(retry.isDeadOrDying(), "Finality Echo should die");
		helper.assertTrue(Boolean.TRUE.equals(overworld.getAttached(metKey)), "FINALITY_ECHO_MET should be set on defeat");
		helper.assertTrue(EchoSpawner.trySpawnFinality(beginning) == null, "Finality Echo should not respawn after defeat");

		helper.runAfterDelay(2, () -> {
			AABB overVoid = new AABB(voidPos).inflate(4.0);
			int voidTemplates = beginning.getEntitiesOfClass(ItemEntity.class, overVoid).stream()
					.filter(e -> e.getItem().is(ModItems.ECHO_UPGRADE_SMITHING_TEMPLATE)).mapToInt(e -> e.getItem().getCount()).sum();
			int held = player.getInventory().countItem(ModItems.ECHO_UPGRADE_SMITHING_TEMPLATE);
			helper.assertTrue(held == 1 && voidTemplates == 0,
					"killed over the void, the template goes into the killer's inventory (held=" + held + ", over the void=" + voidTemplates + ")");
			helper.succeed();
		});
	}
}
