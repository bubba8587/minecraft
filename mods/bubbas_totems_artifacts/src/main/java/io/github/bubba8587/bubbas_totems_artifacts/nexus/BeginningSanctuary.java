// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.nexus;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import io.github.bubba8587.bubbas_totems_artifacts.advancement.EventTrigger;
import io.github.bubba8587.bubbas_totems_artifacts.chisel.Runes;
import io.github.bubba8587.bubbas_totems_artifacts.registry.ModBlocks;
import io.github.bubba8587.bubbas_totems_artifacts.statue.TotemStatueBlock;
import io.github.bubba8587.bubbas_totems_artifacts.statue.TotemType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Builds and maintains the open-air floating sanctuary in The Beginning, its self-healing, and Finality. */
public final class BeginningSanctuary {
	private static final int Y = BeginningTuning.SANCTUARY_Y;
	public static final BlockPos HEART_ALTAR_STATUE = new BlockPos(0, Y + 2, 0);
	public static final BlockPos FINALITY_STATUE = new BlockPos(0, Y + 14, -41);

	/** The 11 outer-ring plinth statue positions, one for each non-Beginning/non-Unending Totem Statue. */
	public static final List<TotemType> RING_TOTEMS = List.of(
			TotemType.WARDING, TotemType.KEEPING, TotemType.GATHERING,
			TotemType.FORTIFICATION, TotemType.GROWTH, TotemType.SEEKING,
			TotemType.END, TotemType.HERDING, TotemType.CLEAR_SKIES,
			TotemType.NORTH_WIND, TotemType.UNDYING);

	private static final BlockPos[] RING_PLINTH_TOPS = {
			new BlockPos(2, Y + 2, -6), new BlockPos(5, Y + 2, -5), new BlockPos(6, Y + 2, -2),
			new BlockPos(6, Y + 2, 2), new BlockPos(5, Y + 2, 5), new BlockPos(2, Y + 2, 6),
			new BlockPos(-2, Y + 2, 6), new BlockPos(-5, Y + 2, 5), new BlockPos(-6, Y + 2, 2),
			new BlockPos(-6, Y + 2, -2), new BlockPos(-5, Y + 2, -5)
	};

	private static final Map<DimensionSlot, BeginningGates.Frame> GATES = new EnumMap<>(DimensionSlot.class);
	static {
		GATES.put(DimensionSlot.OVERWORLD, new BeginningGates.Frame(new BlockPos(-2, Y, -22), Direction.Axis.X));
		GATES.put(DimensionSlot.NETHER, new BeginningGates.Frame(new BlockPos(22, Y, -2), Direction.Axis.Z));
		GATES.put(DimensionSlot.END, new BeginningGates.Frame(new BlockPos(-22, Y, -2), Direction.Axis.Z));
		GATES.put(DimensionSlot.SIFT, new BeginningGates.Frame(new BlockPos(-2, Y, 22), Direction.Axis.X));
	}

	private record PendingRevert(BlockPos pos, BlockState restoreTo, @Nullable UUID returnTo, ItemStack returnItem, long dueTick) {
	}

	private static final Map<BlockPos, BlockState> BLUEPRINT = new LinkedHashMap<>();
	private static final Map<BlockPos, BlockState> FINALITY_BLUEPRINT = new LinkedHashMap<>();
	private static final List<PendingRevert> PENDING_REVERTS = new ArrayList<>();
	private static boolean blueprintsReady;

	private BeginningSanctuary() {
	}

	public static BeginningGates.Frame gate(DimensionSlot slot) {
		return GATES.get(slot);
	}

	public static Vec3 arrivalPos(DimensionSlot slot) {
		return switch (slot) {
			case OVERWORLD -> new Vec3(0.0, Y + 1.0, -19.0);
			case NETHER -> new Vec3(19.0, Y + 1.0, 0.0);
			case END -> new Vec3(-19.0, Y + 1.0, 0.0);
			case SIFT -> new Vec3(0.0, Y + 1.0, 19.0);
		};
	}

	public static float arrivalYaw(DimensionSlot slot) {
		return switch (slot) {
			case OVERWORLD -> 0.0F;
			case NETHER -> 90.0F;
			case END -> -90.0F;
			case SIFT -> 180.0F;
		};
	}

	public static Vec3 centerSpawn() {
		return new Vec3(0.5, Y + 1.0, 3.5);
	}

	public static boolean isRingPlinthTop(BlockPos pos) {
		for (BlockPos p : RING_PLINTH_TOPS) {
			if (p.equals(pos)) {
				return true;
			}
		}
		return false;
	}

	public static @Nullable DimensionSlot gateSlotAt(BlockPos portalPos) {
		for (Map.Entry<DimensionSlot, BeginningGates.Frame> entry : GATES.entrySet()) {
			if (entry.getValue().interiorBlocks().contains(portalPos)) {
				return entry.getKey();
			}
		}
		return null;
	}

	/** Ensures the sanctuary is built and all gates reflect current visited/linked progression. */
	public static void ensureReady(ServerLevel beginning) {
		ensureBlueprints();
		MinecraftServer server = beginning.getServer();
		if (!BeginningState.read(server).sanctuaryBuilt()) {
			for (Map.Entry<BlockPos, BlockState> e : BLUEPRINT.entrySet()) {
				beginning.setBlock(e.getKey(), e.getValue(), 2);
			}
			carveSanctuaryFloorRunes(beginning);
			BeginningState.markSanctuaryBuilt(server);
		}
		if (BeginningState.read(server).finalityUnlocked()) {
			placeFinalityBridgeBlocks(beginning, false);
		}
		syncGates(beginning);
	}

	/** Syncs the 4 cardinal gate frames with visited blueprints (glowing runes) and linked white portals. */
	public static void syncGates(ServerLevel beginning) {
		MinecraftServer server = beginning.getServer();
		long seed = server.overworld().getSeed();
		for (DimensionSlot slot : DimensionSlot.values()) {
			BeginningGates.Frame frame = GATES.get(slot);
			boolean visited = BeginningState.isVisited(server, slot);
			boolean linked = BeginningState.isLinked(server, slot);
			if (visited) {
				int[] pattern = BeginningPatterns.pattern(seed, slot);
				Direction face = slot.cardinal().getOpposite();
				for (int i = 0; i < BeginningPatterns.FRAME_COUNT; i++) {
					int[] uv = BeginningPatterns.SLOTS[i];
					BlockPos bp = frame.at(uv[0], uv[1]);
					if (Runes.at(beginning, bp, face) != pattern[i]) {
						Runes.set(beginning, bp, face, pattern[i]);
					}
					Runes.light(beginning, bp, face, true, linked ? frame.center() : null, false);
				}
			}
			BlockState interior = linked
					? ModBlocks.BEGINNING_PORTAL.defaultBlockState().setValue(BeginningPortalBlock.AXIS, frame.axis())
					: Blocks.AIR.defaultBlockState();
			for (BlockPos p : frame.interiorBlocks()) {
				if (!beginning.getBlockState(p).equals(interior)) {
					beginning.setBlock(p, interior, 3);
				}
			}
		}
	}

	/** True when all 11 distinct outer-ring Totem Statues are standing on the 11 outer plinths. */
	public static boolean allRingStatuesPlaced(ServerLevel beginning) {
		List<TotemType> found = new ArrayList<>();
		for (BlockPos top : RING_PLINTH_TOPS) {
			BlockState state = beginning.getBlockState(top);
			if (state.is(ModBlocks.TOTEM_STATUE)) {
				TotemType type = TotemStatueBlock.type(state);
				if (RING_TOTEMS.contains(type) && !found.contains(type)) {
					found.add(type);
				}
			}
		}
		return found.size() == RING_TOTEMS.size();
	}

	/** Validates and handles a statue placed in The Beginning. Returns false if the placement should be refused/reverted. */
	public static boolean onStatuePlaced(ServerLevel beginning, BlockPos pos, TotemType type, @Nullable ServerPlayer placer) {
		MinecraftServer server = beginning.getServer();
		if (pos.equals(HEART_ALTAR_STATUE)) {
			if (type != TotemType.BEGINNING || !allRingStatuesPlaced(beginning) || !BeginningState.allAvailableLinked(server)) {
				// Refused: return the totem to the player's inventory.
				beginning.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
				giveBack(beginning, pos, placer, new ItemStack(type.item()));
				beginning.playSound(null, pos, SoundEvents.SCULK_CATALYST_BLOOM, SoundSource.BLOCKS, 0.7F, 0.5F);
				beginning.sendParticles(ParticleTypes.REVERSE_PORTAL, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 16, 0.3, 0.3, 0.3, 0.05);
				return false;
			}
			triggerFinality(beginning, placer);
			return true;
		}
		if (isRingPlinthTop(pos) && RING_TOTEMS.contains(type)) {
			beginning.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0F, 1.2F);
			beginning.sendParticles(ParticleTypes.ENCHANT, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 18, 0.3, 0.4, 0.3, 0.2);
			return true;
		}
		// Any statue placed off a plinth pops back to the player after SELF_HEAL_TICKS.
		schedulePlacedRevert(beginning, pos, placer, new ItemStack(type.item()));
		return true;
	}

	private static void triggerFinality(ServerLevel beginning, @Nullable ServerPlayer trigger) {
		MinecraftServer server = beginning.getServer();
		boolean firstTime = !BeginningState.read(server).finalityUnlocked();
		BeginningState.markFinalityUnlocked(server);
		placeFinalityBridgeBlocks(beginning, firstTime);
		if (firstTime) {
			beginning.playSound(null, HEART_ALTAR_STATUE, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.BLOCKS, 1.0F, 0.9F);
			beginning.playSound(null, HEART_ALTAR_STATUE, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.0F, 1.0F);
			beginning.sendParticles(ParticleTypes.END_ROD, 0.5, Y + 2.5, 0.5, 80, 4.0, 2.0, 4.0, 0.05);
			for (ServerPlayer player : beginning.players()) {
				EventTrigger.award(player, "the_beginning_finality");
			}
			if (trigger != null) {
				EventTrigger.award(trigger, "the_beginning_finality");
			}
		}
	}

	private static void placeFinalityBridgeBlocks(ServerLevel beginning, boolean spawnTotem) {
		ensureBlueprints();
		for (Map.Entry<BlockPos, BlockState> e : FINALITY_BLUEPRINT.entrySet()) {
			if (!beginning.getBlockState(e.getKey()).equals(e.getValue())) {
				beginning.setBlock(e.getKey(), e.getValue(), 3);
			}
		}
		if (spawnTotem && beginning.getBlockState(FINALITY_STATUE).isAir()) {
			beginning.setBlock(FINALITY_STATUE, TotemStatueBlock.stateFor(TotemType.UNENDING)
					.setValue(TotemStatueBlock.FACING, Direction.SOUTH), 3);
		}
	}

	/** Schedules a player-placed non-sacred block to break and return to them after SELF_HEAL_TICKS. */
	public static void schedulePlacedRevert(ServerLevel beginning, BlockPos pos, @Nullable ServerPlayer placer, ItemStack stack) {
		long due = beginning.getGameTime() + BeginningTuning.SELF_HEAL_TICKS;
		BlockState restore = expectedState(beginning.getServer(), pos);
		PENDING_REVERTS.add(new PendingRevert(pos.immutable(), restore, placer != null ? placer.getUUID() : null, stack.copy(), due));
	}

	/** Handles a sanctuary block broken by a player: drops nothing and schedules it to ripple back. */
	public static boolean onSanctuaryBlockBreak(ServerLevel beginning, BlockPos pos, BlockState state) {
		// Statues on plinths, Heart Altar, or Finality Island can be picked up normally.
		if (state.is(ModBlocks.TOTEM_STATUE)) {
			return true;
		}
		BlockState expected = expectedState(beginning.getServer(), pos);
		if (!expected.isAir()) {
			beginning.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
			long due = beginning.getGameTime() + BeginningTuning.SELF_HEAL_TICKS;
			PENDING_REVERTS.add(new PendingRevert(pos.immutable(), expected, null, ItemStack.EMPTY, due));
			return false;
		}
		return true;
	}

	/** Ticks self-healing reverts and void rescue inside The Beginning. */
	public static void tick(ServerLevel beginning) {
		long now = beginning.getGameTime();
		if (!PENDING_REVERTS.isEmpty()) {
			Iterator<PendingRevert> it = PENDING_REVERTS.iterator();
			while (it.hasNext()) {
				PendingRevert rev = it.next();
				if (now < rev.dueTick()) {
					continue;
				}
				it.remove();
				beginning.setBlock(rev.pos(), rev.restoreTo(), 3);
				beginning.sendParticles(ParticleTypes.REVERSE_PORTAL, rev.pos().getX() + 0.5, rev.pos().getY() + 0.5, rev.pos().getZ() + 0.5,
						8, 0.25, 0.25, 0.25, 0.02);
				beginning.playSound(null, rev.pos(), SoundEvents.SCULK_CATALYST_BLOOM, SoundSource.BLOCKS, 0.35F, 0.6F);
				if (!rev.returnItem().isEmpty()) {
					ServerPlayer target = rev.returnTo() != null ? beginning.getServer().getPlayerList().getPlayer(rev.returnTo()) : null;
					giveBack(beginning, rev.pos(), target, rev.returnItem());
				}
			}
		}
		for (ServerPlayer player : beginning.players()) {
			if (player.getY() < BeginningTuning.VOID_RESCUE_Y && net.minecraft.world.entity.EntitySelector.NO_SPECTATORS.test(player)) {
				Vec3 to = centerSpawn();
				player.teleport(new TeleportTransition(beginning, to, Vec3.ZERO, 0.0F, 0.0F, Relative.ROTATION, TeleportTransition.DO_NOTHING));
				player.resetFallDistance();
				beginning.sendParticles(ParticleTypes.END_ROD, to.x, to.y + 0.8, to.z, 20, 0.4, 0.6, 0.4, 0.03);
				beginning.playSound(null, to.x, to.y, to.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.7F, 1.3F);
			}
		}
	}

	private static void giveBack(ServerLevel level, BlockPos pos, @Nullable ServerPlayer player, ItemStack stack) {
		if (player != null && !player.isRemoved()) {
			if (!player.getInventory().add(stack)) {
				level.addFreshEntity(new ItemEntity(level, player.getX(), player.getY() + 0.5, player.getZ(), stack));
			}
			return;
		}
		level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, stack));
	}

	private static BlockState expectedState(MinecraftServer server, BlockPos pos) {
		ensureBlueprints();
		BlockState state = BLUEPRINT.get(pos);
		if (state != null) {
			return state;
		}
		if (BeginningState.read(server).finalityUnlocked()) {
			BlockState fin = FINALITY_BLUEPRINT.get(pos);
			if (fin != null) {
				return fin;
			}
		}
		return Blocks.AIR.defaultBlockState();
	}

	private static void carveSanctuaryFloorRunes(ServerLevel beginning) {
		long seed = beginning.getServer().overworld().getSeed();
		int[] ow = BeginningPatterns.pattern(seed, DimensionSlot.OVERWORLD);
		// Subtle glowing decorative rune ring around the Heart Altar and bridge steps.
		for (int i = 0; i < RING_PLINTH_TOPS.length; i++) {
			BlockPos plinth = RING_PLINTH_TOPS[i].below();
			Runes.set(beginning, plinth, Direction.UP, ow[i % ow.length]);
			Runes.light(beginning, plinth, Direction.UP, true, null, false);
		}
		for (int d = 10; d <= 16; d += 3) {
			for (Direction dir : Direction.Plane.HORIZONTAL) {
				BlockPos p = new BlockPos(dir.getStepX() * d, Y, dir.getStepZ() * d);
				Runes.set(beginning, p, Direction.UP, ow[(d + dir.get2DDataValue()) % ow.length]);
				Runes.light(beginning, p, Direction.UP, true, null, false);
			}
		}
	}

	private static void ensureBlueprints() {
		if (blueprintsReady) {
			return;
		}
		blueprintsReady = true;
		// Central open-air circular plaza (radius 8).
		int r = BeginningTuning.PLAZA_RADIUS;
		for (BlockPos p : BlockPos.betweenClosed(-r, Y, -r, r, Y, r)) {
			int x = p.getX();
			int z = p.getZ();
			int d2 = x * x + z * z;
			if (d2 > r * r) {
				continue;
			}
			BlockState top;
			if (d2 >= (r - 1) * (r - 1) + 4) {
				top = ((x + z) & 1) == 0 ? Blocks.GOLD_BLOCK.defaultBlockState() : Blocks.SMOOTH_QUARTZ.defaultBlockState();
			} else if (((x + z) & 1) == 0) {
				top = Blocks.CALCITE.defaultBlockState();
			} else {
				top = Blocks.POLISHED_TUFF.defaultBlockState();
			}
			BLUEPRINT.put(p.immutable(), top);
			BLUEPRINT.put(p.below(), Blocks.POLISHED_TUFF.defaultBlockState());
			if (d2 <= (r - 2) * (r - 2)) {
				BLUEPRINT.put(p.below(2), Blocks.STONE_BRICKS.defaultBlockState());
			}
		}
		// Central Heart Altar dais (3x3 at Y+1).
		for (BlockPos p : BlockPos.betweenClosed(-1, Y + 1, -1, 1, Y + 1, 1)) {
			int dx = p.getX();
			int dz = p.getZ();
			if (dx == 0 && dz == 0) {
				BLUEPRINT.put(p.immutable(), Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState());
			} else if (dx == 0 || dz == 0) {
				BLUEPRINT.put(p.immutable(), Blocks.EMERALD_BLOCK.defaultBlockState());
			} else {
				BLUEPRINT.put(p.immutable(), Blocks.AMETHYST_BLOCK.defaultBlockState());
				BLUEPRINT.put(p.above(), Blocks.AMETHYST_CLUSTER.defaultBlockState());
			}
		}
		// 11 outer-ring Totem plinths.
		for (BlockPos top : RING_PLINTH_TOPS) {
			BLUEPRINT.put(top.below(), Blocks.POLISHED_TUFF.defaultBlockState());
		}
		// 4 cardinal bridges (distance 9..17) and 7x7 dimension gate platforms (centred at 21).
		for (DimensionSlot slot : DimensionSlot.values()) {
			Direction dir = slot.cardinal();
			Direction side = dir.getClockWise();
			for (int d = r + 1; d <= r + BeginningTuning.BRIDGE_LENGTH; d++) {
				for (int s = -1; s <= 1; s++) {
					BlockPos p = new BlockPos(dir.getStepX() * d + side.getStepX() * s, Y, dir.getStepZ() * d + side.getStepZ() * s);
					BlockState b = s == 0 ? Blocks.POLISHED_TUFF.defaultBlockState()
							: (d == r + 1 || d == r + BeginningTuning.BRIDGE_LENGTH ? Blocks.GOLD_BLOCK.defaultBlockState() : Blocks.SMOOTH_QUARTZ.defaultBlockState());
					BLUEPRINT.put(p, b);
				}
			}
			int cx = dir.getStepX() * 21;
			int cz = dir.getStepZ() * 21;
			int h = BeginningTuning.GATE_PLATFORM_HALF;
			BlockState platBlock = platformBlock(slot);
			for (BlockPos p : BlockPos.betweenClosed(cx - h, Y, cz - h, cx + h, Y, cz + h)) {
				BLUEPRINT.put(p.immutable(), platBlock);
				if (Math.abs(p.getX() - cx) <= 2 && Math.abs(p.getZ() - cz) <= 2) {
					BLUEPRINT.put(p.below(), Blocks.POLISHED_TUFF.defaultBlockState());
				}
			}
			// Standing 4x5 gate frame.
			BeginningGates.Frame frame = GATES.get(slot);
			BlockState edge = gateFrameBlock(slot);
			BlockState corner = gateCornerBlock(slot);
			for (int[] uv : BeginningPatterns.SLOTS) {
				boolean isCorner = (uv[0] == 0 || uv[0] == 3) && (uv[1] == 0 || uv[1] == 4);
				BLUEPRINT.put(frame.at(uv[0], uv[1]), isCorner ? corner : edge);
			}
		}

		// Floating static clouds drifting around the bottom of The Beginning (Y=56..63).
		int[][] cloudCenters = {
				{ -26, 60, -24, 6, 4 }, { 26, 58, -22, 7, 5 }, { -28, 62, 22, 6, 5 }, { 28, 59, 24, 7, 4 },
				{ 0, 56, -34, 8, 5 }, { 0, 57, 34, 8, 5 }, { -36, 61, 0, 6, 7 }, { 36, 58, 0, 6, 7 },
				{ -14, 55, -14, 5, 4 }, { 14, 56, 14, 5, 4 }, { -14, 57, 14, 4, 5 }, { 14, 55, -14, 4, 5 },
				{ -42, 63, -18, 7, 5 }, { 42, 60, 18, 7, 5 }, { -18, 59, -44, 6, 5 }, { 18, 61, 44, 6, 5 }
		};
		BlockState cloudCore = Blocks.SNOW_BLOCK.defaultBlockState();
		BlockState cloudEdge = Blocks.GLASS.defaultBlockState();
		for (int[] c : cloudCenters) {
			int cx = c[0], cy = c[1], cz = c[2], rx = c[3], rz = c[4];
			for (BlockPos p : BlockPos.betweenClosed(cx - rx, cy, cz - rz, cx + rx, cy + 1, cz + rz)) {
				double nx = (p.getX() - cx) / (double) rx;
				double nz = (p.getZ() - cz) / (double) rz;
				double d2 = nx * nx + nz * nz;
				if (d2 > 1.0) {
					continue;
				}
				if (p.getY() == cy + 1 && d2 > 0.45) {
					continue;
				}
				BLUEPRINT.putIfAbsent(p.immutable(), d2 > 0.65 || p.getY() == cy + 1 ? cloudEdge : cloudCore);
			}
		}

		// 5th ascending bridge behind the North Overworld gate (walk around Z=-22, then climb North to Finality Island).
		for (BlockPos p : BlockPos.betweenClosed(-2, Y, -25, 2, Y, -23)) {
			FINALITY_BLUEPRINT.put(p.immutable(), Blocks.SMOOTH_QUARTZ.defaultBlockState());
		}
		BlockState stairNorth = Blocks.SMOOTH_QUARTZ_STAIRS.defaultBlockState()
				.setValue(net.minecraft.world.level.block.StairBlock.FACING, Direction.NORTH);
		for (int step = 0; step < 12; step++) {
			int z = -26 - step;
			int y = Y + 1 + step;
			for (int x = -1; x <= 1; x++) {
				BlockState b = x == 0 ? stairNorth
						: (step % 3 == 0 ? Blocks.GOLD_BLOCK.defaultBlockState() : Blocks.SMOOTH_QUARTZ.defaultBlockState());
				FINALITY_BLUEPRINT.put(new BlockPos(x, y, z), b);
				FINALITY_BLUEPRINT.put(new BlockPos(x, y - 1, z), Blocks.POLISHED_TUFF.defaultBlockState());
			}
		}
		int fy = Y + 12;
		int fz = -41;
		for (BlockPos p : BlockPos.betweenClosed(-4, fy, fz - 4, 4, fy, fz + 4)) {
			int dx = p.getX();
			int dz = p.getZ() - fz;
			int d2 = dx * dx + dz * dz;
			if (d2 > 16) {
				continue;
			}
			BlockState top = d2 >= 12 ? Blocks.GOLD_BLOCK.defaultBlockState()
					: (((dx + dz) & 1) == 0 ? Blocks.SMOOTH_QUARTZ.defaultBlockState() : Blocks.CALCITE.defaultBlockState());
			FINALITY_BLUEPRINT.put(p.immutable(), top);
			if (d2 <= 9) {
				FINALITY_BLUEPRINT.put(p.below(), Blocks.POLISHED_TUFF.defaultBlockState());
			}
		}
		FINALITY_BLUEPRINT.put(new BlockPos(0, fy + 1, fz), Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState());
	}

	private static BlockState platformBlock(DimensionSlot slot) {
		return switch (slot) {
			case OVERWORLD -> Blocks.GRASS_BLOCK.defaultBlockState();
			case NETHER -> Blocks.POLISHED_BLACKSTONE.defaultBlockState();
			case END -> Blocks.END_STONE_BRICKS.defaultBlockState();
			case SIFT -> Blocks.PRISMARINE.defaultBlockState();
		};
	}

	private static BlockState gateFrameBlock(DimensionSlot slot) {
		return switch (slot) {
			case OVERWORLD -> Blocks.MOSSY_STONE_BRICKS.defaultBlockState();
			case NETHER -> Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
			case END -> Blocks.PURPUR_BLOCK.defaultBlockState();
			case SIFT -> Blocks.PRISMARINE_BRICKS.defaultBlockState();
		};
	}

	private static BlockState gateCornerBlock(DimensionSlot slot) {
		return switch (slot) {
			case OVERWORLD -> Blocks.EMERALD_BLOCK.defaultBlockState();
			case NETHER -> Blocks.GILDED_BLACKSTONE.defaultBlockState();
			case END -> Blocks.AMETHYST_BLOCK.defaultBlockState();
			case SIFT -> Blocks.DARK_PRISMARINE.defaultBlockState();
		};
	}

	public static void clearRuntime() {
		PENDING_REVERTS.clear();
	}
}
