// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.test;

import io.github.bubba8587.bubbas_world_tweaks.WorldTweaksTuning;
import io.github.bubba8587.bubbas_world_tweaks.golem.tether.TetherGolem;
import io.github.bubba8587.bubbas_world_tweaks.golem.tether.TetherGolems;
import io.github.bubba8587.bubbas_world_tweaks.golem.tether.TetherLead;
import io.github.bubba8587.bubbas_world_tweaks.rope.HangingRopeBlock;
import io.github.bubba8587.bubbas_world_tweaks.rope.RopeAnchorEntity;
import io.github.bubba8587.bubbas_world_tweaks.rope.RopeSwingPhysics;
import io.github.bubba8587.bubbas_world_tweaks.rope.Ropes;
import io.github.bubba8587.bubbas_world_tweaks.rope.SwingingVineFeature;
import io.github.bubba8587.bubbas_world_tweaks.test.mixin.FloatingCheckAccess;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.LoomMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.TripWireHookBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Server GameTests for Loom weaving, Tripwire Hook & Leaf anchoring, inelastic swing, and vine snapping. */
public class RopeGameTest {

	@GameTest(maxTicks = 40)
	public void loomTurnsWoolIntoTwoRopeAndVineIntoSwingingVine(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		BlockPos loomPos = helper.absolutePos(new BlockPos(2, 1, 2));
		helper.setBlock(new BlockPos(2, 1, 2), Blocks.LOOM);

		LoomMenu menu = new LoomMenu(1, player.getInventory(), ContainerLevelAccess.create(helper.getLevel(), loomPos));
		helper.assertTrue(menu.getBannerSlot().mayPlace(new ItemStack(Items.WOOL.white())), "Loom should accept Wool");
		helper.assertTrue(menu.getBannerSlot().mayPlace(new ItemStack(Items.VINE)), "Loom should accept Vine");

		menu.getBannerSlot().set(new ItemStack(Items.WOOL.white(), 1));
		menu.slotsChanged(menu.getBannerSlot().container);
		ItemStack ropeOut = menu.getResultSlot().getItem();
		helper.assertTrue(ropeOut.is(Ropes.ROPE) && ropeOut.getCount() == WorldTweaksTuning.ROPE_LOOM_OUTPUT,
				"1 Wool should yield 2 Rope, got " + ropeOut);

		menu.getBannerSlot().set(new ItemStack(Items.VINE, 1));
		menu.slotsChanged(menu.getBannerSlot().container);
		ItemStack vineOut = menu.getResultSlot().getItem();
		helper.assertTrue(vineOut.is(Ropes.SWINGING_VINE) && vineOut.getCount() == WorldTweaksTuning.SWINGING_VINE_LOOM_OUTPUT,
				"1 Vine should yield 1 Swinging Vine, got " + vineOut);
		helper.succeed();
	}

	@GameTest(maxTicks = 60)
	public void ropeAttachesExtendsGathersAndSignalsHook(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos wallRel = new BlockPos(2, 4, 1);
		BlockPos hookRel = new BlockPos(2, 4, 2);
		BlockPos leafRel = new BlockPos(0, 4, 2);
		helper.setBlock(wallRel, Blocks.STONE);
		helper.setBlock(hookRel, Blocks.TRIPWIRE_HOOK.defaultBlockState().setValue(TripWireHookBlock.FACING, Direction.SOUTH));
		helper.setBlock(leafRel, Blocks.OAK_LEAVES);

		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Ropes.ROPE, 3));

		// Rope cannot attach to leaves
		InteractionResult leafRes = Ropes.onUseAnchor(player, level, helper.absolutePos(leafRel));
		helper.assertTrue(leafRes == InteractionResult.PASS, "Rope should not attach to leaves");

		// Attach Rope to Tripwire Hook -> hangs rope blocks down and pulls the hook down
		BlockPos hookAbs = helper.absolutePos(hookRel);
		InteractionResult hookRes = Ropes.onUseAnchor(player, level, hookAbs);
		helper.assertTrue(hookRes == InteractionResult.SUCCESS, "Rope should attach to Tripwire Hook");
		RopeAnchorEntity anchor = Ropes.findAnchorAt(level, hookAbs);
		helper.assertTrue(anchor != null && anchor.ropeLength() == WorldTweaksTuning.ROPE_SEGMENT_LENGTH, "expected 8-block rope");
		helper.assertTrue(!level.getBlockState(hookAbs).getValue(TripWireHookBlock.ATTACHED), "Tripwire Hook should show no tripwire string stub");
		helper.assertTrue(level.getBlockState(hookAbs.below()).is(Ropes.HANGING_ROPE), "hanging rope block should appear below hook");
		helper.assertTrue(level.getBlockState(hookAbs).getValue(TripWireHookBlock.POWERED), "a rope should pull its hook down");
		helper.assertTrue(!level.getBlockState(hookAbs.below()).is(BlockTags.CLIMBABLE), "a hanging rope is grabbed, not climbed as a ladder: must not be climbable");

		// The floor stops this rope short of its 8 blocks, so the hook takes no more Rope
		int before = player.getMainHandItem().getCount();
		InteractionResult blockedRes = Ropes.onUseAnchor(player, level, hookAbs);
		helper.assertTrue(blockedRes == InteractionResult.PASS && player.getMainHandItem().getCount() == before
				&& anchor.ropeLength() == WorldTweaksTuning.ROPE_SEGMENT_LENGTH, "a rope stopped short by a block should not take another Rope");

		// A rope hanging its full length extends +8 blocks
		RopeAnchorEntity free = Ropes.ROPE_ANCHOR.create(level, EntitySpawnReason.COMMAND);
		free.configure(hookAbs.above(40), false, 2, 0, false);
		free.deployHanging();
		BlockPos underEnd = hookAbs.above(40).below(3);
		level.setBlockAndUpdate(underEnd, Blocks.STONE.defaultBlockState());
		helper.assertTrue(!free.extend(), "a rope whose end rests on a block should not extend");
		level.setBlockAndUpdate(underEnd.below(), Blocks.STONE.defaultBlockState());
		level.setBlockAndUpdate(underEnd, Blocks.AIR.defaultBlockState());
		helper.assertTrue(free.extend() && free.ropeLength() == 2 + WorldTweaksTuning.ROPE_SEGMENT_LENGTH
				&& level.getBlockState(underEnd).is(Ropes.HANGING_ROPE), "one free block under the end is enough to extend");
		level.setBlockAndUpdate(underEnd.below(), Blocks.AIR.defaultBlockState());
		helper.assertTrue(free.extend() && free.ropeLength() == 2 + 2 * WorldTweaksTuning.ROPE_SEGMENT_LENGTH, "a free-hanging rope should extend by 8");
		free.clearHanging();
		free.discard();

		// Right-click hook with empty hand -> gathers 2 Rope back and clears hook
		player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		InteractionResult gatherRes = Ropes.onUseAnchor(player, level, hookAbs);
		helper.assertTrue(gatherRes == InteractionResult.SUCCESS, "empty hand on hook should gather rope");
		helper.assertTrue(!anchor.isAlive(), "anchor entity should be removed after gather");
		helper.assertTrue(!level.getBlockState(hookAbs).getValue(TripWireHookBlock.ATTACHED), "Tripwire Hook should detach after gather");
		helper.assertTrue(level.getBlockState(hookAbs.below()).isAir(), "hanging rope blocks should clear after gather");
		helper.assertTrue(!level.getBlockState(hookAbs).getValue(TripWireHookBlock.POWERED), "the hook should spring back once the rope is gone");
		helper.succeed();
	}

	@GameTest(maxTicks = 60)
	public void inelasticSwingClampsWithoutBounceAndSpansHooks(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos hookARel = new BlockPos(1, 4, 2);
		BlockPos hookBRel = new BlockPos(4, 4, 2);
		helper.setBlock(new BlockPos(1, 4, 1), Blocks.STONE);
		helper.setBlock(new BlockPos(4, 4, 1), Blocks.STONE);
		helper.setBlock(hookARel, Blocks.TRIPWIRE_HOOK.defaultBlockState().setValue(TripWireHookBlock.FACING, Direction.SOUTH));
		helper.setBlock(hookBRel, Blocks.TRIPWIRE_HOOK.defaultBlockState().setValue(TripWireHookBlock.FACING, Direction.SOUTH));
		BlockPos hookAAbs = helper.absolutePos(hookARel);
		BlockPos hookBAbs = helper.absolutePos(hookBRel);

		RopeAnchorEntity anchor = Ropes.ROPE_ANCHOR.create(level, EntitySpawnReason.COMMAND);
		helper.assertTrue(anchor != null, "failed to create RopeAnchorEntity");
		anchor.configure(hookAAbs, false, 3, 0, false);
		level.addFreshEntity(anchor);
		anchor.deployHanging();

		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		Vec3 aPt = anchor.anchorPoint();
		// Position player beyond the 3-block rope length with outward downward velocity
		player.setPos(aPt.x, aPt.y - 4.0, aPt.z);
		player.setOnGround(false);
		helper.assertTrue(anchor.startSwing(player), "player should start swinging");
		RopeSwingPhysics.tick(player);
		player.setPos(aPt.x, aPt.y - 6.5, aPt.z);
		player.setDeltaMovement(0.3, -0.6, 0.0);

		RopeSwingPhysics.tick(player);
		double dist = player.position().add(0.0, player.getBbHeight() * 0.75, 0.0).distanceTo(aPt);
		helper.assertTrue(dist <= anchor.heldLength() + 0.05, "inelastic pendulum should clamp to rope length 3.0 plus slack, got " + dist);
		helper.assertTrue(Math.abs(player.getDeltaMovement().y) < 0.05,
				"inelastic constraint should remove outward radial velocity without bouncing back, vy=" + player.getDeltaMovement().y);
		helper.assertTrue(player.getDeltaMovement().x > 0.2, "tangential swing velocity should be preserved");

		// Attach held end to second Tripwire Hook -> SPANNED
		InteractionResult spanRes = Ropes.onUseAnchor(player, level, hookBAbs);
		helper.assertTrue(spanRes == InteractionResult.SUCCESS, "clicking second hook while swinging should span");
		helper.assertTrue(anchor.mode() == RopeAnchorEntity.MODE_SPANNED, "expected SPANNED mode");
		helper.assertTrue(hookBAbs.equals(anchor.farAnchorPos()), "expected farAnchorPos to be hook B");
		helper.succeed();
	}

	@GameTest(maxTicks = 60)
	public void fragileNaturalSwingingVineSnapsMidSwingDroppingNothing(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos leafRel = new BlockPos(2, 4, 2);
		helper.setBlock(leafRel, Blocks.JUNGLE_LEAVES.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true));
		BlockPos leafAbs = helper.absolutePos(leafRel);

		RopeAnchorEntity vine = Ropes.ROPE_ANCHOR.create(level, EntitySpawnReason.CHUNK_GENERATION);
		helper.assertTrue(vine != null, "failed to create Swinging Vine");
		vine.configure(leafAbs, true, 4, 100, true);
		level.addFreshEntity(vine);
		vine.deployHanging();
		helper.assertTrue(level.getBlockState(leafAbs.below()).is(Ropes.HANGING_VINE), "Swinging Vine should attach to leaves");

		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		Vec3 pt = vine.anchorPoint();
		player.setPos(pt.x, pt.y - 2.0, pt.z);
		player.setOnGround(false);
		helper.assertTrue(vine.startSwing(player), "player should start swinging on fragile vine");
		helper.onEachTick(vine::markTaut);

		// Should stay intact initially, then snap after VINE_BREAK_DELAY_TICKS (~1 s) dropping nothing
		helper.runAfterDelay(5, () -> helper.assertTrue(vine.isAlive(), "fragile vine should not snap instantaneously"));
		helper.succeedWhen(() -> {
			helper.assertTrue(level.getBlockState(leafAbs).is(Blocks.JUNGLE_LEAVES), "leaf anchor should still be intact");
			helper.assertTrue(!vine.isAlive(), "100%-break vine should snap after ~1 second of swinging");
			helper.assertTrue(RopeSwingPhysics.activeSwing(player) == null, "player should be released when vine snaps");
			int dropped = level.getEntitiesOfClass(ItemEntity.class, new AABB(leafAbs).inflate(6.0),
					e -> e.getItem().is(Ropes.SWINGING_VINE)).size();
			helper.assertTrue(dropped == 0, "snapped natural vine should drop nothing, found " + dropped);
		});
	}

	@GameTest(maxTicks = 20)
	public void anExtendedNaturalVineStaysNaturalAndGathersItselfPlusWhatWasAdded(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos leafAbs = helper.absolutePos(new BlockPos(2, 1, 2)).above(40);
		level.setBlockAndUpdate(leafAbs, Blocks.JUNGLE_LEAVES.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true));
		RopeAnchorEntity vine = Ropes.ROPE_ANCHOR.create(level, EntitySpawnReason.CHUNK_GENERATION);
		helper.assertTrue(vine != null, "failed to create Swinging Vine");
		vine.configure(leafAbs, true, 11, 25, true);
		vine.deployHanging();
		helper.assertTrue(vine.gatherCount() == 1, "a natural vine gathers as one, got " + vine.gatherCount());
		helper.assertTrue(vine.extend() && vine.ropeLength() == 11 + WorldTweaksTuning.ROPE_SEGMENT_LENGTH, "a natural vine should extend by 8");
		helper.assertTrue(vine.isNatural() && vine.breakChance() == 25, "extended, it should stay natural and keep its snap chance");
		helper.assertTrue(vine.gatherCount() == 2, "one natural plus one paid should gather as 2, got " + vine.gatherCount());
		vine.clearHanging();
		vine.discard();
		level.setBlockAndUpdate(leafAbs, Blocks.AIR.defaultBlockState());
		helper.succeed();
	}

	@GameTest(maxTicks = 40)
	public void brokenRopeKeepsItsShorterLengthWhenGrabbed(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos leaf = helper.absolutePos(new BlockPos(2, 7, 2));
		level.setBlock(leaf, Blocks.OAK_LEAVES.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true), 3);
		RopeAnchorEntity rope = Ropes.ROPE_ANCHOR.create(level, EntitySpawnReason.COMMAND);
		rope.snapTo(leaf.getX() + 0.5, leaf.getY(), leaf.getZ() + 0.5);
		rope.configure(leaf, true, 5, 0, false);
		level.addFreshEntity(rope);
		rope.deployHanging();
		helper.assertTrue(level.getBlockState(leaf.below(5)).is(Ropes.HANGING_VINE), "a 5 long rope should hang 5 blocks");
		level.destroyBlock(leaf.below(3), false);
		helper.runAfterDelay(5, () -> {
			helper.assertTrue(rope.ropeLength() == 2, "a rope cut at its 3rd block should be 2 long, was " + rope.ropeLength());
			helper.assertTrue(level.getBlockState(leaf.below(4)).isAir(), "the rope under the cut should fall away");
			ServerPlayer player = helper.makeMockServerPlayerInLevel();
			player.setPos(Vec3.atBottomCenterOf(leaf.below(3)));
			helper.assertTrue(rope.startSwing(player), "the cut rope's end should be grabbable");
			helper.assertTrue(rope.ropeLength() == 2, "grabbed, a cut rope should stay 2 long, was " + rope.ropeLength());
			rope.stopSwing();
			helper.assertTrue(level.getBlockState(leaf.below(2)).is(Ropes.HANGING_VINE) && !level.getBlockState(leaf.below(3)).is(Ropes.HANGING_VINE),
					"let go, it should hang 2 blocks again");
			rope.clearHanging();
			rope.discard();
			level.setBlock(leaf, Blocks.AIR.defaultBlockState(), 3);
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 40)
	public void aRopeGrabbedInTheAirHoldsWhereItWasGrabbed(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos leaf = helper.absolutePos(new BlockPos(2, 7, 2));
		level.setBlock(leaf, Blocks.OAK_LEAVES.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true), 3);
		RopeAnchorEntity rope = Ropes.ROPE_ANCHOR.create(level, EntitySpawnReason.COMMAND);
		rope.configure(leaf, true, 5, 0, false);
		level.addFreshEntity(rope);
		rope.deployHanging();
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		Vec3 pt = rope.anchorPoint();
		double hand = player.getBbHeight() * 0.75;
		player.setPos(pt.x, pt.y - 3.0 - hand, pt.z);
		player.setOnGround(false);
		helper.assertTrue(rope.startSwing(player), "the rope should be grabbable in the air");
		RopeSwingPhysics.tick(player);
		helper.assertTrue(Math.abs(rope.grip() - 3.0) < 0.05, "the grip should be where the hands were, got " + rope.grip());
		player.setPos(pt.x + 0.5, pt.y - 5.0 - hand, pt.z);
		player.setDeltaMovement(0.3, -0.5, 0.0);
		RopeSwingPhysics.tick(player);
		double dist = player.position().add(0.0, hand, 0.0).distanceTo(pt);
		helper.assertTrue(Math.abs(dist - 3.0) < 0.05, "falling past the grip, the rope should hold at 3 blocks, got " + dist);
		helper.assertTrue(player.getDeltaMovement().x > 0.2, "sideways speed should carry into the swing, got " + player.getDeltaMovement().x);
		rope.stopSwing();
		rope.discard();
		level.setBlock(leaf, Blocks.AIR.defaultBlockState(), 3);
		helper.succeed();
	}

	/**
	 * A connected player's own client runs its rope: the server never pulls it, and when the client latched its grip lower than
	 * the server did (a round trip later, mid-fall), the server's grip follows the client's hands out, up to the rope's length.
	 */
	@GameTest(maxTicks = 40)
	public void theServerFollowsAConnectedPlayersGrip(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos leaf = helper.absolutePos(new BlockPos(2, 7, 2));
		level.setBlock(leaf, Blocks.OAK_LEAVES.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true), 3);
		RopeAnchorEntity rope = Ropes.ROPE_ANCHOR.create(level, EntitySpawnReason.COMMAND);
		rope.configure(leaf, true, 5, 0, false);
		level.addFreshEntity(rope);
		rope.deployHanging();
		var cookie = net.minecraft.server.network.CommonListenerCookie.createInitial(
				new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "test-client-player"), false);
		ServerPlayer player = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation());
		net.minecraft.network.Connection connection = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
		new io.netty.channel.embedded.EmbeddedChannel(connection);
		level.getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
		try {
			helper.assertTrue(RopeSwingPhysics.clientDrives(player), "a plain connected ServerPlayer is driven by its client");
			helper.assertFalse(RopeSwingPhysics.clientDrives(helper.makeMockServerPlayerInLevel()), "a mock player is driven by the server");
			Vec3 pt = rope.anchorPoint();
			double hand = player.getBbHeight() * 0.75;
			player.setPos(pt.x, pt.y - 3.0 - hand, pt.z);
			player.setOnGround(false);
			helper.assertTrue(rope.startSwing(player), "the rope should be grabbable in the air");
			RopeSwingPhysics.tick(player);
			helper.assertTrue(Math.abs(rope.grip() - 3.0) < 0.05, "the server latches the grip where the hands were, got " + rope.grip());
			Vec3 lower = new Vec3(pt.x + 0.5, pt.y - 4.5 - hand, pt.z);
			player.setPos(lower);
			RopeSwingPhysics.tick(player);
			helper.assertTrue(player.position().distanceTo(lower) < 1.0e-6, "the server leaves the client's position alone, moved to " + player.position());
			double dist = lower.add(0.0, hand, 0.0).distanceTo(pt);
			helper.assertTrue(Math.abs(rope.grip() - dist) < 0.05, "the server's grip follows the client's hands out to " + dist + ", got " + rope.grip());
			player.setPos(pt.x, pt.y - 8.0 - hand, pt.z);
			RopeSwingPhysics.tick(player);
			helper.assertTrue(Math.abs(rope.grip() - rope.heldLength()) < 1.0e-6, "the grip never passes the rope's length, got " + rope.grip());
			helper.assertTrue(RopeSwingPhysics.activeSwing(player) == rope, "a hand within reach keeps the rope");
		} finally {
			rope.stopSwing();
			rope.discard();
			level.getServer().getPlayerList().remove(player);
			level.setBlock(leaf, Blocks.AIR.defaultBlockState(), 3);
		}
		helper.succeed();
	}

	@GameTest(maxTicks = 40)
	public void aRopeNeverHaulsItsHolderThroughABlock(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos leaf = helper.absolutePos(new BlockPos(2, 7, 2));
		level.setBlock(leaf, Blocks.OAK_LEAVES.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true), 3);
		RopeAnchorEntity rope = Ropes.ROPE_ANCHOR.create(level, EntitySpawnReason.COMMAND);
		rope.configure(leaf, true, 5, 0, false);
		level.addFreshEntity(rope);
		rope.deployHanging();
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		Vec3 pt = rope.anchorPoint();
		double hand = player.getBbHeight() * 0.75;
		player.setPos(pt.x, pt.y - 4.0 - hand, pt.z);
		player.setOnGround(false);
		helper.assertTrue(rope.startSwing(player), "the rope should be grabbable in the air");
		RopeSwingPhysics.tick(player);
		BlockPos lid = leaf.below(3);
		level.setBlock(lid, Blocks.STONE.defaultBlockState(), 3);
		rope.setGrip(2.0);
		RopeSwingPhysics.tick(player);
		helper.assertTrue(player.getBoundingBox().maxY <= lid.getY() + 1.0e-4, "climbing under a block should stop at it, head at " + player.getBoundingBox().maxY);
		helper.assertTrue(rope.grip() > 3.4, "the grip should stay where the block stopped the climb, got " + rope.grip());
		rope.stopSwing();
		rope.discard();
		level.setBlock(lid, Blocks.AIR.defaultBlockState(), 3);
		level.setBlock(leaf, Blocks.AIR.defaultBlockState(), 3);
		helper.succeed();
	}

	@GameTest(maxTicks = 40)
	public void aPlayerHungFromAMovingPointSwingsFreelyAtAFixedLength(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		player.setOnGround(false);
		Vec3 point = Vec3.atCenterOf(helper.absolutePos(new BlockPos(2, 7, 2)));
		double hand = player.getBbHeight() * 0.75;
		player.setPos(point.x, point.y - 2.0 - hand, point.z);
		player.setDeltaMovement(0.2, 0.0, 0.0);
		RopeSwingPhysics.hangFrom(player, point, 3.2);
		helper.assertTrue(Math.abs(player.getDeltaMovement().x - 0.2) < 1.0e-6, "inside the lead's length the player should be left alone");
		player.setPos(point.x, point.y - 3.2 - hand, point.z);
		Vec3 moved = point.add(1.0, 0.0, 0.0);
		RopeSwingPhysics.hangFrom(player, moved, 3.2);
		double dist = player.position().add(0.0, hand, 0.0).distanceTo(moved);
		helper.assertTrue(Math.abs(dist - 3.2) < 0.01, "a moved point should carry the player along at the lead's length, got " + dist);
		Vec3 vel = player.getDeltaMovement();
		Vec3 out = player.position().add(0.0, hand, 0.0).subtract(moved).normalize();
		helper.assertTrue(vel.dot(out) < 1.0e-6 && vel.horizontalDistance() > 0.15, "the player should keep their sideways swing and lose only the speed along the lead, got " + vel);
		helper.succeed();
	}

	/** The swing's drag keeps more speed than plain air only in plain air: never while gliding (exponential runaway) or in lava. */
	@GameTest(maxTicks = 40)
	public void noGlidingOnARopeOrLeadAndNoSwingDragOutOfPlainAir(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.ELYTRA));
		Vec3 point = Vec3.atCenterOf(helper.absolutePos(new BlockPos(2, 8, 2)));
		double hand = player.getBbHeight() * 0.75;
		player.setPos(point.x + 1.0, point.y - 3.5 - hand, point.z);
		player.setOnGround(false);
		player.startFallFlying();
		helper.assertTrue(player.isFallFlying() && !RopeSwingPhysics.isHanging(player), "a gliding player is not hanging (the swing drag assumes plain air)");
		player.setDeltaMovement(1.5, 0.0, 0.0);
		RopeSwingPhysics.hangFrom(player, point, 3.2);
		helper.assertTrue(!player.isFallFlying(), "a taut lead should end a glide");
		helper.assertTrue(player.getDeltaMovement().horizontalDistance() <= 1.5 * WorldTweaksTuning.ROPE_SWING_DRAG / RopeSwingPhysics.VANILLA_AIR_DRAG + 1.0e-6,
				"one tick on a lead adds at most the swing drag's make-up for air, got " + player.getDeltaMovement());

		BlockPos leaf = helper.absolutePos(new BlockPos(2, 7, 2));
		level.setBlock(leaf, Blocks.OAK_LEAVES.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true), 3);
		RopeAnchorEntity rope = Ropes.ROPE_ANCHOR.create(level, EntitySpawnReason.COMMAND);
		rope.configure(leaf, true, 3, 0, false);
		level.addFreshEntity(rope);
		rope.deployHanging();
		Vec3 pt = rope.anchorPoint();
		player.setPos(pt.x, pt.y - 2.0 - hand, pt.z);
		player.setOnGround(false);
		helper.assertTrue(rope.startSwing(player), "the rope should be taken");
		player.startFallFlying();
		RopeSwingPhysics.tick(player);
		helper.assertTrue(!player.isFallFlying(), "holding a rope should end a glide");
		helper.assertTrue(!player.tryToStartFallFlying(), "holding a rope, a glide can't start");
		rope.stopSwing();
		rope.clearHanging();
		rope.discard();
		level.setBlock(leaf, Blocks.AIR.defaultBlockState(), 3);

		BlockPos lava = new BlockPos(1, 2, 1);
		helper.setBlock(lava, Blocks.LAVA);
		player.setPos(helper.absoluteVec(Vec3.atBottomCenterOf(lava)));
		player.setOnGround(false);
		player.baseTick();
		helper.assertTrue(player.isInLava() && !RopeSwingPhysics.isHanging(player), "in lava the rope takes no weight and adds no swing drag");
		helper.setBlock(lava, Blocks.AIR);
		helper.succeed();
	}

	@GameTest(maxTicks = 40)
	public void aRopeIsTakenOnlyFromWithinReachAndIsNeverLongerThanItsLength(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos leaf = helper.absolutePos(new BlockPos(2, 7, 2));
		level.setBlock(leaf, Blocks.OAK_LEAVES.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true), 3);
		RopeAnchorEntity rope = Ropes.ROPE_ANCHOR.create(level, EntitySpawnReason.COMMAND);
		rope.configure(leaf, true, 3, 0, false);
		level.addFreshEntity(rope);
		rope.deployHanging();
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		Vec3 pt = rope.anchorPoint();
		double hand = player.getBbHeight() * 0.75;
		double far = rope.heldLength() + WorldTweaksTuning.ROPE_GRAB_REACH + 0.3;
		player.setPos(pt.x + far, pt.y - hand, pt.z);
		helper.assertTrue(!rope.startSwing(player) && rope.mode() == RopeAnchorEntity.MODE_HANGING, "a rope further off than its grab reach should not be taken");
		for (boolean grounded : new boolean[] {false, true}) {
			player.setPos(pt.x + 1.0, pt.y - rope.heldLength() - 1.0 - hand, pt.z);
			player.setOnGround(grounded);
			helper.assertTrue(rope.startSwing(player), "a rope within its grab reach should be taken");
			RopeSwingPhysics.tick(player);
			double dist = player.position().add(0.0, hand, 0.0).distanceTo(pt);
			helper.assertTrue(dist <= rope.heldLength() + 0.01, "taken from just past its length (on the ground: " + grounded + "), the player should be drawn in to the rope's length, got " + dist);
			rope.stopSwing();
			rope.clearHanging();
			rope.deployHanging();
		}
		rope.clearHanging();
		rope.discard();
		level.setBlock(leaf, Blocks.AIR.defaultBlockState(), 3);
		helper.succeed();
	}

	@GameTest(maxTicks = 40)
	public void flyingTheRopeNeverHoldsYouAndSlipsPastItsLength(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos leaf = helper.absolutePos(new BlockPos(2, 7, 2));
		level.setBlock(leaf, Blocks.OAK_LEAVES.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true), 3);
		RopeAnchorEntity rope = Ropes.ROPE_ANCHOR.create(level, EntitySpawnReason.COMMAND);
		rope.configure(leaf, true, 3, 0, false);
		level.addFreshEntity(rope);
		rope.deployHanging();
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.CREATIVE);
		player.getAbilities().flying = true;
		Vec3 pt = rope.anchorPoint();
		double hand = player.getBbHeight() * 0.75;
		player.setPos(pt.x, pt.y - 2.0 - hand, pt.z);
		player.setOnGround(false);
		helper.assertTrue(rope.startSwing(player), "a flying player should be able to take the rope");
		Vec3 inside = new Vec3(pt.x + 1.0, pt.y - 2.5 - hand, pt.z);
		player.setPos(inside);
		RopeSwingPhysics.tick(player);
		helper.assertTrue(player.position().distanceTo(inside) < 1.0e-4 && rope.mode() == RopeAnchorEntity.MODE_SWINGING, "flying inside the rope's length, it should neither move nor drop the player");
		player.setPos(pt.x + 6.0, pt.y - hand, pt.z);
		RopeSwingPhysics.tick(player);
		double out = player.position().add(0.0, hand, 0.0).distanceTo(pt);
		helper.assertTrue(Math.abs(out - rope.heldLength()) < 0.01 && rope.mode() == RopeAnchorEntity.MODE_SWINGING, "flying past its length, the rope should hold its end back at exactly its length and stay in the hand, got " + out);
		BlockPos farLeaf = leaf.offset(3, -1, 3);
		level.setBlock(farLeaf, Blocks.OAK_LEAVES.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true), 3);
		player.setPos(farLeaf.getX() + 3.5, farLeaf.getY() - 2.0, farLeaf.getZ() + 3.5);
		for (int i = 0; i < 5; i++) {
			RopeSwingPhysics.tick(player);
		}
		helper.assertTrue(rope.mode() == RopeAnchorEntity.MODE_SWINGING, "held back on the far side of a second anchor, the rope should stay in the hand");
		helper.assertTrue(rope.attachFarEnd(farLeaf), "a second anchor a diagonal 4.4 blocks off should take a 3-block rope's end from a flying player");
		level.setBlock(farLeaf, Blocks.AIR.defaultBlockState(), 3);
		rope.clearHanging();
		rope.discard();
		level.setBlock(leaf, Blocks.AIR.defaultBlockState(), 3);
		helper.succeed();
	}

	@GameTest(maxTicks = 40)
	public void aReleasedRopeCanBeGrabbedWhileItSettles(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos leaf = helper.absolutePos(new BlockPos(2, 7, 2));
		level.setBlock(leaf, Blocks.OAK_LEAVES.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true), 3);
		RopeAnchorEntity rope = Ropes.ROPE_ANCHOR.create(level, EntitySpawnReason.COMMAND);
		rope.configure(leaf, true, 4, 0, false);
		level.addFreshEntity(rope);
		rope.deployHanging();
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setPos(Vec3.atBottomCenterOf(leaf.below(5)).add(2.5, 0.0, 0.0));
		helper.assertTrue(rope.startSwing(player), "the rope's end should be grabbable");
		rope.stopSwing();
		helper.assertTrue(rope.mode() == RopeAnchorEntity.MODE_SETTLING, "let go off to one side, the rope should sway back");
		helper.runAfterDelay(8, () -> {
			helper.assertTrue(rope.isPickable() && rope.position().distanceTo(rope.settlingEnd(0.0F)) < 1.0, "settling, its loose end should be there to grab");
			helper.assertTrue(rope.interact(player, InteractionHand.MAIN_HAND, Vec3.ZERO) == InteractionResult.SUCCESS
					&& rope.mode() == RopeAnchorEntity.MODE_SWINGING, "right-clicking the swaying end should grab it");
			helper.assertTrue(rope.position().distanceTo(Vec3.atCenterOf(leaf)) < 0.1, "grabbed, the anchor should be back on its block");
			rope.discard();
			level.setBlock(leaf, Blocks.AIR.defaultBlockState(), 3);
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 40)
	public void ropeHangsThroughWaterAndLeavesItBehind(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos leaf = helper.absolutePos(new BlockPos(2, 7, 2));
		level.setBlock(leaf, Blocks.OAK_LEAVES.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true), 3);
		for (BlockPos wall : BlockPos.betweenClosed(leaf.offset(-1, -4, -1), leaf.offset(1, -3, 1))) {
			level.setBlock(wall, wall.getX() == leaf.getX() && wall.getZ() == leaf.getZ() ? Blocks.WATER.defaultBlockState() : Blocks.GLASS.defaultBlockState(), 3);
		}
		RopeAnchorEntity rope = Ropes.ROPE_ANCHOR.create(level, EntitySpawnReason.COMMAND);
		rope.configure(leaf, true, 5, 0, false);
		level.addFreshEntity(rope);
		rope.deployHanging();
		helper.runAfterDelay(10, () -> {
			net.minecraft.world.level.block.state.BlockState wet = level.getBlockState(leaf.below(3));
			helper.assertTrue(wet.is(Ropes.HANGING_VINE) && wet.getValue(HangingRopeBlock.WATERLOGGED), "the rope should hang through water, waterlogged: " + wet);
			helper.assertTrue(level.getBlockState(leaf.below(5)).is(Ropes.HANGING_VINE), "and carry on below the water");
			rope.clearHanging();
			helper.assertTrue(level.getBlockState(leaf.below(3)).is(Blocks.WATER) && level.getBlockState(leaf.below(2)).isAir(), "gathered, it should leave the water as it was");
			rope.discard();
			for (BlockPos wall : BlockPos.betweenClosed(leaf.offset(-1, -4, -1), leaf.offset(1, 0, 1))) {
				level.setBlock(wall, Blocks.AIR.defaultBlockState(), 3);
			}
			helper.succeed();
		});
	}

	/**
	 * A dedicated server with allow-flight=false kicks a player whose moves float for 80 ticks. The client's move sets the floating
	 * flag (forced here: the test server allows flight); vanilla's own player tick then counts and kicks. Hanging still on a rope or
	 * carried on a Tether Golem's lead for 200 ticks, the count never builds; a player held by nothing reaches 60 of the 80.
	 */
	@GameTest(maxTicks = 140)
	public void heldUpPlayersAreNotKickedForFloating(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer loose = helper.makeMockServerPlayerInLevel();
		loose.setGameMode(GameType.SURVIVAL);
		Vec3 air = helper.absoluteVec(new Vec3(6.5, 4.0, 6.5));
		loose.snapTo(air.x, air.y, air.z, 0.0F, 0.0F);
		FloatingCheckAccess looseCheck = (FloatingCheckAccess) loose.connection;
		for (int i = 0; i < 60; i++) {
			looseCheck.bwtTest$setClientIsFloating(true);
			helper.assertFalse(looseCheck.bwtTest$tickPlayer(), "kicked before the 80 ticks");
		}
		helper.assertTrue(looseCheck.bwtTest$aboveGroundTickCount() == 60,
				"held by nothing, the floating count should build as vanilla's does, got " + looseCheck.bwtTest$aboveGroundTickCount());

		BlockPos leaf = helper.absolutePos(new BlockPos(2, 7, 2));
		level.setBlock(leaf, Blocks.OAK_LEAVES.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true), 3);
		RopeAnchorEntity rope = Ropes.ROPE_ANCHOR.create(level, EntitySpawnReason.COMMAND);
		rope.configure(leaf, true, 5, 0, false);
		level.addFreshEntity(rope);
		rope.deployHanging();
		ServerPlayer hanger = helper.makeMockServerPlayerInLevel();
		hanger.setGameMode(GameType.SURVIVAL);
		Vec3 pt = rope.anchorPoint();
		hanger.snapTo(pt.x, pt.y - 3.0 - hanger.getBbHeight() * 0.75, pt.z, 0.0F, 0.0F);
		hanger.setOnGround(false);
		helper.assertTrue(rope.startSwing(hanger), "the rope should be grabbable in the air");
		FloatingCheckAccess hangerCheck = (FloatingCheckAccess) hanger.connection;
		for (int i = 0; i < 200; i++) {
			hangerCheck.bwtTest$setClientIsFloating(true);
			helper.assertFalse(hangerCheck.bwtTest$tickPlayer(), "kicked for floating while hanging on a rope, tick " + i);
		}
		helper.assertTrue(RopeSwingPhysics.holdsRope(hanger), "still on the rope after 200 ticks");
		helper.assertTrue(hangerCheck.bwtTest$aboveGroundTickCount() <= 1, "on a rope the count should never build, got " + hangerCheck.bwtTest$aboveGroundTickCount());
		rope.stopSwing();
		rope.discard();
		level.setBlock(leaf, Blocks.AIR.defaultBlockState(), 3);

		BlockPos baseRel = new BlockPos(0, 1, 0);
		helper.setBlock(baseRel, Blocks.LODESTONE);
		TetherGolem golem = helper.spawn(TetherGolems.TETHER_GOLEM, new BlockPos(5, 6, 5));
		golem.setBasePos(helper.absolutePos(baseRel));
		ServerPlayer rider = helper.makeMockServerPlayerInLevel();
		rider.setGameMode(GameType.SURVIVAL);
		Vec3 below = helper.absoluteVec(new Vec3(5.5, 3.5, 5.5));
		rider.snapTo(below.x, below.y, below.z, 0.0F, 0.0F);
		golem.setLeashedTo(rider, true);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(TetherLead.carrier(rider) == golem, "waiting for the trip to carry the rider: " + golem.state()))
				.thenExecute(() -> {
					FloatingCheckAccess riderCheck = (FloatingCheckAccess) rider.connection;
					for (int i = 0; i < 200; i++) {
						riderCheck.bwtTest$setClientIsFloating(true);
						helper.assertFalse(riderCheck.bwtTest$tickPlayer(), "kicked for floating while carried on a Tether Golem's lead, tick " + i);
					}
					helper.assertTrue(riderCheck.bwtTest$aboveGroundTickCount() <= 1, "carried, the count should never build, got " + riderCheck.bwtTest$aboveGroundTickCount());
					golem.removeLeash();
				})
				.thenSucceed();
	}

	private static BlockPos leafAt(GameTestHelper helper, BlockPos rel) {
		BlockPos abs = helper.absolutePos(rel);
		helper.getLevel().setBlock(abs, Blocks.OAK_LEAVES.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true), 3);
		return abs;
	}

	/** A natural vine only spans where its sag and leaf curtain have room, not just its straight line. */
	@GameTest(maxTicks = 20)
	public void aNaturalVineNeedsRoomUnderItsSag(GameTestHelper helper) {
		BlockPos a = leafAt(helper, new BlockPos(1, 6, 1));
		BlockPos b = leafAt(helper, new BlockPos(6, 6, 1));
		helper.assertTrue(SwingingVineFeature.hasClearSpan(helper.getLevel(), a, b), "open air under the span should be clear");
		helper.setBlock(new BlockPos(4, 4, 1), Blocks.STONE);
		helper.assertTrue(!SwingingVineFeature.hasClearSpan(helper.getLevel(), a, b),
				"a block 2 under the line, where the vine sags and its curtain hangs, should refuse the span");
		helper.succeed();
	}

	/** Unhooking a span's end the player can't take (already holding another rope) changes nothing. */
	@GameTest(maxTicks = 20)
	public void aRefusedUnhookLeavesTheSpanAsItWas(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos a = leafAt(helper, new BlockPos(1, 6, 1));
		BlockPos b = leafAt(helper, new BlockPos(6, 6, 1));
		RopeAnchorEntity span = Ropes.ROPE_ANCHOR.create(level, EntitySpawnReason.COMMAND);
		span.configureSpan(a, b, true, 0, false);
		level.addFreshEntity(span);
		BlockPos other = leafAt(helper, new BlockPos(3, 6, 5));
		RopeAnchorEntity held = Ropes.ROPE_ANCHOR.create(level, EntitySpawnReason.COMMAND);
		held.configure(other, true, 8, 0, false);
		level.addFreshEntity(held);
		held.deployHanging();
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setPos(Vec3.atBottomCenterOf(other.below(3)));
		helper.assertTrue(held.startSwing(player), "the player should take the hanging vine");
		helper.assertTrue(!span.detachEndToSwing(a, player), "holding one vine, the player should not take a second");
		helper.assertTrue(span.mode() == RopeAnchorEntity.MODE_SPANNED && span.anchorPos().equals(a) && span.farAnchorPos().equals(b),
				"the span should keep both its ends, is " + span.anchorPos() + " to " + span.farAnchorPos() + " mode " + span.mode());
		held.stopSwing();
		held.gather(null);
		span.gather(null);
		helper.succeed();
	}

	/** Clicking a rope out of reach does nothing at all: a glide goes on. */
	@GameTest(maxTicks = 20)
	public void aRopeOutOfReachDoesNotEndAGlide(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos leaf = leafAt(helper, new BlockPos(1, 6, 1));
		RopeAnchorEntity rope = Ropes.ROPE_ANCHOR.create(level, EntitySpawnReason.COMMAND);
		rope.configure(leaf, true, 2, 0, false);
		level.addFreshEntity(rope);
		rope.deployHanging();
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.ELYTRA));
		player.setPos(Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(7, 2, 7))));
		player.startFallFlying();
		helper.assertTrue(player.isFallFlying(), "the player should be gliding");
		helper.assertTrue(!rope.startSwing(player), "a rope out of reach should not be taken");
		helper.assertTrue(player.isFallFlying(), "a rope out of reach should not end the glide");
		rope.gather(null);
		helper.succeed();
	}
}
