// dte:B15
package io.github.bubba8587.bubbas_wanderings.test;

import io.github.bubba8587.shared.test.PlayerInput;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import io.github.bubba8587.bubbas_wanderings.WanderingsTuning;
import io.github.bubba8587.bubbas_wanderings.registry.ModAttachments;
import io.github.bubba8587.bubbas_wanderings.registry.ModItems;
import io.github.bubba8587.bubbas_wanderings.site.Site;
import io.github.bubba8587.bubbas_wanderings.site.Sites;
import io.github.bubba8587.bubbas_wanderings.structure.GlideCourse;
import io.github.bubba8587.bubbas_wanderings.structure.GlideRingPiece;
import io.github.bubba8587.bubbas_wanderings.structure.SitePiece;
import io.github.bubba8587.shared.test.TestCleanup;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CarvedPumpkinBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

/** Structure sites (wishing well, flagpole, look-through): each pays once when solved, can be retried, never pays twice; each builds whole. */
public class StructureSitesGameTest {
	private static final BlockPos MID = new BlockPos(10, 2, 10);

	/** A wishing well: a stick in its water pays nothing and stays; a gold nugget pays once and the rest of the stack is spat out; another pays nothing. */
	public void wishingWellPaysOnce(GameTestHelper helper) {
		BlockPos waterTop = MID.offset(1, 0, 1);
		for (int dx = -1; dx <= 2; dx++) {
			for (int dz = -1; dz <= 2; dz++) {
				boolean shaft = dx >= 0 && dx <= 1 && dz >= 0 && dz <= 1;
				helper.setBlock(MID.offset(dx, 0, dz), shaft ? Blocks.WATER : Blocks.COBBLESTONE);
				helper.setBlock(MID.offset(dx, 1, dz), shaft ? Blocks.AIR : Blocks.COBBLESTONE);
			}
		}
		BlockPos mouth = helper.absolutePos(MID.above(2));
		Sites.add(helper.getLevel().getChunkAt(mouth), new Site(Site.Kind.WISHING_WELL, mouth, helper.absolutePos(waterTop)));
		Vec3 drop = new Vec3(MID.getX() + 1.0, MID.getY() + 0.6, MID.getZ() + 1.0);
		ItemEntity stick = helper.spawnItem(Items.STICK, drop);
		ServerPlayer[] thrower = new ServerPlayer[1];
		helper.startSequence()
				.thenIdle(30)
				.thenExecute(() -> {
					check(helper, 0, "a stick in the water");
					helper.assertTrue(stick.isAlive(), "the stick is still in the well");
					ItemEntity nuggets = helper.spawnItem(Items.GOLD_NUGGET, drop);
					nuggets.setItem(new ItemStack(Items.GOLD_NUGGET, 3));
				})
				.thenIdle(30)
				.thenExecute(() -> {
					check(helper, 1, "three gold nuggets in the water");
					helper.assertTrue(count(helper, Items.GOLD_NUGGET) == 2, "one nugget taken, two left, got " + count(helper, Items.GOLD_NUGGET));
					helper.spawnItem(Items.GOLD_NUGGET, drop);
				})
				.thenIdle(30)
				.thenExecute(() -> {
					check(helper, 1, "another nugget after it paid");
					helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(2), e -> e.getItem().is(Items.GOLD_NUGGET)).forEach(ItemEntity::discard);
					helper.spawnItem(Items.GOLD_NUGGET, drop).setThrower(thrower[0] = helper.makeMockServerPlayerInLevel());
				})
				.thenIdle(30)
				.thenExecute(() -> {
					check(helper, 2, "a player's own nugget, once the well paid for nobody");
					helper.spawnItem(Items.GOLD_NUGGET, drop).setThrower(thrower[0]);
				})
				.thenIdle(30)
				.thenExecute(() -> {
					check(helper, 2, "the same player's second nugget");
					helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(2), e -> e.getItem().is(Items.GOLD_NUGGET)).forEach(ItemEntity::discard);
					Vec3 rim = drop.add(0, 2.5, 0);
					for (int k = 0; k < 2; k++) {
						ItemEntity n = helper.spawnItem(Items.GOLD_NUGGET, rim);
						n.setDeltaMovement(Vec3.ZERO);
						n.setThrower(helper.makeMockServerPlayerInLevel());
					}
				})
				.thenIdle(30)
				.thenExecute(() -> check(helper, 4, "two players' nuggets thrown in together"))
				.thenSucceed();
	}

	/** A flagpole: a torch on top pays nothing; a lantern while the fallen lantern stays on the ground pays nothing; clearing the fallen lantern pays once; a soul lantern after that pays nothing. */
	public void flagpolePaysOnce(GameTestHelper helper) {
		int h = WanderingsTuning.FLAGPOLE_MIN_HEIGHT;
		for (int j = 0; j < h; j++) {
			helper.setBlock(MID.above(j), Blocks.COBBLESTONE_WALL);
		}
		BlockPos fallen = MID.east(2);
		helper.setBlock(fallen, Blocks.LANTERN);
		BlockPos top = MID.above(h);
		BlockPos abs = helper.absolutePos(top);
		Sites.add(helper.getLevel().getChunkAt(abs), new Site(Site.Kind.FLAGPOLE, abs, abs, List.of(helper.absolutePos(fallen))));
		helper.setBlock(top, Blocks.TORCH);
		check(helper, 0, "a torch on the pole");
		helper.destroyBlock(top);
		helper.setBlock(top, Blocks.LANTERN);
		check(helper, 0, "a lantern on the pole while the fallen lantern remains");
		helper.destroyBlock(fallen);
		check(helper, 1, "clearing the fallen lantern");
		helper.destroyBlock(top);
		helper.setBlock(top, Blocks.SOUL_LANTERN);
		check(helper, 1, "a soul lantern after it paid");
		helper.succeed();
	}

	/**
	 * A look-through: looking without a spyglass, scoping off target, scoping past the arch, and scoping through it with a
	 * block in the way pay nothing; scoping through it pays once, and again pays nothing.
	 */
	public void lookThroughPaysOnce(GameTestHelper helper) {
		BlockPos open = new BlockPos(5, 3, 10);
		for (int j = -1; j <= 2; j++) {
			helper.setBlock(open.offset(0, j, -1), Blocks.STONE);
			helper.setBlock(open.offset(0, j, 1), Blocks.STONE);
		}
		helper.setBlock(open.above(2), Blocks.STONE);
		BlockPos pumpkin = new BlockPos(18, 3, 10);
		helper.setBlock(pumpkin.below(), Blocks.STONE);
		helper.setBlock(pumpkin, Blocks.CARVED_PUMPKIN.defaultBlockState().setValue(CarvedPumpkinBlock.FACING, Direction.WEST));
		BlockPos o = helper.absolutePos(open);
		Sites.add(helper.getLevel().getChunkAt(o), new Site(Site.Kind.LOOK_THROUGH, o, helper.absolutePos(pumpkin)));
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		BlockPos behind = new BlockPos(2, 2, 10);
		look(helper, player, behind, pumpkin, false, 0);
		check(helper, 0, "looking at the pumpkin through the arch without a spyglass");
		look(helper, player, behind, pumpkin, true, 10);
		check(helper, 0, "scoping 10 degrees off the pumpkin");
		look(helper, player, new BlockPos(2, 2, 14), pumpkin, true, 0);
		check(helper, 0, "scoping at the pumpkin past the arch");
		helper.setBlock(new BlockPos(12, 3, 10), Blocks.DIRT);
		look(helper, player, behind, pumpkin, true, 0);
		check(helper, 0, "scoping through the arch with dirt in the way");
		helper.destroyBlock(new BlockPos(12, 3, 10));
		look(helper, player, behind, pumpkin, true, 0);
		check(helper, 1, "scoping at the pumpkin through the arch");
		look(helper, player, behind, pumpkin, true, 0);
		check(helper, 1, "scoping again");
		ServerPlayer other = helper.makeMockServerPlayerInLevel();
		look(helper, other, behind, pumpkin, true, 0);
		check(helper, 2, "a second player scoping it");
		helper.succeed();
	}

	/** Milestone: a look-through placed by /place structure: an arch with an open middle, a carved pumpkin 100 to 120 blocks off facing it, a clear line between. */
	public void lookThroughPlaced(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		// a look-through needs high ground and a clear sightline, so not every spot fits: try a few, as worldgen does
		BlockPos a = helper.absolutePos(BlockPos.ZERO);
		List<Site> found = List.of();
		int tries = 0;
		List<String> why = new ArrayList<>();
		for (; tries < 8 && found.isEmpty(); tries++) {
			BlockPos at = new BlockPos(a.getX() + 4000 + tries * 320, a.getY(), a.getZ() + 8000);
			String said = place(helper, "look_through", at, 7);
			found = sitesAround(level, at, 7, Site.Kind.LOOK_THROUGH);
			if (found.isEmpty()) {
				why.add(at.toShortString() + ": " + said);
			}
		}
		if (!why.isEmpty()) {
			System.out.println("[look-through spots refused] " + String.join(" | ", why));
		}
		helper.assertTrue(found.size() == 1, "one look-through site after " + tries + " spots, got " + found.size() + "; " + why);
		Site site = found.getFirst();
		double d = Math.sqrt(site.pos().distToCenterSqr(Vec3.atCenterOf(site.ref())));
		helper.assertTrue(d >= WanderingsTuning.LOOK_MIN_DISTANCE - 2 && d <= WanderingsTuning.LOOK_MAX_DISTANCE + 2, "the pumpkin is " + (int) d + " blocks off");
		helper.assertTrue(level.getBlockState(site.ref()).is(Blocks.CARVED_PUMPKIN), "a carved pumpkin at " + site.ref().toShortString());
		helper.assertTrue(level.getBlockState(site.pos()).isAir() && level.getBlockState(site.pos().below()).isAir(), "the opening is open");
		helper.assertTrue(!level.getBlockState(site.pos().above()).isAir() || !level.getBlockState(site.pos().above(2)).isAir(), "the arch closes over the opening");
		BlockHitResult hit = level.clip(new ClipContext(Vec3.atCenterOf(site.pos()), Vec3.atCenterOf(site.ref()), ClipContext.Block.COLLIDER,
				ClipContext.Fluid.NONE, CollisionContext.empty()));
		helper.assertTrue(hit.getType() == HitResult.Type.BLOCK && hit.getBlockPos().equals(site.ref()), "the line from the opening reaches the pumpkin, hit "
				+ hit.getBlockPos().toShortString());
		Direction towards = level.getBlockState(site.ref()).getValue(CarvedPumpkinBlock.FACING);
		Vec3 back = Vec3.atCenterOf(site.pos()).subtract(Vec3.atCenterOf(site.ref()));
		helper.assertTrue(back.x * towards.getStepX() + back.z * towards.getStepZ() > 0, "the pumpkin faces the arch");
		helper.succeed();
	}

	/** Milestone: a wishing well built by its piece on a raised platform: a ring, a dry 2 by 2 shaft, water only at the bottom; a nugget dropped in pays. */
	public void wishingWellBuilt(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos base = farSpot(helper, 1);
		int top = base.getY() + WanderingsTuning.WELL_DEPTH + 6;
		BlockPos.betweenClosed(base.offset(-2, 0, -2), base.offset(6, top - base.getY() - 1, 6)).forEach(p -> level.setBlockAndUpdate(p, Blocks.DIRT.defaultBlockState()));
		BlockPos.betweenClosed(base.offset(-2, top - base.getY(), -2), base.offset(6, top - base.getY(), 6)).forEach(p -> level.setBlockAndUpdate(p, Blocks.GRASS_BLOCK.defaultBlockState()));
		BlockPos origin = new BlockPos(base.getX(), top + 1, base.getZ());
		new SitePiece(SitePiece.Part.WELL, origin, origin, Direction.EAST, 0, 42L).buildNow(level);
		List<Site> found = sitesAround(level, origin, 1, Site.Kind.WISHING_WELL);
		helper.assertTrue(found.size() == 1, "one wishing well site, got " + found.size());
		BlockPos mouth = SitePiece.wellMouth(origin);
		helper.assertTrue(found.getFirst().pos().equals(mouth), "the site is the mouth " + mouth.toShortString() + ", got " + found.getFirst().pos().toShortString());
		int water = 0;
		int dry = 0;
		for (int y = origin.getY() - 1; y >= origin.getY() - WanderingsTuning.WELL_DEPTH; y--) {
			for (BlockPos c : List.of(mouth, mouth.east(), mouth.south(), mouth.east().south())) {
				var state = level.getBlockState(c.atY(y));
				if (state.is(Blocks.WATER)) {
					water++;
				} else if (state.isAir()) {
					dry++;
				} else {
					helper.fail("the shaft is blocked at " + c.atY(y).toShortString() + " by " + state);
				}
			}
		}
		helper.assertTrue(water == 4 * WanderingsTuning.WELL_WATER_DEPTH, "water only in the bottom " + WanderingsTuning.WELL_WATER_DEPTH + " layers, got " + water + " blocks");
		helper.assertTrue(dry == 4 * (WanderingsTuning.WELL_DEPTH - WanderingsTuning.WELL_WATER_DEPTH), "the rest of the shaft is dry, got " + dry);
		for (BlockPos rim : List.of(origin.offset(1, 0, 0), origin.offset(0, 0, 2), origin.offset(3, 0, 1), origin.offset(2, 0, 3))) {
			helper.assertTrue(level.getBlockState(rim).is(Blocks.COBBLESTONE) || level.getBlockState(rim).is(Blocks.MOSSY_COBBLESTONE)
					|| level.getBlockState(rim).is(Blocks.STONE), "a stone rim at " + rim.toShortString());
		}
		// The nugget drops at the shaft's middle, which can sit in the next chunk over from the mouth
		BlockPos drop = BlockPos.containing(mouth.getX() + 1.0, mouth.getY() + 1.5, mouth.getZ() + 1.0);
		List<BlockPos> shaft = List.of(mouth, mouth.east(), mouth.south(), mouth.east().south(), drop);
		io.github.bubba8587.shared.test.TickingChunks.force(helper, io.github.bubba8587.shared.test.TickingChunks.at(shaft));
		ItemEntity[] nugget = { null };
		helper.onEachTick(() -> {
			if (nugget[0] == null && shaft.stream().allMatch(level::isPositionEntityTicking)) {
				nugget[0] = new ItemEntity(level, mouth.getX() + 1.0, mouth.getY() + 1.5, mouth.getZ() + 1.0, new ItemStack(Items.GOLD_NUGGET));
				nugget[0].setDeltaMovement(0, 0, 0);
				level.addFreshEntity(nugget[0]);
			}
		});
		helper.succeedWhen(() -> {
			int wanderite = level.getEntitiesOfClass(ItemEntity.class, new net.minecraft.world.phys.AABB(origin).inflate(8, 16, 8),
					e -> e.getItem().is(ModItems.WANDERITE)).size();
			ItemEntity n = nugget[0];
			helper.assertTrue(wanderite == 1, "a Wanderite from the well: " + wanderite + " (nugget " + (n == null ? "not dropped"
					: (n.isRemoved() ? "removed " + n.getRemovalReason() : "at " + n.blockPosition().toShortString() + " in water " + n.isInWater()
							+ ", block " + level.getBlockState(n.blockPosition()) + ", count " + n.getItem().getCount())) + ")");
		});
	}

	/**
	 * Milestone: /place structure refuses a flagpole on low flat ground; a flagpole piece on a high platform has a pole of
	 * walls, a lantern on the ground two blocks off and its site on top.
	 */
	public void flagpoleBuilt(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos low = farSpot(helper, 2);
		place(helper, "flagpole", low, 1);
		helper.assertTrue(sitesAround(level, low, 1, Site.Kind.FLAGPOLE).isEmpty(), "no flagpole on flat ground at y " + low.getY());
		BlockPos base = farSpot(helper, 3);
		int top = WanderingsTuning.FLAGPOLE_MIN_Y + 4;
		BlockPos.betweenClosed(base.offset(-3, 0, -3).atY(top), base.offset(3, 0, 3).atY(top)).forEach(p -> level.setBlockAndUpdate(p, Blocks.STONE.defaultBlockState()));
		BlockPos summit = base.atY(top + 1);
		SitePiece pole = new SitePiece(SitePiece.Part.FLAGPOLE, summit, summit, Direction.NORTH, 0, 7L);
		pole.buildNow(level);
		int h = pole.poleHeight();
		helper.assertTrue(h >= WanderingsTuning.FLAGPOLE_MIN_HEIGHT && h <= WanderingsTuning.FLAGPOLE_MAX_HEIGHT, "pole height " + h);
		for (int j = 0; j < h; j++) {
			helper.assertTrue(level.getBlockState(summit.above(j)).getBlock() instanceof WallBlock, "a wall at pole height " + j);
		}
		helper.assertTrue(level.getBlockState(summit.north(2)).is(BlockTags.LANTERNS), "the lantern lies two blocks north");
		List<Site> found = sitesAround(level, summit, 1, Site.Kind.FLAGPOLE);
		helper.assertTrue(found.size() == 1 && found.getFirst().pos().equals(summit.above(h)), "the site is the pole's top");
		helper.succeed();
	}

	/**
	 * Glide rings: a grounded upright ring (footed down to the ground), a floating diagonal, a floating flat and two floating tilted
	 * rings (climbed through square, dived through on a diagonal) each build a rim around an opening clear along the way it is
	 * flown, and record exactly one glide-arch site at their centre, facing that way.
	 */
	public void glideRingBuilt(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos base = farSpot(helper, 4);
		int ground = level.getMinY() + 120;
		int[][] rings = {{GlideCourse.octant(0, 1), 0, 0}, {GlideCourse.octant(1, 1), 1, 1}, {GlideCourse.VERTICAL, 2, 1},
				{GlideCourse.tilted(0, false), 3, 1}, {GlideCourse.tilted(3, true), 0, 1}};
		for (int i = 0; i < rings.length; i++) {
			int octant = rings[i][0];
			boolean floating = rings[i][2] == 1;
			BlockPos c = base.offset(i * 32, 0, 0).atY(ground + (floating ? 14 : 4));
			for (int cx = -1; cx <= 1; cx++) {
				for (int cz = -1; cz <= 1; cz++) {
					level.getChunk((c.getX() >> 4) + cx, (c.getZ() >> 4) + cz);
				}
			}
			BlockPos.betweenClosed(c.offset(-6, 0, -6).atY(ground), c.offset(6, 0, 6).atY(ground))
					.forEach(p -> level.setBlockAndUpdate(p, Blocks.STONE.defaultBlockState()));
			BlockPos.betweenClosed(c.offset(-6, 0, -6).atY(ground + 1), c.offset(6, 0, 6).atY(c.getY() + 6))
					.forEach(p -> level.setBlockAndUpdate(p, Blocks.AIR.defaultBlockState()));
			new GlideRingPiece(c, c, octant, rings[i][1], floating, 11L + i, List.of()).buildNow(level);
			String what = (floating ? "floating " : "grounded ") + (octant == GlideCourse.VERTICAL ? "flat" : GlideCourse.isTilted(octant) ? "tilted"
					: octant % 2 == 1 ? "diagonal" : "upright") + " ring";
			net.minecraft.world.phys.Vec3 n = GlideCourse.dir(octant);
			for (double k = -1.5; k <= 1.5; k += 0.5) {
				BlockPos along = BlockPos.containing(net.minecraft.world.phys.Vec3.atCenterOf(c).add(n.scale(k)));
				helper.assertTrue(level.getBlockState(along).isAir(), "the " + what + "'s opening is clear " + k + " along its axis");
			}
			int rim = 0;
			for (BlockPos p : BlockPos.betweenClosed(c.offset(-4, -4, -4), c.offset(4, 4, 4))) {
				if (!level.getBlockState(p).isAir() && p.getY() > ground) {
					rim++;
				}
			}
			helper.assertTrue(rim >= 12, "the " + what + " has a rim, got " + rim + " blocks");
			if (!floating) {
				int footed = 0;
				for (int x = -2; x <= 2; x++) {
					footed += level.getBlockState(c.atY(ground + 1).east(x)).isAir() ? 0 : 1;
				}
				helper.assertTrue(footed >= 3, "the grounded ring stands on the ground, " + footed + " of 5 foot blocks");
			}
			Direction face = octant == GlideCourse.VERTICAL ? Direction.UP
					: Direction.from2DDataValue((GlideCourse.isTilted(octant) ? (octant - GlideCourse.TILTED) / 2 : octant) / 2);
			List<Site> found = sitesAround(level, c, 1, Site.Kind.GLIDE_ARCH);
			helper.assertTrue(found.size() == 1 && found.getFirst().ref().equals(c) && found.getFirst().face() == face,
					"one glide-arch site at the " + what + "'s centre facing " + face + ", got " + found);
		}
		helper.succeed();
	}

	/** Two glide ticks carrying the player's middle across {@code ring}'s plane (facing {@code face}) at its centre: 1.5 before, then 1.5 after. */
	private static void through(ServerPlayer player, BlockPos ring, Direction face) {
		double mid = player.getBbHeight() * 0.5;
		Vec3 c = Vec3.atCenterOf(ring);
		Vec3 n = new Vec3(face.getStepX(), face.getStepY(), face.getStepZ()).scale(1.5);
		player.snapTo(c.x - n.x, c.y - n.y - mid, c.z - n.z);
		io.github.bubba8587.bubbas_wanderings.structure.GlideRings.tick(player);
		player.snapTo(c.x + n.x, c.y + n.y - mid, c.z + n.z);
		io.github.bubba8587.bubbas_wanderings.structure.GlideRings.tick(player);
	}

	/**
	 * A heavily overgrown floating ring (the test world's plains: moss, plants, vines, lichen) keeps its flight path clear;
	 * a bare ring grows nothing.
	 */
	public void glideRingsOvergrowOutsideTheFlightPath(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		long heavy = 0;
		long bare = 0;
		while (io.github.bubba8587.bubbas_wanderings.structure.GlideRingDressing.intensity(heavy) != 2) {
			heavy++;
		}
		while (io.github.bubba8587.bubbas_wanderings.structure.GlideRingDressing.intensity(bare) != 0) {
			bare++;
		}
		BlockPos base = farSpot(helper, 6);
		int[] growth = new int[2];
		for (int i = 0; i < 2; i++) {
			BlockPos c = base.offset(i * 32, 0, 0).atY(level.getMinY() + 140);
			for (int cx = -1; cx <= 1; cx++) {
				for (int cz = -1; cz <= 1; cz++) {
					level.getChunk((c.getX() >> 4) + cx, (c.getZ() >> 4) + cz);
				}
			}
			BlockPos.betweenClosed(c.offset(-8, -8, -8), c.offset(8, 8, 8)).forEach(p -> level.setBlockAndUpdate(p, Blocks.AIR.defaultBlockState()));
			new GlideRingPiece(c, c, GlideCourse.octant(0, 1), 0, true, i == 0 ? heavy : bare, List.of()).buildNow(level);
			for (BlockPos p : BlockPos.betweenClosed(c.offset(-6, -8, -6), c.offset(6, 6, 6))) {
				net.minecraft.world.level.block.state.BlockState st = level.getBlockState(p);
				if (st.is(Blocks.MOSS_BLOCK) || st.is(Blocks.MOSS_CARPET) || st.is(Blocks.VINE) || st.is(Blocks.GLOW_LICHEN) || st.is(Blocks.SHORT_GRASS)
						|| st.is(Blocks.FERN) || st.is(Blocks.CAVE_VINES) || st.is(Blocks.CAVE_VINES_PLANT) || st.is(Blocks.PALE_HANGING_MOSS)
						|| st.is(net.minecraft.tags.BlockTags.LEAVES) || st.is(Blocks.FIREFLY_BUSH)) {
					growth[i]++;
				}
				net.minecraft.world.phys.Vec3 d = net.minecraft.world.phys.Vec3.atCenterOf(p).subtract(net.minecraft.world.phys.Vec3.atCenterOf(c));
				if (Math.hypot(d.x, d.y) < io.github.bubba8587.bubbas_wanderings.WanderingsTuning.GLIDE_RING_RADIUS && Math.abs(d.z) <= 2.5) {
					helper.assertTrue(st.isAir(), "the flight path through the " + (i == 0 ? "overgrown" : "bare") + " ring is blocked at " + p.subtract(c).toShortString() + ": " + st);
				}
			}
		}
		helper.assertTrue(growth[0] >= 8, "a heavily overgrown ring grows something, got " + growth[0]);
		helper.assertTrue(growth[1] == 0, "a bare ring grows nothing, got " + growth[1]);
		helper.succeed();
	}

	/** Real elytra flight (vanilla's glide physics, no keys held): launched through a ring's opening pays once; the same glide 4 blocks to its side pays nothing. */
	public void realGlideThroughARingPays(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos ring = helper.absolutePos(MID.above(5).south(1));
		Sites.add(level.getChunkAt(ring), new Site(Site.Kind.GLIDE_ARCH, ring, ring, Direction.SOUTH, List.of()));
		ServerPlayer through = glider(helper, ring, 0.0);
		ServerPlayer beside = glider(helper, ring, 4.0);
		int[] tick = {0};
		helper.onEachTick(() -> {
			if (++tick[0] > 16) {
				return;
			}
			for (ServerPlayer p : List.of(through, beside)) {
				PlayerInput.tick(p, PlayerInput.Keys.NONE);
				io.github.bubba8587.bubbas_wanderings.structure.GlideRings.tick(p);
			}
			if (tick[0] == 16) {
				helper.assertTrue(through.getZ() > ring.getZ() + 3, "the glider should be past the ring, at z " + (through.getZ() - ring.getZ()) + " y " + (through.getY() - ring.getY()));
				checkHeld(helper, through, 1, "gliding through the ring's opening");
				checkHeld(helper, beside, 0, "gliding past 4 blocks to the ring's side");
				helper.succeed();
			}
		});
	}

	/** A player with an elytra gliding south at 1.2 blocks a tick, 10 blocks before {@code ring} and {@code side} blocks east of its centre. */
	private static ServerPlayer glider(GameTestHelper helper, BlockPos ring, double side) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ELYTRA));
		double mid = player.getBbHeight() * 0.5;
		player.snapTo(ring.getX() + 0.5 + side, ring.getY() + 1.0 - mid, ring.getZ() + 0.5 - 10.0, 0.0F, 0.0F);
		PlayerInput.face(player, 0.0F);
		player.setOnGround(false);
		player.startFallFlying();
		player.setDeltaMovement(0.0, 0.0, 1.2);
		return player;
	}

	/** Glide arch and aerial course: gliding through a single ring pays once, straight into the inventory; a course requires all rings without touching ground; diagonal rings count only through their opening. */
	public void glideArchAndCoursePayOnce(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos single = helper.absolutePos(MID.above(4));
		Sites.add(level.getChunkAt(single), new Site(Site.Kind.GLIDE_ARCH, single, single, Direction.SOUTH, List.of()));
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.startFallFlying();
		player.setOnGround(false);
		double mid = player.getBbHeight() * 0.5;
		player.snapTo(single.getX() + 0.5, single.getY() + 0.5 - mid, single.getZ() + 3.5);
		io.github.bubba8587.bubbas_wanderings.structure.GlideRings.tick(player);
		checkHeld(helper, player, 0, "hovering in front of the ring, beyond its cylinder");
		land(player);
		player.snapTo(single.getX() + 4.0, single.getY() + 0.5 - mid, single.getZ() + 0.5);
		io.github.bubba8587.bubbas_wanderings.structure.GlideRings.tick(player);
		checkHeld(helper, player, 0, "beside the ring, outside its opening");
		land(player);
		player.snapTo(single.getX() + 0.5, single.getY() + 0.5 - mid, single.getZ() - 3.0);
		io.github.bubba8587.bubbas_wanderings.structure.GlideRings.tick(player);
		checkHeld(helper, player, 0, "approaching the ring from behind");
		player.snapTo(single.getX() + 0.5, single.getY() + 0.5 - mid, single.getZ() + 4.0);
		io.github.bubba8587.bubbas_wanderings.structure.GlideRings.tick(player);
		checkHeld(helper, player, 1, "one fast tick carrying the player through the ring");
		io.github.bubba8587.bubbas_wanderings.structure.GlideRings.tick(player);
		checkHeld(helper, player, 1, "gliding through the same arch again");
		land(player);

		BlockPos r1 = helper.absolutePos(MID.above(4).west(4));
		BlockPos r2 = helper.absolutePos(MID.above(5));
		BlockPos r3 = helper.absolutePos(MID.above(6).east(4));
		List<BlockPos> all = List.of(r1, r2, r3);
		for (BlockPos r : all) {
			Sites.add(level.getChunkAt(r), new Site(Site.Kind.GLIDE_ARCH, r1, r, Direction.EAST, all));
		}
		through(player, r1, Direction.EAST);
		through(player, r2, Direction.EAST);
		checkHeld(helper, player, 1, "gliding through two of three course rings");
		player.setOnGround(true);
		io.github.bubba8587.bubbas_wanderings.structure.GlideRings.tick(player);
		player.setOnGround(false);
		through(player, r3, Direction.EAST);
		checkHeld(helper, player, 1, "hitting the third ring after touching ground");
		through(player, r1, Direction.EAST);
		through(player, r2, Direction.EAST);
		checkHeld(helper, player, 2, "completing all three course rings without touching ground");
		land(player);
		for (BlockPos r : all) {
			Sites.add(level.getChunkAt(r), new Site(Site.Kind.GLIDE_ARCH, r1, r, Direction.EAST, all));
		}
		for (BlockPos r : all) {
			through(player, r, Direction.EAST);
		}
		checkHeld(helper, player, 2, "re-flying the paid course through ring entries left unsolved (their chunks unloaded when it paid)");
		land(player);
		ServerPlayer other = helper.makeMockServerPlayerInLevel();
		other.startFallFlying();
		other.setOnGround(false);
		other.snapTo(single.getX() + 0.5, single.getY() + 0.5 - mid, single.getZ() - 3.0);
		io.github.bubba8587.bubbas_wanderings.structure.GlideRings.tick(other);
		other.snapTo(single.getX() + 0.5, single.getY() + 0.5 - mid, single.getZ() + 4.0);
		io.github.bubba8587.bubbas_wanderings.structure.GlideRings.tick(other);
		checkHeld(helper, other, 1, "a second player through the single ring the first was paid for");
		for (BlockPos r : all) {
			through(other, r, Direction.EAST);
		}
		checkHeld(helper, other, 2, "the second player flying the course the first was paid for");
		land(other);

		BlockPos q1 = helper.absolutePos(MID.above(3).west(4).south(6));
		BlockPos q2 = helper.absolutePos(MID.above(3).south(6));
		List<BlockPos> pair = List.of(q1, q2);
		for (BlockPos r : pair) {
			Sites.add(level.getChunkAt(r), new Site(Site.Kind.GLIDE_ARCH, q1, r, Direction.EAST, pair));
		}
		through(player, q1, Direction.EAST);
		BlockPos ladder = helper.absolutePos(MID.south(8));
		level.setBlock(ladder, Blocks.LADDER.defaultBlockState(), net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
		player.snapTo(ladder.getX() + 0.5, ladder.getY(), ladder.getZ() + 0.5);
		io.github.bubba8587.bubbas_wanderings.structure.GlideRings.tick(player);
		through(player, q2, Direction.EAST);
		checkHeld(helper, player, 2, "grabbing a ladder between two course rings");
		land(player);

		// A course heading north-east: its rings face the diagonal, read from their neighbours.
		List<BlockPos> diag = new java.util.ArrayList<>();
		for (int k = 0; k < 4; k++) {
			diag.add(helper.absolutePos(MID.above(9).offset(3 * k - 4, 0, 4 - 3 * k)));
		}
		for (BlockPos r : diag) {
			Sites.add(level.getChunkAt(r), new Site(Site.Kind.GLIDE_ARCH, diag.getFirst(), r, Direction.NORTH, diag));
		}
		helper.assertTrue(io.github.bubba8587.bubbas_wanderings.structure.GlideCourse.axis(diag, 1) == 5, "the rings face north-east");
		BlockPos d1 = diag.get(1);
		Vec3 across = new Vec3(1, 0, 1).normalize();
		Vec3 rim = Vec3.atCenterOf(d1).add(across.scale(4.0)).add(0, -mid, 0);
		player.snapTo(rim.x - 1.5, rim.y, rim.z + 1.5);
		io.github.bubba8587.bubbas_wanderings.structure.GlideRings.tick(player);
		player.snapTo(rim.x + 1.5, rim.y, rim.z - 1.5);
		io.github.bubba8587.bubbas_wanderings.structure.GlideRings.tick(player);
		player.snapTo(diag.get(2).getX() + 0.5, diag.get(2).getY() + 0.5 - mid, diag.get(2).getZ() + 0.5);
		io.github.bubba8587.bubbas_wanderings.structure.GlideRings.tick(player);
		player.snapTo(diag.get(3).getX() + 0.5, diag.get(3).getY() + 0.5 - mid, diag.get(3).getZ() + 0.5);
		io.github.bubba8587.bubbas_wanderings.structure.GlideRings.tick(player);
		land(player);
		checkHeld(helper, player, 2, "passing beside a diagonal ring's rim, then the rest of the course");
		for (BlockPos r : diag) {
			player.snapTo(r.getX() + 0.5 - 1.5, r.getY() + 0.5 - mid, r.getZ() + 0.5 + 1.5);
			io.github.bubba8587.bubbas_wanderings.structure.GlideRings.tick(player);
			player.snapTo(r.getX() + 0.5 + 1.5, r.getY() + 0.5 - mid, r.getZ() + 0.5 - 1.5);
			io.github.bubba8587.bubbas_wanderings.structure.GlideRings.tick(player);
		}
		checkHeld(helper, player, 3, "flying the diagonal course through every ring");
		helper.succeed();
	}

	/** One grounded glide check: clears course progress and the tracked last position. */
	private static void land(ServerPlayer player) {
		player.setOnGround(true);
		io.github.bubba8587.bubbas_wanderings.structure.GlideRings.tick(player);
		player.setOnGround(false);
	}

	/** Milestone: a well built over an unticked chunk (a worldgen block entity still pending in a chunk it touches) leaves no pending block entity behind. */
	public void siteBuildLeavesNoPendingBlockEntities(GameTestHelper helper) {
		BlockPos origin = farSpot(helper, 5);
		SitePiece well = new SitePiece(SitePiece.Part.WELL, origin, origin, Direction.EAST, 0, 42L);
		net.minecraft.world.level.levelgen.structure.BoundingBox box = well.getBoundingBox();
		net.minecraft.world.level.chunk.LevelChunk chunk = io.github.bubba8587.shared.test.PendingBlockEntities.plant(helper,
				new BlockPos(box.minX(), box.minY() - 2, box.minZ()));
		well.buildNow(helper.getLevel());
		io.github.bubba8587.shared.test.PendingBlockEntities.assertNoneLeft(helper, chunk);
		helper.succeed();
	}

	/** A spot far from every test area for one milestone test's structure (n keeps one test's spots apart). */
	/** A spot 4,000 blocks out, 400 more per {@code n}: each test that builds far away has its own n (0 to 6 taken). */
	private static BlockPos farSpot(GameTestHelper helper, int n) {
		BlockPos a = helper.absolutePos(BlockPos.ZERO);
		return new BlockPos(a.getX() + 4000 + n * 400, a.getY(), a.getZ() + 4000);
	}

	/** Runs /place structure at a spot, chunks loaded around it first (place structure only builds into loaded chunks); returns what /place said and why our planners refused, for failure messages. */
	private static String place(GameTestHelper helper, String structure, BlockPos at, int chunks) {
		ServerLevel level = helper.getLevel();
		for (int dx = -chunks; dx <= chunks; dx++) {
			for (int dz = -chunks; dz <= chunks; dz++) {
				level.getChunk((at.getX() >> 4) + dx, (at.getZ() >> 4) + dz);
			}
		}
		io.github.bubba8587.bubbas_wanderings.structure.Refusals.listen();
		var said = io.github.bubba8587.shared.test.TestCommands.runSaying(level.getServer().createCommandSourceStack().withLevel(level),
				String.format(Locale.ROOT, "place structure bubbas_wanderings:%s %d %d %d", structure, at.getX(), at.getY(), at.getZ()));
		return "/place " + said + "; refused: " + io.github.bubba8587.bubbas_wanderings.structure.Refusals.stop();
	}

	private static List<Site> sitesAround(ServerLevel level, BlockPos at, int chunks, Site.Kind kind) {
		List<Site> found = new ArrayList<>();
		for (int dx = -chunks; dx <= chunks; dx++) {
			for (int dz = -chunks; dz <= chunks; dz++) {
				for (Site s : level.getChunk((at.getX() >> 4) + dx, (at.getZ() >> 4) + dz).getAttachedOrElse(ModAttachments.SITES, List.<Site>of())) {
					if (s.kind() == kind) {
						found.add(s);
					}
				}
			}
		}
		return found;
	}

	/** The player stands at {@code feet}, looks at the pumpkin (turned {@code offDegrees} aside), scoping or not, for a second of ticks. */
	private static void look(GameTestHelper helper, ServerPlayer player, BlockPos feet, BlockPos pumpkin, boolean scope, double offDegrees) {
		Vec3 at = Vec3.atBottomCenterOf(helper.absolutePos(feet));
		Vec3 eye = at.add(0, player.getEyeHeight(), 0);
		Vec3 d = Vec3.atCenterOf(helper.absolutePos(pumpkin)).subtract(eye);
		float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z)) + (float) offDegrees;
		float pitch = (float) Math.toDegrees(Math.atan2(-d.y, Math.sqrt(d.x * d.x + d.z * d.z)));
		player.stopUsingItem();
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(scope ? Items.SPYGLASS : Items.STICK));
		if (scope) {
			player.startUsingItem(InteractionHand.MAIN_HAND);
		}
		for (int i = 0; i < 20; i++) {
			player.snapTo(at.x, at.y, at.z, yaw, pitch);
			player.doTick();
		}
	}

	private static int count(GameTestHelper helper, net.minecraft.world.item.Item item) {
		return helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(6), e -> e.getItem().is(item))
				.stream().mapToInt(e -> e.getItem().getCount()).sum();
	}

	/** A site paid on the player: the Wanderite is in their inventory and none lies in the world. */
	static void checkHeld(GameTestHelper helper, ServerPlayer player, int expected, String what) {
		int held = player.getInventory().countItem(ModItems.WANDERITE);
		helper.assertTrue(held == expected, "after " + what + ": " + held + " Wanderite held, expected " + expected);
		check(helper, 0, what + " (dropped in the world)");
	}

	private static void check(GameTestHelper helper, int expected, String what) {
		int n = count(helper, ModItems.WANDERITE);
		helper.assertTrue(n == expected, "after " + what + ": " + n + " Wanderite, expected " + expected);
	}
}
