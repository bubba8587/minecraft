// dte:B15
package io.github.bubba8587.bubbas_wanderings.test;

import java.util.List;
import java.util.Locale;

import io.github.bubba8587.bubbas_wanderings.WanderingsTuning;
import io.github.bubba8587.bubbas_wanderings.registry.ModAttachments;
import io.github.bubba8587.bubbas_wanderings.registry.ModBlocks;
import io.github.bubba8587.bubbas_wanderings.registry.ModItems;
import io.github.bubba8587.bubbas_wanderings.site.RuneLink;
import io.github.bubba8587.bubbas_wanderings.site.Site;
import io.github.bubba8587.bubbas_wanderings.site.SitePlacer;
import io.github.bubba8587.bubbas_wanderings.site.Sites;
import io.github.bubba8587.shared.test.TestCleanup;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.chunk.storage.RegionStorageInfo;
import net.minecraft.world.level.chunk.storage.SerializableChunkData;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.server.commands.FillBiomeCommand;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Sites: each kind pays once when solved, can be retried, never pays twice; worldgen finds and builds each kind. */
public class SitesGameTest {
	static final String FIELD = "bubbas_wanderings-test:field";
	private static final BlockPos MID = new BlockPos(10, 2, 10);

	static {
		TestCleanup.onAreaWipe(Sites::forgetIn);
	}

	/** A bench laid across a chunk border, its site recorded on the first pot's chunk: matching the pot in the next chunk pays. */
	public void benchAcrossAChunkBorderPays(GameTestHelper helper) {
		helper.assertTrue(WanderingsTuning.BENCH_MAX_POTS - 1 <= Site.REACH, "a bench of " + WanderingsTuning.BENCH_MAX_POTS + " pots reaches past Site.REACH");
		int x = 2;
		while ((helper.absolutePos(new BlockPos(x, 0, 0)).getX() & 15) != 0) {
			x++;
		}
		BlockPos first = new BlockPos(x - 1, MID.getY(), MID.getZ());
		BlockPos last = first.east(Site.REACH);
		for (int i = 0; i < Site.REACH; i++) {
			helper.setBlock(first.east(i), Blocks.POTTED_POPPY);
		}
		helper.setBlock(last, Blocks.FLOWER_POT);
		addSite(helper, Site.Kind.FLOWER_POTS, first, last);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		pot(helper, player, last, Items.POPPY);
		check(helper, 1, "matching the pot across the chunk border");
		helper.succeed();
	}

	/** A solved site stays solved through the chunk's real save and load (the world's own chunk format, read back from disk data). */
	public void solvedSiteSurvivesAChunkSaveAndLoad(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		helper.setBlock(MID, SitePlacer.LONE_BLOCK);
		addSite(helper, Site.Kind.LONE_BLOCK, MID);
		helper.destroyBlock(MID);
		check(helper, 1, "breaking the lone block");
		BlockPos abs = helper.absolutePos(MID);
		var chunk = level.getChunkAt(abs);
		var tag = SerializableChunkData.copyOf(level, chunk).write();
		var loaded = SerializableChunkData.parse(level, level.palettedContainerFactory(), tag)
				.read(level, level.getChunkSource().getPoiManager(), new RegionStorageInfo("test", level.dimension(), "chunk"), chunk.getPos());
		var sites = loaded.getAttachedOrElse(ModAttachments.SITES, List.<Site>of());
		helper.assertTrue(sites.stream().anyMatch(s -> s.pos().equals(abs) && s.solved()), "after a save and load the site is " + sites);
		helper.succeed();
	}

	/** Two sites on one block both pay; a finished test's area forgets its sites, so a later test there starts clean. */
	public void sitesOnOneBlockAllPayAndAreForgotten(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		helper.setBlock(MID, SitePlacer.LONE_BLOCK);
		addSite(helper, Site.Kind.LONE_BLOCK, MID);
		addSite(helper, Site.Kind.LONE_BLOCK, MID);
		helper.destroyBlock(MID);
		check(helper, 2, "breaking a block two sites watch");
		BlockPos abs = helper.absolutePos(MID);
		TestCleanup.wipeArea(level, new BoundingBox(abs).inflatedBy(1));
		helper.assertTrue(Sites.at(level, abs).stream().noneMatch(s -> s.pos().equals(abs)), "the wiped area still holds its sites");
		helper.succeed();
	}

	/** Two players at a site: solving it pays each a Wanderite only they can pick up; a player 20 off and a creative one get none. */
	public void aSolvedSitePaysEveryPlayerNear(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		helper.setBlock(MID, SitePlacer.LONE_BLOCK);
		addSite(helper, Site.Kind.LONE_BLOCK, MID);
		BlockPos abs = helper.absolutePos(MID);
		ServerPlayer a = BusyScene.player(level, "site_a");
		ServerPlayer b = BusyScene.player(level, "site_b");
		ServerPlayer far = BusyScene.player(level, "site_far");
		a.snapTo(abs.getX() + 2.5, abs.getY(), abs.getZ() + 0.5);
		b.snapTo(abs.getX() - 2.5, abs.getY(), abs.getZ() + 0.5);
		far.snapTo(abs.getX() + 20.5, abs.getY(), abs.getZ() + 0.5);
		helper.makeMockServerPlayerInLevel().snapTo(abs.getX() + 0.5, abs.getY(), abs.getZ() + 3.5);
		try {
			helper.destroyBlock(MID);
			var items = level.getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(2), e -> e.getItem().is(ModItems.WANDERITE));
			helper.assertValueEqual(items.size(), 2, "Wanderite popped for two players near");
			items.forEach(ItemEntity::setNoPickUpDelay);
			for (ServerPlayer p : java.util.List.of(far, a, b)) {
				items.forEach(e -> { if (e.isAlive()) { e.playerTouch(p); } });
			}
			helper.assertValueEqual(far.getInventory().countItem(ModItems.WANDERITE), 0, "the far player's take");
			helper.assertValueEqual(a.getInventory().countItem(ModItems.WANDERITE), 1, "A's take (only their own)");
			helper.assertValueEqual(b.getInventory().countItem(ModItems.WANDERITE), 1, "B's take");
		} finally {
			java.util.List.of(a, b, far).forEach(p -> level.getServer().getPlayerList().remove(p));
		}
		helper.succeed();
	}

	/** A lone block: breaking a neighbour pays nothing, breaking it pays once, a new one in its place pays nothing more. */
	public void loneBlockPaysOnce(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		helper.setBlock(MID, SitePlacer.LONE_BLOCK);
		addSite(helper, Site.Kind.LONE_BLOCK, MID);
		helper.setBlock(MID.east(), SitePlacer.LONE_BLOCK);
		helper.destroyBlock(MID.east());
		check(helper, 0, "breaking a neighbour");
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.gameMode.destroyBlock(helper.absolutePos(MID));
		check(helper, 1, "breaking the lone block");
		helper.setBlock(MID, SitePlacer.LONE_BLOCK);
		helper.destroyBlock(MID);
		check(helper, 1, "breaking it again");
		helper.assertTrue(Sites.at(level, helper.absolutePos(MID)).getFirst().solved(), "the site is marked solved");
		helper.succeed();
	}

	/** The "every site" checklist names every kind, and a solve credits the players around it. */
	public void solvesCountTowardTheChecklist(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		net.minecraft.advancements.AdvancementHolder every = level.getServer().getAdvancements().get(io.github.bubba8587.bubbas_wanderings.BubbasWanderings.id("every_site"));
		helper.assertTrue(every != null, "the every_site advancement is loaded");
		for (Site.Kind kind : Site.Kind.values()) {
			helper.assertTrue(every.value().criteria().containsKey(kind.getSerializedName()), "the checklist has " + kind.getSerializedName());
		}
		helper.assertTrue(every.value().criteria().size() == Site.Kind.values().length, "the checklist has nothing but site kinds");
		for (String own : List.of("look_through", "wishing_well")) {
			var adv = level.getServer().getAdvancements().get(io.github.bubba8587.bubbas_wanderings.BubbasWanderings.id(own));
			helper.assertTrue(adv != null && adv.value().criteria().size() == 1, "the " + own + " has its own advancement too");
		}
		helper.setBlock(MID, SitePlacer.LONE_BLOCK);
		addSite(helper, Site.Kind.LONE_BLOCK, MID);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.snapTo(Vec3.atBottomCenterOf(helper.absolutePos(MID.east(3))));
		player.gameMode.destroyBlock(helper.absolutePos(MID));
		helper.assertTrue(player.getAdvancements().getOrStartProgress(every).getCriterion("lone_block").isDone(), "the lone block counts for the player who broke it");
		helper.assertFalse(player.getAdvancements().getOrStartProgress(every).getCriterion("dig").isDone(), "other kinds don't");
		helper.succeed();
	}

	/** A dig X: digging an arm pays nothing and can be put back with any block; digging the centre pays once. */
	public void digCentrePaysOnce(GameTestHelper helper) {
		BlockPos centre = MID.below();
		for (BlockPos cell : SitePlacer.xCells(helper.absolutePos(centre))) {
			helper.getLevel().setBlockAndUpdate(cell, Blocks.COARSE_DIRT.defaultBlockState());
		}
		addSite(helper, Site.Kind.DIG, centre);
		BlockPos arm = centre.offset(1, 0, 1);
		helper.destroyBlock(arm);
		check(helper, 0, "digging an arm");
		helper.setBlock(arm, Blocks.DIRT);
		check(helper, 0, "filling the arm with dirt");
		helper.destroyBlock(centre);
		check(helper, 1, "digging the centre");
		helper.setBlock(centre, Blocks.COARSE_DIRT);
		helper.destroyBlock(centre);
		check(helper, 1, "digging the centre again");
		helper.succeed();
	}

	/** A cold campfire: breaking it or placing a cold one pays nothing; lighting any campfire there pays once. */
	public void campfirePaysOnceWhenLit(GameTestHelper helper) {
		helper.setBlock(MID, cold(Blocks.CAMPFIRE));
		addSite(helper, Site.Kind.CAMPFIRE, MID);
		helper.destroyBlock(MID);
		check(helper, 0, "breaking the cold campfire");
		helper.setBlock(MID, cold(Blocks.SOUL_CAMPFIRE));
		check(helper, 0, "placing a cold soul campfire");
		light(helper);
		helper.assertBlockProperty(MID, CampfireBlock.LIT, true);
		check(helper, 1, "lighting it with flint and steel");
		helper.setBlock(MID, cold(Blocks.SOUL_CAMPFIRE));
		light(helper);
		check(helper, 1, "lighting it again");
		helper.succeed();
	}

	/** Worldgen on a little hill: a lone block on top, and a campfire on a second hill. */
	public void surfacePlacesOnHilltops(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		RandomSource random = RandomSource.create(1);
		BlockPos flat = helper.absolutePos(MID);
		helper.assertTrue(SitePlacer.surface(level, random, Site.Kind.CAMPFIRE, flat.getX(), flat.getZ()) == null, "no campfire on flat ground");
		hill(helper, 5, 5);
		hill(helper, 14, 14);
		BlockPos a = helper.absolutePos(new BlockPos(5, 0, 5));
		BlockPos b = helper.absolutePos(new BlockPos(14, 0, 14));
		Site lone = SitePlacer.surface(level, random, Site.Kind.LONE_BLOCK, a.getX(), a.getZ());
		helper.assertTrue(lone != null, "a lone block on the hilltop");
		var loneBlock = level.getBlockState(lone.pos()).getBlock();
		helper.assertTrue(SitePlacer.LONE_BLOCKS.contains(loneBlock), "the lone block on a grassy hill is mossy cobblestone or sandstone, got " + loneBlock);
		Site fire = SitePlacer.surface(level, random, Site.Kind.CAMPFIRE, b.getX(), b.getZ());
		helper.assertTrue(fire != null, "a campfire on the hilltop");
		helper.assertTrue(level.getBlockState(fire.pos()).is(Blocks.CAMPFIRE) && !level.getBlockState(fire.pos()).getValue(CampfireBlock.LIT), "a cold campfire");
		helper.assertTrue(Sites.at(level, lone.pos()).contains(lone), "the lone block's site is recorded");
		helper.succeed();
	}

	/** Worldgen on flat grass: an X of 9 pattern blocks with its centre recorded. */
	public void surfacePlacesDigOnFlatGround(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos c = helper.absolutePos(MID);
		Site site = SitePlacer.surface(level, RandomSource.create(2), Site.Kind.DIG, c.getX(), c.getZ());
		helper.assertTrue(site != null, "an X on flat grass");
		helper.assertTrue(site.pos().equals(c.below()), "the centre is the ground under the column");
		var pattern = level.getBlockState(site.pos()).getBlock();
		helper.assertTrue(pattern != Blocks.GRASS_BLOCK, "the centre is a pattern block");
		for (BlockPos cell : SitePlacer.xCells(site.pos())) {
			helper.assertTrue(level.getBlockState(cell).is(pattern), "every cell of the X is " + pattern);
		}
		helper.succeed();
	}

	/** A fairy ring: standing beside the middle pays nothing; standing in it pays once; coming back pays nothing more. */
	public void ringPaysOnceWhenStoodIn(GameTestHelper helper, Site.Kind kind, Block plant) {
		for (int[] o : SitePlacer.ring(WanderingsTuning.FAIRY_RING_RADIUS)) {
			helper.setBlock(MID.offset(o[0], 0, o[1]), plant);
		}
		addSite(helper, kind, MID);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		stand(helper, player, MID.east());
		check(helper, 0, "standing beside the middle");
		stand(helper, player, MID);
		check(helper, 1, "standing in the middle");
		stand(helper, player, MID.north());
		stand(helper, player, MID);
		check(helper, 1, "standing in the middle again");
		helper.succeed();
	}

	/** A standing stone: a column with dirt in it pays nothing; rebuilding while fallen stones lie on the ground pays nothing; clearing the fallen stones pays once; rebuilding again pays nothing. */
	public void standingStonePaysOnce(GameTestHelper helper) {
		BlockPos base = MID;
		int height = WanderingsTuning.STONE_MAX_HEIGHT;
		BlockPos top = base.above(height - 1);
		List<BlockPos> fallen = List.of(base.east(1), base.east(2), base.east(3));
		for (BlockPos f : fallen) {
			helper.setBlock(f, Blocks.COBBLESTONE);
		}
		addSite(helper, Site.Kind.STANDING_STONES, top, base, fallen);
		helper.setBlock(base, Blocks.COBBLESTONE);
		helper.setBlock(base.above(), Blocks.DIRT);
		helper.setBlock(top, Blocks.STONE);
		check(helper, 0, "a column with dirt in it");
		helper.destroyBlock(base.above());
		check(helper, 0, "taking the dirt out");
		helper.setBlock(base.above(), Blocks.MOSSY_COBBLESTONE);
		check(helper, 0, "rebuilding the column while fallen stones remain");
		helper.destroyBlock(fallen.get(0));
		helper.destroyBlock(fallen.get(1));
		check(helper, 0, "clearing two of three fallen stones");
		helper.destroyBlock(fallen.get(2));
		check(helper, 1, "clearing the last fallen stone");
		helper.destroyBlock(top);
		helper.setBlock(top, Blocks.STONE);
		check(helper, 1, "rebuilding it again");
		helper.succeed();
	}

	/** A trilithon: dirt between the tops pays nothing; a stone slab while the fallen lintel remains pays nothing; clearing the fallen lintel pays once; doing it again pays nothing. */
	public void trilithonPaysOnce(GameTestHelper helper) {
		int height = WanderingsTuning.TRILITHON_HEIGHT;
		for (int i = 0; i < height; i++) {
			helper.setBlock(MID.west().above(i), Blocks.STONE);
			helper.setBlock(MID.east().above(i), Blocks.STONE);
		}
		List<BlockPos> fallen = List.of(MID.south(2).west(), MID.south(2), MID.south(2).east());
		for (BlockPos f : fallen) {
			helper.setBlock(f, Blocks.STONE_SLAB);
		}
		BlockPos between = MID.above(height - 1);
		addSite(helper, Site.Kind.TRILITHON, MID.above(height), between, fallen);
		helper.setBlock(between, Blocks.DIRT);
		check(helper, 0, "dirt between the tops");
		helper.destroyBlock(between);
		helper.setBlock(between, Blocks.STONE_SLAB);
		check(helper, 0, "a stone slab while the fallen lintel remains");
		helper.destroyBlock(fallen.get(0));
		helper.destroyBlock(fallen.get(1));
		check(helper, 0, "clearing two of three fallen lintel slabs");
		helper.destroyBlock(fallen.get(2));
		check(helper, 1, "clearing the last fallen lintel slab");
		helper.destroyBlock(between);
		helper.setBlock(MID.above(height), Blocks.COBBLESTONE);
		check(helper, 1, "a block on top again");
		helper.succeed();
	}

	/** Twin boulders: a wrong block in the gap pays nothing; the twin's block pays once; again pays nothing. */
	public void twinBouldersPayOnce(GameTestHelper helper) {
		BlockPos twin = MID.west(3);
		helper.setBlock(twin, Blocks.MOSSY_COBBLESTONE);
		addSite(helper, Site.Kind.TWIN_BOULDERS, MID, twin);
		helper.setBlock(MID, Blocks.COBBLESTONE);
		check(helper, 0, "cobblestone where the twin has mossy cobblestone");
		helper.destroyBlock(MID);
		helper.setBlock(MID, Blocks.MOSSY_COBBLESTONE);
		check(helper, 1, "the matching block");
		helper.destroyBlock(MID);
		helper.setBlock(MID, Blocks.MOSSY_COBBLESTONE);
		check(helper, 1, "matching it again");
		helper.succeed();
	}

	/** Worldgen on flat grass: a ring of standing stones, a trilithon, twin boulders and a flower ring, each whole but for its puzzle; desert stones use sandstone variants. */
	public void surfacePlacesStonesAndRings(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		RandomSource random = RandomSource.create(3);
		BlockPos ring = helper.absolutePos(new BlockPos(13, 2, 13));
		Site stones = SitePlacer.surface(level, random, Site.Kind.STANDING_STONES, ring.getX(), ring.getZ());
		helper.assertTrue(stones != null, "standing stones on flat grass");
		helper.assertTrue(level.getBlockState(stones.ref()).isAir() && !stones.solvedIn(level), "the fallen pillar's gap is open");
		helper.assertTrue(stones.fallen().size() >= WanderingsTuning.STONE_MIN_HEIGHT, "the fallen pillar's blocks are recorded");
		BlockPos tri = helper.absolutePos(new BlockPos(4, 2, 4));
		Site trilithon = SitePlacer.surface(level, random, Site.Kind.TRILITHON, tri.getX(), tri.getZ());
		helper.assertTrue(trilithon != null && !trilithon.solvedIn(level), "a trilithon with its lintel down");
		helper.assertTrue(trilithon.fallen().size() == 3, "the fallen lintel's three blocks are recorded");
		BlockPos rocks = helper.absolutePos(new BlockPos(4, 2, 14));
		Site boulders = SitePlacer.surface(level, random, Site.Kind.TWIN_BOULDERS, rocks.getX(), rocks.getZ());
		helper.assertTrue(boulders != null && !boulders.solvedIn(level), "twin boulders, one missing a block");
		helper.assertTrue(level.getBlockState(boulders.pos()).canBeReplaced() && !level.getBlockState(boulders.ref()).canBeReplaced(), "the gap's twin block is there");
		BlockPos flowers = helper.absolutePos(new BlockPos(15, 2, 4));
		biome(helper, "minecraft:desert");
		helper.assertTrue(SitePlacer.surface(level, random, Site.Kind.FLOWER_RING, flowers.getX(), flowers.getZ()) == null, "no flower ring in a desert");
		Site desertTri = SitePlacer.surface(level, random, Site.Kind.TRILITHON, flowers.getX(), flowers.getZ());
		helper.assertTrue(desertTri != null, "a desert trilithon");
		for (BlockPos f : desertTri.fallen()) {
			Block b = level.getBlockState(f).getBlock();
			helper.assertTrue(io.github.bubba8587.bubbas_wanderings.site.Stones.DESERT.pillars().contains(b)
					|| io.github.bubba8587.bubbas_wanderings.site.Stones.DESERT.slabs().contains(b), "desert trilithon uses sandstone variants, got " + b);
		}
		biome(helper, "minecraft:plains");
		BlockPos meadowSpot = helper.absolutePos(new BlockPos(10, 2, 4));
		Site meadow = SitePlacer.surface(level, random, Site.Kind.FLOWER_RING, meadowSpot.getX(), meadowSpot.getZ());
		helper.assertTrue(meadow != null, "a flower ring in the plains");
		var flower = level.getBlockState(meadow.pos().offset(WanderingsTuning.FAIRY_RING_RADIUS, 0, 0)).getBlock();
		for (int[] o : SitePlacer.ring(WanderingsTuning.FAIRY_RING_RADIUS)) {
			helper.assertTrue(level.getBlockState(meadow.pos().offset(o[0], 0, o[1])).is(flower), "every flower in the ring is " + flower);
		}
		helper.succeed();
	}

	/** Block of Wanderite: 9 Wanderite craft a block and a block crafts back to 9; mined like the emerald block; a beacon base. */
	public void wanderiteBlockLikeEmerald(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		var recipes = level.getServer().getRecipeManager();
		ItemStack gem = new ItemStack(ModItems.WANDERITE);
		var nine = CraftingInput.of(3, 3, java.util.Collections.nCopies(9, gem));
		ItemStack block = recipes.getRecipeFor(RecipeType.CRAFTING, nine, level).map(r -> r.value().assemble(nine)).orElse(ItemStack.EMPTY);
		helper.assertTrue(block.is(ModItems.WANDERITE_BLOCK) && block.getCount() == 1, "9 Wanderite make a Block of Wanderite, got " + block);
		var one = CraftingInput.of(1, 1, java.util.List.of(block));
		ItemStack back = recipes.getRecipeFor(RecipeType.CRAFTING, one, level).map(r -> r.value().assemble(one)).orElse(ItemStack.EMPTY);
		helper.assertTrue(back.is(ModItems.WANDERITE) && back.getCount() == 9, "a block makes 9 Wanderite, got " + back);
		var state = ModBlocks.WANDERITE_BLOCK.defaultBlockState();
		var emerald = Blocks.EMERALD_BLOCK.defaultBlockState();
		for (var tag : java.util.List.of(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.NEEDS_IRON_TOOL, BlockTags.BEACON_BASE_BLOCKS, BlockTags.BLOCKS_MOTION_NO_LEAVES)) {
			helper.assertTrue(state.is(tag) && emerald.is(tag), "in " + tag.location() + " like the emerald block");
		}
		helper.assertTrue(state.getDestroySpeed(level, BlockPos.ZERO) == emerald.getDestroySpeed(level, BlockPos.ZERO)
				&& ModBlocks.WANDERITE_BLOCK.getExplosionResistance() == Blocks.EMERALD_BLOCK.getExplosionResistance(), "as hard as the emerald block");
		helper.setBlock(MID, ModBlocks.WANDERITE_BLOCK);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		helper.assertTrue(Block.getDrops(helper.getBlockState(MID), level, helper.absolutePos(MID), null, player, new ItemStack(Items.IRON_PICKAXE))
				.stream().anyMatch(s -> s.is(ModItems.WANDERITE_BLOCK)), "drops itself");
		helper.succeed();
	}

	/** Sets the whole test area's biome, as /fillbiome does. */
	private static void biome(GameTestHelper helper, String biome) {
		var server = helper.getLevel().getServer();
		BlockPos a = helper.absolutePos(BlockPos.ZERO);
		BlockPos b = helper.absolutePos(new BlockPos(19, 9, 19));
		server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), String.format(Locale.ROOT,
				"fillbiome %d %d %d %d %d %d %s", Math.min(a.getX(), b.getX()), a.getY(), Math.min(a.getZ(), b.getZ()), Math.max(a.getX(), b.getX()), b.getY(), Math.max(a.getZ(), b.getZ()), biome));
	}

	/** Puts the player's feet in this block and runs a second of its ticks, so vanilla's location check runs. */
	private static void stand(GameTestHelper helper, ServerPlayer player, BlockPos rel) {
		Vec3 at = Vec3.atBottomCenterOf(helper.absolutePos(rel));
		player.snapTo(at.x, at.y, at.z);
		for (int i = 0; i < 20; i++) {
			player.doTick();
			player.snapTo(at.x, at.y, at.z);
		}
	}

	private static void hill(GameTestHelper helper, int x, int z) {
		BlockPos.betweenClosed(x - 1, 2, z - 1, x + 1, 5, z + 1).forEach(p -> helper.setBlock(p, Blocks.STONE));
	}

	private static net.minecraft.world.level.block.state.BlockState cold(net.minecraft.world.level.block.Block block) {
		return block.defaultBlockState().setValue(CampfireBlock.LIT, false);
	}

	private static void light(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		ItemStack flint = new ItemStack(Items.FLINT_AND_STEEL);
		player.setItemInHand(InteractionHand.MAIN_HAND, flint);
		BlockPos abs = helper.absolutePos(MID);
		flint.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false)));
	}

	private static void addSite(GameTestHelper helper, Site.Kind kind, BlockPos rel) {
		addSite(helper, kind, rel, rel);
	}

	private static void addSite(GameTestHelper helper, Site.Kind kind, BlockPos rel, BlockPos ref) {
		addSite(helper, kind, rel, ref, List.of());
	}

	private static void addSite(GameTestHelper helper, Site.Kind kind, BlockPos rel, BlockPos ref, List<BlockPos> fallen) {
		BlockPos abs = helper.absolutePos(rel);
		Sites.add(helper.getLevel().getChunkAt(abs), new Site(kind, abs, helper.absolutePos(ref), fallen.stream().map(helper::absolutePos).toList()));
	}

	private static void check(GameTestHelper helper, int expected, String what) {
		int n = helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(2), e -> e.getItem().is(ModItems.WANDERITE))
				.stream().mapToInt(e -> e.getItem().getCount()).sum();
		helper.assertTrue(n == expected, "after " + what + ": " + n + " Wanderite, expected " + expected);
	}

	/** A lily pad dive: a short drop into the middle, or a long one beside it, pays nothing; a long drop into the middle pays once, and again nothing more. */
	public void lilyDivePaysOnce(GameTestHelper helper) {
		BlockPos middle = MID.below();
		BlockPos.betweenClosed(middle.offset(-4, 0, -4), middle.offset(4, 0, 4)).forEach(p -> helper.setBlock(p, Blocks.WATER));
		addSite(helper, Site.Kind.LILY_DIVE, middle);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		dive(helper, player, middle, 1.0);
		check(helper, 0, "dropping a block into the middle");
		dive(helper, player, middle.east(3), 5.0);
		check(helper, 0, "diving outside the ring");
		dive(helper, player, middle.north(), 5.0);
		check(helper, 1, "diving into the middle");
		dive(helper, player, middle, 5.0);
		check(helper, 1, "diving in again");
		helper.succeed();
	}

	/** Stepping stones: dirt or the wrong stone in the gap pays nothing; the line's own stone pays once; again pays nothing. */
	public void steppingStonesPayOnce(GameTestHelper helper) {
		BlockPos stone = MID.west(2);
		helper.setBlock(stone, Blocks.MOSSY_COBBLESTONE);
		addSite(helper, Site.Kind.STEPPING_STONES, MID, stone);
		helper.setBlock(MID, Blocks.DIRT);
		check(helper, 0, "dirt in the gap");
		helper.setBlock(MID, Blocks.COBBLESTONE);
		check(helper, 0, "cobblestone where the line is mossy cobblestone");
		helper.setBlock(MID, Blocks.WATER);
		helper.setBlock(MID, Blocks.MOSSY_COBBLESTONE);
		check(helper, 1, "the line's own stone");
		helper.destroyBlock(MID);
		helper.setBlock(MID, Blocks.MOSSY_COBBLESTONE);
		check(helper, 1, "putting it back again");
		helper.succeed();
	}

	/** Flower pots: a different plant or an empty pot pays nothing; matching every pot pays once; again pays nothing. */
	public void flowerPotsPayOnce(GameTestHelper helper) {
		helper.setBlock(MID.west(), Blocks.POTTED_POPPY);
		helper.setBlock(MID, Blocks.POTTED_POPPY);
		helper.setBlock(MID.east(), Blocks.FLOWER_POT);
		addSite(helper, Site.Kind.FLOWER_POTS, MID.west(), MID.east());
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		pot(helper, player, MID.east(), Items.DANDELION);
		helper.assertBlockPresent(Blocks.POTTED_DANDELION, MID.east());
		check(helper, 0, "a dandelion among poppies");
		pot(helper, player, MID.east(), Items.AIR);
		helper.assertBlockPresent(Blocks.FLOWER_POT, MID.east());
		check(helper, 0, "taking the dandelion out");
		pot(helper, player, MID.east(), Items.POPPY);
		check(helper, 1, "a poppy in every pot");
		pot(helper, player, MID.east(), Items.AIR);
		pot(helper, player, MID.east(), Items.POPPY);
		check(helper, 1, "matching them again");
		helper.succeed();
	}

	/** Complete the pattern: another block in the gap pays nothing; the shape's block pays once; again pays nothing. */
	public void patternPaysOnce(GameTestHelper helper) {
		BlockPos cell = MID.below();
		helper.setBlock(cell.west(2), Blocks.COARSE_DIRT);
		helper.setBlock(cell.east(2), Blocks.COARSE_DIRT);
		helper.setBlock(cell, Blocks.GRASS_BLOCK);
		addSite(helper, Site.Kind.PATTERN, cell, cell.west(2));
		helper.setBlock(cell, Blocks.GRAVEL);
		check(helper, 0, "gravel where the dots want coarse dirt");
		helper.destroyBlock(cell);
		helper.setBlock(cell, Blocks.COARSE_DIRT);
		check(helper, 1, "coarse dirt in the gap");
		helper.destroyBlock(cell);
		helper.setBlock(cell, Blocks.COARSE_DIRT);
		check(helper, 1, "coarse dirt again");
		helper.succeed();
	}

	/** Cave campfires in a room: worldgen puts a cold campfire on a roomy cave floor far from any cave mouth. */
	public void campfireInCaveRoom(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		caveRoom(helper);
		BlockPos c = helper.absolutePos(new BlockPos(10, 2, 10));
		Site fire = SitePlacer.cave(level, RandomSource.create(4), Site.Kind.CAMPFIRE, c.getX(), c.getZ());
		helper.assertTrue(fire != null && fire.pos().equals(c), "a campfire on the room's floor, got " + fire);
		helper.assertTrue(level.getBlockState(c).is(Blocks.CAMPFIRE) && !level.getBlockState(c).getValue(CampfireBlock.LIT), "a cold campfire");
		helper.succeed();
	}

	/** A rune pattern (with Totems & Artifacts): wrong runes carved with the Chisel pay nothing, nor does clearing with None; the right one pays once, the runes glow, then vanish. */
	public void runePatternPaysOnce(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		caveRoom(helper);
		BlockPos c = helper.absolutePos(new BlockPos(3, 2, 10));
		Site site = SitePlacer.cave(level, RandomSource.create(5), Site.Kind.RUNE_PATTERN, c.getX(), c.getZ());
		helper.assertTrue(site != null, "a rune pattern on the room's west wall");
		Direction face = site.face();
		helper.assertTrue(face == Direction.EAST, "the runes face into the room, got " + face);
		var runes = RuneLink.get();
		int want = runes.at(level, site.ref(), face);
		helper.assertTrue(want >= 0 && runes.at(level, site.pos(), face) < 0, "the ref cell has a rune and the blank none");
		ItemStack chisel = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath(RuneLink.TOTEMS, "chisel")));
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setItemInHand(InteractionHand.MAIN_HAND, chisel);
		// The same rune on another face of the ref cell and the blank (the top, which the old lookup read first) is not the wall's.
		runes.carve(level.getChunk(site.ref()), site.ref(), Direction.UP, 0);
		chisel.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
				new BlockHitResult(Vec3.atCenterOf(site.pos()).relative(Direction.UP, 0.5), Direction.UP, site.pos(), false)));
		helper.assertTrue(runes.at(level, site.pos(), Direction.UP) == 0, "the Chisel carved the blank's top");
		check(helper, 0, "a matching rune on a face that isn't the wall's");
		UseOnContext click = new UseOnContext(player, InteractionHand.MAIN_HAND,
				new BlockHitResult(Vec3.atCenterOf(site.pos()).relative(face, 0.5), face, site.pos(), false));
		for (int i = 0; i < want; i++) {
			chisel.useOn(click);
			check(helper, 0, "carving rune " + i + " where the pattern wants " + want);
		}
		// The Chisel set to None clears the blank cell again: a blank face matches nothing, twice over.
		io.github.bubba8587.bubbas_totems_artifacts.chisel.ChiselPick.choose(chisel, io.github.bubba8587.bubbas_totems_artifacts.chisel.ChiselPick.NONE);
		chisel.useOn(click);
		chisel.useOn(click);
		helper.assertTrue(runes.at(level, site.pos(), face) < 0, "None cleared the blank cell");
		check(helper, 0, "clearing the blank cell with None");
		// A player's rune on the same wall, near the pattern but not touching it, outlives the vanish.
		BlockPos stray = strayWallCell(level, site, face);
		helper.assertTrue(stray != null, "a wall cell near the pattern, not touching it");
		runes.carve(level.getChunk(stray), stray, face, 0);
		io.github.bubba8587.bubbas_totems_artifacts.chisel.ChiselPick.choose(chisel, want);
		chisel.useOn(click);
		helper.assertTrue(runes.at(level, site.pos(), face) == want, "the Chisel carved the wanted rune");
		check(helper, 1, "carving the right rune");
		chisel.useOn(click);
		check(helper, 1, "carving on after it paid");
		helper.assertTrue(lit(level, site, face) > 0, "the runes glow");
		helper.runAfterDelay(WanderingsTuning.RUNE_GLOW_TICKS + 2, () -> {
			helper.assertTrue(runes.at(level, site.ref(), face) < 0, "the runes are gone");
			helper.assertTrue(runes.at(level, stray, face) == 0, "a rune off the pattern's panel stays");
			check(helper, 1, "after the runes vanish");
			helper.succeed();
		});
	}

	/** A carvable wall cell within the vanish radius whose wall face and in-plane neighbours carry no rune. */
	private static @org.jspecify.annotations.Nullable BlockPos strayWallCell(ServerLevel level, Site site, Direction face) {
		var runes = RuneLink.get();
		for (BlockPos p : BlockPos.betweenClosed(site.pos().offset(-4, -4, -4), site.pos().offset(4, 4, 4))) {
			if (face.getAxis().choose(p.getX(), p.getY(), p.getZ()) != face.getAxis().choose(site.pos().getX(), site.pos().getY(), site.pos().getZ())
					|| !runes.carvable(level, p) || !level.getBlockState(p.relative(face)).isAir() || runes.at(level, p, face) >= 0) {
				continue;
			}
			boolean touches = false;
			for (Direction d : Direction.values()) {
				touches |= d.getAxis() != face.getAxis() && (runes.at(level, p.relative(d), face) >= 0 || p.relative(d).equals(site.pos()));
			}
			if (!touches) {
				return p.immutable();
			}
		}
		return null;
	}

	/** A bell hangs on the longest chain that fits under a 3x3 roof (uneven too) over a clear 3x3 column BELL_CLEAR_DEPTH deep: not under one block, a 2-wide ledge or a low ceiling. */
	public void bellsHangOnlyUnderARealRoof(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		int depth = WanderingsTuning.BELL_CLEAR_DEPTH;
		BlockPos roof = MID.above(depth + 6);
		BlockPos ceiling = helper.absolutePos(roof);
		BlockPos.betweenClosed(roof.offset(-3, 0, -3), roof.offset(3, 0, 3)).forEach(p -> helper.setBlock(p, Blocks.STONE));
		helper.assertTrue(ceiling.below().equals(SitePlacer.hangSpot(level, ceiling, 0)), "a 7x7 roof over open air");
		helper.assertTrue(ceiling.below(4).equals(SitePlacer.hangSpot(level, ceiling, 3)), "three chain links");
		helper.setBlock(roof.offset(1, -1 - depth, 1), Blocks.STONE);
		helper.assertTrue(SitePlacer.hangSpot(level, ceiling, 0) == null, "a block at the column's bottom corner");
		helper.setBlock(roof.offset(1, -1 - depth, 1), Blocks.AIR);
		helper.setBlock(roof.offset(2, -4, 0), Blocks.STONE);
		helper.assertTrue(SitePlacer.hangSpot(level, ceiling, 0) != null, "a block just outside the column");
		BlockPos.betweenClosed(roof.offset(-1, 0, -1), roof.offset(1, 0, 1)).forEach(p -> {
			if ((p.getX() + p.getZ()) % 2 == 0 && !p.equals(roof)) {
				helper.setBlock(p, Blocks.AIR);
				helper.setBlock(p.above(), Blocks.STONE);
			}
		});
		helper.assertTrue(SitePlacer.hangSpot(level, ceiling, 0) != null, "an uneven roof, half of it a block higher");
		BlockPos.betweenClosed(roof.offset(-3, 0, -3), roof.offset(3, 1, 3)).forEach(p -> helper.setBlock(p, Blocks.AIR));
		helper.setBlock(roof, Blocks.STONE);
		helper.assertTrue(SitePlacer.hangSpot(level, ceiling, 0) == null, "one block overhead");
		BlockPos.betweenClosed(roof.offset(-1, 0, 0), roof.offset(1, 0, 1)).forEach(p -> helper.setBlock(p, Blocks.STONE));
		helper.assertTrue(SitePlacer.hangSpot(level, ceiling, 0) == null, "a ledge 2 wide");
		BlockPos.betweenClosed(roof.offset(-1, 0, -1), roof.offset(1, 0, 1)).forEach(p -> helper.setBlock(p, Blocks.STONE));
		helper.assertTrue(SitePlacer.hangSpot(level, ceiling, 0) != null, "an overhang just 3x3, open round it");
		BlockPos.betweenClosed(roof.offset(-2, -1 - depth, -2), roof.offset(2, -1 - depth, 2)).forEach(p -> helper.setBlock(p, Blocks.STONE));
		helper.assertTrue(SitePlacer.hangSpot(level, ceiling, 0) == null, "a ceiling too low over the floor");
		BlockPos.betweenClosed(roof.offset(-2, -1 - depth, -2), roof.offset(2, -1 - depth, 2)).forEach(p -> helper.setBlock(p, Blocks.AIR));
		helper.assertTrue(SitePlacer.hang(level, ceiling) != null, "hangs");
		helper.assertTrue(level.getBlockState(ceiling.below()).is(Blocks.IRON_CHAIN) && level.getBlockState(ceiling.below(3)).is(Blocks.IRON_CHAIN)
				&& level.getBlockState(ceiling.below(4)).is(Blocks.BELL), "on three chain links");
		helper.succeed();
	}

	/**
	 * Worldgen in a pond: stepping stones across, one sunk. A lily pad dive only with natural ground at least
	 * LILY_DIVE_HEIGHT over the water within a sprint-jump of the ring: never by flat banks, a gentle river-mouth shore,
	 * a tree or a plank tower, a bank a block too low, a cliff a block too far back, or in the ocean. Its ring keeps
	 * at least LILY_MIN_PADS pads and usually misses a few.
	 */
	public void surfacePlacesWaterKinds(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		RandomSource random = RandomSource.create(6);
		int x0 = chunkRun(helper, true);
		int z0 = chunkRun(helper, false);
		BlockPos.betweenClosed(0, 1, 0, 19, 2, 19).forEach(p -> helper.setBlock(p, p.getY() == 2 ? Blocks.GRASS_BLOCK : Blocks.DIRT));
		BlockPos.betweenClosed(x0 + 1, 1, z0 + 1, x0 + 7, 2, z0 + 7).forEach(p -> helper.setBlock(p, Blocks.WATER));
		BlockPos mid = helper.absolutePos(new BlockPos(x0 + 4, 2, z0 + 4));
		Site stones = SitePlacer.surface(level, random, Site.Kind.STEPPING_STONES, mid.getX(), mid.getZ());
		helper.assertTrue(stones != null, "stepping stones across the pond");
		Block stone = level.getBlockState(stones.ref()).getBlock();
		helper.assertTrue(SitePlacer.STEPPING_STONE_BLOCKS.contains(stone), "the stones are natural stone, got " + stone);
		helper.assertTrue(level.getBlockState(stones.pos()).is(Blocks.WATER) && level.getBlockState(stones.pos().below()).is(stone), "the gap's stone is sunk");

		BlockPos middle = helper.absolutePos(new BlockPos(10, 2, 10));
		pond(helper);
		noDive(helper, middle, "flat banks");
		BlockPos.betweenClosed(14, 2, 0, 19, 2, 19).forEach(p -> helper.setBlock(p, Blocks.SAND));
		for (int x = 15; x <= 19; x++) {
			int rise = Math.round((x - 14) * 0.8F);
			for (int y = 3; y <= 2 + rise; y++) {
				for (int z = 0; z <= 19; z++) {
					helper.setBlock(new BlockPos(x, y, z), Blocks.SAND);
				}
			}
		}
		noDive(helper, middle, "a sand bar and a gentle river-mouth shore, dive height only 7 blocks out");
		pond(helper);
		BlockPos.betweenClosed(14, 3, 10, 14, 8, 10).forEach(p -> helper.setBlock(p, Blocks.OAK_LOG));
		helper.setBlock(new BlockPos(14, 9, 10), Blocks.OAK_LEAVES);
		BlockPos.betweenClosed(10, 3, 14, 10, 8, 14).forEach(p -> helper.setBlock(p, Blocks.OAK_PLANKS));
		noDive(helper, middle, "only a tree and a plank tower overlook the ring");
		pond(helper);
		int cliffHeight = 2 + WanderingsTuning.LILY_DIVE_HEIGHT;
		int near = 10 + WanderingsTuning.LILY_RING_RADIUS + WanderingsTuning.LILY_JUMP_REACH;
		cliff(helper, near + 1, cliffHeight);
		noDive(helper, middle, "a cliff a block more than a sprint-jump back");
		pond(helper);
		cliff(helper, near, cliffHeight - 1);
		noDive(helper, middle, "a bank a block too low");
		pond(helper);
		cliff(helper, near, cliffHeight);
		var biomes = level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.BIOME);
		var before = level.getBiome(middle);
		try {
			FillBiomeCommand.fill(level, helper.absolutePos(new BlockPos(-8, -4, -8)), helper.absolutePos(new BlockPos(27, 12, 27)), biomes.getOrThrow(Biomes.OCEAN));
			noDive(helper, middle, "in the ocean");
		} finally {
			FillBiomeCommand.fill(level, helper.absolutePos(new BlockPos(-8, -4, -8)), helper.absolutePos(new BlockPos(27, 12, 27)), before);
		}
		Site dive = SitePlacer.surface(level, random, Site.Kind.LILY_DIVE, middle.getX(), middle.getZ());
		helper.assertTrue(dive != null && dive.pos().equals(middle), "a lily pad ring under a cliff " + WanderingsTuning.LILY_DIVE_HEIGHT
				+ " over the water, a sprint-jump away, got " + dive);
		helper.assertTrue(level.getBlockState(middle.above()).isAir(), "open water in the middle");
		int fewest = Integer.MAX_VALUE;
		int most = 0;
		for (int seed = 0; seed < 20; seed++) {
			BlockPos.betweenClosed(middle.offset(-2, 1, -2), middle.offset(2, 1, 2)).forEach(p -> level.setBlock(p, Blocks.AIR.defaultBlockState(), 3));
			helper.assertTrue(SitePlacer.surface(level, RandomSource.create(seed), Site.Kind.LILY_DIVE, middle.getX(), middle.getZ()) != null, "the ring again");
			int pads = 0;
			for (int[] o : SitePlacer.ring(WanderingsTuning.LILY_RING_RADIUS)) {
				pads += level.getBlockState(middle.offset(o[0], 1, o[1])).is(Blocks.LILY_PAD) ? 1 : 0;
			}
			fewest = Math.min(fewest, pads);
			most = Math.max(most, pads);
		}
		int spots = SitePlacer.ring(WanderingsTuning.LILY_RING_RADIUS).size();
		helper.assertTrue(fewest >= WanderingsTuning.LILY_MIN_PADS, "every ring keeps at least " + WanderingsTuning.LILY_MIN_PADS + " pads, fewest " + fewest);
		helper.assertTrue(fewest < spots, "rings miss a few pads, fewest " + fewest + " of " + spots);
		helper.succeed();
	}

	/** Refills the test area with grass round a pond 7 by 7 and 2 deep from (7, 1, 7) to (13, 2, 13), clearing everything above. */
	private static void pond(GameTestHelper helper) {
		BlockPos.betweenClosed(0, 3, 0, 19, 9, 19).forEach(p -> helper.setBlock(p, Blocks.AIR));
		BlockPos.betweenClosed(0, 1, 0, 19, 2, 19).forEach(p -> helper.setBlock(p, p.getY() == 2 ? Blocks.GRASS_BLOCK : Blocks.DIRT));
		BlockPos.betweenClosed(7, 1, 7, 13, 2, 13).forEach(p -> helper.setBlock(p, Blocks.WATER));
	}

	/** A stone cliff, its top at this height, filling the test area from this x east. */
	private static void cliff(GameTestHelper helper, int fromX, int top) {
		BlockPos.betweenClosed(fromX, 3, 0, 19, top, 19).forEach(p -> helper.setBlock(p, Blocks.STONE));
	}

	private static void noDive(GameTestHelper helper, BlockPos middle, String why) {
		helper.assertTrue(SitePlacer.surface(helper.getLevel(), RandomSource.create(6), Site.Kind.LILY_DIVE, middle.getX(), middle.getZ()) == null, "no lily pad dive: " + why);
	}

	/**
	 * Small sites keep out of other structures (the bug: a cold campfire inside a monster camp, lit for Peacekeeping):
	 * with a camp started in the chunk no campfire or lone block goes on the hilltop inside it, high above the camp is clear;
	 * with the camp gone the same hilltop takes the campfire.
	 */
	public void sitesKeepOutOfStructures(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		hill(helper, 14, 14);
		BlockPos b = helper.absolutePos(new BlockPos(14, 0, 14));
		int y = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, b.getX(), b.getZ());
		var chunk = level.getChunk(b);
		var camp = level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.STRUCTURE)
				.getValueOrThrow(io.github.bubba8587.bubbas_reworked_mobs.camp.Camps.CAMP_KEY);
		var piece = new io.github.bubba8587.bubbas_reworked_mobs.camp.CampPiece(1L, new BlockPos(b.getX(), y, b.getZ()),
				io.github.bubba8587.bubbas_reworked_mobs.camp.CampKind.SKELETON, io.github.bubba8587.bubbas_reworked_mobs.camp.CampTuning.Size.SMALL);
		var starts = new java.util.HashMap<>(chunk.getAllStarts());
		var references = new java.util.HashMap<>(chunk.getAllReferences());
		try {
			chunk.setStartForStructure(camp, new StructureStart(camp, chunk.getPos(), 0, new PiecesContainer(List.of(piece))));
			chunk.addReferenceForStructure(camp, chunk.getPos().pack());
			helper.assertTrue(!SitePlacer.clearOfStructures(level, b.getX(), y, b.getZ()), "the camp's chunk at its height is taken");
			helper.assertTrue(SitePlacer.surface(level, RandomSource.create(1), Site.Kind.CAMPFIRE, b.getX(), b.getZ()) == null, "no cold campfire inside the camp");
			helper.assertTrue(SitePlacer.surface(level, RandomSource.create(1), Site.Kind.LONE_BLOCK, b.getX(), b.getZ()) == null, "no lone block inside the camp");
			int above = piece.getBoundingBox().maxY() + WanderingsTuning.STRUCTURE_MARGIN + 1;
			helper.assertTrue(SitePlacer.clearOfStructures(level, b.getX(), above, b.getZ()), "clear above the camp and its margin");
		} finally {
			chunk.setAllStarts(starts);
			chunk.setAllReferences(references);
		}
		Site fire = SitePlacer.surface(level, RandomSource.create(1), Site.Kind.CAMPFIRE, b.getX(), b.getZ());
		helper.assertTrue(fire != null, "with no camp, the hilltop takes the campfire");
		helper.succeed();
	}

	/** Worldgen on flat grass: a bench of flower pots, all one plant but one, and a pattern of two blocks with one cell odd. */
	public void surfacePlacesBenchAndPattern(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		RandomSource random = RandomSource.create(8);
		BlockPos b = helper.absolutePos(new BlockPos(5, 2, 5));
		Site bench = SitePlacer.surface(level, random, Site.Kind.FLOWER_POTS, b.getX(), b.getZ());
		helper.assertTrue(bench != null && !bench.solvedIn(level), "a bench with one odd pot");
		int pots = 0;
		for (BlockPos p : BlockPos.betweenClosed(bench.pos(), bench.ref())) {
			helper.assertTrue(level.getBlockState(p).getBlock() instanceof net.minecraft.world.level.block.FlowerPotBlock, "a pot on every seat");
			pots++;
		}
		helper.assertTrue(pots >= WanderingsTuning.BENCH_MIN_POTS && pots <= WanderingsTuning.BENCH_MAX_POTS, pots + " pots");
		BlockPos c = helper.absolutePos(new BlockPos(13, 2, 13));
		Site pattern = SitePlacer.surface(level, random, Site.Kind.PATTERN, c.getX(), c.getZ());
		helper.assertTrue(pattern != null && !pattern.solvedIn(level), "a pattern with one odd cell");
		helper.assertTrue(level.getBlockState(pattern.ref()).getBlock() != Blocks.GRASS_BLOCK, "the pattern is laid in the ground");
		helper.succeed();
	}

	/** Offering pedestals: wrong offering pays nothing; matching block or display offering pays once and consumes all offerings. */
	public void offeringPedestalsPayOnce(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		List<BlockPos> rels = List.of(MID.west(2), MID, MID.east(2));
		List<BlockPos> abs = rels.stream().map(helper::absolutePos).toList();
		for (BlockPos p : rels) {
			helper.setBlock(p.below(), Blocks.STONE_BRICKS);
		}
		helper.setBlock(rels.get(0), Blocks.MELON);
		helper.setBlock(rels.get(1), Blocks.MELON);
		Sites.add(level.getChunkAt(abs.get(1)), new Site(Site.Kind.OFFERING_PEDESTALS, abs.get(1), abs.get(1), abs));
		helper.setBlock(rels.get(2), Blocks.PUMPKIN);
		check(helper, 0, "a mismatched block offering");
		helper.setBlock(rels.get(2), Blocks.MELON);
		check(helper, 1, "matching melon block offerings");
		for (BlockPos p : abs) {
			helper.assertTrue(level.getBlockState(p).isAir(), "offering at " + p + " was consumed");
		}
		List<BlockPos> rels2 = List.of(MID.north(3).west(2), MID.north(3), MID.north(3).east(2));
		List<BlockPos> abs2 = rels2.stream().map(helper::absolutePos).toList();
		for (BlockPos p : rels2) {
			helper.setBlock(p.below(), Blocks.STONE_BRICKS);
		}
		io.github.bubba8587.bubbas_reworked_mobs.api.Crypts.placeDisplay(level, abs2.get(0), Direction.NORTH, new ItemStack(Items.APPLE));
		io.github.bubba8587.bubbas_reworked_mobs.api.Crypts.placeDisplay(level, abs2.get(1), Direction.NORTH, new ItemStack(Items.APPLE));
		Sites.add(level.getChunkAt(abs2.get(1)), new Site(Site.Kind.OFFERING_PEDESTALS, abs2.get(1), abs2.get(1), abs2));
		io.github.bubba8587.bubbas_reworked_mobs.api.Crypts.placeDisplay(level, abs2.get(2), Direction.NORTH, new ItemStack(Items.APPLE));
		check(helper, 2, "matching ground-display apple offerings");
		for (BlockPos p : abs2) {
			helper.assertTrue(level.getBlockState(p).isAir(), "display offering at " + p + " was consumed");
		}
		helper.succeed();
	}

	/** Surface rune monolith: wrong rune pays nothing; matching a rotated twin face pays once, and every carved side of both pillars lights and vanishes together. */
	public void runeMonolithPaysOnce(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos ref = helper.absolutePos(MID.west(2));
		BlockPos blank = helper.absolutePos(MID.east(2));
		helper.setBlock(MID.west(2), Blocks.STONE);
		helper.setBlock(MID.east(2), Blocks.STONE);
		helper.setBlock(MID.west(2).above(), Blocks.STONE);
		helper.setBlock(MID.east(2).above(), Blocks.STONE);
		var runes = RuneLink.get();
		int want = 2;
		runes.carve(level.getChunk(ref), ref, Direction.NORTH, want);
		List<Object[]> others = List.of(new Object[] {ref, Direction.SOUTH}, new Object[] {ref.above(), Direction.NORTH}, new Object[] {blank, Direction.WEST},
				new Object[] {blank.above(), Direction.EAST});
		for (Object[] o : others) {
			runes.carve(level.getChunk((BlockPos) o[0]), (BlockPos) o[0], (Direction) o[1], 5);
		}
		Sites.add(level.getChunkAt(blank), new Site(Site.Kind.RUNE_MONOLITH, blank, ref, Direction.EAST, List.of(ref.relative(Direction.NORTH))));
		ItemStack chisel = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath(RuneLink.TOTEMS, "chisel")));
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setItemInHand(InteractionHand.MAIN_HAND, chisel);
		UseOnContext click = new UseOnContext(player, InteractionHand.MAIN_HAND,
				new BlockHitResult(Vec3.atCenterOf(blank).relative(Direction.EAST, 0.5), Direction.EAST, blank, false));
		io.github.bubba8587.bubbas_totems_artifacts.chisel.ChiselPick.choose(chisel, 0);
		chisel.useOn(click);
		check(helper, 0, "carving the wrong rune on a monolith");
		io.github.bubba8587.bubbas_totems_artifacts.chisel.ChiselPick.choose(chisel, want);
		chisel.useOn(click);
		check(helper, 1, "carving the matching rune on a rotated monolith face");
		var lit = io.github.bubba8587.bubbas_totems_artifacts.api.RuneCarvings.near(level, ref, 0);
		helper.assertTrue(lit.size() == 2 && lit.stream().allMatch(f -> f.lit()), "the twin's runes light when the monolith is solved: " + lit);
		for (Object[] o : others) {
			var here = io.github.bubba8587.bubbas_totems_artifacts.api.RuneCarvings.near(level, (BlockPos) o[0], 0).stream().filter(f -> f.face() == o[1]).toList();
			helper.assertTrue(here.size() == 1 && here.getFirst().lit(), "the rune on " + o[1] + " of " + o[0] + " lights too: " + here);
		}
		BlockPos glyphsTo = io.github.bubba8587.bubbas_totems_artifacts.api.RuneCarvings.glyphsTo(level, ref, Direction.NORTH);
		helper.assertTrue(glyphsTo != null && level.getBlockState(glyphsTo).isAir(),
				"the lit twin's glyphs fly to the air where the Wanderite popped out: " + glyphsTo);
		chisel.useOn(click);
		check(helper, 1, "carving on after it paid");
		helper.runAfterDelay(io.github.bubba8587.bubbas_wanderings.WanderingsTuning.RUNE_GLOW_TICKS + 2, () -> {
			helper.assertTrue(runes.at(level, ref, Direction.NORTH) < 0, "the twin's rune vanished after its glow");
			for (Object[] o : others) {
				helper.assertTrue(runes.at(level, (BlockPos) o[0], (Direction) o[1]) < 0, "the rune on " + o[1] + " of " + o[0] + " vanished too");
			}
			helper.succeed();
		});
	}

	/**
	 * Worldgen standing stones next to a chunk border, over many rolls: every fallen block lies in the site's own chunk, where a
	 * block change finds the site (a stone fallen into the next chunk could be cleared without ever paying).
	 */
	public void standingStonesStayInTheirChunk(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		int r = WanderingsTuning.STONE_RING_RADIUS;
		int out = r + WanderingsTuning.STONE_MAX_HEIGHT;
		int x = -1;
		for (int rel = r; rel <= 19 - r && x < 0; rel++) {
			int edge = helper.absolutePos(new BlockPos(rel, 0, 0)).getX() & 15;
			boolean eastEdge = edge == 15 - r && rel + out <= 19;
			boolean westEdge = edge == r && rel - out >= 0;
			if (eastEdge || westEdge) {
				x = rel;
			}
		}
		helper.assertTrue(x >= 0, "a column whose ring touches a chunk border with room to fall across it");
		BlockPos column = helper.absolutePos(new BlockPos(x, 2, 10));
		int placed = 0;
		for (int seed = 0; seed < 64; seed++) {
			wipe(helper, 0, 19, 10 - out, 10 + out);
			Site site = SitePlacer.surface(level, RandomSource.create(seed), Site.Kind.STANDING_STONES, column.getX(), column.getZ());
			if (site == null) {
				continue;
			}
			placed++;
			for (BlockPos f : site.fallen()) {
				helper.assertTrue(f.getX() >> 4 == site.pos().getX() >> 4 && f.getZ() >> 4 == site.pos().getZ() >> 4,
						"seed " + seed + ": fallen stone " + f.toShortString() + " outside the chunk of the site at " + site.pos().toShortString());
			}
		}
		helper.assertTrue(placed > 0, "some standing stones were built");
		helper.succeed();
	}

	/**
	 * Worldgen rune monoliths among scattered leaves, over many rolls: the pillars stand 3 or 4 apart and every carved face has open
	 * air in front of it (where a player stands to read or carve it, and where the blank pays).
	 */
	public void runeMonolithFacesOpenAir(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		var runes = RuneLink.get();
		helper.assertTrue(runes != null, "Totems & Artifacts' runes are linked");
		BlockPos column = helper.absolutePos(new BlockPos(10, 2, 10));
		int placed = 0;
		for (int seed = 0; seed < 80; seed++) {
			wipe(helper, 4, 16, 4, 16);
			for (BlockPos p : BlockPos.betweenClosed(column.offset(-4, 0, -4), column.offset(4, 6, 4))) {
				for (Direction d : Direction.Plane.HORIZONTAL) {
					if (runes.at(level, p, d) >= 0) {
						io.github.bubba8587.bubbas_totems_artifacts.api.RuneCarvings.clearAll(level, d, List.of(p.immutable()));
					}
				}
			}
			RandomSource scatter = RandomSource.create(1000 + seed);
			for (BlockPos p : BlockPos.betweenClosed(column.offset(-4, 1, -4), column.offset(4, 4, 4))) {
				if (scatter.nextFloat() < 0.06F) {
					level.setBlock(p, Blocks.OAK_LEAVES.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true), Block.UPDATE_CLIENTS);
				}
			}
			Site site = SitePlacer.surface(level, RandomSource.create(seed), Site.Kind.RUNE_MONOLITH, column.getX(), column.getZ());
			if (site == null) {
				continue;
			}
			placed++;
			int apart = Math.abs(site.pos().getX() - site.ref().getX()) + Math.abs(site.pos().getZ() - site.ref().getZ());
			helper.assertTrue(apart >= WanderingsTuning.MONOLITH_MIN_APART && apart <= WanderingsTuning.MONOLITH_MAX_APART,
					"seed " + seed + ": pillars " + apart + " apart");
			for (BlockPos pillar : List.of(site.pos(), site.ref())) {
				for (int y = column.getY(); y < column.getY() + WanderingsTuning.MONOLITH_HEIGHT; y++) {
					BlockPos cell = new BlockPos(pillar.getX(), y, pillar.getZ());
					for (Direction d : Direction.Plane.HORIZONTAL) {
						boolean face = runes.at(level, cell, d) >= 0 || cell.equals(site.pos()) && d == site.face();
						helper.assertTrue(!face || level.getBlockState(cell.relative(d)).canBeReplaced(),
								"seed " + seed + ": the carved face " + d + " of " + cell.toShortString() + " looks into " + level.getBlockState(cell.relative(d)));
					}
				}
			}
		}
		helper.assertTrue(placed > 0, "some monoliths were built");
		helper.succeed();
	}

	/** Clears the field above its grass between these relative x and z bounds (one worldgen roll's area). */
	private static void wipe(GameTestHelper helper, int x0, int x1, int z0, int z1) {
		for (BlockPos p : BlockPos.betweenClosed(new BlockPos(Math.max(0, x0), 1, Math.max(0, z0)), new BlockPos(Math.min(19, x1), 9, Math.min(19, z1)))) {
			helper.getLevel().setBlock(helper.absolutePos(p), p.getY() == 1 ? Blocks.GRASS_BLOCK.defaultBlockState() : Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	/** Hanging bell: ringing it puts the Wanderite in the player's inventory, not at the bell, and only pays once. */
	public void hangingBellPaysOnPlayer(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos relBell = MID.above(4);
		BlockPos absBell = helper.absolutePos(relBell);
		helper.setBlock(relBell.above(), Blocks.STONE);
		helper.setBlock(relBell, Blocks.BELL.defaultBlockState()
				.setValue(net.minecraft.world.level.block.BellBlock.ATTACHMENT, net.minecraft.world.level.block.state.properties.BellAttachType.CEILING));
		addSite(helper, Site.Kind.HANGING_BELL, relBell);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		Vec3 playerPos = Vec3.atBottomCenterOf(helper.absolutePos(MID.east(5)));
		player.snapTo(playerPos.x, playerPos.y, playerPos.z);
		((net.minecraft.world.level.block.BellBlock) Blocks.BELL).attemptToRing(player, level, absBell, Direction.NORTH);
		StructureSitesGameTest.checkHeld(helper, player, 1, "ringing the hanging bell");
		((net.minecraft.world.level.block.BellBlock) Blocks.BELL).attemptToRing(player, level, absBell, Direction.NORTH);
		StructureSitesGameTest.checkHeld(helper, player, 1, "ringing the hanging bell a second time");
		helper.succeed();
	}

	/** Puts a plant in a pot (or takes it out, with an empty hand) the way a player does. */
	private static void pot(GameTestHelper helper, ServerPlayer player, BlockPos rel, net.minecraft.world.item.Item item) {
		BlockPos abs = helper.absolutePos(rel);
		ItemStack stack = new ItemStack(item);
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false);
		var state = helper.getLevel().getBlockState(abs);
		if (stack.isEmpty()) {
			state.useWithoutItem(helper.getLevel(), player, hit);
		} else {
			state.useItemOn(stack, helper.getLevel(), player, InteractionHand.MAIN_HAND, hit);
		}
	}

	/** The player stands above the water, then drops into it at this block having fallen this far. */
	private static void dive(GameTestHelper helper, ServerPlayer player, BlockPos rel, double fall) {
		Vec3 at = Vec3.atBottomCenterOf(helper.absolutePos(rel));
		player.snapTo(at.x, at.y + 3, at.z);
		player.doTick();
		player.doTick();
		player.fallDistance = fall;
		player.snapTo(at.x, at.y + 0.3, at.z);
		player.doTick();
	}

	/** Runes of the pattern now lit. */
	private static long lit(ServerLevel level, Site site, Direction face) {
		return io.github.bubba8587.bubbas_totems_artifacts.api.RuneCarvings.near(level, site.pos(), WanderingsTuning.RUNE_ROW_MAX).stream()
				.filter(f -> f.face() == face && f.lit()).count();
	}

	/** Fills the test area with stone round a room from (3, 2, 3) to (16, 6, 16) under a thick roof. */
	private static void caveRoom(GameTestHelper helper) {
		BlockPos.betweenClosed(0, 1, 0, 19, 9, 19).forEach(p -> helper.setBlock(p, Blocks.STONE));
		BlockPos.betweenClosed(3, 2, 3, 16, 6, 16).forEach(p -> helper.setBlock(p, Blocks.AIR));
	}

	/** A test-area x (or z) from which 9 blocks stay inside one chunk. */
	private static int chunkRun(GameTestHelper helper, boolean x) {
		for (int i = 0; i <= 10; i++) {
			BlockPos abs = helper.absolutePos(new BlockPos(i, 0, i));
			int v = x ? abs.getX() : abs.getZ();
			int w = x ? helper.absolutePos(new BlockPos(i + 8, 0, i + 8)).getX() : helper.absolutePos(new BlockPos(i + 8, 0, i + 8)).getZ();
			if ((Math.min(v, w) >> 4) == (Math.max(v, w) >> 4)) {
				return i;
			}
		}
		throw new AssertionError("no 9 blocks in one chunk");
	}
}
