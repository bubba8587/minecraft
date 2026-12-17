// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.test;

import io.github.bubba8587.bubbas_totems_artifacts.gathering.GatheringRing;
import io.github.bubba8587.bubbas_totems_artifacts.growth.Growth;
import io.github.bubba8587.bubbas_totems_artifacts.herding.Herding;
import io.github.bubba8587.bubbas_totems_artifacts.herding.HerdingWhistle;
import io.github.bubba8587.bubbas_totems_artifacts.herding.WhistleMind;
import io.github.bubba8587.bubbas_totems_artifacts.registry.ModItems;
import io.github.bubba8587.bubbas_totems_artifacts.skies.ClearSkies;
import io.github.bubba8587.bubbas_totems_artifacts.skies.StormEnding;
import io.github.bubba8587.bubbas_totems_artifacts.statue.StatueEffects;
import io.github.bubba8587.bubbas_totems_artifacts.statue.TotemStatueBlock;
import io.github.bubba8587.bubbas_totems_artifacts.statue.TotemType;
import io.github.bubba8587.bubbas_totems_artifacts.totems.TotemAreas;
import net.minecraft.core.BlockPos;
import io.github.bubba8587.bubbas_totems_artifacts.totems.TotemsTuning;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.saveddata.WeatherData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

/** The totems and changes of 2026-11-22. */
public class NewTotemsGameTest {
	private static boolean inArea(ServerLevel level, TotemAreas.Kind kind, BlockPos pos) {
		return TotemAreas.all(level, kind).stream().anyMatch(a -> a.box().contains(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5));
	}

	private static ItemEntity drop(GameTestHelper helper, Vec3 rel, ItemStack stack) {
		Vec3 at = helper.absoluteVec(rel);
		ItemEntity item = new ItemEntity(helper.getLevel(), at.x, at.y, at.z, stack);
		item.setDeltaMovement(Vec3.ZERO);
		helper.getLevel().addFreshEntity(item);
		return item;
	}

	/** An item 6 blocks out ends up in a chest through a side hopper. */
	@GameTest(structure = TestSupport.FIELD, maxTicks = 300)
	public void gatheringRingFeedsASideHopper(GameTestHelper helper) {
		BlockPos beacon = new BlockPos(4, 1, 8);
		helper.setBlock(beacon, Blocks.BEACON);
		helper.setBlock(beacon.east(), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.EAST));
		helper.setBlock(beacon.east(2), Blocks.CHEST);
		ItemEntity item = drop(helper, new Vec3(10.5, 1.1, 8.5), new ItemStack(Items.DIRT, 5));
		BlockPos absolute = helper.absolutePos(beacon);
		ServerLevel level = helper.getLevel();
		GatheringRing.put(level, absolute, new AABB(absolute).inflate(10.0), 400);
		helper.succeedWhen(() -> {
			ChestBlockEntity chest = helper.getBlockEntity(beacon.east(2), ChestBlockEntity.class);
			helper.assertTrue(chest.getItem(0).is(Items.DIRT) && chest.getItem(0).getCount() == 5,
					"chest holds " + chest.getItem(0) + "; item at " + item.position() + " alive " + item.isAlive());
		});
	}

	/**
	 * Milestone. A gathering statue rings dropped items within its radius (none beyond it), puts nothing into a chest it
	 * touches, and a hopper beside it takes the ring's items into a chest.
	 */
	@GameTest(structure = TestSupport.FIELD, maxTicks = 300)
	public void gatheringStatueRingsItemsForASideHopper(GameTestHelper helper) {
		BlockPos statue = new BlockPos(8, 1, 8);
		helper.setBlock(statue, TotemStatueBlock.stateFor(TotemType.GATHERING));
		helper.setBlock(statue.west(), Blocks.CHEST);
		helper.setBlock(statue.east(), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.EAST));
		helper.setBlock(statue.east(2), Blocks.CHEST);
		ItemEntity near = drop(helper, new Vec3(8.5, 1.1, 8.5 + TotemsTuning.STATUE_RADIUS - 1), new ItemStack(Items.DIRT, 5));
		ItemEntity far = drop(helper, new Vec3(8.5, 1.1, 8.5 - TotemsTuning.STATUE_RADIUS - 2), new ItemStack(Items.STONE, 1));
		Vec3 farStart = far.position();
		helper.succeedWhen(() -> {
			ChestBlockEntity side = helper.getBlockEntity(statue.west(), ChestBlockEntity.class);
			helper.assertTrue(side.isEmpty(), "the touching chest got " + side.getItem(0));
			ChestBlockEntity chest = helper.getBlockEntity(statue.east(2), ChestBlockEntity.class);
			helper.assertTrue(chest.getItem(0).is(Items.DIRT) && chest.getItem(0).getCount() == 5,
					"chest holds " + chest.getItem(0) + "; item at " + near.position() + " alive " + near.isAlive());
			helper.assertTrue(far.isAlive() && far.position().distanceTo(farStart) < 0.5, "an item beyond the radius moved: " + far.position());
		});
	}

	/** Growth plants one dropped seed on farmland. */
	@GameTest(structure = TestSupport.FIELD, maxTicks = 20)
	public void growthPlantsDroppedSeeds(GameTestHelper helper) {
		for (int x = 3; x <= 5; x++) {
			for (int z = 7; z <= 9; z++) {
				helper.setBlock(new BlockPos(x, 0, z), Blocks.FARMLAND);
			}
		}
		ItemEntity seeds = drop(helper, new Vec3(4.5, 1.0, 8.5), new ItemStack(Items.WHEAT_SEEDS, 3));
		AABB box = new AABB(helper.absolutePos(new BlockPos(4, 1, 8))).inflate(4.0);
		boolean planted = false;
		for (int i = 0; i < 80 && !planted; i++) {
			planted = Growth.plant(helper.getLevel(), box);
		}
		helper.assertTrue(planted, "never planted");
		helper.assertTrue(seeds.getItem().getCount() == 2, "seeds left " + seeds.getItem().getCount());
		int wheat = 0;
		for (int x = 3; x <= 5; x++) {
			for (int z = 7; z <= 9; z++) {
				wheat += helper.getBlockState(new BlockPos(x, 1, z)).is(Blocks.WHEAT) ? 1 : 0;
			}
		}
		helper.assertTrue(wheat == 1, "wheat planted " + wheat);
		helper.assertFalse(Growth.plantable(new ItemStack(Items.DIRT)), "dirt counts as a seed");
		helper.succeed();
	}

	/** Growth plants only inside its area: a seed at the area's edge with farmland only outside it stays unplanted. */
	@GameTest(structure = TestSupport.FIELD, maxTicks = 20)
	public void growthPlantsOnlyInsideItsArea(GameTestHelper helper) {
		for (int x = 6; x <= 8; x++) {
			for (int z = 7; z <= 9; z++) {
				helper.setBlock(new BlockPos(x, 0, z), Blocks.FARMLAND);
			}
		}
		ItemEntity seeds = drop(helper, new Vec3(5.5, 1.0, 8.5), new ItemStack(Items.WHEAT_SEEDS, 3));
		AABB box = new AABB(helper.absolutePos(new BlockPos(4, 1, 8))).inflate(1.0);
		for (int i = 0; i < 200; i++) {
			Growth.plant(helper.getLevel(), box);
		}
		helper.assertTrue(seeds.getItem().getCount() == 3, "planted outside the area: seeds left " + seeds.getItem().getCount());
		helper.succeed();
	}

	/** Growth needs room around a spot: a sapling isn't planted in a walled hole, a cactus isn't planted beside a block. */
	@GameTest(structure = TestSupport.FIELD, maxTicks = 20)
	public void growthNeedsRoomAround(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		helper.setBlock(new BlockPos(20, 0, 3), Blocks.DIRT);
		for (BlockPos wall : java.util.List.of(new BlockPos(19, 1, 3), new BlockPos(21, 1, 3), new BlockPos(20, 1, 2), new BlockPos(20, 1, 4))) {
			helper.setBlock(wall, Blocks.STONE);
		}
		helper.setBlock(new BlockPos(20, 0, 8), Blocks.SAND);
		helper.setBlock(new BlockPos(21, 1, 8), Blocks.STONE);
		record Case(BlockPos spot, ItemStack stack) {
		}
		for (Case c : java.util.List.of(new Case(new BlockPos(20, 1, 3), new ItemStack(Items.OAK_SAPLING, 4)),
				new Case(new BlockPos(20, 1, 8), new ItemStack(Items.CACTUS, 4)))) {
			drop(helper, Vec3.atBottomCenterOf(c.spot()).add(0, 0.05, 0), c.stack());
			AABB box = new AABB(helper.absolutePos(c.spot())).inflate(0.6);
			for (int i = 0; i < 200; i++) {
				Growth.plant(level, box);
			}
			helper.assertTrue(helper.getBlockState(c.spot()).isAir(), c.stack().getItem() + " planted without room: " + helper.getBlockState(c.spot()));
		}
		helper.succeed();
	}

	/** Growth never plants on top of another plant: sugar cane, bamboo and cactus don't stack; a sapling still goes on dirt. */
	@GameTest(structure = TestSupport.FIELD, maxTicks = 20)
	public void growthNeverStacksPlants(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		helper.setBlock(new BlockPos(2, 0, 3), Blocks.SAND);
		helper.setBlock(new BlockPos(1, 0, 3), Blocks.WATER);
		helper.setBlock(new BlockPos(2, 1, 3), Blocks.SUGAR_CANE);
		helper.setBlock(new BlockPos(6, 0, 3), Blocks.DIRT);
		helper.setBlock(new BlockPos(6, 1, 3), Blocks.BAMBOO);
		helper.setBlock(new BlockPos(10, 0, 3), Blocks.SAND);
		helper.setBlock(new BlockPos(10, 1, 3), Blocks.CACTUS);
		record Case(BlockPos top, ItemStack stack) {
		}
		java.util.List<Case> cases = java.util.List.of(new Case(new BlockPos(2, 2, 3), new ItemStack(Items.SUGAR_CANE, 8)),
				new Case(new BlockPos(6, 2, 3), new ItemStack(Items.BAMBOO, 8)), new Case(new BlockPos(10, 2, 3), new ItemStack(Items.CACTUS, 8)));
		for (Case c : cases) {
			drop(helper, Vec3.atBottomCenterOf(c.top()).add(0, 0.05, 0), c.stack());
			AABB box = new AABB(helper.absolutePos(c.top())).inflate(0.6);
			for (int i = 0; i < 200; i++) {
				Growth.plant(level, box);
			}
			helper.assertTrue(helper.getBlockState(c.top()).isAir(), c.stack().getItem() + " planted on its own kind: " + helper.getBlockState(c.top()));
		}
		helper.assertTrue(Growth.isPlant(Blocks.WHEAT.defaultBlockState()) && Growth.isPlant(Blocks.OAK_SAPLING.defaultBlockState())
				&& Growth.isPlant(Blocks.POPPY.defaultBlockState()), "crops, saplings or flowers don't count as plants");
		for (int x = 13; x <= 15; x++) {
			for (int z = 7; z <= 9; z++) {
				helper.setBlock(new BlockPos(x, 0, z), Blocks.DIRT);
			}
		}
		ItemEntity sapling = drop(helper, new Vec3(14.5, 1.0, 8.5), new ItemStack(Items.OAK_SAPLING));
		AABB saplingBox = new AABB(helper.absolutePos(new BlockPos(14, 1, 8))).inflate(1.5);
		boolean planted = false;
		for (int i = 0; i < 200 && !planted; i++) {
			planted = Growth.plant(level, saplingBox);
		}
		helper.assertTrue(planted && !sapling.isAlive(), "the sapling was never planted on dirt");
		helper.succeed();
	}

	/** Core. */
	public void herdingPastureKeepsLivestockIn(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		var cow = helper.spawn(EntityTypes.COW, new BlockPos(4, 1, 8));
		Zombie zombie = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(5, 1, 8));
		BlockPos out = helper.absolutePos(new BlockPos(12, 1, 8));
		BlockPos in = helper.absolutePos(new BlockPos(5, 1, 9));
		helper.assertFalse(Herding.keepsIn(cow, out.getX(), out.getY(), out.getZ()), "blocked with no pasture");
		TotemAreas.put(level, TotemAreas.Kind.HERDING, "test", new AABB(helper.absolutePos(new BlockPos(4, 1, 8))).inflate(3.0), 1, 100);
		helper.assertTrue(Herding.keepsIn(cow, out.getX(), out.getY(), out.getZ()), "cow may walk out of the pasture");
		helper.assertFalse(Herding.keepsIn(cow, in.getX(), in.getY(), in.getZ()), "cow can't move inside the pasture");
		helper.assertFalse(Herding.keepsIn(zombie, out.getX(), out.getY(), out.getZ()), "a zombie is kept in");
		TotemAreas.remove(level, TotemAreas.Kind.HERDING, "test");
		cow.discard();
		zombie.discard();
		helper.succeed();
	}

	/**
	 * Milestone. Two overlapping pastures: a cow in the overlap belongs to the one whose centre is nearer, whichever the
	 * game lists first (both key orders tried).
	 */
	@GameTest(structure = TestSupport.FIELD, maxTicks = 20)
	public void herdingOverlapGoesToNearerPasture(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		var cow = helper.spawn(EntityTypes.COW, new BlockPos(7, 1, 8));
		AABB west = new AABB(helper.absolutePos(new BlockPos(4, 1, 8))).inflate(3.0);
		AABB east = new AABB(helper.absolutePos(new BlockPos(9, 1, 8))).inflate(3.0);
		BlockPos intoEast = helper.absolutePos(new BlockPos(11, 1, 8));
		BlockPos intoWest = helper.absolutePos(new BlockPos(3, 1, 8));
		for (String[] keys : new String[][] { { "a", "b" }, { "b", "a" } }) {
			TotemAreas.put(level, TotemAreas.Kind.HERDING, keys[0], west, 1, 100);
			TotemAreas.put(level, TotemAreas.Kind.HERDING, keys[1], east, 1, 100);
			helper.assertTrue(Herding.pastureOf(level, cow.position()).box().equals(east), "the cow in the overlap isn't in the nearer (east) pasture");
			helper.assertFalse(Herding.keepsIn(cow, intoEast.getX(), intoEast.getY(), intoEast.getZ()), "the cow can't walk on into its own pasture");
			helper.assertTrue(Herding.keepsIn(cow, intoWest.getX(), intoWest.getY(), intoWest.getZ()), "the cow may walk out into the farther pasture");
			TotemAreas.remove(level, TotemAreas.Kind.HERDING, keys[0]);
			TotemAreas.remove(level, TotemAreas.Kind.HERDING, keys[1]);
		}
		cow.discard();
		helper.succeed();
	}

	/** Core. */
	public void clearSkiesKeepsRainOff(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos centre = helper.absolutePos(new BlockPos(4, 1, 8));
		TotemAreas.put(level, TotemAreas.Kind.CLEAR_SKIES, "test", new AABB(centre).inflate(2.0), 1, 100);
		helper.runAfterDelay(1, () -> {
			helper.assertTrue(ClearSkies.clearAt(level, centre.getX() + 2, centre.getZ()), "edge column not clear");
			helper.assertFalse(ClearSkies.clearAt(level, centre.getX() + 3, centre.getZ()), "column outside is clear");
			float before = level.getRainLevel(1.0F);
			level.setRainLevel(1.0F);
			try {
				BlockPos inside = level.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, centre);
				helper.assertTrue(level.precipitationAt(inside) == Biome.Precipitation.NONE, "it rains inside: " + level.precipitationAt(inside));
				helper.assertFalse(level.isRainingAt(inside), "isRainingAt inside");
			} finally {
				level.setRainLevel(before);
				TotemAreas.remove(level, TotemAreas.Kind.CLEAR_SKIES, "test");
			}
			helper.succeed();
		});
	}

	/** Core: the totem's use ends the storm and hits the user; its statue ends it and spares the clicker; a beacon ends it by chance. */
	public void clearSkiesEndsStorms(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos statue = new BlockPos(4, 1, 8);
		helper.setBlock(statue, TotemStatueBlock.stateFor(TotemType.CLEAR_SKIES));
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		player.snapTo(helper.absoluteVec(new Vec3(5.5, 1.0, 8.5)));
		player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
		ItemStack totem = new ItemStack(ModItems.TOTEM_OF_CLEAR_SKIES);
		player.setItemInHand(InteractionHand.MAIN_HAND, totem);
		WeatherData weather = level.getServer().getWeatherData();
		float before = level.getRainLevel(1.0F);
		try {
			storm(level);
			player.gameMode.useItemOn(player, level, totem, InteractionHand.MAIN_HAND,
					new BlockHitResult(helper.absoluteVec(new Vec3(4.8, 1.5, 8.5)), Direction.EAST, helper.absolutePos(statue), false));
			helper.assertFalse(weather.isRaining() || weather.isThundering(), "a click on the statue didn't end the storm");
			helper.assertTrue(player.getHealth() == player.getMaxHealth(), "the statue's lightning hurt the player");
			helper.assertTrue(helper.getBlockState(statue).getBlock() instanceof TotemStatueBlock, "the statue is gone");

			storm(level);
			helper.assertTrue(totem.use(level, player, InteractionHand.MAIN_HAND).consumesAction(), "the totem did nothing in a storm");
			helper.assertFalse(weather.isRaining() || weather.isThundering(), "the totem didn't end the storm");
			helper.assertTrue(player.getHealth() == player.getMaxHealth() - 5.0F, "lightning should take 5 health, left " + player.getHealth());
			helper.assertTrue(player.getMainHandItem().is(ModItems.TOTEM_OF_CLEAR_SKIES), "the totem was used up");
			helper.assertFalse(totem.use(level, player, InteractionHand.MAIN_HAND).consumesAction(), "a second use while the rain fades struck again");

			storm(level);
			int pulses = 0;
			while (!StormEnding.byBeacon(level, 4, level.getRandom()) && pulses < 2000) {
				pulses++;
			}
			helper.assertFalse(weather.isRaining(), "a 4-layer beacon never ended the storm");
			helper.assertFalse(StormEnding.byBeacon(level, 4, level.getRandom()), "a beacon ended clear weather");
		} finally {
			level.getServer().setWeatherParameters(0, 0, false, false);
			level.setRainLevel(before);
			player.discard();
		}
		helper.succeed();
	}

	private static void storm(ServerLevel level) {
		level.getServer().setWeatherParameters(0, 6000, true, true);
		level.setRainLevel(1.0F);
	}

	/** Growth and Herding statues set their areas, nothing past radius + 2; Keeping none. */
	@GameTest(structure = TestSupport.FIELD, maxTicks = 40)
	public void statuesPulseTheirArea(GameTestHelper helper) {
		BlockPos growth = new BlockPos(3, 1, 8);
		BlockPos herding = new BlockPos(8, 1, 8);
		helper.setBlock(growth, TotemStatueBlock.stateFor(TotemType.GROWTH));
		helper.setBlock(herding, TotemStatueBlock.stateFor(TotemType.HERDING));
		helper.setBlock(new BlockPos(15, 1, 8), TotemStatueBlock.stateFor(TotemType.KEEPING));
		helper.assertFalse(StatueEffects.pulses(TotemType.KEEPING), "Keeping pulses");
		ServerLevel level = helper.getLevel();
		helper.succeedWhen(() -> {
			helper.assertTrue(inArea(level, TotemAreas.Kind.GROWTH, helper.absolutePos(growth.offset(2, 0, 2))), "no growth area");
			helper.assertFalse(inArea(level, TotemAreas.Kind.GROWTH, helper.absolutePos(growth.offset(TotemsTuning.STATUE_RADIUS + 2, 0, 0))), "growth area too big");
			helper.assertTrue(inArea(level, TotemAreas.Kind.HERDING, helper.absolutePos(herding.offset(TotemsTuning.HERDING_STATUE_RADIUS, 0, 0))), "pasture smaller than its radius");
			helper.assertFalse(inArea(level, TotemAreas.Kind.HERDING, helper.absolutePos(herding.offset(TotemsTuning.HERDING_STATUE_RADIUS + 2, 0, 0))), "pasture too big");
		});
	}

	private static net.minecraft.server.level.ServerPlayer whistler(GameTestHelper helper, double x, float yaw) {
		net.minecraft.server.level.ServerPlayer player = TestSupport.survivalPlayer(helper);
		Vec3 at = helper.absoluteVec(new Vec3(x, 1.0, 8.5));
		player.snapTo(at.x, at.y, at.z, yaw, 0.0F);
		return player;
	}

	private static ItemStack herdingTotem(net.minecraft.server.level.ServerPlayer player) {
		player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(io.github.bubba8587.bubbas_totems_artifacts.registry.ModItems.TOTEM_OF_HERDING));
		return player.getMainHandItem();
	}

	/** Whistle: only the bound horse walks over to the player and then is vanilla's again; another owned donkey stays. */
	@GameTest(structure = TestSupport.FIELD, maxTicks = 300)
	public void herdingWhistleCallsItsBoundMount(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		var player = whistler(helper, 20.5, -90.0F);
		var horse = helper.spawn(EntityTypes.HORSE, new BlockPos(2, 1, 4));
		var donkey = helper.spawn(EntityTypes.DONKEY, new BlockPos(2, 1, 12));
		horse.tameWithName(player);
		donkey.tameWithName(player);
		ItemStack totem = herdingTotem(player);
		helper.assertTrue(HerdingWhistle.bind(player, totem, horse), "couldn't bind an owned horse");
		totem.use(level, player, net.minecraft.world.InteractionHand.MAIN_HAND);
		helper.assertTrue(player.getCooldowns().isOnCooldown(totem), "no cooldown after a whistle");
		helper.succeedWhen(() -> {
			helper.assertTrue(helper.relativeVec(donkey.position()).x < 6.0, "the unbound donkey came");
			double reach = TotemsTuning.WHISTLE_ARRIVE + horse.getBbWidth() * 0.5 + 0.5;
			helper.assertTrue(horse.distanceTo(player) <= reach, "horse hasn't arrived: " + horse.distanceTo(player) + " away, " + WhistleMind.stateOf(horse));
			helper.assertTrue(WhistleMind.stateOf(horse) == WhistleMind.State.IDLE, "horse still answering after arriving");
		});
	}

	/** Binding: your grown tamed mounts and any harnessed happy ghast; not wild, someone else's, a foal or a bare ghast. */
	@GameTest(structure = TestSupport.FIELD, maxTicks = 20)
	public void herdingWhistleBindsOnlyYourMounts(GameTestHelper helper) {
		var player = whistler(helper, 20.5, -90.0F);
		var other = helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
		var mine = helper.spawn(EntityTypes.HORSE, new BlockPos(2, 1, 2));
		var wild = helper.spawn(EntityTypes.HORSE, new BlockPos(5, 1, 2));
		var theirs = helper.spawn(EntityTypes.HORSE, new BlockPos(8, 1, 2));
		var foal = helper.spawn(EntityTypes.HORSE, new BlockPos(11, 1, 2));
		var ghast = helper.spawn(EntityTypes.HAPPY_GHAST, new BlockPos(4, 2, 10));
		var bare = helper.spawn(EntityTypes.HAPPY_GHAST, new BlockPos(12, 2, 10));
		mine.tameWithName(player);
		theirs.tameWithName(other);
		foal.tameWithName(player);
		foal.setBaby(true);
		ghast.setItemSlot(net.minecraft.world.entity.EquipmentSlot.BODY, new ItemStack(Items.HARNESS.white()));
		helper.assertTrue(HerdingWhistle.bindable(mine, player), "own horse not bindable");
		helper.assertFalse(HerdingWhistle.bindable(wild, player), "wild horse bindable");
		helper.assertFalse(HerdingWhistle.bindable(theirs, player), "another player's horse bindable");
		helper.assertFalse(HerdingWhistle.bindable(foal, player), "a foal bindable");
		helper.assertTrue(HerdingWhistle.bindable(ghast, player), "harnessed happy ghast not bindable");
		helper.assertFalse(HerdingWhistle.bindable(bare, player), "happy ghast without a harness bindable");
		ItemStack totem = herdingTotem(player);
		helper.assertFalse(HerdingWhistle.bind(player, totem, wild), "bound a wild horse");
		helper.assertTrue(totem.get(io.github.bubba8587.bubbas_totems_artifacts.registry.ModComponents.BOUND_MOUNT) == null, "a refused bind marked the totem");
		helper.succeed();
	}

	/** A far mount jumps to a spot behind the player's facing (facing east, so west of them), then walks in. */
	@GameTest(structure = TestSupport.FIELD, maxTicks = 20)
	public void herdingWhistleFarMountLandsBehind(GameTestHelper helper) {
		var player = whistler(helper, 14.5, -90.0F);
		var horse = helper.spawn(EntityTypes.HORSE, new BlockPos(20, 1, 3));
		helper.assertTrue(HerdingWhistle.teleportBehind(helper.getLevel(), player, horse), "no spot behind the player");
		double behind = player.getX() - horse.getX();
		helper.assertTrue(behind >= 3.0 && behind <= 12.5, "landed " + behind + " behind the player");
		helper.succeed();
	}

	/** Hit while coming, the mount stops answering within a second and vanilla's panic takes it. */
	@GameTest(structure = TestSupport.FIELD, maxTicks = 100)
	public void herdingWhistleHitMountStopsComing(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		var player = whistler(helper, 20.5, -90.0F);
		var horse = helper.spawn(EntityTypes.HORSE, new BlockPos(2, 1, 8));
		horse.tameWithName(player);
		WhistleMind.of(horse).call(player, false);
		helper.runAfterDelay(TotemsTuning.WHISTLE_HEED_TICKS + 10, () -> {
			helper.assertTrue(WhistleMind.stateOf(horse) == WhistleMind.State.COME, "not coming: " + WhistleMind.stateOf(horse));
			horse.hurtServer(level, level.damageSources().playerAttack(player), 1.0F);
			helper.runAfterDelay(20, () -> {
				helper.assertTrue(WhistleMind.stateOf(horse) == WhistleMind.State.IDLE, "still coming after being hit");
				helper.succeed();
			});
		});
	}

	/** A brain-driven mount (a camel) walks in on its walk target, then strolls again as vanilla. */
	@GameTest(structure = TestSupport.FIELD, maxTicks = 400)
	public void herdingWhistleCamelWalksIn(GameTestHelper helper) {
		var player = whistler(helper, 20.5, -90.0F);
		var camel = helper.spawn(EntityTypes.CAMEL, new BlockPos(3, 1, 8));
		camel.tameWithName(player);
		WhistleMind.of(camel).call(player, false);
		helper.succeedWhen(() -> {
			double reach = TotemsTuning.WHISTLE_ARRIVE + camel.getBbWidth() * 0.5 + 0.5;
			helper.assertTrue(camel.distanceTo(player) <= reach, "camel hasn't arrived: " + camel.distanceTo(player) + " away, " + WhistleMind.stateOf(camel));
			helper.assertTrue(WhistleMind.stateOf(camel) == WhistleMind.State.IDLE, "camel still answering");
			helper.assertFalse(camel.getBrain().hasMemoryValue(net.minecraft.world.entity.ai.memory.MemoryModuleType.WALK_TARGET)
					&& WhistleMind.stateOf(camel) == WhistleMind.State.IDLE && camel.distanceTo(player) > reach, "walk target left behind");
		});
	}

	/** A nautilus whistled by a player on land swims to the water nearest them and stops there; with no water near, there is nowhere to meet. */
	@GameTest(structure = TestSupport.FIELD, maxTicks = 400)
	public void herdingWhistleNautilusMeetsAtTheShore(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(0, 1, 2), new BlockPos(11, 3, 14))) {
			boolean rim = pos.getX() == 0 || pos.getX() == 11 || pos.getZ() == 2 || pos.getZ() == 14;
			helper.setBlock(pos, rim ? Blocks.STONE.defaultBlockState() : pos.getY() <= 2 ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState());
		}
		var player = whistler(helper, 15.5, -90.0F);
		var nautilus = helper.spawn(EntityTypes.NAUTILUS, new BlockPos(2, 1, 8));
		nautilus.tame(player);
		helper.assertTrue(HerdingWhistle.waterNear(level, whistler(helper, 23.5, -90.0F), nautilus) == null, "found water 12 blocks from the pool's edge");
		BlockPos meet = HerdingWhistle.waterNear(level, player, nautilus);
		helper.assertTrue(helper.absolutePos(new BlockPos(10, 1, 8)).equals(meet), "meeting spot isn't the pool's near edge: " + meet + " vs " + helper.absolutePos(new BlockPos(10, 1, 8)));
		WhistleMind.of(nautilus).call(player, false);
		helper.succeedWhen(() -> {
			helper.assertTrue(WhistleMind.stateOf(nautilus) == WhistleMind.State.IDLE, "nautilus still answering: " + nautilus.position());
			helper.assertTrue(helper.relativeVec(nautilus.position()).x >= 7.0, "nautilus stopped short of the shore: " + helper.relativeVec(nautilus.position()));
			helper.assertTrue(nautilus.isInWater(), "nautilus left the water");
		});
	}
}
