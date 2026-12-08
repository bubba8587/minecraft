// dte:C1,B15
package io.github.bubba8587.bubbas_reworked_mobs.test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import io.github.bubba8587.bubbas_reworked_mobs.camp.CampBanners;
import io.github.bubba8587.bubbas_reworked_mobs.camp.CampCommand;
import io.github.bubba8587.bubbas_reworked_mobs.camp.CampDungeon;
import io.github.bubba8587.bubbas_reworked_mobs.camp.CampKind;
import io.github.bubba8587.bubbas_reworked_mobs.camp.CampPiece;
import io.github.bubba8587.bubbas_reworked_mobs.camp.CampPosts;
import io.github.bubba8587.bubbas_reworked_mobs.camp.CampRoster;
import io.github.bubba8587.bubbas_reworked_mobs.camp.CampSite;
import io.github.bubba8587.bubbas_reworked_mobs.camp.CampSites;
import io.github.bubba8587.bubbas_reworked_mobs.camp.CampTuning;
import io.github.bubba8587.bubbas_reworked_mobs.camp.Camps;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import io.github.bubba8587.shared.test.LootLook;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.WallBannerBlock;
import net.minecraft.world.level.block.entity.BannerBlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Camp mini dungeons (specs/monster-camps/dungeons.md "Camps become mini dungeons", milestone test objectives). Most build on
 * their own deep field ({@link #DEEP}: 48 x 46 x 48, the ground 22 above its bottom), filled and put back by
 * {@link #resetDeep}, so a large camp's three floors fit inside it.
 */
public class CampDungeonGameTest {
	static final String DEEP = "bubbas_reworked_mobs-test:camp_deep_field";
	/** The deep field's ground block (relative). */
	static final int GROUND = 22;
	private static final BlockPos CENTRE = new BlockPos(24, GROUND + 1, 24);
	private static final int SPAN = 48;
	private static final int HEIGHT = 46;

	// --- the deep field ---------------------------------------------------------------------------

	/** Fills the deep field (stone, dirt, grass at {@link #GROUND}, air above), changing only what differs; no entities. */
	static void resetDeep(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockState stone = Blocks.STONE.defaultBlockState();
		BlockState dirt = Blocks.DIRT.defaultBlockState();
		BlockState grass = Blocks.GRASS_BLOCK.defaultBlockState();
		BlockState air = Blocks.AIR.defaultBlockState();
		BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
		for (int x = 0; x < SPAN; x++) {
			for (int z = 0; z < SPAN; z++) {
				for (int y = 0; y < HEIGHT; y++) {
					BlockState want = y < GROUND - 2 ? stone : y < GROUND ? dirt : y == GROUND ? grass : air;
					BlockPos pos = helper.absolutePos(new BlockPos(x, y, z));
					at.set(pos);
					if (level.getBlockState(at) != want) {
						level.setBlock(at, want, Block.UPDATE_CLIENTS);
					}
				}
			}
		}
		BoundingBox box = field(helper);
		for (Entity e : level.getEntitiesOfClass(Entity.class, net.minecraft.world.phys.AABB.of(box).inflate(4.0), e -> !(e instanceof net.minecraft.world.entity.player.Player))) {
			e.discard();
		}
		reprime(helper);
	}

	static BoundingBox field(GameTestHelper helper) {
		return BoundingBox.fromCorners(helper.absolutePos(BlockPos.ZERO), helper.absolutePos(new BlockPos(SPAN - 1, HEIGHT - 1, SPAN - 1)));
	}

	/** Re-reads the worldgen surface heightmap camps build from (a live chunk keeps it as first read). */
	static void reprime(GameTestHelper helper) {
		BoundingBox box = field(helper);
		for (int cx = box.minX() >> 4; cx <= box.maxX() >> 4; cx++) {
			for (int cz = box.minZ() >> 4; cz <= box.maxZ() >> 4; cz++) {
				net.minecraft.world.level.levelgen.Heightmap.primeHeightmaps(helper.getLevel().getChunk(cx, cz),
						java.util.EnumSet.of(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE_WG));
			}
		}
	}

	/** Raises the deep field's ground round its middle: a block per two blocks out past 7, three at most. */
	static void rise(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		for (int x = 0; x < SPAN; x++) {
			for (int z = 0; z < SPAN; z++) {
				int raise = Math.clamp((int) (Math.hypot(x - 24, z - 24) - 7.0) / 2, 0, 3);
				for (int y = GROUND; y < GROUND + raise; y++) {
					level.setBlock(helper.absolutePos(new BlockPos(x, y, z)), Blocks.DIRT.defaultBlockState(), Block.UPDATE_CLIENTS);
				}
				level.setBlock(helper.absolutePos(new BlockPos(x, GROUND + raise, z)), Blocks.GRASS_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS);
			}
		}
		reprime(helper);
	}

	static CampPiece build(GameTestHelper helper, CampKind kind, CampTuning.Size size, long seed) {
		return CampCommand.build(helper.getLevel(), helper.absolutePos(CENTRE), kind, size, seed);
	}

	static CampSite site(GameTestHelper helper, CampPiece piece) {
		for (CampSite site : CampSites.all(helper.getLevel())) {
			if (site.centre().equals(piece.centre())) {
				return site;
			}
		}
		throw helper.assertionException("camp not registered");
	}

	private static final CampKind[] KINDS = { CampKind.SKELETON, CampKind.ZOMBIE, CampKind.HUSK, CampKind.STRAY, CampKind.BOGGED };

	/** A seed of this kind and size whose plan has {@code floors} floors (medium camps roll two or three). */
	static long seedWith(BlockPos at, CampKind kind, CampTuning.Size size, int floors, long from) {
		long seed = from;
		while (new CampPiece(seed, at, kind, size).floors().size() != floors) {
			seed++;
		}
		return seed;
	}

	// --- the plan ---------------------------------------------------------------------------------

	/**
	 * Floors by size: small 2, large 3, medium 2 or 3 (both over 64 seeds); every room's size inside its range;
	 * shells a block apart (except the parts they join), inside the box and within reach; on deep flat ground every seed
	 * gets all its planned floors.
	 */
	@GameTest(maxTicks = 1)
	public void dungeonFloorsBySize(GameTestHelper helper) {
		BlockPos at = helper.absolutePos(new BlockPos(0, 100, 0));
		List<String> faults = new ArrayList<>();
		for (CampKind kind : KINDS) {
			for (CampTuning.Size size : CampTuning.Size.values()) {
				int three = 0;
				for (long seed = 0; seed < 64; seed++) {
					long s = seed * 7919L + kind.ordinal() * 31L + size.ordinal();
					CampPiece piece = new CampPiece(s, at, kind, size);
					List<CampDungeon.Room> rooms = piece.floors();
					String id = kind.id() + "/" + size.id() + "/" + s;
					if (rooms.size() != piece.floorsPlanned()) {
						faults.add(id + ": built " + rooms.size() + " of " + piece.floorsPlanned() + " floors " + java.util.Arrays.toString(piece.dungeonOptions()));
						continue;
					}
					int want = size == CampTuning.Size.SMALL ? 2 : size == CampTuning.Size.LARGE ? 3 : rooms.size();
					if (rooms.size() != want || rooms.size() < 2) {
						faults.add(id + ": " + rooms.size() + " floors");
					}
					three += rooms.size() == 3 ? 1 : 0;
					faults.addAll(shellFaults(piece, id));
					for (CampDungeon.Room room : rooms) {
						BoundingBox air = room.air();
						int across = room.up.getAxis() == Direction.Axis.X ? air.getZSpan() : air.getXSpan();
						int deep = room.up.getAxis() == Direction.Axis.X ? air.getXSpan() : air.getZSpan();
						int base = CampTuning.ROOM_BASE_WIDTH + size.widthStep;
						boolean hall = room.hall && room.n >= 2;
						int minAcross = Math.max(hall ? 5 : 3, base - 2);
						int maxAcross = Math.min(11, base + 2);
						int minDeep = hall ? 5 : 3;
						int maxDeep = room.n == 1 ? (size == CampTuning.Size.LARGE ? 7 : 5) : hall ? 9 : 7;
						if (across < Math.min(minAcross, maxAcross) || across > maxAcross || deep < minDeep || deep > maxDeep
								|| room.height != (hall ? 4 : 3)) {
							faults.add(id + " floor " + room.n + ": " + across + " across, " + deep + " deep, " + room.height + " high");
						}
					}
					if (!rooms.getLast().leaderHall() || rooms.getLast().n >= 2 && rooms.getLast().option % 3 == 0) {
						faults.add(id + ": the deepest room is the hall, its tunnel turning");
					}
				}
				if (size == CampTuning.Size.MEDIUM && (three == 0 || three == 64)) {
					faults.add(kind.id() + "/medium: " + three + " of 64 with three floors");
				}
			}
		}
		helper.assertTrue(faults.isEmpty(), faults.size() + " faults: " + faults.subList(0, Math.min(6, faults.size())));
		helper.succeed();
	}

	/** Pairs of shells (rooms, tunnel cells) closer than a block of rock, other than parts that join; parts outside the box or reach. */
	static List<String> shellFaults(CampPiece piece, String id) {
		List<String> faults = new ArrayList<>();
		record Part(BoundingBox box, String owner) {
		}
		List<Part> parts = new ArrayList<>();
		for (CampDungeon.Room room : piece.floors()) {
			parts.add(new Part(room.shell(), "room" + room.n));
			for (CampDungeon.Step s : room.tunnel()) {
				if (s.cell() != CampDungeon.Cell.DOOR) {
					parts.add(new Part(new BoundingBox(s.x() - 1, s.y() - 1, s.z() - 1, s.x() + 1, s.y() + 5, s.z() + 1), "tunnel" + room.n));
				}
			}
		}
		int reach = piece.size().dungeonReach;
		BoundingBox box = piece.getBoundingBox();
		for (int i = 0; i < parts.size(); i++) {
			Part a = parts.get(i);
			if (!box.isInside(a.box.minX(), a.box.minY(), a.box.minZ()) || !box.isInside(a.box.maxX(), a.box.maxY(), a.box.maxZ())) {
				faults.add(id + ": " + a.owner + " outside the box");
			}
			if (Math.abs(a.box.minX() - piece.centre().getX()) > reach || Math.abs(a.box.maxX() - piece.centre().getX()) > reach
					|| Math.abs(a.box.minZ() - piece.centre().getZ()) > reach || Math.abs(a.box.maxZ() - piece.centre().getZ()) > reach) {
				faults.add(id + ": " + a.owner + " out of reach");
			}
			for (int j = i + 1; j < parts.size(); j++) {
				Part b = parts.get(j);
				if (a.owner.equals(b.owner)) {
					continue;
				}
				int na = Integer.parseInt(a.owner.replaceAll("\\D", ""));
				int nb = Integer.parseInt(b.owner.replaceAll("\\D", ""));
				boolean joined = na == nb || a.owner.startsWith("tunnel") && b.owner.equals("room" + (na - 1)) || b.owner.startsWith("tunnel") && a.owner.equals("room" + (nb - 1));
				if (!joined && a.box.inflatedBy(1).intersects(b.box)) {
					faults.add(id + ": " + a.owner + " touches " + b.owner);
				}
			}
		}
		return faults;
	}

	/** A shallow world (its bottom 12 under the camp's ground) plans floor 1 only, and floor 1 is the hall. */
	@GameTest(maxTicks = 1)
	public void shallowWorldDropsFloors(GameTestHelper helper) {
		BlockPos at = helper.absolutePos(new BlockPos(0, 100, 0));
		for (CampTuning.Size size : CampTuning.Size.values()) {
			for (long seed = 0; seed < 8; seed++) {
				CampDungeon.Ground shallow = new CampDungeon.Ground() {
					@Override
					public int minY() {
						return at.getY() - 12;
					}

					@Override
					public int top(int x, int z) {
						return at.getY();
					}
				};
				CampPiece piece = new CampPiece(seed, at, CampKind.SKELETON, size, shallow);
				helper.assertTrue(piece.floors().size() == 1 && piece.floors().getFirst().leaderHall(), size.id() + "/" + seed + ": only floor 1, the hall: " + piece.floors().size());
				CampDungeon.Ground superflat = new CampDungeon.Ground() {
					@Override
					public int minY() {
						return at.getY() - 3;
					}

					@Override
					public int top(int x, int z) {
						return at.getY();
					}
				};
				helper.assertTrue(new CampPiece(seed, at, CampKind.SKELETON, size, superflat).floors().isEmpty(), "a superflat-deep world gets no rooms");
			}
		}
		helper.succeed();
	}

	// --- built camps ------------------------------------------------------------------------------

	/**
	 * Every floor can be walked: a zombie and a leader-sized one path from each room's spot up to the room above's (and
	 * from room 1 to the fire's side), and back down; every tunnel cell has four air above it. Every kind and size,
	 * three seeds, and once on rising land.
	 */
	@GameTest(structure = DEEP, skyAccess = true, maxTicks = 20)
	public void everyFloorCanBeWalked(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		List<String> faults = new ArrayList<>();
		int walks = 0;
		for (CampKind kind : KINDS) {
			for (CampTuning.Size size : CampTuning.Size.values()) {
				for (int n = 0; n < 4; n++) {
					resetDeep(helper);
					if (n == 3) {
						rise(helper);
					}
					long seed = n * 104729L + kind.ordinal() * 31L + size.ordinal();
					CampPiece piece = build(helper, kind, size, seed);
					String id = kind.id() + "/" + size.id() + "/" + seed + (n == 3 ? " rising" : "");
					List<CampDungeon.Room> rooms = piece.floors();
					if (rooms.size() != piece.floorsPlanned()) {
						faults.add(id + ": built " + rooms.size() + " of " + piece.floorsPlanned() + " floors");
					}
					for (CampDungeon.Room room : rooms) {
						for (CampDungeon.Step s : room.tunnel()) {
							for (int dy = 1; dy <= 4; dy++) {
								BlockPos p = new BlockPos(s.x(), s.y() + dy, s.z());
								if (!level.getBlockState(p).getCollisionShape(level, p).isEmpty()) {
									faults.add(id + " floor " + room.n + ": no headroom over " + s + " at +" + dy + ": " + level.getBlockState(p));
									break;
								}
							}
						}
						BlockPos from = room.spot();
						BlockPos to = room.n == 1 ? piece.fireSide() : rooms.get(room.n - 2).spot();
						for (double scale : new double[] { 1.0, CampTuning.LEADER_SCALE }) {
							walks += 2;
							String up = walk(level, from, to, scale);
							if (up != null) {
								faults.add(id + " floor " + room.n + " up" + (scale > 1.0 ? " leader-sized" : "") + ": " + up);
							}
							String down = walk(level, to, from, scale);
							if (down != null) {
								faults.add(id + " floor " + room.n + " down" + (scale > 1.0 ? " leader-sized" : "") + ": " + down);
							}
						}
					}
				}
			}
		}
		resetDeep(helper);
		helper.assertTrue(faults.isEmpty(), faults.size() + " faults in " + walks + " walks: " + faults.subList(0, Math.min(5, faults.size())));
		helper.succeed();
	}

	/** Whether a zombie (scaled) at {@code from} plans a full path to {@code to}; null when it does, else what went wrong. */
	static String walk(ServerLevel level, BlockPos from, BlockPos to, double scale) {
		Zombie walker = EntityTypes.ZOMBIE.create(level, EntitySpawnReason.COMMAND);
		walker.setBaby(false);
		walker.getAttribute(Attributes.SCALE).setBaseValue(scale);
		walker.getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(64.0);
		walker.refreshDimensions();
		walker.snapTo(from.getX() + 0.5, from.getY(), from.getZ() + 0.5, 0.0F, 0.0F);
		level.addFreshEntity(walker);
		walker.setOnGround(true);
		var path = walker.getNavigation().createPath(to, 1);
		walker.discard();
		if (path != null && path.canReach()) {
			return null;
		}
		return path == null ? "no path" : "ends at " + path.getEndNode().asBlockPos().subtract(from).toShortString() + " of " + to.subtract(from).toShortString();
	}

	/**
	 * Banners: each room has one wall banner of the kind on its banner wall, in the top air row, facing in, and a
	 * zombie can walk to the floor in front of it from the room's up doorway. Breaking every surface banner leaves the
	 * camp armed, breaking every room banner but one too; the last disarms it; one put back in a room re-arms it.
	 */
	@GameTest(structure = DEEP, skyAccess = true, maxTicks = 20)
	public void everyBannerIsReachable(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		List<String> faults = new ArrayList<>();
		for (CampKind kind : KINDS) {
			resetDeep(helper);
			CampPiece piece = build(helper, kind, CampTuning.Size.LARGE, 11L + kind.ordinal());
			for (CampDungeon.Room room : piece.floors()) {
				BlockPos banner = room.banner();
				BlockState state = level.getBlockState(banner);
				if (!(state.getBlock() instanceof WallBannerBlock) || state.getValue(WallBannerBlock.FACING) != room.bannerWall().getOpposite()
						|| banner.getY() != room.floorY + room.height || !(level.getBlockEntity(banner) instanceof BannerBlockEntity be) || !CampBanners.matches(be, kind)) {
					faults.add(kind.id() + " floor " + room.n + ": no " + kind.id() + " wall banner facing in at " + banner.toShortString() + ": " + state);
				}
				int inRoom = 0;
				BoundingBox air = room.air();
				for (BlockPos p : BlockPos.betweenClosed(air.minX(), air.minY(), air.minZ(), air.maxX(), air.maxY(), air.maxZ())) {
					inRoom += level.getBlockEntity(p) instanceof BannerBlockEntity ? 1 : 0;
				}
				if (inRoom != 1) {
					faults.add(kind.id() + " floor " + room.n + ": " + inRoom + " banners in the room");
				}
				BlockPos door = room.n == 1 ? piece.roomSpot().relative(room.up, (room.up.getAxis() == Direction.Axis.X ? air.getXSpan() : air.getZSpan()) / 2)
						: new BlockPos(room.tunnel().getLast().x(), room.floorY + 1, room.tunnel().getLast().z()).relative(room.up.getOpposite());
				String reach = walk(level, door, room.bannerFront(), 1.0);
				if (reach != null) {
					faults.add(kind.id() + " floor " + room.n + ": banner not reachable from the up doorway: " + reach);
				}
			}
		}
		helper.assertTrue(faults.isEmpty(), faults.size() + " faults: " + faults.subList(0, Math.min(5, faults.size())));
		// the key: surface banners, then every room banner but one, then the last
		CampPiece piece = build(helper, CampKind.ZOMBIE, CampTuning.Size.LARGE, 5L);
		CampSite site = site(helper, piece);
		Set<BlockPos> rooms = new java.util.HashSet<>();
		for (CampDungeon.Room room : piece.floors()) {
			rooms.add(room.banner());
		}
		BoundingBox box = piece.getBoundingBox();
		for (BlockPos p : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
			if (level.getBlockEntity(p) instanceof BannerBlockEntity && !rooms.contains(p)) {
				level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
			}
		}
		helper.assertTrue(Boolean.TRUE.equals(CampSites.recheck(level, site)) && site.armed(), "surface banners gone, the rooms' keep it armed");
		List<BlockPos> left = new ArrayList<>(rooms);
		while (left.size() > 1) {
			level.setBlock(left.removeFirst(), Blocks.AIR.defaultBlockState(), 3);
			helper.assertTrue(Boolean.TRUE.equals(CampSites.recheck(level, site)) && site.armed(), "a room banner still stands: armed");
		}
		BlockPos last = left.getFirst();
		BlockState lastState = level.getBlockState(last);
		level.setBlock(last, Blocks.AIR.defaultBlockState(), 3);
		helper.assertTrue(Boolean.FALSE.equals(CampSites.recheck(level, site)) && !site.armed(), "the last banner gone: disarmed");
		level.setBlock(last, lastState, 3);
		CampBanners.paint(level.getBlockEntity(last), CampKind.ZOMBIE, level.registryAccess());
		helper.assertTrue(Boolean.TRUE.equals(CampSites.recheck(level, site)) && site.armed(), "a banner put back in a room re-arms it");
		resetDeep(helper);
		helper.succeed();
	}

	/**
	 * Room chests: every room has its chest (floor 1 camp_room, 2 camp_hall, 3 camp_hoard; a two-floor camp's hall
	 * the hall tier) in a corner of the banner wall, opening, and a zombie can walk up to it.
	 */
	@GameTest(structure = DEEP, skyAccess = true, maxTicks = 20)
	public void roomChestsByFloor(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		List<String> faults = new ArrayList<>();
		for (CampTuning.Size size : CampTuning.Size.values()) {
			for (CampKind kind : new CampKind[] { CampKind.SKELETON, CampKind.HUSK }) {
				resetDeep(helper);
				CampPiece piece = build(helper, kind, size, 21L + size.ordinal() * 3 + kind.ordinal());
				for (CampDungeon.Room room : piece.floors()) {
					BlockPos chest = room.chest();
					var want = kind.floorLoot(room.n, room.hall);
					if (!(level.getBlockEntity(chest) instanceof ChestBlockEntity box) || !want.equals(box.getLootTable())) {
						faults.add(kind.id() + "/" + size.id() + " floor " + room.n + ": no chest with " + want.identifier() + " at " + chest.toShortString());
						continue;
					}
					if (!level.getBlockState(chest.above()).getCollisionShape(level, chest.above()).isEmpty()) {
						faults.add(kind.id() + "/" + size.id() + " floor " + room.n + ": the chest can't open");
					}
					if (!room.inBannerRow(chest)) {
						faults.add(kind.id() + "/" + size.id() + " floor " + room.n + ": the chest isn't against the banner wall");
					}
					String reach = walk(level, room.spot(), chest.relative(room.bannerWall().getOpposite()), 1.0);
					if (reach != null) {
						faults.add(kind.id() + "/" + size.id() + " floor " + room.n + ": chest not reachable: " + reach);
					}
				}
			}
		}
		resetDeep(helper);
		helper.assertTrue(faults.isEmpty(), faults.size() + " faults: " + faults.subList(0, Math.min(5, faults.size())));
		helper.succeed();
	}

	/** The hoards (a camp's deepest hall) can hold a diamond; room and hall chests never do. */
	@GameTest(maxTicks = 5)
	public void onlyHoardsHoldDiamonds(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		helper.assertTrue(!LootLook.of(level, Camps.CAMP_HOARD_LOOT, Items.DIAMOND).isEmpty(), "the hoard can't hold a diamond");
		helper.assertTrue(!LootLook.of(level, Camps.CAMP_HOARD_LESSER_LOOT, Items.DIAMOND).isEmpty(), "the lesser hoard can't hold a diamond");
		helper.assertTrue(LootLook.of(level, Camps.CAMP_HALL_LOOT, Items.DIAMOND).isEmpty(), "hall chests hold a diamond");
		helper.assertTrue(LootLook.of(level, Camps.CAMP_ROOM_LOOT, Items.DIAMOND).isEmpty(), "room chests hold a diamond");
		helper.succeed();
	}

	/**
	 * Sealed: a camp built into a test volume with a water pocket, a lava pocket and an air cave crossing room 2 and its
	 * tunnel has no fluid in or touching a carved cell, no lava within 2 of one, no shell cell that isn't solid and no
	 * spawner in the shell.
	 */
	@GameTest(structure = DEEP, skyAccess = true, maxTicks = 20)
	public void dungeonSealsHazards(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		resetDeep(helper);
		long seed = seedWith(helper.absolutePos(CENTRE).atY(helper.absolutePos(CENTRE).getY() - 1), CampKind.SKELETON, CampTuning.Size.LARGE, 3, 40L);
		CampPiece plan = new CampPiece(seed, helper.absolutePos(CENTRE).below(), CampKind.SKELETON, CampTuning.Size.LARGE);
		CampDungeon.Room room2 = plan.floors().get(1);
		BoundingBox r2 = room2.shell();
		// a cave through room 2, water at one end, lava at the other, a spawner in its wall
		for (int x = r2.minX() - 3; x <= r2.maxX() + 3; x++) {
			for (int y = r2.minY() + 1; y <= r2.minY() + 3; y++) {
				int z = (r2.minZ() + r2.maxZ()) / 2;
				for (int dz = -1; dz <= 1; dz++) {
					BlockState fill = x < r2.minX() ? Blocks.WATER.defaultBlockState() : x > r2.maxX() ? Blocks.LAVA.defaultBlockState() : Blocks.CAVE_AIR.defaultBlockState();
					level.setBlock(new BlockPos(x, y, z + dz), fill, Block.UPDATE_CLIENTS);
				}
			}
		}
		CampDungeon.Step mid = room2.tunnel().get(room2.tunnel().size() / 2);
		for (int dx = -3; dx <= 3; dx++) {
			level.setBlock(new BlockPos(mid.x() + dx, mid.y() + 2, mid.z()), Blocks.CAVE_AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
			level.setBlock(new BlockPos(mid.x(), mid.y() + 2, mid.z() + dx), Blocks.WATER.defaultBlockState(), Block.UPDATE_CLIENTS);
		}
		level.setBlock(new BlockPos(r2.minX(), r2.minY() + 2, r2.minZ() + 1), Blocks.SPAWNER.defaultBlockState(), Block.UPDATE_CLIENTS);
		CampPiece piece = build(helper, CampKind.SKELETON, CampTuning.Size.LARGE, seed);
		helper.assertTrue(piece.floors().size() == 3, "the test camp has three floors: " + piece.floors().size());
		Set<BlockPos> carved = piece.carvedCells();
		Set<BlockPos> steps = piece.stepBlocks();
		int top = piece.centre().getY() - 2;
		List<String> faults = new ArrayList<>();
		for (BlockPos c : carved) {
			if (c.getY() > top) {
				continue;
			}
			if (!level.getFluidState(c).isEmpty()) {
				faults.add("fluid in " + c.toShortString());
			}
			for (Direction d : Direction.values()) {
				BlockPos n = c.relative(d);
				if (carved.contains(n) || steps.contains(n)) {
					continue;
				}
				BlockState s = level.getBlockState(n);
				if (!s.getFluidState().isEmpty() || !s.isSolid() || s.is(Blocks.SPAWNER)) {
					faults.add("shell " + n.toShortString() + " is " + s.getBlock().getDescriptionId().replaceFirst("^.*[.]", ""));
				}
			}
			for (BlockPos n : BlockPos.betweenClosed(c.offset(-2, -2, -2), c.offset(2, 2, 2))) {
				if (level.getFluidState(n).is(net.minecraft.tags.FluidTags.LAVA)) {
					faults.add("lava near " + c.toShortString() + " at " + n.toShortString());
					break;
				}
			}
		}
		resetDeep(helper);
		helper.assertTrue(faults.isEmpty(), faults.size() + " faults: " + faults.subList(0, Math.min(8, faults.size())));
		helper.succeed();
	}

	/** Old camps: a piece loaded from a tag saved before the mini dungeons (no Layout) keeps today's single room and box. */
	@GameTest(structure = DEEP, skyAccess = true, maxTicks = 20)
	public void legacyPieceBuildsTheOldRoom(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		resetDeep(helper);
		BlockPos at = helper.absolutePos(CENTRE).below();
		CampPiece fresh = new CampPiece(9L, at, CampKind.ZOMBIE, CampTuning.Size.MEDIUM);
		var tag = fresh.createTag(net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext.fromLevel(level));
		tag.remove("Layout");
		tag.remove("Dungeon");
		BoundingBox legacyBox = legacyBox(at, CampTuning.Size.MEDIUM);
		tag.store("BB", BoundingBox.CODEC, legacyBox);
		CampPiece legacy = new CampPiece(tag);
		helper.assertTrue(legacy.layout() == 1 && legacy.floors().isEmpty(), "a legacy piece has no mini dungeon");
		helper.assertTrue(legacy.getBoundingBox().equals(legacyBox), "a legacy piece keeps its box: " + legacy.getBoundingBox());
		io.github.bubba8587.bubbas_reworked_mobs.worldgen.ClippedBuild.buildNow(level, legacy, at);
		BlockPos room = legacy.roomSpot();
		helper.assertTrue(level.getBlockState(room).isAir() || level.getBlockState(room).is(Blocks.BONE_BLOCK), "the old room is dug: " + level.getBlockState(room));
		int deep = 0;
		for (BlockPos p : BlockPos.betweenClosed(at.offset(-16, -20, -16), at.offset(16, -8, 16))) {
			deep += level.getBlockState(p).isAir() ? 1 : 0;
		}
		helper.assertTrue(deep == 0, "nothing dug below the old room: " + deep + " air cells");
		int wallBanners = 0;
		for (BlockPos p : BlockPos.betweenClosed(at.offset(-12, -6, -12), at.offset(12, -1, 12))) {
			wallBanners += level.getBlockState(p).getBlock() instanceof WallBannerBlock ? 1 : 0;
		}
		helper.assertTrue(wallBanners == 0, "no room banner in an old camp's room: " + wallBanners);
		// saved and loaded again, a new piece rebuilds the same plan
		var again = new CampPiece(fresh.createTag(net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext.fromLevel(level)));
		helper.assertTrue(again.layout() == CampTuning.LAYOUT && again.floors().size() == fresh.floors().size()
				&& java.util.Arrays.equals(again.dungeonOptions(), fresh.dungeonOptions()) && again.getBoundingBox().equals(fresh.getBoundingBox()),
				"a saved mini dungeon loads the same plan");
		resetDeep(helper);
		helper.succeed();
	}

	/** Today's single-room box (CampPiece.box before the mini dungeons). */
	private static BoundingBox legacyBox(BlockPos centre, CampTuning.Size size) {
		int r = Math.max(size.radius + 5, size.maxRoomHalf + 10);
		if (size == CampTuning.Size.LARGE) {
			r = Math.max(r, 21);
		}
		return new BoundingBox(centre.getX() - r, centre.getY() - 6, centre.getZ() - r, centre.getX() + r, centre.getY() + 22, centre.getZ() + r);
	}

	/** A large zombie camp seed on deep ground with a three-floor dungeon and a skull rock (buried or not, as asked). */
	private static long skullSeed(GameTestHelper helper, boolean buried) {
		BlockPos at = helper.absolutePos(CENTRE).below();
		for (long seed = 0; seed < 4000; seed++) {
			CampPiece plan = new CampPiece(seed, at, CampKind.ZOMBIE, CampTuning.Size.LARGE);
			if (plan.skullChest() != null && plan.skullBuried() == buried && plan.floors().size() == 3 && !plan.towerSpots().isEmpty()) {
				return seed;
			}
		}
		throw helper.assertionException("no large camp with a " + (buried ? "buried " : "") + "skull rock");
	}

	/**
	 * The skull rock's shelf, full and half-buried: top slabs up the back wall, a log post with a ladder from the floor to them,
	 * flush against the wall and at least 4 up, the skull's barrel on it and the kind's banner hanging off it.
	 */
	@GameTest(structure = DEEP, skyAccess = true, maxTicks = 40)
	public void skullShelfHoldsTheChestAndBanner(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		for (boolean buried : new boolean[] { false, true }) {
			resetDeep(helper);
			CampPiece piece = build(helper, CampKind.ZOMBIE, CampTuning.Size.LARGE, skullSeed(helper, buried));
			CampPiece.SkullShelf shelf = piece.skullShelf();
			String which = buried ? "buried skull" : "skull";
			helper.assertTrue(shelf != null, which + ": no room for the shelf");
			helper.assertTrue(level.getBlockState(shelf.chest()).is(net.minecraft.world.level.block.Blocks.BARREL) && shelf.chest().equals(piece.skullChest()),
					which + ": the barrel isn't on the shelf");
			helper.assertTrue(level.getBlockState(shelf.banner()).is(net.minecraft.tags.BlockTags.BANNERS), which + ": no banner hanging off the shelf");
			for (BlockPos board : shelf.boards()) {
				helper.assertTrue(level.getBlockState(board).is(net.minecraft.tags.BlockTags.WOODEN_SLABS), which + ": a slab is missing at " + board.toShortString());
				helper.assertTrue(level.getBlockState(board.relative(piece.skullFacing().getOpposite())).isSolidRender(), which + ": the shelf isn't against the wall at " + board.toShortString());
			}
			for (BlockPos rung : shelf.ladder()) {
				helper.assertTrue(level.getBlockState(rung).is(net.minecraft.world.level.block.Blocks.LADDER), which + ": a rung is missing");
			}
			helper.assertTrue(shelf.ladder().getLast().getY() == shelf.boards().getFirst().getY(), which + ": the ladder doesn't reach the shelf");
			helper.assertTrue(shelf.boards().getFirst().getY() - piece.centre().getY() >= 4, which + ": the shelf is low: " + (shelf.boards().getFirst().getY() - piece.centre().getY()));
		}
		resetDeep(helper);
		helper.succeed();
	}

	/**
	 * Walking back: from the fire, a zombie finds a path into every shelter's area (the ground under a ladder tower's
	 * platform: vanilla's pathfinder never plans a ladder climb; the winding tower's top by its stair; the skull's floor),
	 * so a member chased off its post can always get back to it. Two camps: one with ladder towers, one with the skull.
	 */
	@GameTest(structure = DEEP, skyAccess = true, maxTicks = 80)
	public void sheltersCanBeWalkedBackInto(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos at = helper.absolutePos(CENTRE).below();
		long ladders = -1;
		for (long seed = 0; seed < 4000 && ladders < 0; seed++) {
			CampPiece plan = new CampPiece(seed, at, CampKind.ZOMBIE, CampTuning.Size.LARGE);
			if (plan.floors().size() == 3 && plan.shelters().stream().anyMatch(c -> c.stream().mapToInt(BlockPos::getY).distinct().count() > 1)) {
				ladders = seed;
			}
		}
		helper.assertTrue(ladders >= 0, "no large camp with a ladder tower");
		List<String> faults = new ArrayList<>();
		walkBack(helper, level, ladders, faults, () -> walkBack(helper, level, skullSeed(helper, false), faults, () -> {
			resetDeep(helper);
			helper.assertTrue(faults.isEmpty(), faults.size() + " shelters can't be walked back into: " + faults);
			helper.succeed();
		}));
	}

	private static void walkBack(GameTestHelper helper, ServerLevel level, long seed, List<String> faults, Runnable then) {
		resetDeep(helper);
		CampPiece piece = build(helper, CampKind.ZOMBIE, CampTuning.Size.LARGE, seed);
		CampSite site = site(helper, piece);
		List<net.minecraft.world.entity.monster.zombie.Zombie> zombies = new ArrayList<>();
		for (int i = 0; i < site.shelters().size(); i++) {
			net.minecraft.world.entity.monster.zombie.Zombie zombie = net.minecraft.world.entity.EntityTypes.ZOMBIE.create(level, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
			BlockPos from = piece.fireSide();
			zombie.snapTo(from.getX() + 0.5, from.getY(), from.getZ() + 0.5, 0.0F, 0.0F);
			level.addFreshEntity(zombie);
			zombies.add(zombie);
		}
		// paths are planned once they stand on the ground (vanilla won't plan for a mob in the air)
		helper.runAfterDelay(10, () -> {
			for (int i = 0; i < zombies.size(); i++) {
				var zombie = zombies.get(i);
				zombie.setOnGround(true); // vanilla plans no path for a mob in the air; under load it may not have landed yet
				List<BlockPos> cells = site.shelters().get(i);
				int low = cells.stream().mapToInt(BlockPos::getY).min().orElseThrow();
				BlockPos to = cells.stream().filter(c -> c.getY() == low).findFirst().orElseThrow();
				var path = zombie.getNavigation().createPath(to, 1);
				CampPosts.Area area = CampPosts.shelter(site, i);
				if (path == null || !area.walks(path.getTarget()) && !path.canReach()) {
					faults.add("seed " + seed + ", shelter " + i + " at " + to.subtract(piece.centre()).toShortString()
							+ (path == null ? ": no path" : ": ends at " + path.getTarget().subtract(piece.centre()).toShortString()));
				}
				zombie.discard();
			}
			then.run();
		});
	}

	/**
	 * At noon, surface members are posted to the towers and the skull rock first, each standing in its shelter with the
	 * chase leash; at night none are.
	 */
	@GameTest(environment = "bubbas_reworked_mobs-test:camp_deep_noon", structure = DEEP, skyAccess = true, maxTicks = 60)
	public void dayPostsFillTheTowersAndTheSkull(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		resetDeep(helper);
		CampPiece piece = build(helper, CampKind.ZOMBIE, CampTuning.Size.LARGE, skullSeed(helper, false));
		CampSite site = site(helper, piece);
		helper.runAfterDelay(20, () -> {
			List<Mob> roster = CampRoster.spawn(level, site);
			java.util.Set<Integer> used = new java.util.HashSet<>();
			for (Mob mob : roster) {
				int shelter = CampPosts.shelterOf(mob);
				if (shelter < 0) {
					continue;
				}
				used.add(shelter);
				CampPosts.Area area = ((CampPosts.Holder) mob).brm$area();
				helper.assertTrue(area != null && area.leashed && area == CampPosts.shelter(site, shelter), "a shelter member carries its leashed area");
				helper.assertTrue(area.walks(mob.blockPosition()), "a shelter member stands in its shelter: " + mob.blockPosition().toShortString());
				helper.assertTrue(mob.isWithinHome(mob.blockPosition()), "its home is its shelter");
			}
			int skull = site.shelters().size() - 1;
			helper.assertTrue(used.contains(skull), "nobody posted in the skull rock (shelters used: " + used + ")");
			helper.assertTrue(used.size() >= Math.min(site.shelters().size(), 2), "the day posts aren't spread over the shelters: " + used);
			roster.forEach(net.minecraft.world.entity.Entity::discard);
			resetDeep(helper);
			helper.succeed();
		});
	}

	/**
	 * The roster split (noon and midnight): members per post match the posts table for the floors built, the leader
	 * waits in the hall, archers man the towers first; nobody posted below ground stands under open sky.
	 */
	@GameTest(environment = "bubbas_reworked_mobs-test:camp_deep", structure = DEEP, skyAccess = true, maxTicks = 60)
	public void rosterSplitByFloor(GameTestHelper helper) {
		rosterSplit(helper);
	}

	@GameTest(environment = "bubbas_reworked_mobs-test:camp_deep_noon", structure = DEEP, skyAccess = true, maxTicks = 60)
	public void rosterSplitByFloorAtNoon(GameTestHelper helper) {
		rosterSplit(helper);
	}

	private static void rosterSplit(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		resetDeep(helper);
		CampPiece piece = build(helper, CampKind.SKELETON, CampTuning.Size.LARGE, 13L);
		CampSite site = site(helper, piece);
		helper.runAfterDelay(20, () -> {
			List<Mob> roster = CampRoster.spawn(level, site);
			int[] posts = CampTuning.posts(CampTuning.Size.LARGE, site.planned());
			int built = site.floors().size();
			helper.assertTrue(built == 3, "three floors built: " + built);
			int[] want = new int[4];
			for (int f = 0; f < 4; f++) {
				want[f == 0 ? 0 : Math.min(f, built)] += posts[f];
			}
			want[built]++;
			int[] got = new int[4];
			int lookouts = 0;
			for (Mob mob : roster) {
				int post = CampPosts.postOf(mob);
				if (mob.entityTags().contains(CampTuning.LOOKOUT_TAG)) {
					lookouts++;
					post = 0;
				}
				helper.assertTrue(post >= 0, "every member has a post: " + mob);
				got[post]++;
				if (post >= 1) {
					BoundingBox room = site.floors().get(post - 1).room();
					helper.assertTrue(room.inflatedBy(1).isInside(mob.blockPosition()), "a floor-" + post + " guard appears in its room: " + mob.blockPosition().toShortString());
					helper.assertTrue(mob.getBlockY() < level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, mob.getBlockX(), mob.getBlockZ()), "a floor guard is under rock");
				}
				if (CampRoster.isLeader(mob)) {
					helper.assertTrue(post == built && site.floors().getLast().room().inflatedBy(1).isInside(mob.blockPosition()), "the leader waits in the hall");
				}
			}
			helper.assertTrue(java.util.Arrays.equals(got, want), "posts " + java.util.Arrays.toString(got) + ", want " + java.util.Arrays.toString(want));
			helper.assertTrue(roster.size() == CampTuning.rosterTotal(CampTuning.Size.LARGE, site.planned()), "a large camp's roster of " + roster.size());
			helper.assertTrue(lookouts == Math.min(site.towerCount(), posts[0]), "archers man the towers first: " + lookouts);
			roster.forEach(Entity::discard);
			resetDeep(helper);
			helper.succeed();
		});
	}

	/**
	 * Guards: a floor-1 guard targets a player down on floor 3 and keeps them; a floor-2 guard and the leader keep a
	 * player up in room 1 only while room 1 is within the chase leash of their floor, and let go past it; a guard that
	 * lets go walks back and won't take the chase up again during its hold.
	 */
	@GameTest(environment = "bubbas_reworked_mobs-test:camp_deep", structure = DEEP, skyAccess = true, maxTicks = 160)
	public void guardsDefendTheirFloor(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		resetDeep(helper);
		CampPiece piece = build(helper, CampKind.ZOMBIE, CampTuning.Size.LARGE, 13L);
		CampSite site = site(helper, piece);
		helper.assertTrue(site.floors().size() == 3, "three floors: " + site.floors().size());
		List<Mob> roster = CampRoster.spawn(level, site);
		Mob guard1 = null;
		Mob guard2 = null;
		Mob leader = null;
		for (Mob mob : roster) {
			int post = CampPosts.postOf(mob);
			if (CampRoster.isLeader(mob)) {
				leader = mob;
			} else if (post == 1 && guard1 == null) {
				guard1 = mob;
			} else if (post == 2 && guard2 == null) {
				guard2 = mob;
			}
		}
		helper.assertTrue(guard1 != null && guard2 != null && leader != null, "guards on floors 1 and 2 and a leader");
		var player = TestPlayers.survival(helper);
		BlockPos hall = site.floors().get(2).spot();
		BlockPos room1 = site.floors().get(0).spot();
		BlockPos fire = piece.fireSide();
		CampPosts.Area a1 = ((CampPosts.Holder) guard1).brm$area();
		CampPosts.Area a2 = ((CampPosts.Holder) guard2).brm$area();
		CampPosts.Area al = ((CampPosts.Holder) leader).brm$area();
		helper.assertTrue(a1 != null && a2 != null && al != null, "posted guards carry their areas");
		for (Mob mob : List.of(guard1, guard2, leader)) {
			CampPosts.Area a = ((CampPosts.Holder) mob).brm$area();
			for (BlockPos pos : List.of(hall, room1, fire)) {
				helper.assertTrue(mob.isWithinHome(pos) == (a.pastWalk(pos) <= CampTuning.CHASE_LEASH),
						"home is the chase leash: floor " + a.floor + " at " + pos.subtract(piece.centre()).toShortString() + " is " + a.pastWalk(pos) + " past");
			}
		}
		helper.assertTrue(guard1.isWithinHome(hall) && !leader.isWithinHome(fire), "floor 1 reaches the hall; the leader never reaches the fire");
		Mob g1 = guard1;
		Mob g2 = guard2;
		Mob l = leader;
		boolean g2Reaches = a2.pastWalk(room1) <= CampTuning.CHASE_LEASH;
		boolean lReaches = al.pastWalk(room1) <= CampTuning.CHASE_LEASH;
		// the player down in the hall: floor 1 keeps them, the leader too
		player.snapTo(hall.getX() + 0.5, hall.getY(), hall.getZ() + 0.5, 0.0F, 0.0F);
		g1.setTarget(player);
		l.setTarget(player);
		helper.runAfterDelay(25, () -> {
			helper.assertTrue(g1.getTarget() == player && l.getTarget() == player, "a floor-1 guard and the leader keep a player in the hall");
			// up in room 1: each keeps them only within its leash
			player.snapTo(room1.getX() + 0.5, room1.getY(), room1.getZ() + 0.5, 0.0F, 0.0F);
			g1.setTarget(player);
			g2.setTarget(player);
			l.setTarget(player);
			helper.runAfterDelay(25, () -> {
				helper.assertTrue(g1.getTarget() == player, "a floor-1 guard keeps a player in its room");
				helper.assertTrue((g2.getTarget() == player) == g2Reaches, "a floor-2 guard keeps a player in room 1 only within its leash (" + g2Reaches + ")");
				helper.assertTrue((l.getTarget() == player) == lReaches, "the leader keeps a player in room 1 only within its leash (" + lReaches + ")");
				// out by the fire, past every guard's leash below floor 1: they let go and walk back, and hold
				player.snapTo(fire.getX() + 0.5, fire.getY(), fire.getZ() + 0.5, 0.0F, 0.0F);
				helper.runAfterDelay(25, () -> {
					for (Mob mob : List.of(g2, l)) {
						CampPosts.Area a = ((CampPosts.Holder) mob).brm$area();
						if (a.pastWalk(fire) > CampTuning.CHASE_LEASH) {
							helper.assertTrue(mob.getTarget() == null, "floor " + a.floor + " lets go of a player past its leash");
							helper.assertTrue(a.pastWalk(mob.blockPosition()) <= CampTuning.CHASE_LEASH + 2,
									"floor " + a.floor + " stays within its leash: " + a.pastWalk(mob.blockPosition()));
						}
					}
					TestPlayers.remove(helper, player);
					roster.forEach(Entity::discard);
					resetDeep(helper);
					helper.succeed();
				});
			});
		});
	}

	/** The leader alone at the mouth of a straight corridor dug out of its hall, and a survival player to stand in it. */
	record LeashScene(Mob leader, CampPosts.Area area, net.minecraft.server.level.ServerPlayer player, int mouthX, int dir, int y, int z) {
		/** Puts the player in the corridor {@code past} blocks beyond the hall, facing it. */
		void playerAt(int past) {
			player.snapTo(mouthX + dir * past + 0.5, y, z + 0.5, dir > 0 ? 90.0F : -90.0F, 0.0F);
			player.setOnGround(true);
		}

		void end(GameTestHelper helper) {
			TestPlayers.remove(helper, player);
			leader.discard();
			resetDeep(helper);
		}
	}

	/**
	 * A large zombie camp's leader in sight of a dig 16 long and 4 high out of the hall's side with the most room: as wide
	 * as the hall for the first 6, then 3 wide.
	 */
	static LeashScene leashScene(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		resetDeep(helper);
		CampPiece piece = build(helper, CampKind.ZOMBIE, CampTuning.Size.LARGE, 13L);
		CampSite site = site(helper, piece);
		Mob leader = null;
		for (Mob mob : CampRoster.spawn(level, site)) {
			if (CampRoster.isLeader(mob) && leader == null) {
				leader = mob;
			} else {
				mob.discard();
			}
		}
		helper.assertTrue(leader != null, "the camp has a leader");
		BoundingBox hall = site.floors().getLast().room();
		BlockPos spot = site.floors().getLast().spot();
		int dir = helper.relativePos(new BlockPos(hall.maxX(), spot.getY(), spot.getZ())).getX() + 18 < SPAN ? 1 : -1;
		int mouthX = dir > 0 ? hall.maxX() : hall.minX();
		for (int i = -3; i <= 16; i++) {
			// as wide as the hall for the first 6 past it, so the leader sees in from anywhere in the hall
			int from = i <= 6 ? Math.min(-1, hall.minZ() + 1 - spot.getZ()) : -1;
			int to = i <= 6 ? Math.max(1, hall.maxZ() - 1 - spot.getZ()) : 1;
			for (int dz = from; dz <= to; dz++) {
				BlockPos floor = new BlockPos(mouthX + dir * i, spot.getY() - 1, spot.getZ() + dz);
				level.setBlock(floor, Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
				for (int dy = 1; dy <= 4; dy++) {
					level.setBlock(floor.above(dy), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
				}
			}
		}
		leader.snapTo(mouthX - dir * 2 + 0.5, spot.getY(), spot.getZ() + 0.5, dir > 0 ? -90.0F : 90.0F, 0.0F);
		CampPosts.Area area = ((CampPosts.Holder) leader).brm$area();
		helper.assertTrue(area != null && area.walks(leader.blockPosition()), "the leader stands in its hall");
		var player = TestPlayers.survival(helper);
		player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.RESISTANCE, 2400, 4));
		return new LeashScene(leader, area, player, mouthX, dir, spot.getY(), spot.getZ());
	}

	/**
	 * A player the leader can see but who stands past its chase leash is never its target, however long they stand
	 * there; within the leash it chases; when they step back out it lets go once, walks back and stays let go.
	 */
	@GameTest(environment = "bubbas_reworked_mobs-test:camp_deep", structure = DEEP, skyAccess = true, maxTicks = 460)
	public void leaderLeavesAPlayerPastItsLeashAlone(GameTestHelper helper) {
		LeashScene scene = leashScene(helper);
		Mob leader = scene.leader();
		int past = (int) CampTuning.CHASE_LEASH + 2;
		scene.playerAt(past);
		helper.assertTrue(!scene.area().sees(scene.player().blockPosition()), "the player starts past the leash");
		int[] count = new int[4];
		Object[] last = {io.github.bubba8587.bubbas_reworked_mobs.camp.CampMemberMind.State.HOME};
		helper.onEachTick(() -> {
			int tick = (int) helper.getTick();
			var mind = io.github.bubba8587.bubbas_reworked_mobs.camp.CampMemberMind.of(leader);
			boolean targeting = leader.getTarget() != null;
			if (tick > 5 && tick <= 120 && (targeting || !scene.area().walks(leader.blockPosition()))) {
				count[0]++;
			}
			if (tick == 120) {
				helper.assertTrue(count[0] == 0, "it should leave a player past its leash alone: " + count[0] + " ticks targeting or out of its hall, "
						+ io.github.bubba8587.shared.test.MobTrace.minds(leader));
				scene.playerAt(4);
			}
			if (tick > 120 && tick <= 220 && leader.getTarget() == scene.player()) {
				count[1]++;
			}
			if (tick == 220) {
				helper.assertTrue(count[1] > 20, "it should chase a player within its leash: " + count[1] + " ticks, " + io.github.bubba8587.shared.test.MobTrace.minds(leader));
				scene.playerAt(past);
			}
			if (tick > 240 && targeting) {
				count[2]++;
			}
			if (tick > 220 && mind != null && mind.state() != last[0]) {
				count[3]++;
			}
			if (mind != null) {
				last[0] = mind.state();
			}
			if (tick == 440) {
				helper.assertTrue(count[2] == 0, "once let go it should stay let go: " + count[2] + " ticks targeting, " + io.github.bubba8587.shared.test.MobTrace.minds(leader));
				helper.assertTrue(count[3] <= 3, "it should let go (a stare), walk back once and be home, not over and over: " + count[3] + " state changes");
				helper.assertTrue(scene.area().walks(leader.blockPosition()), "it should be back in its hall, " + scene.area().pastWalk(leader.blockPosition()) + " past");
				scene.end(helper);
				helper.succeed();
			}
		});
	}

	/** Every standing skull in a floor's room (the banner skull, the hall's dais skull) faces into that room. Every kind. */
	@GameTest(maxTicks = 20, structure = DEEP, skyAccess = true)
	public void skullsFaceIntoTheirRooms(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		List<String> faults = new ArrayList<>();
		int seen = 0;
		for (CampKind kind : KINDS) {
			resetDeep(helper);
			CampPiece piece = build(helper, kind, CampTuning.Size.LARGE, 13L + kind.ordinal());
			for (CampSite.Floor floor : site(helper, piece).floors()) {
				BoundingBox room = floor.room();
				for (BlockPos pos : BlockPos.betweenClosed(room.minX(), room.minY(), room.minZ(), room.maxX(), room.maxY(), room.maxZ())) {
					net.minecraft.world.level.block.state.BlockState state = level.getBlockState(pos);
					if (!state.hasProperty(net.minecraft.world.level.block.SkullBlock.ROTATION)) {
						continue;
					}
					seen++;
					net.minecraft.core.Direction face = io.github.bubba8587.bubbas_reworked_mobs.world.Skulls.faceOf(state.getValue(net.minecraft.world.level.block.SkullBlock.ROTATION));
					net.minecraft.world.phys.Vec3 toMiddle = net.minecraft.world.phys.Vec3.atCenterOf(room.getCenter()).subtract(net.minecraft.world.phys.Vec3.atCenterOf(pos));
					if (face.getStepX() * toMiddle.x + face.getStepZ() * toMiddle.z <= 0) {
						faults.add(kind.id() + " " + pos.subtract(piece.centre()).toShortString() + " faces " + face + ", away from its room");
					}
				}
			}
		}
		resetDeep(helper);
		helper.assertTrue(seen > 0, "no skulls found in any room");
		helper.assertTrue(faults.isEmpty(), faults.size() + " skulls face away: " + faults.subList(0, Math.min(5, faults.size())));
		helper.succeed();
	}

	/**
	 * Posts hold, at night and at noon, while a (damage-proof) player walks the camp: the hall, the hall's stairs above
	 * its landing, room 2, room 1, the top of the surface tunnel and the fire's side, 60 ticks each. Sampled every 10
	 * ticks: no floor guard or leader stands more than the chase leash past its floor's walk area, and some guard does
	 * follow the player up past its floor (the chase).
	 */
	@GameTest(environment = "bubbas_reworked_mobs-test:camp_deep", structure = DEEP, skyAccess = true, maxTicks = 440)
	public void postsHoldAtNight(GameTestHelper helper) {
		postsHold(helper);
	}

	@GameTest(environment = "bubbas_reworked_mobs-test:camp_deep_noon", structure = DEEP, skyAccess = true, maxTicks = 440)
	public void postsHoldAtNoon(GameTestHelper helper) {
		postsHold(helper);
	}

	private static void postsHold(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		resetDeep(helper);
		CampPiece piece = build(helper, CampKind.ZOMBIE, CampTuning.Size.LARGE, 13L);
		CampSite site = site(helper, piece);
		List<CampSite.Floor> floors = site.floors();
		helper.assertTrue(floors.size() == 3, "three floors: " + floors.size());
		List<Mob> roster = CampRoster.spawn(level, site);
		var player = TestPlayers.survival(helper);
		player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.RESISTANCE, 20 * 60, 4, false, false));
		List<BoundingBox> hallTunnel = floors.get(2).tunnel();
		List<BoundingBox> surfaceTunnel = floors.get(0).tunnel();
		List<BlockPos> stops = List.of(floors.get(2).spot(), standOn(hallTunnel.get(3)), floors.get(1).spot(), floors.get(0).spot(),
				standOn(surfaceTunnel.get(surfaceTunnel.size() - 2)), piece.fireSide());
		List<String> faults = new ArrayList<>();
		Set<Mob> faulted = new java.util.HashSet<>();
		boolean[] chased = {false};
		for (int t = 0; t < stops.size() * 60; t += 10) {
			int tick = t;
			helper.runAfterDelay(t + 1, () -> {
				if (tick % 60 == 0) {
					BlockPos stop = stops.get(tick / 60);
					player.snapTo(stop.getX() + 0.5, stop.getY(), stop.getZ() + 0.5, 0.0F, 0.0F);
				}
				for (Mob mob : roster) {
					int post = CampPosts.postOf(mob);
					if (!mob.isAlive() || post < 1 || faulted.contains(mob)) {
						continue;
					}
					BlockPos at = mob.blockPosition();
					String where = " at tick " + tick + ", " + at.subtract(piece.centre()).toShortString() + " from the fire (player at stop " + tick / 60 + ")";
					CampPosts.Area area = CampPosts.area(site, post);
					double past = area.pastWalk(at);
					if (past > CampTuning.CHASE_LEASH + 2) {
						faults.add((CampRoster.isLeader(mob) ? "the leader" : "a floor-" + post + " guard") + " " + (int) past + " blocks past its floor" + where);
						faulted.add(mob);
					} else if (past >= 2) {
						chased[0] = true;
					}
				}
			});
		}
		helper.runAfterDelay(stops.size() * 60 + 10, () -> {
			TestPlayers.remove(helper, player);
			roster.forEach(Entity::discard);
			resetDeep(helper);
			helper.assertTrue(faults.isEmpty(), faults.size() + " faults: " + faults.subList(0, Math.min(5, faults.size())));
			helper.assertTrue(chased[0], "no guard followed the player up past its floor");
			helper.succeed();
		});
	}

	/** Standing height on a tunnel row's walking block. */
	private static BlockPos standOn(BoundingBox row) {
		return new BlockPos(row.minX(), row.minY() + 1, row.minZ());
	}

	private static boolean inTunnel(CampSite site, int floor, BlockPos pos) {
		for (BoundingBox box : site.floors().get(floor - 1).tunnel()) {
			if (box.inflatedBy(1).isInside(pos)) {
				return true;
			}
		}
		return false;
	}

	/**
	 * The hall can't be seen into from above: from no cell of the room above, or of the hall's tunnel above its mid
	 * landing, is there a clear line to any hall floor cell. Every kind, two seeds.
	 */
	@GameTest(maxTicks = 20, structure = DEEP, skyAccess = true)
	public void hallIsHiddenFromAbove(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		List<String> faults = new ArrayList<>();
		for (CampKind kind : KINDS) {
			for (long seed = 0; seed < 2; seed++) {
				resetDeep(helper);
				CampPiece piece = build(helper, kind, CampTuning.Size.LARGE, 60L + seed * 7 + kind.ordinal());
				List<CampDungeon.Room> rooms = piece.floors();
				CampDungeon.Room hall = rooms.getLast();
				CampDungeon.Room above = rooms.get(rooms.size() - 2);
				List<BlockPos> eyes = new ArrayList<>();
				BoundingBox air = above.air();
				for (BlockPos p : BlockPos.betweenClosed(air.minX(), air.minY() + 1, air.minZ(), air.maxX(), air.minY() + 1, air.maxZ())) {
					eyes.add(p.immutable());
				}
				BlockPos landing = hall.midLanding();
				for (CampDungeon.Step s : hall.tunnel()) {
					if (s.y() > landing.getY() - 1) {
						eyes.add(new BlockPos(s.x(), s.y() + 2, s.z()));
					}
				}
				BoundingBox h = hall.air();
				for (BlockPos eye : eyes) {
					for (BlockPos cell : BlockPos.betweenClosed(h.minX(), h.minY(), h.minZ(), h.maxX(), h.minY(), h.maxZ())) {
						Vec3 a = Vec3.atCenterOf(eye);
						Vec3 b = Vec3.atCenterOf(cell);
						var hit = level.clip(new ClipContext(a, b, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, net.minecraft.world.phys.shapes.CollisionContext.empty()));
						if (hit.getType() == HitResult.Type.MISS) {
							StringBuilder line = new StringBuilder();
							BlockPos last = null;
							for (int i = 0; i <= 64; i++) {
								BlockPos p = BlockPos.containing(a.lerp(b, i / 64.0));
								if (!p.equals(last)) {
									last = p;
									line.append(p.subtract(eye).toShortString()).append('=').append(level.getBlockState(p).getBlock().getDescriptionId().replaceFirst("^.*[.]", "")).append(' ');
								}
							}
							faults.add(kind.id() + "/" + seed + ": " + eye.toShortString() + " sees " + cell.toShortString() + " via " + line);
							break;
						}
					}
				}
			}
		}
		resetDeep(helper);
		helper.assertTrue(faults.isEmpty(), faults.size() + " clear lines into a hall: " + faults.subList(0, Math.min(5, faults.size())));
		helper.succeed();
	}

	/**
	 * Every block of a mini dungeon (the ground and everything under it) survives a block update and no sand or gravel
	 * hangs over air; nothing at or under the ground gives off light (surface weeds like brown mushrooms may). A large camp of each kind.
	 */
	@GameTest(structure = DEEP, skyAccess = true, maxTicks = 20)
	public void everyDungeonBlockIsSupported(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		List<String> loose = new ArrayList<>();
		List<String> lit = new ArrayList<>();
		for (CampKind kind : KINDS) {
			resetDeep(helper);
			io.github.bubba8587.shared.test.SettledLight.now(helper); // light the weeds are placed by
			CampPiece piece = build(helper, kind, CampTuning.Size.LARGE, 70L + kind.ordinal());
			BoundingBox box = piece.getBoundingBox();
			Set<BlockPos> carved = piece.carvedCells();
			BoundingBox below = new BoundingBox(box.minX(), box.minY(), box.minZ(), box.maxX(), piece.centre().getY(), box.maxZ());
			loose.addAll(CampsGameTest.unsupported(helper, below));
			for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
				BlockState state = level.getBlockState(pos);
				if (pos.getY() <= piece.centre().getY() && state.getLightEmission() > 0) {
					lit.add(state.getBlock().getDescriptionId().replaceFirst("^.*[.]", "") + "@" + pos.toShortString());
				}
				if (pos.getY() <= piece.centre().getY() && state.getBlock() instanceof net.minecraft.world.level.block.FallingBlock
						&& net.minecraft.world.level.block.FallingBlock.isFree(level.getBlockState(pos.below()))) {
					loose.add(kind.id() + " falling " + state.getBlock().getDescriptionId().replaceFirst("^.*[.]", "") + "@" + pos.toShortString() + " over "
							+ level.getBlockState(pos.below()).getBlock().getDescriptionId().replaceFirst("^.*[.]", "") + (carved.contains(pos.below()) ? " (dungeon)" : "")
							+ " from the fire " + pos.subtract(piece.centre()).toShortString());
				}
			}
			loose.addAll(CampsGameTest.fenceFaults(level, box));
		}
		resetDeep(helper);
		helper.assertTrue(loose.isEmpty(), "blocks that would pop off: " + loose.subList(0, Math.min(12, loose.size())));
		helper.assertTrue(lit.isEmpty(), "camps are dark, but these give off light: " + lit.subList(0, Math.min(12, lit.size())));
		helper.succeed();
	}
}
