// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.nexus;

import java.util.ArrayList;
import java.util.EnumMap;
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
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Builds and maintains the open-air floating sanctuary in The Beginning, its self-healing, and Finality. */
public final class BeginningSanctuary {
	private static final int Y = BeginningTuning.SANCTUARY_Y;
	public static final BlockPos HEART_ALTAR_STATUE = new BlockPos(0, Y + 2, 0);
	public static final BlockPos FINALITY_STATUE = new BlockPos(0, Y + 14, -44);

	/** The 11 outer-ring plinth statue types, one for each non-Beginning/non-Unending Totem Statue. */
	public static final List<TotemType> RING_TOTEMS = List.of(
			TotemType.WARDING, TotemType.KEEPING, TotemType.GATHERING,
			TotemType.FORTIFICATION, TotemType.GROWTH, TotemType.SEEKING,
			TotemType.END, TotemType.HERDING, TotemType.CLEAR_SKIES,
			TotemType.NORTH_WIND, TotemType.UNDYING);

	public static final BlockPos[] RING_PLINTH_TOPS = {
			new BlockPos(3, Y + 2, -6), new BlockPos(6, Y + 2, -5), new BlockPos(6, Y + 2, -3),
			new BlockPos(6, Y + 2, 3), new BlockPos(5, Y + 2, 6), new BlockPos(3, Y + 2, 6),
			new BlockPos(-3, Y + 2, 6), new BlockPos(-5, Y + 2, 6), new BlockPos(-6, Y + 2, 3),
			new BlockPos(-6, Y + 2, -3), new BlockPos(-5, Y + 2, -6)
	};

	private static final Map<DimensionSlot, BeginningGates.Frame> GATES = new EnumMap<>(DimensionSlot.class);
	static {
		GATES.put(DimensionSlot.OVERWORLD, new BeginningGates.Frame(new BlockPos(-2, Y, -23), Direction.Axis.X));
		GATES.put(DimensionSlot.NETHER, new BeginningGates.Frame(new BlockPos(23, Y, -2), Direction.Axis.Z));
		GATES.put(DimensionSlot.END, new BeginningGates.Frame(new BlockPos(-23, Y, -2), Direction.Axis.Z));
		GATES.put(DimensionSlot.SIFT, new BeginningGates.Frame(new BlockPos(-2, Y, 23), Direction.Axis.X));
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
			case OVERWORLD -> new Vec3(0.0, Y + 1.0, -20.0);
			case NETHER -> new Vec3(20.0, Y + 1.0, 0.0);
			case END -> new Vec3(-20.0, Y + 1.0, 0.0);
			case SIFT -> new Vec3(0.0, Y + 1.0, 20.0);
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
			if (player.getY() < BeginningTuning.VOID_RESCUE_Y && EntitySelector.NO_SPECTATORS.test(player)) {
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
		// Concentric glowing rune ring around the Heart Altar (radius ~4).
		int idx = 0;
		for (BlockPos p : BlockPos.betweenClosed(-5, Y, -5, 5, Y, 5)) {
			int d2 = p.getX() * p.getX() + p.getZ() * p.getZ();
			if (d2 >= 16 && d2 <= 21 && beginning.getBlockState(p).is(Blocks.POLISHED_TUFF)) {
				Runes.set(beginning, p, Direction.UP, ow[idx++ % ow.length]);
				Runes.light(beginning, p, Direction.UP, true, null, false);
			}
		}
		for (int d = 11; d <= 17; d += 2) {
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
		buildCentralPlaza();
		for (DimensionSlot slot : DimensionSlot.values()) {
			buildBridgeAndIsland(slot);
		}
		buildFinalityBridgeAndIsland();
	}

	private static void buildCentralPlaza() {
		int r = 9;
		for (BlockPos p : BlockPos.betweenClosed(-r, Y, -r, r, Y, r)) {
			int x = p.getX();
			int z = p.getZ();
			int d2 = x * x + z * z;
			if (d2 > r * r - 4) {
				continue;
			}
			BlockState top;
			if (d2 >= 62) {
				top = (Math.abs(x) <= 1 || Math.abs(z) <= 1 || Math.abs(Math.abs(x) - Math.abs(z)) <= 1)
						? Blocks.GOLD_BLOCK.defaultBlockState() : Blocks.SMOOTH_QUARTZ.defaultBlockState();
			} else if (d2 >= 16 && d2 <= 21) {
				top = Blocks.POLISHED_TUFF.defaultBlockState();
			} else if (Math.abs(x) == 0 || Math.abs(z) == 0) {
				top = Blocks.POLISHED_TUFF.defaultBlockState();
			} else if (d2 <= 10) {
				top = Blocks.SMOOTH_QUARTZ.defaultBlockState();
			} else {
				top = ((x * 7 + z * 13) & 3) == 0 ? Blocks.SMOOTH_QUARTZ.defaultBlockState() : Blocks.CALCITE.defaultBlockState();
			}
			BLUEPRINT.put(p.immutable(), top);
			// Sculpted tapered floating-island underside (5 layers deep).
			BLUEPRINT.put(p.below(), Blocks.TUFF_BRICKS.defaultBlockState());
			if (d2 <= 52) {
				BLUEPRINT.put(p.below(2), Blocks.POLISHED_TUFF.defaultBlockState());
			}
			if (d2 <= 32) {
				BLUEPRINT.put(p.below(3), Blocks.DEEPSLATE_BRICKS.defaultBlockState());
			}
			if (d2 <= 14) {
				BLUEPRINT.put(p.below(4), Blocks.COBBLED_DEEPSLATE.defaultBlockState());
			}
			if (d2 <= 4) {
				BLUEPRINT.put(p.below(5), Blocks.DEEPSLATE.defaultBlockState());
			}
		}

		// Central Heart Altar dais (3x3 emerald & amethyst with recessed glow corners).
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
		for (int sx : new int[] { -2, 2 }) {
			for (int sz : new int[] { -2, 2 }) {
				BLUEPRINT.put(new BlockPos(sx, Y, sz), Blocks.PEARLESCENT_FROGLIGHT.defaultBlockState());
			}
		}
		// 11 outer-ring Totem plinths (chiseled tuff bricks).
		for (BlockPos top : RING_PLINTH_TOPS) {
			BLUEPRINT.put(top.below(), Blocks.CHISELED_TUFF_BRICKS.defaultBlockState());
		}
	}

	private static void buildBridgeAndIsland(DimensionSlot slot) {
		Direction dir = slot.cardinal();
		Direction side = dir.getClockWise();
		BlockState curbSlab = Blocks.SMOOTH_QUARTZ_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
		// Narrow bridge (distance 9..17) with low quartz-slab curbs and tuff underside beam.
		for (int d = 9; d <= 17; d++) {
			for (int s = -1; s <= 1; s++) {
				BlockPos p = new BlockPos(dir.getStepX() * d + side.getStepX() * s, Y, dir.getStepZ() * d + side.getStepZ() * s);
				BlockState top = s == 0 ? Blocks.POLISHED_TUFF.defaultBlockState()
						: (d == 9 || d == 17 ? Blocks.GOLD_BLOCK.defaultBlockState() : Blocks.SMOOTH_QUARTZ.defaultBlockState());
				BLUEPRINT.put(p, top);
				if (s == 0 || d == 9 || d == 17) {
					BLUEPRINT.put(p.below(), Blocks.TUFF_BRICKS.defaultBlockState());
				}
			}
			// Low curb edges at s = +/-2 on alternating middle segments for TUNIC silhouette.
			if (d >= 10 && d <= 16) {
				for (int s : new int[] { -2, 2 }) {
					BlockPos curb = new BlockPos(dir.getStepX() * d + side.getStepX() * s, Y, dir.getStepZ() * d + side.getStepZ() * s);
					BLUEPRINT.put(curb, curbSlab);
				}
			}
		}

		// Sculpted rounded floating island centred at distance 22 (radius ~4.5, tapered 4-layer rocky bottom).
		int cx = dir.getStepX() * 22;
		int cz = dir.getStepZ() * 22;
		for (BlockPos p : BlockPos.betweenClosed(cx - 4, Y, cz - 4, cx + 4, Y, cz + 4)) {
			int dx = p.getX() - cx;
			int dz = p.getZ() - cz;
			int d2 = dx * dx + dz * dz;
			if (d2 > 20) {
				continue;
			}
			BLUEPRINT.put(p.immutable(), islandSurface(slot, dx, dz, d2));
			BLUEPRINT.put(p.below(), islandUnder(slot, 1));
			if (d2 <= 13) {
				BLUEPRINT.put(p.below(2), islandUnder(slot, 2));
			}
			if (d2 <= 5) {
				BLUEPRINT.put(p.below(3), islandUnder(slot, 3));
			}
			if (d2 <= 1) {
				BLUEPRINT.put(p.below(4), islandUnder(slot, 3));
			}
		}

		// Biome-themed corner accents on each dimension island.
		addIslandAccents(slot, cx, cz);

		// Standing 4x5 gate frame.
		BeginningGates.Frame frame = GATES.get(slot);
		BlockState edge = gateFrameBlock(slot);
		BlockState corner = gateCornerBlock(slot);
		for (int[] uv : BeginningPatterns.SLOTS) {
			boolean isCorner = (uv[0] == 0 || uv[0] == 3) && (uv[1] == 0 || uv[1] == 4);
			BLUEPRINT.put(frame.at(uv[0], uv[1]), isCorner ? corner : edge);
		}
	}

	private static BlockState islandSurface(DimensionSlot slot, int dx, int dz, int d2) {
		int h = Math.abs(dx * 31 + dz * 17);
		return switch (slot) {
			case OVERWORLD -> {
				if (Math.abs(dx) <= 1 && dz >= -1) {
					yield (h % 3 == 0) ? Blocks.MOSSY_STONE_BRICKS.defaultBlockState() : Blocks.STONE_BRICKS.defaultBlockState();
				}
				yield (h % 3 == 0) ? Blocks.MOSS_BLOCK.defaultBlockState() : Blocks.GRASS_BLOCK.defaultBlockState();
			}
			case NETHER -> {
				if (d2 == 8 || d2 == 10) {
					yield Blocks.MAGMA_BLOCK.defaultBlockState();
				}
				yield (h % 4 == 0) ? Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS.defaultBlockState()
						: (h % 2 == 0 ? Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState() : Blocks.BLACKSTONE.defaultBlockState());
			}
			case END -> {
				if (d2 >= 16) {
					yield Blocks.PURPUR_BLOCK.defaultBlockState();
				}
				yield (h % 3 == 0) ? Blocks.END_STONE.defaultBlockState() : Blocks.END_STONE_BRICKS.defaultBlockState();
			}
			case SIFT -> {
				if (d2 == 8 || d2 == 10) {
					yield Blocks.SEA_LANTERN.defaultBlockState();
				}
				yield (h % 3 == 0) ? Blocks.DARK_PRISMARINE.defaultBlockState()
						: (h % 2 == 0 ? Blocks.PRISMARINE_BRICKS.defaultBlockState() : Blocks.PRISMARINE.defaultBlockState());
			}
		};
	}

	private static BlockState islandUnder(DimensionSlot slot, int depth) {
		return switch (slot) {
			case OVERWORLD -> depth == 1 ? Blocks.DIRT.defaultBlockState()
					: (depth == 2 ? Blocks.STONE.defaultBlockState() : Blocks.MOSSY_COBBLESTONE.defaultBlockState());
			case NETHER -> depth == 1 ? Blocks.BLACKSTONE.defaultBlockState()
					: (depth == 2 ? Blocks.BASALT.defaultBlockState() : Blocks.MAGMA_BLOCK.defaultBlockState());
			case END -> depth <= 2 ? Blocks.END_STONE.defaultBlockState() : Blocks.PURPUR_PILLAR.defaultBlockState();
			case SIFT -> depth <= 2 ? Blocks.DARK_PRISMARINE.defaultBlockState() : Blocks.PRISMARINE.defaultBlockState();
		};
	}

	private static void addIslandAccents(DimensionSlot slot, int cx, int cz) {
		switch (slot) {
			case OVERWORLD -> {
				BLUEPRINT.put(new BlockPos(cx - 3, Y + 1, cz + 2), Blocks.MOSSY_STONE_BRICK_WALL.defaultBlockState());
				BLUEPRINT.put(new BlockPos(cx - 3, Y + 2, cz + 2), Blocks.LANTERN.defaultBlockState());
				BLUEPRINT.put(new BlockPos(cx + 3, Y + 1, cz + 2), Blocks.MOSSY_STONE_BRICK_WALL.defaultBlockState());
				BLUEPRINT.put(new BlockPos(cx + 3, Y + 2, cz + 2), Blocks.LANTERN.defaultBlockState());
				BLUEPRINT.put(new BlockPos(cx - 3, Y + 1, cz - 1), Blocks.FLOWERING_AZALEA.defaultBlockState());
				BLUEPRINT.put(new BlockPos(cx + 3, Y + 1, cz - 1), Blocks.SHORT_GRASS.defaultBlockState());
			}
			case NETHER -> {
				BLUEPRINT.put(new BlockPos(cx - 2, Y + 1, cz - 3), Blocks.POLISHED_BLACKSTONE_BRICK_WALL.defaultBlockState());
				BLUEPRINT.put(new BlockPos(cx - 2, Y + 2, cz - 3), Blocks.SOUL_LANTERN.defaultBlockState());
				BLUEPRINT.put(new BlockPos(cx - 2, Y + 1, cz + 3), Blocks.POLISHED_BLACKSTONE_BRICK_WALL.defaultBlockState());
				BLUEPRINT.put(new BlockPos(cx - 2, Y + 2, cz + 3), Blocks.SOUL_LANTERN.defaultBlockState());
				BLUEPRINT.put(new BlockPos(cx + 2, Y, cz - 2), Blocks.CRYING_OBSIDIAN.defaultBlockState());
				BLUEPRINT.put(new BlockPos(cx + 2, Y, cz + 2), Blocks.CRYING_OBSIDIAN.defaultBlockState());
			}
			case END -> {
				BLUEPRINT.put(new BlockPos(cx + 2, Y + 1, cz - 3), Blocks.AMETHYST_BLOCK.defaultBlockState());
				BLUEPRINT.put(new BlockPos(cx + 2, Y + 2, cz - 3), Blocks.AMETHYST_CLUSTER.defaultBlockState());
				BLUEPRINT.put(new BlockPos(cx + 2, Y + 1, cz + 3), Blocks.AMETHYST_BLOCK.defaultBlockState());
				BLUEPRINT.put(new BlockPos(cx + 2, Y + 2, cz + 3), Blocks.AMETHYST_CLUSTER.defaultBlockState());
				BLUEPRINT.put(new BlockPos(cx - 2, Y + 1, cz - 3), Blocks.END_ROD.defaultBlockState());
				BLUEPRINT.put(new BlockPos(cx - 2, Y + 1, cz + 3), Blocks.END_ROD.defaultBlockState());
			}
			case SIFT -> {
				BLUEPRINT.put(new BlockPos(cx - 3, Y + 1, cz - 2), Blocks.PEARLESCENT_FROGLIGHT.defaultBlockState());
				BLUEPRINT.put(new BlockPos(cx + 3, Y + 1, cz - 2), Blocks.PEARLESCENT_FROGLIGHT.defaultBlockState());
				BLUEPRINT.put(new BlockPos(cx - 3, Y, cz + 2), Blocks.WARPED_NYLIUM.defaultBlockState());
				BLUEPRINT.put(new BlockPos(cx + 3, Y, cz + 2), Blocks.WARPED_NYLIUM.defaultBlockState());
			}
		}
	}

	private static void buildFinalityBridgeAndIsland() {
		// Landing platform wrapping behind the North Overworld gate (z = -24..-27).
		for (BlockPos p : BlockPos.betweenClosed(-2, Y, -27, 2, Y, -24)) {
			FINALITY_BLUEPRINT.put(p.immutable(), Blocks.SMOOTH_QUARTZ.defaultBlockState());
			FINALITY_BLUEPRINT.put(p.below(), Blocks.TUFF_BRICKS.defaultBlockState());
		}
		// Full 3-wide smooth quartz staircase climbing north with gold & quartz stepped rails.
		BlockState stairNorth = Blocks.SMOOTH_QUARTZ_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH);
		for (int step = 0; step < 12; step++) {
			int z = -28 - step;
			int y = Y + 1 + step;
			for (int x = -1; x <= 1; x++) {
				FINALITY_BLUEPRINT.put(new BlockPos(x, y, z), stairNorth);
				FINALITY_BLUEPRINT.put(new BlockPos(x, y - 1, z), Blocks.TUFF_BRICKS.defaultBlockState());
			}
			for (int sx : new int[] { -2, 2 }) {
				BlockState rail = (step % 3 == 0) ? Blocks.GOLD_BLOCK.defaultBlockState() : Blocks.SMOOTH_QUARTZ.defaultBlockState();
				FINALITY_BLUEPRINT.put(new BlockPos(sx, y, z), rail);
				FINALITY_BLUEPRINT.put(new BlockPos(sx, y - 1, z), Blocks.POLISHED_TUFF.defaultBlockState());
				if (step % 4 == 2) {
					FINALITY_BLUEPRINT.put(new BlockPos(sx, y + 1, z), Blocks.END_ROD.defaultBlockState());
				}
			}
		}

		// Elevated Finality Island centred at (0, Y + 12, -44) with tapered floating underside.
		int fy = Y + 12;
		int fz = -44;
		for (BlockPos p : BlockPos.betweenClosed(-5, fy, fz - 5, 5, fy, fz + 5)) {
			int dx = p.getX();
			int dz = p.getZ() - fz;
			int d2 = dx * dx + dz * dz;
			if (d2 > 22) {
				continue;
			}
			BlockState top = d2 >= 17 ? Blocks.GOLD_BLOCK.defaultBlockState()
					: (d2 <= 4 ? Blocks.SMOOTH_QUARTZ.defaultBlockState() : Blocks.CALCITE.defaultBlockState());
			FINALITY_BLUEPRINT.put(p.immutable(), top);
			FINALITY_BLUEPRINT.put(p.below(), Blocks.TUFF_BRICKS.defaultBlockState());
			if (d2 <= 13) {
				FINALITY_BLUEPRINT.put(p.below(2), Blocks.POLISHED_TUFF.defaultBlockState());
			}
			if (d2 <= 6) {
				FINALITY_BLUEPRINT.put(p.below(3), Blocks.DEEPSLATE_BRICKS.defaultBlockState());
			}
			if (d2 <= 1) {
				FINALITY_BLUEPRINT.put(p.below(4), Blocks.DEEPSLATE.defaultBlockState());
			}
		}
		// Radiant pedestal & 4 corner quartz-and-end-rod pillars framing the Totem of Unending.
		FINALITY_BLUEPRINT.put(new BlockPos(0, fy + 1, fz), Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState());
		for (int sx : new int[] { -1, 1 }) {
			FINALITY_BLUEPRINT.put(new BlockPos(sx, fy, fz), Blocks.PEARLESCENT_FROGLIGHT.defaultBlockState());
			FINALITY_BLUEPRINT.put(new BlockPos(0, fy, fz + sx), Blocks.PEARLESCENT_FROGLIGHT.defaultBlockState());
		}
		for (int sx : new int[] { -3, 3 }) {
			for (int sz : new int[] { -3, 3 }) {
				FINALITY_BLUEPRINT.put(new BlockPos(sx, fy + 1, fz + sz), Blocks.QUARTZ_PILLAR.defaultBlockState());
				FINALITY_BLUEPRINT.put(new BlockPos(sx, fy + 2, fz + sz), Blocks.END_ROD.defaultBlockState());
			}
		}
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
