// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.test;

import io.github.bubba8587.bubbas_totems_artifacts.chisel.Runes;
import io.github.bubba8587.bubbas_totems_artifacts.registry.ModBlocks;
import io.github.bubba8587.bubbas_totems_artifacts.registry.ModItems;
import io.github.bubba8587.bubbas_totems_artifacts.statue.TotemStatueBlock;
import io.github.bubba8587.bubbas_totems_artifacts.statue.TotemType;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.BeginningGates;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.BeginningGlimmers;
import io.github.bubba8587.bubbas_world_tweaks.glimmer.GlimmerEntity;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.BeginningPatterns;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.BeginningSanctuary;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.BeginningSanctuaryBuilder;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.BeginningState;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.BeginningSelfHeal;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.BeginningSiftHint;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.BeginningTuning;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.TheBeginning;
import io.github.bubba8587.bubbas_totems_artifacts.thebeginning.TotemOfUnendingItem;
import java.util.List;
import java.util.UUID;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Server game tests for The Beginning dimension, 14-rune gates and progression state. */
public class TheBeginningGameTest {
	/** Core smoke test (wired in BubbasTotemsArtifactsCoreGameTest): a 5x5, 14-rune gate ignites and collapses. */
	public void fourteenRuneGateIgnitesAndCollapses(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos origin = helper.absolutePos(new BlockPos(2, 2, 4));
		List<BlockPos> frame = buildAndCarve(level, origin, Direction.Axis.X, Direction.SOUTH, false);
		if (!portalLit(helper, level, origin, Direction.Axis.X)) {
			return;
		}

		// Breaking one rune stone must collapse the portal
		level.setBlock(frame.getFirst(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		BeginningGates.collapseBrokenPortalsNear(level, frame.getFirst());
		if (!portalGone(helper, level, origin, Direction.Axis.X)) {
			return;
		}
		helper.succeed();
	}

	/** Builds a 16-block frame (keystones plain) at origin and carves the pattern, mirrored if asked, on one face. */
	static List<BlockPos> buildAndCarve(ServerLevel level, BlockPos origin, Direction.Axis axis, Direction face, boolean mirrored) {
		int[] pattern = BeginningPatterns.pattern(level.getServer().overworld().getSeed(), level.dimension().identifier());
		for (BlockPos fp : BeginningPatterns.allFramePositions(origin, axis)) {
			level.setBlock(fp, Blocks.STONE_BRICKS.defaultBlockState(), Block.UPDATE_ALL);
		}
		for (BlockPos ip : BeginningPatterns.interiorPositions(origin, axis)) {
			level.setBlock(ip, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		}
		List<BlockPos> frame = BeginningPatterns.framePositions(origin, axis);
		for (int i = 0; i < frame.size(); i++) {
			Runes.set(level, frame.get(i), face, pattern[mirrored ? BeginningPatterns.mirrorSlot(i) : i]);
			BeginningGates.onRuneCarved(level, null, frame.get(i), face);
		}
		return frame;
	}

	static boolean portalLit(GameTestHelper helper, ServerLevel level, BlockPos origin, Direction.Axis axis) {
		for (BlockPos ip : BeginningPatterns.interiorPositions(origin, axis)) {
			BlockState s = level.getBlockState(ip);
			if (!s.is(ModBlocks.BEGINNING_PORTAL)) {
				helper.fail(Component.literal("Expected Beginning Portal at " + ip + ", found " + s));
				return false;
			}
		}
		return true;
	}

	static boolean portalGone(GameTestHelper helper, ServerLevel level, BlockPos origin, Direction.Axis axis) {
		for (BlockPos ip : BeginningPatterns.interiorPositions(origin, axis)) {
			if (!level.getBlockState(ip).isAir()) {
				helper.fail(Component.literal("Expected portal to collapse at " + ip));
				return false;
			}
		}
		return true;
	}

	/** A Z-axis gate carved mirrored on its east face lights; carving a keystone then puts it out. */
	@GameTest(structure = TestSupport.FIELD, maxTicks = 40)
	public void mirroredZGateLightsAndACarvedKeystoneCollapsesIt(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos origin = helper.absolutePos(new BlockPos(10, 2, 3));
		buildAndCarve(level, origin, Direction.Axis.Z, Direction.EAST, true);
		if (!portalLit(helper, level, origin, Direction.Axis.Z)) {
			return;
		}
		BlockPos keystone = BeginningPatterns.keystonePositions(origin, Direction.Axis.Z).getFirst();
		Runes.set(level, keystone, Direction.WEST, 3);
		BeginningGates.onRuneCarved(level, null, keystone, Direction.WEST);
		if (!portalGone(helper, level, origin, Direction.Axis.Z)) {
			return;
		}
		helper.succeed();
	}

	/** Bug: only player breaks collapsed a gate. A keystone removed with no player (explosion, piston) puts it out. */
	@GameTest(structure = TestSupport.FIELD, maxTicks = 40)
	public void gateCollapsesWhenAFrameBlockGoesWithoutAPlayer(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos origin = helper.absolutePos(new BlockPos(16, 2, 4));
		buildAndCarve(level, origin, Direction.Axis.X, Direction.SOUTH, false);
		if (!portalLit(helper, level, origin, Direction.Axis.X)) {
			return;
		}
		level.setBlock(BeginningPatterns.keystonePositions(origin, Direction.Axis.X).getFirst(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		helper.succeedWhen(() -> {
			for (BlockPos ip : BeginningPatterns.interiorPositions(origin, Direction.Axis.X)) {
				helper.assertTrue(level.getBlockState(ip).isAir(), "portal still stands at " + ip);
			}
		});
	}

	/** Bug: mobs followed players through gates. A zombie standing in a lit gate stays in its world. */
	@GameTest(structure = TestSupport.FIELD, maxTicks = 100)
	public void mobsDoNotUseGates(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos origin = helper.absolutePos(new BlockPos(2, 2, 10));
		buildAndCarve(level, origin, Direction.Axis.X, Direction.SOUTH, false);
		if (!portalLit(helper, level, origin, Direction.Axis.X)) {
			return;
		}
		BlockPos c = BeginningPatterns.center(origin, Direction.Axis.X).below();
		Zombie zombie = EntityTypes.ZOMBIE.create(level, EntitySpawnReason.EVENT);
		zombie.snapTo(c.getX() + 0.5, c.getY(), c.getZ() + 0.5, 0.0F, 0.0F);
		zombie.setNoAi(true);
		level.addFreshEntity(zombie);
		helper.runAfterDelay(BeginningTuning.PORTAL_TRANSITION_TICKS * 3, () -> {
			helper.assertTrue(!zombie.isRemoved() && zombie.level() == level, "the zombie went through the gate");
			zombie.discard();
			helper.succeed();
		});
	}

	/** Bugs: Unending saved from the void and /kill, without an Overworld link, and its cooldown reset on relog. */
	@GameTest(structure = TestSupport.FIELD, maxTicks = 40)
	public void unendingSaveRules(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerLevel beginning = BeginningSanctuary.level(level.getServer());
		if (beginning == null) {
			helper.succeed();
			return;
		}
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.TOTEM_OF_UNENDING));
		BeginningState state = BeginningState.get(level.getServer());
		BeginningSanctuary.onDimensionLinked(level.getServer(), BeginningTuning.OVERWORLD_ID, helper.absolutePos(BlockPos.ZERO));

		helper.assertFalse(TotemOfUnendingItem.trySaveFromDeath(player, level.damageSources().fellOutOfWorld()), "saved from the void");
		helper.assertFalse(TotemOfUnendingItem.trySaveFromDeath(player, level.damageSources().genericKill()), "saved from /kill");
		state.unlink(BeginningTuning.OVERWORLD_ID);
		boolean savedUnlinked = TotemOfUnendingItem.trySaveFromDeath(player, level.damageSources().generic());
		state.link(BeginningTuning.OVERWORLD_ID);
		helper.assertFalse(savedUnlinked, "saved with no Overworld link to walk home through");

		helper.assertTrue(TotemOfUnendingItem.trySaveFromDeath(player, level.damageSources().generic()), "a plain fatal blow was not saved");
		helper.assertTrue(player.level() == beginning, "the save did not carry the player to The Beginning");
		// A relog loses vanilla's cooldowns; the save stays spent and its sweep comes back
		ItemStack totem = TotemOfUnendingItem.findInInventory(player);
		player.getCooldowns().removeCooldown(player.getCooldowns().getCooldownGroup(totem));
		helper.assertTrue(TotemOfUnendingItem.saveCooldownLeft(player) > BeginningTuning.UNENDING_SAVE_COOLDOWN_TICKS - 20, "save cooldown not stored");
		player.teleportTo(level, player.getX(), 200, player.getZ(), java.util.Set.of(), 0.0F, 0.0F, false);
		helper.assertFalse(TotemOfUnendingItem.trySaveFromDeath(player, level.damageSources().generic()), "saved again after a relog");
		TotemOfUnendingItem.restoreCooldownSweep(player);
		helper.assertTrue(player.getCooldowns().isOnCooldown(totem), "the cooldown sweep did not come back on join");
		helper.succeed();
	}

	/** Owner, 2026-12-18: Unending saves only from a hand or the hotbar, leaves 1 heart and clears every effect. */
	@GameTest(structure = TestSupport.FIELD, maxTicks = 40)
	public void unendingSavesOnlyFromHandOrHotbar(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		if (BeginningSanctuary.level(level.getServer()) == null) {
			helper.succeed();
			return;
		}
		BeginningSanctuary.onDimensionLinked(level.getServer(), BeginningTuning.OVERWORLD_ID, helper.absolutePos(BlockPos.ZERO));
		helper.assertTrue(BeginningTuning.UNENDING_SAVE_HEALTH == 2.0F, "a save should leave exactly 1 heart");

		ServerPlayer hotbar = TestSupport.survivalPlayer(helper);
		Inventory inv = hotbar.getInventory();
		inv.setSelectedSlot(0);
		inv.setItem(Inventory.getSelectionSize() + 11, new ItemStack(ModItems.TOTEM_OF_UNENDING));
		helper.assertFalse(TotemOfUnendingItem.trySaveFromDeath(hotbar, level.damageSources().generic()), "saved from the main inventory");
		helper.assertTrue(hotbar.level() == level, "a refused save still moved the player");
		inv.setItem(Inventory.getSelectionSize() + 11, ItemStack.EMPTY);
		inv.setItem(5, new ItemStack(ModItems.TOTEM_OF_UNENDING));
		hotbar.addEffect(new MobEffectInstance(MobEffects.POISON, 400));
		hotbar.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 400));
		hotbar.addEffect(new MobEffectInstance(MobEffects.SPEED, 400));
		helper.assertTrue(TotemOfUnendingItem.trySaveFromDeath(hotbar, level.damageSources().generic()), "not saved from the hotbar");
		helper.assertTrue(hotbar.getHealth() == BeginningTuning.UNENDING_SAVE_HEALTH, "health after a save: " + hotbar.getHealth());
		helper.assertTrue(hotbar.getActiveEffects().isEmpty(), "a save left effects on: " + hotbar.getActiveEffects());
		helper.assertTrue(inv.getItem(5).is(ModItems.TOTEM_OF_UNENDING), "the totem was used up");

		ServerPlayer offhand = TestSupport.survivalPlayer(helper);
		offhand.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ModItems.TOTEM_OF_UNENDING));
		helper.assertTrue(TotemOfUnendingItem.trySaveFromDeath(offhand, level.damageSources().generic()), "not saved from the offhand");
		helper.assertTrue(offhand.getHealth() == BeginningTuning.UNENDING_SAVE_HEALTH, "health after an offhand save: " + offhand.getHealth());

		level.getServer().getPlayerList().remove(hotbar);
		level.getServer().getPlayerList().remove(offhand);
		helper.succeed();
	}

	/** Owner, 2026-12-18: walking out to the end of the south stub shows "SIFT" once per approach, with a cooldown. */
	@GameTest(structure = TestSupport.FIELD, maxTicks = 200)
	public void siftTitleAtTheStubEnd(GameTestHelper helper) {
		ServerLevel beginning = BeginningSanctuary.level(helper.getLevel().getServer());
		if (beginning == null) {
			helper.succeed();
			return;
		}
		BlockPos end = BeginningSiftHint.stubEnd();
		helper.assertTrue(end.getX() == 0 && end.getZ() > BeginningTuning.PLAZA_RADIUS
				&& end.getZ() < BeginningTuning.GATE_DISTANCE - BeginningTuning.PLATFORM_HALF
				&& BeginningSanctuaryBuilder.sanctuaryLayout().containsKey(end), "the stub's end isn't on the south line: " + end);
		BeginningSanctuary.ensureReady(beginning);

		Vec3 out = new Vec3(end.getX() + 0.5, BeginningTuning.PLAZA_Y + 1, end.getZ() - 3 + 0.5);
		BlockPos spawn = BeginningSanctuaryBuilder.PLAZA_SPAWN;
		Vec3 plaza = new Vec3(spawn.getX() + 0.5, spawn.getY() + 0.1, spawn.getZ() + 0.5);
		ServerPlayer walker = TestSupport.survivalPlayer(helper);
		ServerPlayer stayer = TestSupport.survivalPlayer(helper);
		walker.teleportTo(beginning, out.x, out.y, out.z, java.util.Set.of(), 0.0F, 0.0F, false);
		stayer.teleportTo(beginning, plaza.x, plaza.y, plaza.z, java.util.Set.of(), 0.0F, 0.0F, false);

		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(beginning.getEntitiesOfClass(ServerPlayer.class, BeginningSiftHint.zone()).contains(walker),
						"the walker isn't found in the zone"))
				.thenExecute(() -> {
					BeginningSiftHint.clear();
					long t = beginning.getGameTime();
					List<ServerPlayer> first = BeginningSiftHint.check(beginning, t);
					helper.assertTrue(first.contains(walker), "no SIFT at the stub's end");
					helper.assertFalse(first.contains(stayer), "SIFT shown on the plaza");
					helper.assertFalse(BeginningSiftHint.check(beginning, t + 10).contains(walker), "SIFT repeated while still there");
					walker.teleportTo(beginning, plaza.x, plaza.y, plaza.z, java.util.Set.of(), 0.0F, 0.0F, false);
					BeginningSiftHint.check(beginning, t + 20);
					walker.teleportTo(beginning, out.x, out.y, out.z, java.util.Set.of(), 0.0F, 0.0F, false);
					helper.assertFalse(BeginningSiftHint.check(beginning, t + 30).contains(walker), "SIFT repeated on a quick return");
					walker.teleportTo(beginning, plaza.x, plaza.y, plaza.z, java.util.Set.of(), 0.0F, 0.0F, false);
					BeginningSiftHint.check(beginning, t + 40);
					walker.teleportTo(beginning, out.x, out.y, out.z, java.util.Set.of(), 0.0F, 0.0F, false);
					List<ServerPlayer> later = BeginningSiftHint.check(beginning, t + BeginningTuning.SIFT_HINT_COOLDOWN_TICKS + 50);
					helper.assertTrue(later.contains(walker), "no SIFT on a new approach after the cooldown");
					helper.assertFalse(later.contains(stayer), "SIFT shown on the plaza after the cooldown");
					BeginningSiftHint.clear();
					helper.getLevel().getServer().getPlayerList().remove(walker);
					helper.getLevel().getServer().getPlayerList().remove(stayer);
				})
				.thenSucceed();
	}

	/** Bug: return spots were world-wide, so one player's pocket gate moved everyone's exit. */
	@GameTest(structure = TestSupport.FIELD, maxTicks = 20)
	public void returnGatesArePerPlayer(GameTestHelper helper) {
		BeginningState state = BeginningState.get(helper.getLevel().getServer());
		// A dimension of its own, so the shared progression state other tests read stays as they expect
		Identifier dim = Identifier.fromNamespaceAndPath("bubbas_totems_artifacts-test", "return_gates");
		UUID a = UUID.randomUUID();
		UUID b = UUID.randomUUID();
		BlockPos world = new BlockPos(1, 70, 1);
		BeginningSanctuary.onDimensionLinked(helper.getLevel().getServer(), dim, world, a, false);
		BeginningSanctuary.onDimensionLinked(helper.getLevel().getServer(), dim, new BlockPos(500, 70, 500), b, true);
		helper.assertTrue(world.equals(state.getReturnGate(a, dim)), "player A's exit moved");
		helper.assertTrue(new BlockPos(500, 70, 500).equals(state.getReturnGate(b, dim)), "player B's pocket gate exit lost");
		helper.assertTrue(world.equals(state.getReturnGate(UUID.randomUUID(), dim)), "a pocket gate became everyone's fallback");
		helper.succeed();
	}

	/** The pocket gate is a centred 3x3 in open air ahead of the player. */
	@GameTest(structure = TestSupport.FIELD, maxTicks = 20)
	public void pocketGateIsACentred3x3(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos base = helper.absolutePos(new BlockPos(12, 1, 8));
		List<BlockPos> spots = TotemOfUnendingItem.pocketGateBlocks(level, base, Direction.Axis.X);
		helper.assertTrue(spots.size() == 9, "expected 9 open spots, got " + spots.size());
		helper.assertTrue(spots.contains(base.west()) && spots.contains(base.east().above(2)), "the 3x3 is not centred on its base");
		helper.assertTrue(BeginningTuning.UNENDING_POCKET_MIN_BLOCKS > 2, "pocket gate minimum is too low");
		helper.succeed();
	}

	/** Bugs: only player breaks healed; slab-on-slab and spots waiting to heal ate the placed block; restart kept placed blocks. */
	@GameTest(structure = TestSupport.FIELD, maxTicks = BeginningTuning.SELF_HEAL_TICKS + BeginningTuning.SANCTUARY_SWEEP_TICKS + 80)
	public void sanctuaryHealsEverything(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerLevel beginning = BeginningSanctuary.level(level.getServer());
		if (beginning == null) {
			helper.succeed();
			return;
		}
		BeginningSanctuary.ensureReady(beginning);
		// Keep the plaza loaded with nobody there, as a player standing in it would
		for (int cx = -1; cx <= 0; cx++) {
			for (int cz = -1; cz <= 0; cz++) {
				beginning.setChunkForced(cx, cz, true);
			}
		}
		io.github.bubba8587.shared.test.TestCleanup.whenDone(helper, () -> {
			for (int cx = -1; cx <= 0; cx++) {
				for (int cz = -1; cz <= 0; cz++) {
					beginning.setChunkForced(cx, cz, false);
				}
			}
		});
		ServerPlayer player = TestSupport.survivalPlayer(helper);
		helper.assertTrue(TheBeginning.refusedInBeginning(beginning, new ItemStack(Items.WATER_BUCKET)), "water bucket allowed in The Beginning");
		helper.assertTrue(TheBeginning.refusedInBeginning(beginning, new ItemStack(Items.ARMOR_STAND)), "armour stand allowed in The Beginning");
		helper.assertFalse(TheBeginning.refusedInBeginning(level, new ItemStack(Items.WATER_BUCKET)), "water bucket refused outside The Beginning");

		// A placed block still pending when the server stops comes down and goes back
		BlockPos loose = new BlockPos(5, BeginningTuning.PLAZA_Y + 3, 5);
		beginning.setBlock(loose, Blocks.DIRT.defaultBlockState(), Block.UPDATE_ALL);
		BeginningSelfHeal.onPlayerPlaced(beginning, loose, player, new ItemStack(Items.DIRT));
		BeginningSelfHeal.flushAndClear(beginning);
		helper.assertTrue(beginning.getBlockState(loose).isAir(), "a placed block outlived the server stop");
		helper.assertTrue(player.getInventory().countItem(Items.DIRT) == 1, "the stopped server kept the placed dirt");

		// Blown away with no player: a plaza block and a plinth (its rune comes back too)
		BlockPos plaza = new BlockPos(3, BeginningTuning.PLAZA_Y, 1);
		BlockState plazaState = BeginningSanctuaryBuilder.canonical(plaza, false);
		BeginningSanctuaryBuilder.Plinth plinth = BeginningSanctuaryBuilder.PLINTHS.getFirst();
		beginning.setBlock(plaza, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		beginning.setBlock(plinth.plinthPos(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);

		// A slab placed onto a sanctuary slab (a double slab) comes back and the sanctuary slab stays
		BlockPos slab = BeginningSanctuaryBuilder.sanctuaryLayout().entrySet().stream()
				.filter(e -> e.getValue().getBlock() instanceof SlabBlock && e.getValue().getValue(SlabBlock.TYPE) != SlabType.DOUBLE
						&& e.getKey().getX() >= -16 && e.getKey().getX() < 16 && e.getKey().getZ() >= -16 && e.getKey().getZ() < 16)
				.map(java.util.Map.Entry::getKey).findFirst().orElseThrow();
		BlockState slabState = BeginningSanctuaryBuilder.canonical(slab, false);
		helper.assertTrue(slabState != null && slabState.getBlock() instanceof SlabBlock, "no sanctuary slab: " + slabState);
		net.minecraft.world.item.Item slabItem = slabState.getBlock().asItem();
		beginning.setBlock(slab, slabState.setValue(SlabBlock.TYPE, SlabType.DOUBLE), Block.UPDATE_ALL);
		BeginningSelfHeal.onPlayerPlaced(beginning, slab, player, new ItemStack(slabItem));

		// A block placed into a spot waiting to heal comes back
		BlockPos broken = new BlockPos(-3, BeginningTuning.PLAZA_Y, 1);
		BlockState brokenState = beginning.getBlockState(broken);
		helper.assertTrue(BeginningSelfHeal.onPlayerBreaking(beginning, broken, brokenState), "a sanctuary break was not intercepted");
		beginning.setBlock(broken, Blocks.COBBLESTONE.defaultBlockState(), Block.UPDATE_ALL);
		BeginningSelfHeal.onPlayerPlaced(beginning, broken, player, new ItemStack(Items.COBBLESTONE));

		helper.succeedWhen(() -> {
			helper.assertTrue(beginning.getBlockState(plaza).equals(plazaState), "the plaza block did not heal");
			helper.assertTrue(beginning.getBlockState(plinth.plinthPos()).equals(BeginningSanctuaryBuilder.canonical(plinth.plinthPos(), false)),
					"the plinth did not heal");
			helper.assertTrue(Runes.at(beginning, plinth.plinthPos(), plinth.runeFace()) == plinth.runeId(), "the plinth's rune did not come back");
			helper.assertTrue(beginning.getBlockState(slab).equals(slabState), "the sanctuary slab was not put back as it was");
			helper.assertTrue(player.getInventory().countItem(slabItem) == 1, "the placed slab did not come back");
			helper.assertTrue(beginning.getBlockState(broken).equals(brokenState), "the broken block did not heal");
			helper.assertTrue(player.getInventory().countItem(Items.COBBLESTONE) == 1, "the block placed into a healing spot was lost");
		});
	}

	/** Old worlds: a 4x5 sanctuary gate is rebuilt as 5x5 with plain keystones on load. */
	@GameTest(structure = TestSupport.FIELD, maxTicks = 20)
	public void oldWorldGatesBecome5Wide(GameTestHelper helper) {
		ServerLevel beginning = BeginningSanctuary.level(helper.getLevel().getServer());
		if (beginning == null) {
			helper.succeed();
			return;
		}
		BeginningState state = BeginningState.get(helper.getLevel().getServer());
		BeginningSanctuary.ensureReady(beginning);
		BeginningSanctuaryBuilder.CardinalGate gate = BeginningSanctuaryBuilder.gateForDimension(BeginningTuning.NETHER_ID);
		// The old frame's right column (u = 3) stood where the new interior is
		BlockPos oldColumn = BeginningPatterns.at(gate.origin(), gate.axis(), 3, 2);
		beginning.setBlock(oldColumn, gate.frameBlock().defaultBlockState(), Block.UPDATE_ALL);
		Runes.set(beginning, oldColumn, gate.frontFace(), 5);
		state.markLayoutVersion(0);
		BeginningSanctuary.ensureReady(beginning);
		helper.assertFalse(state.needsLayoutMigration(), "migration did not finish");
		BlockState inside = beginning.getBlockState(oldColumn);
		helper.assertTrue(inside.isAir() || inside.is(ModBlocks.BEGINNING_PORTAL), "the old frame column still stands: " + inside);
		helper.assertTrue(Runes.at(beginning, oldColumn, gate.frontFace()) == Runes.BLANK, "the old column kept its rune");
		for (BlockPos kp : BeginningPatterns.keystonePositions(gate.origin(), gate.axis())) {
			helper.assertTrue(beginning.getBlockState(kp).is(gate.keystoneBlock()), "no keystone at " + kp);
		}
		helper.assertTrue(beginning.getBlockState(BeginningPatterns.at(gate.origin(), gate.axis(), 4, 2)).is(gate.frameBlock()), "no new right column");
		helper.succeed();
	}

	/**
	 * The Sifting statue stands from the start and heals back when broken; no south gate, a dissolving stub instead;
	 * Finality counts only the other eleven; an old world (layout 1) gets its statues moved to the 12 new plinths and
	 * its south gate, platform and bridge cleared.
	 */
	@GameTest(structure = TestSupport.FIELD, maxTicks = 20)
	public void siftingStatueDissolvingSouthAndMigration(GameTestHelper helper) {
		ServerLevel beginning = BeginningSanctuary.level(helper.getLevel().getServer());
		if (beginning == null) {
			helper.succeed();
			return;
		}
		BeginningState state = BeginningState.get(helper.getLevel().getServer());
		BeginningSanctuary.ensureReady(beginning);
		BeginningSanctuaryBuilder.Plinth sifting = BeginningSanctuaryBuilder.siftingPlinth();
		helper.assertTrue(beginning.getBlockState(sifting.statuePos()).equals(BeginningSanctuaryBuilder.siftingStatue()),
				"no Sifting statue: " + beginning.getBlockState(sifting.statuePos()));
		helper.assertTrue(BeginningSelfHeal.onPlayerBreaking(beginning, sifting.statuePos(), BeginningSanctuaryBuilder.siftingStatue()),
				"breaking the Sifting statue isn't caught by self-healing");

		// South: a stub, no gate or platform
		int y = BeginningTuning.PLAZA_Y;
		int d = BeginningTuning.GATE_DISTANCE;
		BlockPos stubStart = new BlockPos(0, y, BeginningTuning.PLAZA_RADIUS + 1);
		helper.assertTrue(BeginningSanctuaryBuilder.canonical(stubStart, false) != null
				&& beginning.getBlockState(stubStart).equals(BeginningSanctuaryBuilder.canonical(stubStart, false)), "no stub start");
		helper.assertTrue(beginning.getBlockState(new BlockPos(0, y, d)).isAir(), "the south platform still stands");
		helper.assertTrue(beginning.getBlockState(new BlockPos(-2, y + 1, d + 1)).isAir(), "the south gate still stands");
		long stub = BeginningSanctuaryBuilder.sanctuaryLayout().keySet().stream()
				.filter(p -> p.getZ() > BeginningTuning.PLAZA_RADIUS + 2 && p.getZ() < d - BeginningTuning.PLATFORM_HALF && Math.abs(p.getX()) <= 4
						&& p.getY() >= y - 4)
				.count();
		helper.assertTrue(stub > 8 && stub < 60, "the dissolving stub has " + stub + " blocks");

		// Finality counts the eleven others, never Sifting
		for (var p : BeginningSanctuaryBuilder.PLINTHS) {
			beginning.setBlock(p.statuePos(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		}
		helper.assertTrue(BeginningSanctuary.countMissingPlinths(beginning) == 11, "missing plinths " + BeginningSanctuary.countMissingPlinths(beginning));
		beginning.setBlock(sifting.statuePos(), BeginningSanctuaryBuilder.siftingStatue(), Block.UPDATE_ALL);

		// Old world: a Warding statue on its old plinth, the old south platform and gate
		BlockPos oldWarding = new BlockPos(4, y + 2, -7);
		beginning.setBlock(oldWarding.below(), Blocks.CHISELED_STONE_BRICKS.defaultBlockState(), Block.UPDATE_ALL);
		beginning.setBlock(oldWarding, TotemStatueBlock.stateFor(TotemType.WARDING), Block.UPDATE_ALL);
		beginning.setBlock(new BlockPos(0, y, d), Blocks.SEA_LANTERN.defaultBlockState(), Block.UPDATE_ALL);
		beginning.setBlock(new BlockPos(-2, y + 1, d + 1), Blocks.BRAIN_CORAL_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
		beginning.setBlock(new BlockPos(1, y, 20), Blocks.POLISHED_DEEPSLATE.defaultBlockState(), Block.UPDATE_ALL);
		beginning.setBlock(sifting.statuePos(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		state.markLayoutVersion(1);
		BeginningSanctuary.ensureReady(beginning);
		helper.assertFalse(state.needsLayoutMigration(), "migration did not finish");
		helper.assertTrue(beginning.getBlockState(oldWarding).isAir() && beginning.getBlockState(oldWarding.below()).isAir(), "the old plinth stays");
		BeginningSanctuaryBuilder.Plinth warding = BeginningSanctuaryBuilder.PLINTHS.stream().filter(p -> p.type() == TotemType.WARDING).findFirst().orElseThrow();
		BlockState moved = beginning.getBlockState(warding.statuePos());
		helper.assertTrue(moved.is(ModBlocks.TOTEM_STATUE) && TotemStatueBlock.type(moved) == TotemType.WARDING, "the Warding statue didn't move: " + moved);
		helper.assertTrue(beginning.getBlockState(new BlockPos(0, y, d)).isAir(), "the old south platform stays");
		helper.assertTrue(beginning.getBlockState(new BlockPos(-2, y + 1, d + 1)).isAir(), "the old south gate stays");
		BlockState stray = beginning.getBlockState(new BlockPos(1, y, 20));
		helper.assertTrue(stray.isAir() || BeginningSanctuaryBuilder.sanctuaryLayout().containsKey(new BlockPos(1, y, 20)), "the old bridge stays: " + stray);
		helper.assertTrue(beginning.getBlockState(sifting.statuePos()).equals(BeginningSanctuaryBuilder.siftingStatue()), "no Sifting statue after migration");
		beginning.setBlock(warding.statuePos(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		helper.succeed();
	}

	/**
	 * Layout 3 (the isles): a layout-2 world loses everything the old layout placed that the isles don't (its block
	 * clouds, the old deepslate rim) and keeps its statues; every hanging detail stands as built, and stays put when a
	 * player breaks what it hangs from.
	 */
	@GameTest(structure = TestSupport.FIELD, maxTicks = 20)
	public void islesMigrateAndHangingDetailsHold(GameTestHelper helper) {
		ServerLevel beginning = BeginningSanctuary.level(helper.getLevel().getServer());
		if (beginning == null) {
			helper.succeed();
			return;
		}
		BeginningState state = BeginningState.get(helper.getLevel().getServer());
		BeginningSanctuary.ensureReady(beginning);
		int y = BeginningTuning.PLAZA_Y;
		BlockPos cloud = new BlockPos(-22, 44, -18);
		BlockPos oldRim = new BlockPos(12, y - 2, 12);
		helper.assertTrue(BeginningSanctuaryBuilder.canonical(cloud, false) == null && BeginningSanctuaryBuilder.canonical(oldRim, false) == null,
				"test spots are part of the isles");
		beginning.setBlock(cloud, Blocks.SNOW_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
		beginning.setBlock(oldRim, Blocks.POLISHED_DEEPSLATE.defaultBlockState(), Block.UPDATE_ALL);
		BeginningSanctuaryBuilder.Plinth warding = BeginningSanctuaryBuilder.PLINTHS.stream().filter(p -> p.type() == TotemType.WARDING).findFirst().orElseThrow();
		beginning.setBlock(warding.statuePos(), TotemStatueBlock.stateFor(TotemType.WARDING), Block.UPDATE_ALL);
		state.markLayoutVersion(2);
		BeginningSanctuary.ensureReady(beginning);
		helper.assertFalse(state.needsLayoutMigration(), "migration did not finish");
		helper.assertTrue(beginning.getBlockState(cloud).isAir(), "an old block cloud stays");
		helper.assertTrue(beginning.getBlockState(oldRim).isAir(), "an old layout block stays");
		BlockState kept = beginning.getBlockState(warding.statuePos());
		helper.assertTrue(kept.is(ModBlocks.TOTEM_STATUE) && TotemStatueBlock.type(kept) == TotemType.WARDING, "the Warding statue was lost: " + kept);
		beginning.setBlock(warding.statuePos(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);

		// Every hanging or standing detail is in place as built
		int details = 0;
		for (var e : BeginningSanctuaryBuilder.sanctuaryLayout().entrySet()) {
			BlockState s = e.getValue();
			if (s.is(Blocks.POINTED_DRIPSTONE) || s.is(Blocks.PEARLESCENT_FROGLIGHT) || s.is(Blocks.IRON_CHAIN) || s.is(Blocks.HANGING_ROOTS)
					|| s.is(Blocks.WEEPING_VINES) || s.is(Blocks.CHORUS_FLOWER) || s.is(Blocks.END_ROD)) {
				details++;
				helper.assertTrue(beginning.getBlockState(e.getKey()).is(s.getBlock()), "a detail popped off at " + e.getKey() + ": "
						+ beginning.getBlockState(e.getKey()));
			}
		}
		helper.assertTrue(details > 10, "only " + details + " details");

		// A player breaking what hanging roots hang from leaves them hanging (no shape update, so nothing pops off or drops)
		BlockPos hanging = BeginningSanctuaryBuilder.sanctuaryLayout().entrySet().stream()
				.filter(e -> e.getValue().is(Blocks.HANGING_ROOTS) && BeginningSanctuaryBuilder.canonical(e.getKey().above(), false) != null)
				.map(java.util.Map.Entry::getKey).findFirst().orElseThrow();
		BlockPos support = hanging.above();
		BlockState supportState = beginning.getBlockState(support);
		helper.assertTrue(BeginningSelfHeal.onPlayerBreaking(beginning, support, supportState), "the support break was not intercepted");
		beginning.setBlock(support, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		helper.assertTrue(beginning.getBlockState(hanging).is(Blocks.HANGING_ROOTS), "the roots fell when their support broke");
		helper.assertTrue(beginning.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
				new net.minecraft.world.phys.AABB(hanging).inflate(3)).isEmpty(), "something dropped under the island");
		beginning.setBlock(support, supportState, Block.UPDATE_ALL);
		helper.succeed();
	}

	/** Bug: an explosion in The Beginning dropped sanctuary blocks as items; now they vanish with no drop and heal. */
	@GameTest(structure = TestSupport.FIELD, maxTicks = BeginningTuning.SELF_HEAL_TICKS + BeginningTuning.SANCTUARY_SWEEP_TICKS + 80)
	public void explosionsDropNothingAndHeal(GameTestHelper helper) {
		ServerLevel beginning = BeginningSanctuary.level(helper.getLevel().getServer());
		if (beginning == null) {
			helper.succeed();
			return;
		}
		BeginningSanctuary.ensureReady(beginning);
		int y = BeginningTuning.PLAZA_Y;
		BlockPos centre = new BlockPos(0, y, -BeginningTuning.PLAZA_RADIUS - 8);
		java.util.Map<BlockPos, BlockState> around = new java.util.HashMap<>();
		BlockPos.betweenClosed(centre.offset(-2, -2, -2), centre.offset(2, 1, 2)).forEach(p -> {
			BlockState c = BeginningSanctuaryBuilder.canonical(p, false);
			if (c != null) {
				around.put(p.immutable(), c);
			}
		});
		beginning.explode(null, centre.getX() + 0.5, y + 1.0, centre.getZ() + 0.5, 4.0F, net.minecraft.world.level.Level.ExplosionInteraction.TNT);
		net.minecraft.world.phys.AABB box = new net.minecraft.world.phys.AABB(centre).inflate(8);
		helper.assertTrue(beginning.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, box).isEmpty(),
				"the explosion dropped sanctuary blocks");
		helper.assertTrue(beginning.getBlockState(centre).isAir() && BeginningSelfHeal.isPending(centre), "the explosion left the deck or didn't queue its heal");
		helper.succeedWhen(() -> {
			helper.assertTrue(beginning.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, box).isEmpty(), "something dropped later");
			around.forEach((p, c) -> helper.assertTrue(beginning.getBlockState(p).is(c.getBlock()), "not healed at " + p));
		});
	}

	/** Bug: the sanctuary gates' runes must all be lit on the server (the client also lights them), keystones blank. */
	@GameTest(structure = TestSupport.FIELD, maxTicks = 20)
	public void revealedGateRunesAreLitAndKeystonesBlank(GameTestHelper helper) {
		ServerLevel beginning = BeginningSanctuary.level(helper.getLevel().getServer());
		if (beginning == null) {
			helper.succeed();
			return;
		}
		BeginningSanctuary.ensureReady(beginning);
		BeginningSanctuary.onDimensionVisited(helper.getLevel().getServer(), BeginningTuning.NETHER_ID);
		BeginningSanctuaryBuilder.CardinalGate gate = BeginningSanctuaryBuilder.gateForDimension(BeginningTuning.NETHER_ID);
		for (Direction face : BeginningPatterns.facesFor(gate.axis())) {
			for (BlockPos pos : BeginningPatterns.framePositions(gate.origin(), gate.axis())) {
				Runes.Carving c = carving(beginning, pos, face);
				helper.assertTrue(c != null && c.lit(), "gate rune not lit at " + pos + " " + face + ": " + c);
			}
			for (BlockPos kp : BeginningPatterns.keystonePositions(gate.origin(), gate.axis())) {
				helper.assertTrue(carving(beginning, kp, face) == null, "keystone carved at " + kp + " " + face);
			}
		}
		helper.succeed();
	}

	private static Runes.Carving carving(ServerLevel level, BlockPos pos, Direction face) {
		List<Runes.Carving> list = level.getChunkAt(pos).getAttached(io.github.bubba8587.bubbas_totems_artifacts.registry.ModAttachments.RUNES);
		if (list != null) {
			for (Runes.Carving c : list) {
				if (c.face() == face && c.pos().equals(pos)) {
					return c;
				}
			}
		}
		return null;
	}

	@GameTest(structure = TestSupport.FIELD, maxTicks = 80)
	public void progressionStateAndFinality(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BeginningState state = BeginningState.get(level.getServer());

		// 1. Double-back progression state: reveal -> link -> allAvailableDimensionsLinked
		BeginningSanctuary.onDimensionLinked(level.getServer(), BeginningTuning.OVERWORLD_ID, new BlockPos(0, 70, 0));
		if (!state.isRevealed(BeginningTuning.OVERWORLD_ID) || !state.isLinked(BeginningTuning.OVERWORLD_ID)) {
			helper.fail(Component.literal("Overworld should be revealed and linked"));
			return;
		}
		BeginningSanctuary.onDimensionVisited(level.getServer(), BeginningTuning.NETHER_ID);
		if (!state.isRevealed(BeginningTuning.NETHER_ID) || state.isLinked(BeginningTuning.NETHER_ID)) {
			helper.fail(Component.literal("Nether should be revealed only (not linked) after first visit"));
			return;
		}
		if (state.allAvailableDimensionsLinked()) {
			helper.fail(Component.literal("Should not report all dimensions linked before Nether and End are linked"));
			return;
		}
		BeginningSanctuary.onDimensionLinked(level.getServer(), BeginningTuning.NETHER_ID, new BlockPos(10, 64, 10));
		BeginningSanctuary.onDimensionLinked(level.getServer(), BeginningTuning.END_ID, new BlockPos(20, 64, 20));
		if (!state.allAvailableDimensionsLinked()) {
			helper.fail(Component.literal("All available dimensions should be linked now"));
			return;
		}

		// 2. If running on a server with datapack dimensions loaded, also check the live sanctuary & Finality
		ServerLevel beginning = BeginningSanctuary.level(level.getServer());
		if (beginning != null) {
			BeginningSanctuary.ensureReady(beginning);
			for (var plinth : BeginningSanctuaryBuilder.PLINTHS) {
				beginning.setBlock(plinth.statuePos(), plinth.type() == TotemType.SIFTING ? BeginningSanctuaryBuilder.siftingStatue()
						: TotemStatueBlock.stateFor(plinth.type()), Block.UPDATE_ALL);
				BeginningSanctuary.onStatuePlaced(beginning, plinth.statuePos(), plinth.type());
			}
			beginning.setBlock(BeginningSanctuaryBuilder.HEART_ALTAR_STATUE, TotemStatueBlock.stateFor(TotemType.BEGINNING), Block.UPDATE_ALL);
			BeginningSanctuary.onStatuePlaced(beginning, BeginningSanctuaryBuilder.HEART_ALTAR_STATUE, TotemType.BEGINNING);
			BlockState finalityStatue = beginning.getBlockState(BeginningSanctuaryBuilder.FINALITY_STATUE);
			if (!finalityStatue.is(ModBlocks.TOTEM_STATUE) || TotemStatueBlock.type(finalityStatue) != TotemType.UNENDING) {
				helper.fail(Component.literal("Expected Totem of Unending statue on Finality Island"));
				return;
			}
		}

		helper.succeed();
	}

	/** Wild Glimmers: one appears over the plaza, settles with a normal light, and ignores a player's right-click. */
	@GameTest(structure = TestSupport.FIELD, maxTicks = 600)
	public void wildGlimmersSettleAndIgnorePlayers(GameTestHelper helper) {
		ServerLevel beginning = BeginningSanctuary.level(helper.getLevel().getServer());
		if (beginning == null) {
			helper.succeed();
			return;
		}
		BeginningSanctuary.ensureReady(beginning);
		net.minecraft.world.phys.AABB plaza = new net.minecraft.world.phys.AABB(new BlockPos(0, BeginningTuning.PLAZA_Y, 0)).inflate(24);
		java.util.function.Supplier<List<GlimmerEntity>> wild = () -> beginning.getEntitiesOfClass(GlimmerEntity.class, plaza, g -> g.isAlive() && g.isWild());
		// The plaza, ticking (specs/quality/test-isolation.md)
		io.github.bubba8587.shared.test.TickingChunks.force(helper, beginning, io.github.bubba8587.shared.test.TickingChunks.of(plaza));
		helper.startSequence()
				.thenWaitUntil(() -> {
					BeginningGlimmers.topUp(beginning);
					helper.assertTrue(!wild.get().isEmpty(), "no wild Glimmer yet");
				})
				.thenWaitUntil(() -> {
					List<GlimmerEntity> found = wild.get();
					helper.assertTrue(!found.isEmpty(), "the wild Glimmer is gone from the plaza");
					GlimmerEntity g = found.getFirst();
					helper.assertTrue(g.state() == GlimmerEntity.State.SETTLED && g.lightStage() == 3 && g.litPos() != null
							&& beginning.getBlockState(g.litPos()).is(Blocks.LIGHT), "not settled and lit yet: " + g.state());
				})
				.thenExecute(() -> {
					List<GlimmerEntity> found = wild.get();
					helper.assertTrue(!found.isEmpty(), "the wild Glimmer is gone from the plaza");
					GlimmerEntity g = found.getFirst();
					ServerPlayer player = helper.makeMockServerPlayerInLevel();
					g.interact(player, InteractionHand.MAIN_HAND, g.position());
					helper.assertTrue(g.state() == GlimmerEntity.State.SETTLED && g.ownerUuid() == null, "a wild Glimmer listened to a player: " + g.state());
					player.discard();
					wild.get().forEach(net.minecraft.world.entity.Entity::discard);
				})
				.thenSucceed();
	}
}
