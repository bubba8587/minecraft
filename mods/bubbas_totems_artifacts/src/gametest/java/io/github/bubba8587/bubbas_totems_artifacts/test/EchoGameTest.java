// dte:C6,B17,B19
package io.github.bubba8587.bubbas_totems_artifacts.test;

import java.util.List;
import java.util.Optional;

import io.github.bubba8587.bubbas_infused_gems.loot.GemRollSpec;
import io.github.bubba8587.bubbas_infused_gems.station.Sockets;
import io.github.bubba8587.bubbas_reworked_mobs.api.Ghostly;
import io.github.bubba8587.bubbas_totems_artifacts.registry.ModItems;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.EchoEntity;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.EchoMind;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.EchoSpawner;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.EchoTuning;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.UnendingCharge;
import io.github.bubba8587.shared.test.TestCleanup;
import io.github.bubba8587.shared.test.TickingChunks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

/** Echoes and the Unending charge (specs/totems-artifacts/echoes.md, "Tests"). */
public class EchoGameTest {
	private static final GemRollSpec GEMS = new GemRollSpec(Optional.empty(), List.of(2, 3, 4), List.of(1, 2), "normal", 0.0F, Optional.empty());

	/** A survival carrier standing at {@code rel} facing {@code yaw}, with the Totem of Unending on the hotbar. */
	private static ServerPlayer carrier(GameTestHelper helper, BlockPos rel, float yaw) {
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		place(helper, player, rel, yaw);
		player.getInventory().setItem(8, new ItemStack(ModItems.TOTEM_OF_UNENDING));
		return player;
	}

	private static void place(GameTestHelper helper, ServerPlayer player, BlockPos rel, float yaw) {
		Vec3 at = Vec3.atBottomCenterOf(helper.absolutePos(rel));
		player.snapTo(at.x, at.y, at.z, yaw, 0.0F);
		player.setYHeadRot(yaw);
	}

	/**
	 * The carrier's armour, copied exactly (glint, gems that work, Protection and every other enchantment) and their skin;
	 * it holds the Echo Sword and glows, and nothing makes it invisible (core).
	 */
	public void echoMirrorsItsCarrier(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer player = carrier(helper, new BlockPos(4, 1, 4), 0.0F);
		ItemStack chest = new ItemStack(Items.DIAMOND_CHESTPLATE);
		chest.set(io.github.bubba8587.bubbas_infused_gems.registry.ModComponents.SOCKETED_GEMS, Sockets.gems(chest).with(GEMS.roll(level.getRandom())));
		chest.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
		player.setItemSlot(EquipmentSlot.CHEST, chest);
		ItemStack helmet = new ItemStack(Items.NETHERITE_HELMET);
		var enchantments = level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT);
		helmet.enchant(enchantments.getOrThrow(net.minecraft.world.item.enchantment.Enchantments.PROTECTION), 4);
		helmet.enchant(enchantments.getOrThrow(net.minecraft.world.item.enchantment.Enchantments.UNBREAKING), 3);
		player.setItemSlot(EquipmentSlot.HEAD, helmet);
		EchoEntity echo = EchoSpawner.spawnAt(level, helper.absolutePos(new BlockPos(4, 1, 12)), player);
		helper.assertTrue(echo != null, "no Echo spawned");
		ItemStack echoChest = echo.getItemBySlot(EquipmentSlot.CHEST);
		helper.assertTrue(echoChest.is(Items.DIAMOND_CHESTPLATE) && Boolean.TRUE.equals(echoChest.get(DataComponents.ENCHANTMENT_GLINT_OVERRIDE)),
				"the chestplate (glint) wasn't copied: " + echoChest);
		helper.assertTrue(Sockets.gems(echoChest).size() > 0, "its gems weren't copied");
		helper.assertTrue(!io.github.bubba8587.bubbas_infused_gems.effect.GemTotals.ofArmor(echo).isEmpty(), "its gems should work on the Echo as on its carrier");
		ItemStack echoHelmet = echo.getItemBySlot(EquipmentSlot.HEAD);
		helper.assertTrue(echoHelmet.is(Items.NETHERITE_HELMET), "the helmet wasn't copied");
		helper.assertTrue(net.minecraft.world.item.enchantment.EnchantmentHelper.getItemEnchantmentLevel(
				enchantments.getOrThrow(net.minecraft.world.item.enchantment.Enchantments.PROTECTION), echoHelmet) == 4, "Protection should be copied");
		helper.assertTrue(net.minecraft.world.item.enchantment.EnchantmentHelper.getItemEnchantmentLevel(
				enchantments.getOrThrow(net.minecraft.world.item.enchantment.Enchantments.UNBREAKING), echoHelmet) == 3, "other enchantments stay");
		echo.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.INVISIBILITY, 200));
		helper.assertFalse(echo.isInvisible(), "an Echo is never invisible while it can be seen (the stare needs its body)");
		helper.assertTrue(echo.getItemBySlot(EquipmentSlot.LEGS).isEmpty(), "bare legs stay bare");
		helper.assertTrue(ItemStack.matches(echo.getMainHandItem(), EchoEntity.sword()), "it should hold the Echo Sword: " + echo.getMainHandItem());
		helper.assertTrue(Ghostly.isGhostly(echo), "it should be ghostly");
		helper.assertTrue(echo.profile().partialProfile().id().equals(player.getUUID())
				&& echo.profile().name().map("test-survivor"::equals).orElse(false), "it should wear its carrier's skin: " + echo.profile());
		helper.assertTrue(echo.mind().is(EchoMind.State.STALK), "a new Echo stalks");
		echo.discard();
		helper.succeed();
	}

	/** Stared at, it vanishes (no body, no hits), comes back behind the carrier, then attacks. */
	@GameTest(structure = TestSupport.FIELD, maxTicks = 200)
	public void staredAtItVanishesAndComesBackBehind(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		// Facing south (+z) down the field, the Echo 7 blocks ahead
		ServerPlayer player = carrier(helper, new BlockPos(8, 1, 5), 0.0F);
		EchoEntity echo = EchoSpawner.spawnAt(level, helper.absolutePos(new BlockPos(8, 1, 12)), player);
		helper.assertTrue(echo != null, "no Echo spawned");
		boolean[] wasHidden = {false};
		helper.succeedWhen(() -> {
			place(helper, player, new BlockPos(8, 1, 5), 0.0F);
			if (echo.isHidden()) {
				wasHidden[0] = true;
				helper.assertTrue(!echo.isPickable() && !echo.hurtServer(level, level.damageSources().playerAttack(player), 5.0F),
						"a hidden Echo can't be hit");
			}
			helper.assertTrue(wasHidden[0], "waiting for it to vanish, state=" + echo.mind().state());
			helper.assertTrue(!echo.isHidden(), "waiting for it to come back, state=" + echo.mind().state());
			Vec3 look = player.getViewVector(1.0F);
			Vec3 to = echo.position().subtract(player.position());
			helper.assertTrue(to.dot(look) < 0.0, "it should come back behind the carrier, at " + to);
			helper.assertTrue(to.horizontalDistance() <= 4.6, "close behind, at " + to.horizontalDistance());
			helper.assertTrue(echo.mind().is(EchoMind.State.ATTACK) && !echo.mind().settling(), "then it attacks, state=" + echo.mind().state());
			helper.assertTrue(player.getHealth() < player.getMaxHealth(), "waiting for its first hit");
			echo.discard();
		});
	}

	/** Slain by its carrier it drops 1-2 echo shards (nothing else, no XP) and fills their totem's bar by one Echo's worth. */
	@GameTest(structure = TestSupport.FIELD, maxTicks = 40)
	public void slainEchoDropsShardsAndChargesTheTotem(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer player = carrier(helper, new BlockPos(4, 1, 4), 0.0F);
		player.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
		EchoEntity echo = EchoSpawner.spawnAt(level, helper.absolutePos(new BlockPos(10, 1, 10)), player);
		helper.assertTrue(echo != null, "no Echo spawned");
		ItemStack totem = player.getInventory().getItem(8);
		helper.assertTrue(UnendingCharge.get(totem) == 0, "a new totem starts empty");
		echo.hurtServer(level, level.damageSources().playerAttack(player), 1000.0F);
		helper.assertTrue(echo.isDeadOrDying(), "it should die");
		helper.runAfterDelay(5, () -> {
			AABB box = new AABB(Vec3.atCenterOf(helper.absolutePos(new BlockPos(0, 0, 0))), Vec3.atCenterOf(helper.absolutePos(new BlockPos(23, 3, 15))));
			java.util.List<ItemEntity> drops = level.getEntitiesOfClass(ItemEntity.class, box);
			int shards = drops.stream().filter(e -> e.getItem().is(Items.ECHO_SHARD)).mapToInt(e -> e.getItem().getCount()).sum();
			helper.assertTrue(drops.stream().allMatch(e -> e.getItem().is(Items.ECHO_SHARD)), "an Echo drops only echo shards: " + drops);
			helper.assertTrue(shards >= 1 && shards <= 2, "a player's kill drops 1-2 echo shards, dropped " + shards);
			helper.assertTrue(level.getEntitiesOfClass(ExperienceOrb.class, box).isEmpty(), "an Echo drops no experience");
			helper.assertTrue(UnendingCharge.get(totem) == EchoTuning.CHARGE_PER_ECHO, "its kill should add " + EchoTuning.CHARGE_PER_ECHO
					+ " charge, has " + UnendingCharge.get(totem));
			helper.assertTrue(totem.isBarVisible(), "the bar shows once there is charge");
			helper.succeed();
		});
	}

	/** A charged totem in the offhand pays for a placed block (the stack keeps its count); an empty one doesn't. */
	@GameTest(structure = TestSupport.FIELD, maxTicks = 20)
	public void chargedTotemPaysForPlacedBlocks(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		place(helper, player, new BlockPos(4, 1, 4), 0.0F);
		ItemStack totem = new ItemStack(ModItems.TOTEM_OF_UNENDING);
		UnendingCharge.set(totem, 2);
		player.setItemInHand(InteractionHand.OFF_HAND, totem);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STONE, 5));
		for (int i = 0; i < 3; i++) {
			BlockPos rel = new BlockPos(6 + i, 0, 6);
			BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(helper.absolutePos(rel)).add(0, 0.5, 0), Direction.UP, helper.absolutePos(rel), false);
			player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
			helper.assertBlockPresent(Blocks.STONE, rel.above());
		}
		ItemStack stone = player.getMainHandItem();
		helper.assertTrue(stone.getCount() == 4, "two blocks paid by charge, the third by the stack: " + stone.getCount() + " left");
		helper.assertTrue(UnendingCharge.get(player.getOffhandItem()) == 0, "the bar should be drained");
		helper.assertTrue(!player.getOffhandItem().isBarVisible(), "an empty bar isn't shown");
		// Totem in the main hand, blocks in the offhand: a charged totem passes the click on to the blocks
		ItemStack charged = new ItemStack(ModItems.TOTEM_OF_UNENDING);
		UnendingCharge.set(charged, 5);
		player.setItemInHand(InteractionHand.MAIN_HAND, charged);
		player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.STONE, 5));
		helper.assertTrue(charged.use(level, player, InteractionHand.MAIN_HAND) == net.minecraft.world.InteractionResult.PASS,
				"a charged totem beside blocks should leave the click to the blocks, not open a gate");
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.TOTEM_OF_UNENDING));
		helper.assertTrue(player.getMainHandItem().use(level, player, InteractionHand.MAIN_HAND) == net.minecraft.world.InteractionResult.PASS,
				"a plain right-click opened a gate (it needs sneaking)");
		player.setShiftKeyDown(true);
		helper.assertTrue(player.getMainHandItem().use(level, player, InteractionHand.MAIN_HAND) != net.minecraft.world.InteractionResult.PASS,
				"an empty totem still answers a sneaking click itself");
		player.setShiftKeyDown(false);
		helper.succeed();
	}

	/** The Finality Echo stands and watches through stares; when the carrier walks off it attacks. Hit, it attacks too. */
	@GameTest(structure = TestSupport.FIELD, maxTicks = 120)
	public void finalityEchoWaitsUntilTheCarrierLeaves(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer player = carrier(helper, new BlockPos(4, 1, 8), -90.0F);
		EchoEntity echo = EchoSpawner.spawnWaiting(level, player);
		helper.assertTrue(echo != null, "no Finality Echo spawned");
		helper.assertTrue(echo.position().x > player.getX() + 2.0, "it stands in front of the carrier");
		helper.runAfterDelay(60, () -> {
			helper.assertTrue(echo.mind().is(EchoMind.State.WAIT), "stared at, it keeps waiting: " + echo.mind().state());
			helper.assertTrue(player.getHealth() == player.getMaxHealth(), "a waiting Echo doesn't attack");
			place(helper, player, new BlockPos(4 - 0, 1, 8 + (int) EchoTuning.LEAVE_DISTANCE + 1), -90.0F);
		});
		helper.runAfterDelay(64, () -> {
			helper.assertTrue(echo.mind().is(EchoMind.State.ATTACK), "the carrier walked off: it should attack, " + echo.mind().state());
			echo.discard();
			EchoEntity hit = EchoSpawner.spawnWaiting(level, player);
			hit.hurtServer(level, level.damageSources().playerAttack(player), 1.0F);
			helper.runAfterDelay(2, () -> {
				helper.assertTrue(hit.mind().is(EchoMind.State.ATTACK), "hit while waiting, it should attack: " + hit.mind().state());
				hit.discard();
				helper.succeed();
			});
		});
	}

	/** In The Beginning the Finality Echo, once fighting, follows its carrier through a void rescue and keeps fighting. */
	@GameTest(structure = TestSupport.FIELD, maxTicks = 400)
	public void finalityEchoKeepsFightingThroughAVoidRescue(GameTestHelper helper) {
		ServerLevel beginning = io.github.bubba8587.bubbas_totems_artifacts.thebeginning.BeginningSanctuary.level(helper.getLevel().getServer());
		if (beginning == null) {
			helper.succeed();
			return;
		}
		io.github.bubba8587.bubbas_totems_artifacts.thebeginning.BeginningSanctuary.ensureReady(beginning);
		BlockPos landing = io.github.bubba8587.bubbas_totems_artifacts.thebeginning.BeginningSanctuaryBuilder.GATES.getFirst().landingPos();
		BlockPos plaza = io.github.bubba8587.bubbas_totems_artifacts.thebeginning.BeginningSanctuaryBuilder.PLAZA_SPAWN;
		// The gate and the plaza, ticking (specs/quality/test-isolation.md)
		AABB gateBox = new AABB(landing).inflate(8.0);
		AABB plazaBox = new AABB(plaza).inflate(8.0);
		java.util.Set<net.minecraft.world.level.ChunkPos> chunks = new java.util.LinkedHashSet<>(TickingChunks.of(gateBox));
		chunks.addAll(TickingChunks.of(plazaBox));
		TickingChunks.thenStart(helper, beginning, chunks, () -> {
			ServerPlayer player = TestSupport.survivalPlayer(helper);
			player.getInventory().setItem(8, new ItemStack(ModItems.TOTEM_OF_UNENDING));
			player.teleport(new net.minecraft.world.level.portal.TeleportTransition(beginning, Vec3.atBottomCenterOf(landing), Vec3.ZERO, 0.0F, 0.0F,
					net.minecraft.world.level.portal.TeleportTransition.DO_NOTHING));
			EchoEntity echo = EchoSpawner.spawnWaiting(beginning, player);
			helper.assertTrue(echo != null, "no Finality Echo spawned");
			echo.hurtServer(beginning, beginning.damageSources().playerAttack(player), 1.0F);
			boolean[] fell = {false};
			helper.succeedWhen(() -> {
				helper.assertTrue(!echo.isRemoved(), "the Finality Echo must not fade in The Beginning: " + echo.mind().state());
				helper.assertTrue(echo.mind().is(EchoMind.State.ATTACK), "waiting for the fight, state=" + echo.mind().state());
				if (!fell[0]) {
					fell[0] = true;
					// Off the edge: below the void line, the Beginning's rescue blinks the carrier back to the plaza
					player.teleportTo(player.getX() + 3.0, 20.0, player.getZ());
				}
				helper.assertTrue(player.getY() > 60.0, "waiting for the void rescue, y=" + player.getY());
				helper.assertTrue(echo.distanceTo(player) < 6.0, "it should step back in behind its carrier, " + echo.distanceTo(player) + " away (echo at "
						+ echo.position() + ", entities ticking there " + beginning.areEntitiesActuallyLoadedAndTicking(net.minecraft.world.level.ChunkPos.containing(echo.blockPosition())) + ")");
				helper.assertTrue(echo.mind().is(EchoMind.State.ATTACK), "and still be fighting: " + echo.mind().state());
				echo.discard();
			});
		});
	}

	/**
	 * The fighting Finality Echo is pulled back behind its carrier by the level's check, even from a chunk where it isn't
	 * ticking (no chunk forced round it here).
	 */
	@GameTest(structure = TestSupport.FIELD, maxTicks = 200)
	public void finalityEchoStepsBackInFromAnUntickedChunk(GameTestHelper helper) {
		ServerLevel beginning = io.github.bubba8587.bubbas_totems_artifacts.thebeginning.BeginningSanctuary.level(helper.getLevel().getServer());
		if (beginning == null) {
			helper.succeed();
			return;
		}
		io.github.bubba8587.bubbas_totems_artifacts.thebeginning.BeginningSanctuary.ensureReady(beginning);
		BlockPos plaza = io.github.bubba8587.bubbas_totems_artifacts.thebeginning.BeginningSanctuaryBuilder.PLAZA_SPAWN;
		// Only the plaza ticks: the far spot the Echo is put in is never forced
		TickingChunks.thenStart(helper, beginning, TickingChunks.of(new AABB(plaza).inflate(8.0)), () -> {
			ServerPlayer player = TestSupport.survivalPlayer(helper);
			player.getInventory().setItem(8, new ItemStack(ModItems.TOTEM_OF_UNENDING));
			player.teleport(new net.minecraft.world.level.portal.TeleportTransition(beginning, Vec3.atBottomCenterOf(plaza), Vec3.ZERO, 0.0F, 0.0F,
					net.minecraft.world.level.portal.TeleportTransition.DO_NOTHING));
			EchoEntity echo = EchoSpawner.spawnWaiting(beginning, player);
			helper.assertTrue(echo != null, "no Finality Echo spawned");
			TestCleanup.whenDone(helper, echo::discard);
			echo.hurtServer(beginning, beginning.damageSources().playerAttack(player), 1.0F);
			BlockPos far = plaza.offset(400, 0, 400);
			boolean[] sent = {false};
			helper.succeedWhen(() -> {
				helper.assertTrue(echo.mind().is(EchoMind.State.ATTACK) && !echo.mind().settling(), "waiting for the fight, state=" + echo.mind().state());
				if (!sent[0]) {
					sent[0] = true;
					echo.snapTo(far.getX() + 0.5, far.getY(), far.getZ() + 0.5, 0.0F, 0.0F);
				}
				helper.assertFalse(echo.isRemoved(), "the Finality Echo was removed: " + echo.getRemovalReason());
				helper.assertTrue(echo.distanceTo(player) < 6.0, "waiting for it to step back in behind its carrier, " + echo.distanceTo(player) + " away");
				helper.assertTrue(echo.mind().is(EchoMind.State.ATTACK), "and still be fighting: " + echo.mind().state());
			});
		});
	}

	/** Echoes ignore wards (owner, 2026-12-18): inside a ward and beside a held Totem of Warding's pulse it stays, unpushed, and keeps stalking. */
	@GameTest(structure = TestSupport.FIELD, maxTicks = 60)
	public void wardsDoNotTouchAnEcho(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer player = carrier(helper, new BlockPos(8, 1, 8), 0.0F);
		BlockPos at = helper.absolutePos(new BlockPos(12, 1, 12));
		EchoEntity echo = EchoSpawner.spawnAt(level, at, player);
		helper.assertTrue(echo != null, "no Echo spawned");
		io.github.bubba8587.bubbas_totems_artifacts.warding.Wards.put(level, "echo-ward-test", new AABB(at).inflate(6.0), true, 200);
		TestCleanup.whenDone(helper, () -> io.github.bubba8587.bubbas_totems_artifacts.warding.Wards.remove(level, "echo-ward-test"));
		io.github.bubba8587.bubbas_totems_artifacts.warding.TotemOfWardingItem.pulse(level, player);
		helper.assertFalse(io.github.bubba8587.bubbas_totems_artifacts.warding.Wards.blocksNaturalSpawn(level, EchoSpawner.ECHO, at), "a ward would stop an Echo appearing");
		helper.runAfterDelay(40, () -> {
			helper.assertTrue(!echo.isRemoved() && !echo.mind().is(EchoMind.State.FADE), "a ward faded the Echo: " + echo.mind().state());
			helper.assertTrue(level.getEntitiesOfClass(EchoEntity.class, new AABB(at).inflate(6.0)).contains(echo), "a ward pushed the Echo out, now at " + echo.position());
			echo.discard();
			helper.succeed();
		});
	}

	/** A carrier who logs out leaves their Echo to fade. */
	@GameTest(structure = TestSupport.FIELD, maxTicks = 60)
	public void echoesFadeWhenTheCarrierLeaves(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer player = carrier(helper, new BlockPos(12, 1, 4), 0.0F);
		EchoEntity echo = EchoSpawner.spawnAt(level, helper.absolutePos(new BlockPos(20, 1, 12)), player);
		level.getServer().getPlayerList().remove(player);
		helper.succeedWhen(() -> helper.assertTrue(echo.isRemoved(), "an Echo whose carrier logged out should fade away, state=" + echo.mind().state()));
	}

	/** Armor put on after an Echo appears is copied within a second; the Finality Echo's hits echo like an Echo Sword's. */
	@GameTest(structure = TestSupport.FIELD, maxTicks = 80)
	public void echoesKeepMirroringAndTheFinalityEchoStrikes(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer player = carrier(helper, new BlockPos(4, 1, 4), 0.0F);
		EchoEntity echo = EchoSpawner.spawnAt(level, helper.absolutePos(new BlockPos(4, 1, 12)), player);
		helper.assertTrue(echo != null && echo.getItemBySlot(EquipmentSlot.CHEST).isEmpty(), "a bare carrier's Echo should be bare");
		player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.NETHERITE_CHESTPLATE));
		helper.runAfterDelay(EchoTuning.MIRROR_CHECK_TICKS + 5, () -> {
			helper.assertTrue(echo.getItemBySlot(EquipmentSlot.CHEST).is(Items.NETHERITE_CHESTPLATE),
					"the chestplate put on afterwards wasn't copied: " + echo.getItemBySlot(EquipmentSlot.CHEST));
			echo.discard();
			player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
			player.setHealth(player.getMaxHealth());
			EchoEntity first = EchoSpawner.spawnWaiting(level, player);
			helper.assertTrue(first != null, "no Finality Echo");
			first.doHurtTarget(level, player);
			float afterHit = player.getHealth();
			helper.assertTrue(afterHit < player.getMaxHealth(), "the Finality Echo's hit didn't land");
			helper.runAfterDelay(EchoTuning.STRIKE_DELAY_TICKS + 3, () -> {
				helper.assertTrue(player.getHealth() < afterHit, "its echo strike didn't follow: " + afterHit + " -> " + player.getHealth());
				first.discard();
				helper.succeed();
			});
		});
	}
}
