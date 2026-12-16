// dte:A2
package io.github.bubba8587.bubbas_wanderings.test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

import com.mojang.authlib.GameProfile;
import io.github.bubba8587.bubbas_reworked_beacons.beacon.ReworkedBeacon;
import io.github.bubba8587.bubbas_reworked_mobs.camp.CampCommand;
import io.github.bubba8587.bubbas_reworked_mobs.camp.CampKind;
import io.github.bubba8587.bubbas_reworked_mobs.camp.CampPiece;
import io.github.bubba8587.bubbas_reworked_mobs.camp.CampRoster;
import io.github.bubba8587.bubbas_reworked_mobs.camp.CampSite;
import io.github.bubba8587.bubbas_reworked_mobs.camp.CampSites;
import io.github.bubba8587.bubbas_reworked_mobs.camp.CampTuning;
import io.github.bubba8587.bubbas_reworked_mobs.creeper.CreeperAccess;
import io.github.bubba8587.bubbas_reworked_mobs.drowned.DrownedAccess;
import io.github.bubba8587.bubbas_reworked_mobs.drowned.LurkSpots;
import io.github.bubba8587.bubbas_reworked_mobs.spider.NestSpider;
import io.github.bubba8587.bubbas_reworked_mobs.spider.SpiderNest;
import io.github.bubba8587.bubbas_reworked_mobs.spider.Spiders;
import io.github.bubba8587.bubbas_reworked_mobs.undead.SleeperPose;
import io.github.bubba8587.bubbas_reworked_mobs.undead.UndeadVariant;
import io.github.bubba8587.bubbas_reworked_mobs.undead.sleeper.SleeperBlock;
import io.github.bubba8587.bubbas_totems_artifacts.statue.TotemStatueBlock;
import io.github.bubba8587.bubbas_totems_artifacts.statue.TotemType;
import io.github.bubba8587.bubbas_wanderings.site.Site;
import io.github.bubba8587.bubbas_wanderings.site.SitePlacer;
import io.github.bubba8587.bubbas_world_tweaks.glimmer.GlimmerEntity;
import io.github.bubba8587.bubbas_world_tweaks.glimmer.Glimmers;
import io.github.bubba8587.bubbas_world_tweaks.golem.AmethystGolem;
import io.github.bubba8587.bubbas_world_tweaks.golem.AmethystGolems;
import io.github.bubba8587.bubbas_world_tweaks.golem.scuttler.ScuttlerGolem;
import io.github.bubba8587.bubbas_world_tweaks.golem.scuttler.ScuttlerGolems;
import io.github.bubba8587.bubbas_world_tweaks.golem.stoker.StokerGolem;
import io.github.bubba8587.bubbas_world_tweaks.golem.stoker.StokerGolems;
import io.github.bubba8587.bubbas_world_tweaks.golem.tether.TetherGolem;
import io.github.bubba8587.bubbas_world_tweaks.golem.tether.TetherGolems;
import io.github.bubba8587.bubbas_world_tweaks.golem.tether.TetherPath;
import io.github.bubba8587.bubbas_world_tweaks.soullava.SoulfireLava;
import io.github.bubba8587.shared.test.TestCleanup;
import io.github.bubba8587.shared.test.TickRecorder;
import io.github.bubba8587.shared.test.TickingChunks;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.zombie.Drowned;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The busy scene (specs/quality/tick-budget.md): every system of the set working at once, far from every test area, at
 * night, with two survival players (one walking a loop through it all, one stood still being watched by creepers). Runs
 * a warm-up, then records server time per tick.
 */
final class BusyScene {
	/** The scene's side in blocks (8 x 8 chunks). */
	static final int SIZE = 128;
	/** Ticks of warm-up before recording (class loading, first pathfinds, the roster waking up). */
	static final int WARM_UP = 100;
	/** Ticks recorded. */
	static final int MEASURE = 600;
	/** Test ticks a run needs at most: chunks (up to ~400 on a loaded machine), building, warm-up and recording. */
	static final int MAX_TICKS = 1600;
	/** The walking player's speed, blocks a tick (vanilla sprinting, 0.28). */
	private static final double SPEED = 0.28;
	/** Stone under the scene, so the camp's lower room and the pool have rock to dig into. */
	private static final int DEPTH = 14;
	/** The walking player's loop, scene-relative (x, z). */
	private static final int[][] PATH = {{24, 50}, {64, 30}, {84, 34}, {84, 54}, {66, 74}, {98, 94}, {60, 104}, {18, 106}, {24, 80}};

	/** What a run hands back: the recorder (ticks after warm-up) and the scene's entity counts by type when it ended. */
	record Run(TickRecorder recorder, List<String> counts, int entities, long packets, String notes) {
	}

	private BusyScene() {
	}

	/** Builds the scene, warms up, records {@link #MEASURE} ticks, then hands the run to {@code done} (on the server thread). */
	static void run(GameTestHelper helper, boolean sample, Consumer<Run> done) {
		ServerLevel level = helper.getLevel();
		BlockPos a = helper.absolutePos(BlockPos.ZERO);
		BlockPos corner = new BlockPos((a.getX() + 9000) & ~15, 0, (a.getZ() - 9000) & ~15);
		AABB box = new AABB(corner.getX(), level.getMinY(), corner.getZ(), corner.getX() + SIZE, level.getMaxY(), corner.getZ() + SIZE);
		List<ChunkPos> chunks = TickingChunks.of(box.deflate(0.5));
		List<ServerPlayer> players = new ArrayList<>();
		TestCleanup.whenDone(helper, () -> {
			players.forEach(p -> level.getServer().getPlayerList().remove(p));
			level.getEntitiesOfClass(Entity.class, box, e -> !(e instanceof ServerPlayer)).forEach(Entity::discard);
		});
		State state = new State();
		helper.onEachTick(() -> state.tick(helper, done));
		TickingChunks.thenStart(helper, chunks, () -> {
			state.scene = build(level, corner, players, sample);
			state.box = box;
		});
	}

	/** A run in progress. */
	private static final class State {
		Scene scene;
		AABB box;
		int tick;
		TickRecorder recorder;
		long packets;
		boolean finished;

		void tick(GameTestHelper helper, Consumer<Run> done) {
			if (scene == null || finished) {
				return;
			}
			tick++;
			scene.drive(tick);
			if (tick == WARM_UP) {
				recorder = TickRecorder.start(helper.getLevel().getServer(), scene.sample);
			} else if (tick > WARM_UP) {
				recorder.onTick();
				packets += scene.lastPackets;
			}
			if (tick == WARM_UP + MEASURE + 1) {
				finished = true;
				recorder.stop();
				ServerLevel level = helper.getLevel();
				List<Entity> entities = level.getEntitiesOfClass(Entity.class, box, e -> true);
				java.util.Map<String, Integer> byType = new java.util.TreeMap<>();
				entities.forEach(e -> byType.merge(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString(), 1, Integer::sum));
				List<String> counts = byType.entrySet().stream().sorted(java.util.Map.Entry.<String, Integer>comparingByValue().reversed())
						.map(e -> e.getKey().replace("minecraft:", "") + " " + e.getValue()).toList();
				done.accept(new Run(recorder, counts, entities.size(), packets, scene.notes()));
			}
		}
	}

	/** The built scene and its moving parts. */
	private static final class Scene {
		final ServerLevel level;
		final BlockPos o;
		final ServerPlayer walker;
		final ServerPlayer watched;
		final List<BlockPos> noteSwitches = new ArrayList<>();
		final List<String> notes = new ArrayList<>();
		final boolean sample;
		double along;
		long lastPackets;

		Scene(ServerLevel level, BlockPos o, ServerPlayer walker, ServerPlayer watched, boolean sample) {
			this.level = level;
			this.o = o;
			this.walker = walker;
			this.watched = watched;
			this.sample = sample;
		}

		BlockPos at(int x, int y, int z) {
			return o.offset(x, y, z);
		}

		/** The scene's own square, far from the test grid. */
		net.minecraft.world.level.levelgen.structure.BoundingBox area() {
			return new net.minecraft.world.level.levelgen.structure.BoundingBox(o.getX(), level.getMinY(), o.getZ(), o.getX() + SIZE - 1, level.getMaxY(), o.getZ() + SIZE - 1);
		}

		/** One tick of the players and the noise sources. */
		void drive(int tick) {
			// Note blocks: a redstone block beside each, on for 5 ticks of every 30
			if (tick % 30 == 0 || tick % 30 == 5) {
				BlockState power = tick % 30 == 0 ? Blocks.REDSTONE_BLOCK.defaultBlockState() : Blocks.AIR.defaultBlockState();
				noteSwitches.forEach(p -> level.setBlockAndUpdate(p, power));
			}
			walk();
			for (ServerPlayer p : List.of(walker, watched)) {
				if (p.isPassenger()) {
					p.stopRiding();
				}
				p.setHealth(p.getMaxHealth());
				p.doTick();
			}
			lastPackets = drain(walker) + drain(watched);
		}

		/** The walker sprints along its loop, pushed back on it when knocked off. */
		private void walk() {
			along += SPEED;
			Vec3 target = pointAt(along);
			Vec3 to = new Vec3(target.x - walker.getX(), 0.0, target.z - walker.getZ());
			if (to.length() > 6.0) {
				walker.snapTo(target.x, target.y, target.z, walker.getYRot(), 0.0F);
			} else {
				Vec3 step = to.length() > 0.6 ? to.normalize().scale(0.6) : to;
				walker.setSprinting(true);
				walker.setYRot((float) Math.toDegrees(Math.atan2(-step.x, step.z)));
				walker.move(MoverType.SELF, new Vec3(step.x, -0.08, step.z));
				walker.setOnGround(true);
			}
			level.getChunkSource().move(walker);
		}

		private Vec3 pointAt(double distance) {
			double total = 0.0;
			for (int i = 0; i < PATH.length; i++) {
				int[] p = PATH[i];
				int[] q = PATH[(i + 1) % PATH.length];
				total += Math.hypot(q[0] - p[0], q[1] - p[1]);
			}
			double d = distance % total;
			for (int i = 0; i < PATH.length; i++) {
				int[] p = PATH[i];
				int[] q = PATH[(i + 1) % PATH.length];
				double leg = Math.hypot(q[0] - p[0], q[1] - p[1]);
				if (d <= leg) {
					double f = d / leg;
					return new Vec3(o.getX() + p[0] + (q[0] - p[0]) * f + 0.5, o.getY(), o.getZ() + p[1] + (q[1] - p[1]) * f + 0.5);
				}
				d -= leg;
			}
			return Vec3.atBottomCenterOf(o);
		}

		String notes() {
			return String.join("; ", notes);
		}
	}

	// --- building -----------------------------------------------------------------------------------

	private static Scene build(ServerLevel level, BlockPos corner, List<ServerPlayer> players, boolean sample) {
		int ground = level.getHeight(Heightmap.Types.WORLD_SURFACE, corner.getX() + 1, corner.getZ() + 1);
		int y = Math.max(ground, level.getMinY() + DEPTH + 2);
		BlockPos o = corner.atY(y);
		// A stone stage: rock under everything, grass on top
		for (int x = 0; x < SIZE; x++) {
			for (int z = 0; z < SIZE; z++) {
				for (int dy = -DEPTH; dy < 0; dy++) {
					level.setBlock(o.offset(x, dy, z), dy == -1 ? Blocks.GRASS_BLOCK.defaultBlockState() : Blocks.STONE.defaultBlockState(), 2 | 16);
				}
				for (int dy = 0; dy < 20; dy++) {
					BlockPos p = o.offset(x, dy, z);
					if (!level.getBlockState(p).isAir()) {
						level.setBlock(p, Blocks.AIR.defaultBlockState(), 2 | 16);
					}
				}
			}
		}
		ServerPlayer walker = player(level, "busy-walker");
		ServerPlayer watched = player(level, "busy-watched");
		players.add(walker);
		players.add(watched);
		Scene s = new Scene(level, o, walker, watched, sample);
		Vec3 start = s.pointAt(0.0);
		walker.snapTo(start.x, start.y, start.z, 0.0F, 0.0F);
		level.getChunkSource().move(walker);
		BlockPos stand = s.at(60, 0, 86);
		watched.snapTo(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, 180.0F, 0.0F);
		level.getChunkSource().move(watched);

		camp(s);
		sleepers(s);
		creepers(s);
		nest(s);
		pool(s);
		golems(s);
		glimmer(s);
		statues(s);
		beacons(s);
		soulfireLava(s);
		sites(s);
		return s;
	}

	/** A survival player in the level (connected through a channel nobody reads: drained each tick), unhurtable but targetable. */
	private static ServerPlayer player(ServerLevel level, String name) {
		CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), name), false);
		ServerPlayer player = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation()) {
			@Override
			public GameType gameMode() {
				return GameType.SURVIVAL;
			}
		};
		Connection connection = new Connection(PacketFlow.SERVERBOUND);
		CHANNELS.put(player, new EmbeddedChannel(connection));
		level.getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
		GameType.SURVIVAL.updatePlayerAbilities(player.getAbilities());
		player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, MobEffectInstance.INFINITE_DURATION, 4, false, false));
		player.addEffect(new MobEffectInstance(MobEffects.SATURATION, MobEffectInstance.INFINITE_DURATION, 0, false, false));
		return player;
	}

	private static final java.util.Map<ServerPlayer, EmbeddedChannel> CHANNELS = new java.util.WeakHashMap<>();

	private static int drain(ServerPlayer player) {
		EmbeddedChannel channel = CHANNELS.get(player);
		int n = 0;
		while (channel != null && channel.readOutbound() != null) {
			n++;
		}
		return n;
	}

	private static void set(Scene s, BlockPos pos, Block block) {
		s.level.setBlockAndUpdate(pos, block.defaultBlockState());
	}

	/** A medium skeleton camp, its roster spawned. */
	private static void camp(Scene s) {
		CampPiece piece = io.github.bubba8587.shared.test.TestWalls.inside(s.area(),
				CampCommand.build(s.level, s.at(24, 0, 22), CampKind.SKELETON, CampTuning.Size.MEDIUM, 11L));
		for (CampSite site : CampSites.all(s.level)) {
			if (site.centre().equals(piece.centre())) {
				s.notes.add("camp roster " + CampRoster.spawn(s.level, site).size());
			}
		}
	}

	/** Eight sleeping undead by the path, with a note block played every 1.5 s beside them. */
	private static void sleepers(Scene s) {
		for (int i = 0; i < 8; i++) {
			UndeadVariant variant = i % 2 == 0 ? UndeadVariant.ZOMBIE : UndeadVariant.SKELETON;
			BlockPos pos = s.at(56 + (i % 4) * 3, 0, 22 + (i / 4) * 3);
			s.level.setBlockAndUpdate(pos, io.github.bubba8587.bubbas_reworked_mobs.registry.ModBlocks.sleeper(variant).defaultBlockState()
					.setValue(SleeperBlock.POSE, SleeperPose.SITTING).setValue(SleeperBlock.FACING, Direction.SOUTH));
		}
		set(s, s.at(52, 0, 24), Blocks.NOTE_BLOCK);
		s.noteSwitches.add(s.at(52, 0, 25));
	}

	/** Three creepers behind a wall, watching the player who stands still. */
	private static void creepers(Scene s) {
		for (int x = 50; x <= 70; x++) {
			for (int dy = 0; dy < 3; dy++) {
				set(s, s.at(x, dy, 94), Blocks.COBBLESTONE);
			}
		}
		long now = s.level.getGameTime();
		for (int i = 0; i < 3; i++) {
			Creeper creeper = EntityTypes.CREEPER.create(s.level, EntitySpawnReason.COMMAND);
			BlockPos at = s.at(54 + i * 6, 0, 98);
			creeper.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0.0F, 0.0F);
			creeper.setPersistenceRequired();
			s.level.addFreshEntity(creeper);
			CreeperAccess.mind(creeper).watch(s.watched, now);
		}
	}

	/** A closed stone room 9 x 16 x 9 with a spider nest and its sleeper under the ceiling. */
	private static void nest(Scene s) {
		BlockPos base = s.at(108, 0, 8);
		for (int x = -1; x <= 9; x++) {
			for (int z = -1; z <= 9; z++) {
				for (int dy = 0; dy <= 15; dy++) {
					boolean shell = x == -1 || x == 9 || z == -1 || z == 9 || dy == 15;
					if (shell) {
						set(s, base.offset(x, dy, z), Blocks.STONE);
					}
				}
			}
		}
		BlockPos top = base.offset(4, 14, 4);
		for (BlockPos web : List.of(top, top.east(), top.west(), top.north())) {
			set(s, web, Blocks.COBWEB);
		}
		SpiderNest nest = Spiders.SPIDER_NEST.create(s.level, EntitySpawnReason.STRUCTURE);
		nest.setPos(top.getX() + 0.5, top.getY() + 0.5, top.getZ() + 0.5);
		nest.setDepth(14);
		s.level.addFreshEntity(nest);
		NestSpider spider = Spiders.NEST_SPIDER.create(s.level, EntitySpawnReason.STRUCTURE);
		spider.hangFrom(new Vec3(top.getX() + 0.5, top.getY() + 1.0, top.getZ() + 0.5));
		s.level.addFreshEntity(spider);
	}

	/** A pool: 2-deep shallows by the shore and a deep pit, with a drowned lurking in the shallows. */
	private static void pool(Scene s) {
		for (int x = 88; x <= 104; x++) {
			for (int z = 44; z <= 60; z++) {
				boolean shallow = x <= 92;
				int depth = shallow ? 2 : 6;
				for (int dy = 1; dy <= depth; dy++) {
					s.level.setBlockAndUpdate(s.at(x, -dy, z), Blocks.WATER.defaultBlockState());
				}
			}
		}
		Drowned drowned = EntityTypes.DROWNED.create(s.level, EntitySpawnReason.COMMAND);
		BlockPos spot = s.at(89, -2, 52);
		drowned.snapTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, 0.0F, 0.0F);
		drowned.setPersistenceRequired();
		s.level.addFreshEntity(drowned);
		LurkSpots.Spot lurk = LurkSpots.at(s.level, s.at(89, 1, 52));
		if (lurk != null) {
			DrownedAccess.mind(drowned).lurkAt(drowned, lurk);
		} else {
			s.notes.add("no lurk spot found: the drowned swims free");
		}
	}

	/** Working golems: a Stoker with a chest and furnace, a Scuttler carrying a barrel, a Tether between two lodestones, an Amethyst at a note block. */
	private static void golems(Scene s) {
		ServerLevel level = s.level;
		// Stoker
		BlockPos chestPos = s.at(44, 0, 60);
		set(s, chestPos, Blocks.CHEST);
		if (level.getBlockEntity(chestPos) instanceof ChestBlockEntity chest) {
			chest.setItem(0, new ItemStack(Items.RAW_IRON, 64));
			chest.setItem(1, new ItemStack(Items.COAL, 32));
			chest.setItem(2, new ItemStack(Items.BEEF, 32));
		}
		set(s, s.at(48, 0, 60), Blocks.FURNACE);
		set(s, s.at(48, 0, 64), Blocks.SMOKER);
		StokerGolem stoker = StokerGolems.STOKER_GOLEM.create(level, EntitySpawnReason.COMMAND);
		BlockPos home = s.at(46, 0, 62);
		stoker.snapTo(home.getX() + 0.5, home.getY(), home.getZ() + 0.5, 0.0F, 0.0F);
		stoker.setWorkRange(8);
		stoker.setHomeTo(home, 4);
		level.addFreshEntity(stoker);
		// Scuttler (laid out as ScuttlerGolemGameTest's station, its floor the stage's top)
		BlockPos b = s.at(56, -1, 58);
		BlockPos pickup = b.offset(1, 2, 1);
		BlockPos dropoff = b.offset(6, 1, 6);
		set(s, pickup.below(), Blocks.SCULK);
		BlockPos patch1 = b.offset(2, 0, 1);
		BlockPos patch2 = b.offset(4, 0, 6);
		set(s, pickup, Blocks.BARREL);
		set(s, pickup.above(3), Blocks.STONE);
		set(s, dropoff.above(4), Blocks.STONE);
		for (int dx = 0; dx <= 1; dx++) {
			for (int dz = 0; dz <= 1; dz++) {
				BlockPos p1 = patch1.offset(dx, 0, dz);
				BlockPos p2 = patch2.offset(dx, 0, dz);
				set(s, p1, Blocks.SCULK);
				set(s, p2, Blocks.SCULK);
				io.github.bubba8587.bubbas_totems_artifacts.api.RuneCarvings.carve(level, p1, Direction.UP, 0);
				io.github.bubba8587.bubbas_totems_artifacts.api.RuneCarvings.carve(level, p2, Direction.UP, 0);
				io.github.bubba8587.bubbas_world_tweaks.api.ScuttlerRunes.onCarved(level, null, p1, Direction.UP);
				io.github.bubba8587.bubbas_world_tweaks.api.ScuttlerRunes.onCarved(level, null, p2, Direction.UP);
			}
		}
		io.github.bubba8587.bubbas_totems_artifacts.api.RuneCarvings.carve(level, pickup.above(3), Direction.DOWN, 1);
		io.github.bubba8587.bubbas_totems_artifacts.api.RuneCarvings.carve(level, dropoff.above(4), Direction.DOWN, 1);
		io.github.bubba8587.bubbas_world_tweaks.api.ScuttlerRunes.onCarved(level, null, pickup.above(3), Direction.DOWN);
		io.github.bubba8587.bubbas_world_tweaks.api.ScuttlerRunes.onCarved(level, null, dropoff.above(4), Direction.DOWN);
		if (level.getBlockEntity(pickup) instanceof BarrelBlockEntity barrel) {
			for (int i = 0; i < barrel.getContainerSize(); i++) {
				barrel.setItem(i, new ItemStack(Items.COBBLESTONE, 64));
			}
		}
		ScuttlerGolem scuttler = ScuttlerGolems.SCUTTLER_GOLEM.create(level, EntitySpawnReason.COMMAND);
		BlockPos sAt = b.offset(2, 1, 1);
		scuttler.snapTo(sAt.getX() + 0.5, sAt.getY(), sAt.getZ() + 0.5, 0.0F, 0.0F);
		level.addFreshEntity(scuttler);
		scuttler.assignHomePatch(level, patch1);
		// Tether, cycling between two lodestones with a pig on its lead
		BlockPos lodeA = s.at(70, 0, 58);
		BlockPos lodeB = s.at(74, 0, 62);
		set(s, lodeA, Blocks.LODESTONE);
		set(s, lodeB, Blocks.LODESTONE);
		TetherGolem tether = TetherGolems.TETHER_GOLEM.create(level, EntitySpawnReason.COMMAND);
		tether.snapTo(lodeB.getX() + 0.5, lodeB.getY() + 1.0, lodeB.getZ() + 0.5, 0.0F, 0.0F);
		level.addFreshEntity(tether);
		tether.setBasePos(lodeA);
		Vec3 aPt = TetherPath.anchorPoint(lodeA);
		tether.tetherPath().record(level, aPt.add(2.0, 0.0, 2.0));
		tether.tetherPath().record(level, aPt.add(4.0, 0.0, 4.0));
		if (!tether.addStation(lodeB)) {
			s.notes.add("the tether golem refused its second lodestone");
		}
		var pig = EntityTypes.PIG.create(level, EntitySpawnReason.COMMAND);
		pig.snapTo(lodeB.getX() + 0.5, lodeB.getY(), lodeB.getZ() + 1.5, 0.0F, 0.0F);
		level.addFreshEntity(pig);
		pig.setLeashedTo(tether, true);
		// Amethyst, recording a note block played every 1.5 s
		AmethystGolem amethyst = AmethystGolems.AMETHYST_GOLEM.create(level, EntitySpawnReason.COMMAND);
		BlockPos aAt = s.at(80, 0, 60);
		amethyst.snapTo(aAt.getX() + 0.5, aAt.getY(), aAt.getZ() + 0.5, 0.0F, 0.0F);
		level.addFreshEntity(amethyst);
		set(s, s.at(82, 0, 60), Blocks.NOTE_BLOCK);
		s.noteSwitches.add(s.at(83, 0, 60));
		amethyst.toggleRecording(level);
	}

	/** A Glimmer bound to the walker, sent to light a spot. */
	private static void glimmer(Scene s) {
		GlimmerEntity glimmer = Glimmers.GLIMMER.create(s.level, EntitySpawnReason.COMMAND);
		BlockPos at = s.at(40, 1, 44);
		glimmer.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0.0F, 0.0F);
		s.level.addFreshEntity(glimmer);
		glimmer.setOwner(s.walker.getUUID());
		glimmer.settleAt(s.at(40, 2, 46));
	}

	/** Four Warding statues in a 20-block square: a closed ward the walker passes through. */
	private static void statues(Scene s) {
		BlockState statue = TotemStatueBlock.stateFor(TotemType.WARDING);
		for (int[] c : new int[][] {{8, 96}, {28, 96}, {8, 116}, {28, 116}}) {
			s.level.setBlockAndUpdate(s.at(c[0], 0, c[1]), statue);
		}
	}

	/** Two one-layer beacons: one holding a speed gem, one a Totem of Growth with saplings round it. */
	private static void beacons(Scene s) {
		var gem = new io.github.bubba8587.bubbas_infused_gems.gem.Gem(io.github.bubba8587.bubbas_infused_gems.gem.GemText.holder("speed"), 6, 3, 1.0F,
				Optional.empty(), Optional.empty());
		beacon(s, s.at(96, 1, 100), io.github.bubba8587.bubbas_infused_gems.station.GemEnchanting.finished(gem));
		beacon(s, s.at(112, 1, 100), new ItemStack(io.github.bubba8587.bubbas_totems_artifacts.registry.ModItems.TOTEM_OF_GROWTH));
		for (int i = 0; i < 6; i++) {
			set(s, s.at(106 + i * 2, 0, 108), Blocks.OAK_SAPLING);
		}
	}

	private static void beacon(Scene s, BlockPos pos, ItemStack item) {
		for (int x = -1; x <= 1; x++) {
			for (int z = -1; z <= 1; z++) {
				set(s, pos.offset(x, -1, z), Blocks.IRON_BLOCK);
			}
		}
		set(s, pos, Blocks.BEACON);
		if (s.level.getBlockEntity(pos) instanceof BeaconBlockEntity beacon) {
			((ReworkedBeacon) beacon).bubba$setItem(item);
		} else {
			s.notes.add("no beacon at " + pos.toShortString());
		}
	}

	/** A basin of Soulfire Lava with one source spilling over its floor. */
	private static void soulfireLava(Scene s) {
		for (int x = 98; x <= 102; x++) {
			for (int z = 78; z <= 82; z++) {
				s.level.setBlockAndUpdate(s.at(x, -1, z), SoulfireLava.BLOCK.defaultBlockState());
			}
		}
		s.level.setBlockAndUpdate(s.at(108, 0, 80), SoulfireLava.BLOCK.defaultBlockState());
	}

	/** Wanderings sites along the walker's path. */
	private static void sites(Scene s) {
		var random = s.level.getRandom();
		int placed = 0;
		int[][] spots = {{30, 46}, {74, 36}, {80, 84}, {44, 102}, {16, 66}};
		Site.Kind[] kinds = {Site.Kind.LONE_BLOCK, Site.Kind.CAMPFIRE, Site.Kind.STANDING_STONES, Site.Kind.FLOWER_POTS, Site.Kind.TRILITHON};
		for (int i = 0; i < spots.length; i++) {
			BlockPos at = s.at(spots[i][0], 0, spots[i][1]);
			if (SitePlacer.surface(s.level, random, kinds[i], at.getX(), at.getZ()) != null) {
				placed++;
			}
		}
		s.notes.add(placed + " of " + spots.length + " Wanderings sites placed");
	}
}
