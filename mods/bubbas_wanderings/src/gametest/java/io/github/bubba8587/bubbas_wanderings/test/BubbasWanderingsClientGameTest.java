// dte:B15
package io.github.bubba8587.bubbas_wanderings.test;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import io.github.bubba8587.bubbas_wanderings.registry.ModAttachments;
import io.github.bubba8587.bubbas_wanderings.registry.ModBlocks;
import io.github.bubba8587.bubbas_wanderings.registry.ModItems;
import io.github.bubba8587.bubbas_wanderings.site.RuneLink;
import io.github.bubba8587.bubbas_wanderings.site.Site;
import io.github.bubba8587.bubbas_wanderings.site.SitePlacer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/**
 * Client parts: "sites", each kind built by its worldgen code on a little island, one screenshot each; "sitesnatural",
 * the nearest generated site of each kind (above ground and in caves) in a normal world at a fixed seed, from a player's eye;
 * "wanderiteblock", the Block of Wanderite placed, held and in the inventory, at 16x and 32x.
 */
@SuppressWarnings("UnstableApiUsage")
public class BubbasWanderingsClientGameTest implements FabricClientGameTest {
	private static final int Y = 200;
	/** sitesnatural: chunks generated around spawn, out to this many in each direction. */
	private static final int SURVEY_CHUNKS = 16;
	/** sitesnatural: how far out to hunt for a hanging bell when the survey square has none. */
	private static final int BELL_HUNT_CHUNKS = 40;

	@Override
	public void runTest(ClientGameTestContext context) {
		context.getInput().resizeWindow(1280, 720);
		if (ClientTests.run("sites") || ClientTests.run("wanderiteblock")) {
			islands(context);
		}
		if (ClientTests.run("sitesnatural")) {
			natural(context);
		}
	}

	private static void islands(ClientGameTestContext context) {
		try (TestSingleplayerContext sp = context.worldBuilder()
				.adjustSettings(s -> s.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE))
				.create()) {
			sp.getConnection().waitForChunksRender();
			TestServerContext server = sp.getServer();
			setup(server);
			BlockPos base = context.computeOnClient(mc -> mc.player.blockPosition());
			if (ClientTests.run("wanderiteblock")) {
				block(context, sp, server, base.offset(-40, 0, 40));
			}
			if (!ClientTests.run("sites")) {
				return;
			}
			shoot(context, sp, server, base.offset(0, 0, 40), Site.Kind.LONE_BLOCK, true, null, "sites-lone");
			shoot(context, sp, server, base.offset(30, 0, 40), Site.Kind.DIG, false, null, "sites-dig");
			shoot(context, sp, server, base.offset(60, 0, 40), Site.Kind.CAMPFIRE, true, null, "sites-campfire");
			shoot(context, sp, server, base.offset(0, 0, 80), Site.Kind.MUSHROOM_RING, false, "minecraft:dark_forest", "sites-mushroom-ring");
			shoot(context, sp, server, base.offset(30, 0, 80), Site.Kind.FLOWER_RING, false, "minecraft:meadow", "sites-flower-ring");
			shoot(context, sp, server, base.offset(60, 0, 80), Site.Kind.STANDING_STONES, false, null, "sites-standing-stones");
			shoot(context, sp, server, base.offset(90, 0, 80), Site.Kind.STANDING_STONES, false, "minecraft:snowy_plains", "sites-standing-stones-snowy");
			shoot(context, sp, server, base.offset(0, 0, 120), Site.Kind.TRILITHON, false, null, "sites-trilithon");
			shoot(context, sp, server, base.offset(30, 0, 120), Site.Kind.TWIN_BOULDERS, false, null, "sites-twin-boulders");
			newKinds(context, sp, server, base);
		}
	}

	/** Block of Wanderite placed on an island in sunlight and held, then the inventory, at 16x and 32x. */
	private static void block(ClientGameTestContext context, TestSingleplayerContext sp, TestServerContext server, BlockPos at) {
		BlockPos c = new BlockPos(at.getX(), Y, at.getZ());
		server.runOnServer(s -> {
			ServerLevel level = s.overworld();
			BlockPos.betweenClosed(c.offset(-5, -2, -5), c.offset(5, -1, 5)).forEach(p -> level.setBlockAndUpdate(p, Blocks.DIRT.defaultBlockState()));
			BlockPos.betweenClosed(c.offset(-5, 0, -5), c.offset(5, 0, 5)).forEach(p -> level.setBlockAndUpdate(p, Blocks.GRASS_BLOCK.defaultBlockState()));
			level.setBlockAndUpdate(c.above(), ModBlocks.WANDERITE_BLOCK.defaultBlockState());
			level.setBlockAndUpdate(c.offset(1, 1, 0), ModBlocks.WANDERITE_BLOCK.defaultBlockState());
			level.setBlockAndUpdate(c.offset(1, 2, 0), ModBlocks.WANDERITE_BLOCK.defaultBlockState());
			level.setBlockAndUpdate(c.offset(-2, 1, 0), Blocks.EMERALD_BLOCK.defaultBlockState());
			var player = s.getPlayerList().getPlayers().getFirst();
			player.getInventory().clearContent();
			player.getInventory().setItem(0, new ItemStack(ModItems.WANDERITE_BLOCK, 64));
			player.getInventory().setItem(1, new ItemStack(ModItems.WANDERITE, 9));
			player.getInventory().setItem(2, new ItemStack(Items.EMERALD_BLOCK));
			player.getInventory().setSelectedSlot(0);
		});
		server.runCommand("gamemode survival @p");
		server.runCommand(String.format(Locale.ROOT, "tp @p %.2f %.2f %.2f %.1f %.1f", c.getX() - 1.5, (double) Y + 1, c.getZ() - 3.5, -20.0, 25.0));
		for (boolean big : new boolean[] {false, true}) {
			setPack(context, big);
			context.waitTicks(20);
			sp.getConnection().waitForChunksRender();
			context.takeScreenshot("wanderite-block" + (big ? "-32x" : ""));
			context.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
			context.waitTicks(5);
			context.getInput().setCursorPos(0, 0);
			context.waitTicks(2);
			context.takeScreenshot("wanderite-block-inventory" + (big ? "-32x" : ""));
			context.runOnClient(mc -> mc.player.closeContainer());
		}
		setPack(context, false);
		server.runCommand("gamemode spectator @p");
	}

	/** Turns the built-in 32x pack on or off and waits for the reload. */
	private static void setPack(ClientGameTestContext context, boolean on) {
		String pack = "bubbas_wanderings:bubbas_wanderings_32x";
		boolean changed = context.computeOnClient(mc -> {
			PackRepository repo = mc.getResourcePackRepository();
			if (!repo.getAvailableIds().contains(pack)) {
				throw new AssertionError("no resource pack " + pack + "; available: " + repo.getAvailableIds());
			}
			if (repo.getSelectedIds().contains(pack) == on) {
				return false;
			}
			if (on) {
				repo.addPack(pack);
			} else {
				repo.removePack(pack);
			}
			mc.options.updateResourcePacks(repo);
			return true;
		});
		if (changed) {
			context.waitTicks(2);
			context.waitFor(mc -> mc.gui.overlay() == null, 1200);
			context.waitTicks(5);
		}
	}

	/** An island of grass with an optional 3 by 3 hill and biome, the site placed by SitePlacer on its middle column, and a shot. */
	private static void shoot(ClientGameTestContext context, TestSingleplayerContext sp, TestServerContext server, BlockPos at, Site.Kind kind, boolean hill,
			String biome, String shot) {
		BlockPos c = new BlockPos(at.getX(), Y, at.getZ());
		if (biome != null) {
			server.runCommand(String.format(Locale.ROOT, "fillbiome %d %d %d %d %d %d %s", c.getX() - 8, Y - 4, c.getZ() - 8, c.getX() + 8, Y + 8, c.getZ() + 8, biome));
		}
		server.runOnServer(s -> {
			ServerLevel level = s.overworld();
			BlockPos.betweenClosed(c.offset(-7, -3, -7), c.offset(7, -1, 7)).forEach(p -> level.setBlockAndUpdate(p, Blocks.DIRT.defaultBlockState()));
			BlockPos.betweenClosed(c.offset(-7, 0, -7), c.offset(7, 0, 7)).forEach(p -> level.setBlockAndUpdate(p, Blocks.GRASS_BLOCK.defaultBlockState()));
			if (hill) {
				BlockPos.betweenClosed(c.offset(-1, 1, -1), c.offset(1, 2, 1)).forEach(p -> level.setBlockAndUpdate(p, Blocks.DIRT.defaultBlockState()));
				BlockPos.betweenClosed(c.offset(-1, 3, -1), c.offset(1, 3, 1)).forEach(p -> level.setBlockAndUpdate(p, Blocks.GRASS_BLOCK.defaultBlockState()));
			}
			for (int dx = -5; dx <= 5; dx += 3) {
				level.setBlockAndUpdate(c.offset(dx, 1, 6), Blocks.SHORT_GRASS.defaultBlockState());
			}
			Site site = SitePlacer.surface(level, RandomSource.create(7), kind, c.getX(), c.getZ());
			if (site == null) {
				throw new AssertionError("no " + kind + " site on the island");
			}
		});
		int top = Y + (hill ? 4 : 1);
		double back = 6.5 + SitePlacer.reach(kind);
		server.runCommand(String.format(Locale.ROOT, "tp @p %.2f %.2f %.2f %.1f %.1f", c.getX() + 0.5, top + 3.5 + SitePlacer.reach(kind), c.getZ() - back, 0.0, 35.0));
		context.waitTicks(20);
		sp.getConnection().waitForChunksRender();
		context.takeScreenshot(shot);
	}

	/** The newer kinds: water, bench, pattern and lone-block variants on islands, then the cave kinds each in a stone room. */
	private static void newKinds(ClientGameTestContext context, TestSingleplayerContext sp, TestServerContext server, BlockPos base) {
		built(context, sp, server, base.offset(0, 0, 170), "sites-lily-dive", 2, null, (level, c) -> {
			island(level, c, Blocks.GRASS_BLOCK);
			water(level, c.offset(-3, -1, -3), c.offset(3, 0, 3));
			for (int x = 4; x <= 7; x++) {
				for (int z = -7; z <= 7; z++) {
					BlockPos.betweenClosed(c.offset(x, 1, z), c.offset(x, x - 3, z)).forEach(p -> level.setBlockAndUpdate(p, Blocks.DIRT.defaultBlockState()));
					level.setBlockAndUpdate(c.offset(x, x - 2, z), Blocks.GRASS_BLOCK.defaultBlockState());
				}
			}
			return SitePlacer.surface(level, RandomSource.create(7), Site.Kind.LILY_DIVE, c.getX(), c.getZ());
		});
		built(context, sp, server, base.offset(40, 0, 170), "sites-stepping-stones", 4, null, (level, c) -> {
			island(level, c, Blocks.GRASS_BLOCK);
			water(level, c.offset(-4, -1, -4), c.offset(4, 0, 4));
			return SitePlacer.surface(level, RandomSource.create(7), Site.Kind.STEPPING_STONES, c.getX(), c.getZ());
		});
		built(context, sp, server, base.offset(80, 0, 170), "sites-flower-pots", 2, "minecraft:plains", (level, c) -> {
			island(level, c, Blocks.GRASS_BLOCK);
			return SitePlacer.surface(level, RandomSource.create(7), Site.Kind.FLOWER_POTS, c.getX(), c.getZ());
		});
		built(context, sp, server, base.offset(120, 0, 170), "sites-flower-pots-taiga", 2, "minecraft:taiga", (level, c) -> {
			island(level, c, Blocks.GRASS_BLOCK);
			return SitePlacer.surface(level, RandomSource.create(9), Site.Kind.FLOWER_POTS, c.getX(), c.getZ());
		});
		built(context, sp, server, base.offset(0, 0, 210), "sites-pattern", 3, null, (level, c) -> {
			island(level, c, Blocks.GRASS_BLOCK);
			return SitePlacer.surface(level, RandomSource.create(7), Site.Kind.PATTERN, c.getX(), c.getZ());
		});
		built(context, sp, server, base.offset(40, 0, 210), "sites-pattern-sand", 3, "minecraft:desert", (level, c) -> {
			island(level, c, Blocks.SAND);
			return SitePlacer.surface(level, RandomSource.create(8), Site.Kind.PATTERN, c.getX(), c.getZ());
		});
		built(context, sp, server, base.offset(80, 0, 210), "sites-lone-packed-ice", 1, "minecraft:desert", (level, c) -> loneUntil(level, c, Blocks.SAND, Blocks.PACKED_ICE));
		built(context, sp, server, base.offset(120, 0, 210), "sites-lone-sandstone", 1, "minecraft:forest", (level, c) -> loneUntil(level, c, Blocks.GRASS_BLOCK, Blocks.SANDSTONE));
		built(context, sp, server, base.offset(0, 0, 290), "sites-offering-pedestals", 3, "minecraft:plains",
				(level, c) -> surfaceUntil(level, c, Blocks.GRASS_BLOCK, false, Site.Kind.OFFERING_PEDESTALS));
		built(context, sp, server, base.offset(40, 0, 290), "sites-rune-monolith", 4, null,
				(level, c) -> surfaceUntil(level, c, Blocks.GRASS_BLOCK, false, Site.Kind.RUNE_MONOLITH));
		built(context, sp, server, base.offset(80, 0, 290), "sites-hanging-bell", 1, "minecraft:plains",
				(level, c) -> surfaceUntil(level, c, Blocks.GRASS_BLOCK, true, Site.Kind.HANGING_BELL));
		server.runCommand("effect give @p minecraft:night_vision infinite 0 true");
		cave(context, sp, server, base.offset(0, 0, 330), "sites-offering-pedestals-cave", Site.Kind.OFFERING_PEDESTALS, 0, 4, (level, c) -> c);
		cave(context, sp, server, base.offset(40, 0, 330), "sites-hanging-bell-cave", Site.Kind.HANGING_BELL, 0, BELL_ROOM, (level, c) -> c);
		cave(context, sp, server, base.offset(0, 0, 250), "sites-campfire-cave", Site.Kind.CAMPFIRE, 0, (level, c) -> c);
		cave(context, sp, server, base.offset(40, 0, 250), "sites-pattern-cave", Site.Kind.PATTERN, 0, (level, c) -> c);
		cave(context, sp, server, base.offset(80, 0, 250), "sites-stepping-stones-cave", Site.Kind.STEPPING_STONES, 1, (level, c) -> {
			water(level, c.offset(-4, -2, -5), c.offset(4, -1, 5));
			return c.below();
		});
		cave(context, sp, server, base.offset(120, 0, 250), "sites-rune-pattern", Site.Kind.RUNE_PATTERN, 0, (level, c) -> c.west(ROOM));
		cave(context, sp, server, base.offset(160, 0, 250), "sites-rune-pattern-2", Site.Kind.RUNE_PATTERN, 0, (level, c) -> c.north(ROOM));
		server.runCommand("effect clear @p minecraft:night_vision");
	}

	/** A surface site built on a chunk-centred island by {@code build}, seen from the south and above. */
	private static void built(ClientGameTestContext context, TestSingleplayerContext sp, TestServerContext server, BlockPos at, String shot, int reach, String biome,
			java.util.function.BiFunction<ServerLevel, BlockPos, Site> build) {
		BlockPos c = new BlockPos((at.getX() & ~15) + 8, Y, (at.getZ() & ~15) + 8);
		if (biome != null) {
			server.runCommand(String.format(Locale.ROOT, "fillbiome %d %d %d %d %d %d %s", c.getX() - 8, Y - 4, c.getZ() - 8, c.getX() + 7, Y + 8, c.getZ() + 7, biome));
		}
		server.runOnServer(s -> {
			if (build.apply(s.overworld(), c) == null) {
				throw new AssertionError("no site for " + shot);
			}
		});
		double back = 4.5 + reach;
		server.runCommand(String.format(Locale.ROOT, "tp @p %.2f %.2f %.2f %.1f %.1f", c.getX() + 0.5, Y + 3.5 + reach, c.getZ() - back, 0.0, 35.0));
		context.waitTicks(20);
		sp.getConnection().waitForChunksRender();
		context.takeScreenshot(shot);
	}

	/** A cave room's half width: the room runs this far each way from its middle, 5 high, under a roof 4 thick. */
	private static final int ROOM = 7;

	/** A cave site in a stone room: {@code floor} picks the floor (or lake surface) from the room's middle; a player's-eye shot of it. */
	private static void cave(ClientGameTestContext context, TestSingleplayerContext sp, TestServerContext server, BlockPos at, String shot, Site.Kind kind, int seed,
			java.util.function.BiFunction<ServerLevel, BlockPos, BlockPos> floor) {
		cave(context, sp, server, at, shot, kind, seed, 4, floor);
	}

	/** A cave room's height for a hanging bell: a bell wants its chain and a clear drop under it. */
	private static final int BELL_ROOM = 15;

	/** A cave site in a stone room {@code height} + 1 blocks high (see the shorter form). */
	private static void cave(ClientGameTestContext context, TestSingleplayerContext sp, TestServerContext server, BlockPos at, String shot, Site.Kind kind, int seed,
			int height, java.util.function.BiFunction<ServerLevel, BlockPos, BlockPos> floor) {
		BlockPos c = new BlockPos((at.getX() & ~15) + 8, Y, (at.getZ() & ~15) + 8);
		Vec3[] eye = new Vec3[2];
		server.runOnServer(s -> {
			ServerLevel level = s.overworld();
			BlockPos.betweenClosed(c.offset(-ROOM - 1, -3, -ROOM - 1), c.offset(ROOM + 1, height + 4, ROOM + 1)).forEach(p -> level.setBlockAndUpdate(p, Blocks.STONE.defaultBlockState()));
			BlockPos.betweenClosed(c.offset(-ROOM, 0, -ROOM), c.offset(ROOM, height, ROOM)).forEach(p -> level.setBlockAndUpdate(p, Blocks.AIR.defaultBlockState()));
			level.setBlockAndUpdate(c.offset(3, -1, -2), Blocks.ANDESITE.defaultBlockState());
			level.setBlockAndUpdate(c.offset(-2, 4, 3), Blocks.TUFF.defaultBlockState());
			BlockPos f = floor.apply(level, c);
			Site site = null;
			for (int i = 0; i < 20 && site == null; i++) {
				site = SitePlacer.caveAt(level, RandomSource.create((seed * 100L + i) * 0x9E3779B97F4A7C15L), kind, f);
			}
			if (site == null) {
				throw new AssertionError("no " + kind + " in the cave room");
			}
			Direction face = kind == Site.Kind.RUNE_PATTERN ? site.runeFace(level) : null;
			Vec3 target = Vec3.atCenterOf(site.pos());
			eye[0] = face != null ? target.add(face.getStepX() * 4.5, 0.6, face.getStepZ() * 4.5)
					: kind == Site.Kind.HANGING_BELL ? target.add(0, -2, -ROOM + 1.5) : Vec3.atCenterOf(c).add(0, 2.2, -ROOM + 1.5);
			eye[1] = target;
		});
		Vec3 d = eye[1].subtract(eye[0]);
		float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
		float pitch = (float) Math.toDegrees(Math.atan2(-d.y, Math.sqrt(d.x * d.x + d.z * d.z)));
		server.runCommand(String.format(Locale.ROOT, "tp @p %.2f %.2f %.2f %.1f %.1f", eye[0].x, eye[0].y - 1.62, eye[0].z, yaw, pitch));
		context.waitTicks(20);
		sp.getConnection().waitForChunksRender();
		context.takeScreenshot(shot);
	}

	/** A 15 by 15 island of this ground over dirt. */
	private static void island(ServerLevel level, BlockPos c, net.minecraft.world.level.block.Block ground) {
		BlockPos.betweenClosed(c.offset(-7, -3, -7), c.offset(7, -1, 7)).forEach(p -> level.setBlockAndUpdate(p, Blocks.DIRT.defaultBlockState()));
		BlockPos.betweenClosed(c.offset(-7, 0, -7), c.offset(7, 0, 7)).forEach(p -> level.setBlockAndUpdate(p, ground.defaultBlockState()));
	}

	private static void water(ServerLevel level, BlockPos from, BlockPos to) {
		BlockPos.betweenClosed(from, to).forEach(p -> level.setBlockAndUpdate(p, Blocks.WATER.defaultBlockState()));
	}

	/** A surface site of this kind on an island of this ground (with a 3 by 3 hill if asked), rolled until one fits. */
	private static Site surfaceUntil(ServerLevel level, BlockPos c, net.minecraft.world.level.block.Block ground, boolean hill, Site.Kind kind) {
		island(level, c, ground);
		if (hill) {
			BlockPos.betweenClosed(c.offset(-1, 1, -1), c.offset(1, 2, 1)).forEach(p -> level.setBlockAndUpdate(p, ground.defaultBlockState()));
		}
		for (int i = 0; i < 40; i++) {
			Site site = SitePlacer.surface(level, RandomSource.create(i * 0x9E3779B97F4A7C15L), kind, c.getX(), c.getZ());
			if (site != null) {
				return site;
			}
		}
		return null;
	}

	/** A lone block on a small hill of this ground, rolled until it is the wanted block. */
	private static Site loneUntil(ServerLevel level, BlockPos c, net.minecraft.world.level.block.Block ground, net.minecraft.world.level.block.Block want) {
		island(level, c, ground);
		BlockPos.betweenClosed(c.offset(-1, 1, -1), c.offset(1, 2, 1)).forEach(p -> level.setBlockAndUpdate(p, ground.defaultBlockState()));
		for (int i = 0; i < 40; i++) {
			level.getChunkAt(c).removeAttached(ModAttachments.SITES);
			level.setBlockAndUpdate(c.above(3), Blocks.AIR.defaultBlockState());
			Site site = SitePlacer.surface(level, RandomSource.create(i * 0x9E3779B97F4A7C15L), Site.Kind.LONE_BLOCK, c.getX(), c.getZ());
			if (site != null && level.getBlockState(site.pos()).is(want)) {
				return site;
			}
		}
		return null;
	}

	private static void natural(ClientGameTestContext context) {
		try (TestSingleplayerContext sp = context.worldBuilder()
				.adjustSettings(s -> {
					s.setWorldType(new WorldCreationUiState.WorldTypeEntry(
							s.getSettings().worldgenLoadContext().lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.NORMAL)));
					s.setSeed("20261207");
					s.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE);
				})
				.create()) {
			sp.getConnection().waitForChunksRender();
			TestServerContext server = sp.getServer();
			setup(server);
			server.runCommand("effect give @p minecraft:night_vision infinite 0 true");
			List<Shot> shots = server.computeOnServer(s -> survey(s.overworld()));
			for (Shot shot : shots) {
				server.runCommand(String.format(Locale.ROOT, "tp @p %.2f %.2f %.2f %.1f %.1f", shot.eye.x, shot.eye.y - 1.62, shot.eye.z, shot.yaw, shot.pitch));
				context.waitTicks(20);
				sp.getConnection().waitForChunksRender();
				context.takeScreenshot(shot.name);
			}
		}
	}

	/** A natural shot: its name, where the eye goes and which way it looks. */
	private record Shot(String name, Vec3 eye, float yaw, float pitch) {
	}

	/** Generates the chunks around spawn, lists every site, and plans a shot of the nearest of each kind above ground and in caves. */
	private static List<Shot> survey(ServerLevel level) {
		List<Site> sites = new ArrayList<>();
		for (int cx = -SURVEY_CHUNKS; cx <= SURVEY_CHUNKS; cx++) {
			for (int cz = -SURVEY_CHUNKS; cz <= SURVEY_CHUNKS; cz++) {
				sites.addAll(level.getChunk(cx, cz).getAttachedOrElse(ModAttachments.SITES, List.of()));
			}
		}
		SpacingChecks.sites(level, sites);
		Map<Site.Kind, int[]> counts = new EnumMap<>(Site.Kind.class);
		List<Shot> shots = new ArrayList<>();
		sites.sort(Comparator.comparingDouble(s -> s.pos().distSqr(BlockPos.ZERO)));
		for (Site site : sites) {
			boolean surfaceOnly = site.kind() == Site.Kind.FLOWER_RING || site.kind() == Site.Kind.STANDING_STONES || site.kind() == Site.Kind.TRILITHON
					|| site.kind() == Site.Kind.TWIN_BOULDERS || site.kind() == Site.Kind.LILY_DIVE || site.kind() == Site.Kind.FLOWER_POTS
					|| site.kind() == Site.Kind.RUNE_MONOLITH;
			boolean cave = !surfaceOnly && site.pos().getY() < level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, site.pos().getX(), site.pos().getZ()) - 2;
			int[] n = counts.computeIfAbsent(site.kind(), k -> new int[2]);
			if (n[cave ? 1 : 0]++ == 0) {
				Shot shot = view(level, site, site.kind().getSerializedName().replace('_', '-') + (cave ? "-cave" : "-surface"));
				if (shot != null) {
					shots.add(shot);
				}
			}
		}
		if (!counts.containsKey(Site.Kind.HANGING_BELL)) {
			Site bell = huntBell(level);
			if (bell != null) {
				boolean cave = bell.pos().getY() < level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bell.pos().getX(), bell.pos().getZ()) - 2;
				Shot shot = view(level, bell, "hanging-bell" + (cave ? "-cave" : "-surface"));
				if (shot != null) {
					shots.add(shot);
				}
			}
		}
		StringBuilder line = new StringBuilder("[sites] " + sites.size() + " sites in " + (2 * SURVEY_CHUNKS + 1) * (2 * SURVEY_CHUNKS + 1) + " chunks:");
		counts.forEach((k, n) -> line.append(' ').append(k.getSerializedName()).append(' ').append(n[0]).append('+').append(n[1]).append(" cave"));
		System.out.println(line);
		return shots;
	}

	/** The nearest hanging bell past the survey square, ring by ring out to BELL_HUNT_CHUNKS, or null. */
	private static Site huntBell(ServerLevel level) {
		for (int r = SURVEY_CHUNKS + 1; r <= BELL_HUNT_CHUNKS; r++) {
			for (int cx = -r; cx <= r; cx++) {
				for (int cz = -r; cz <= r; cz++) {
					if (Math.max(Math.abs(cx), Math.abs(cz)) != r) {
						continue;
					}
					for (Site site : level.getChunk(cx, cz).getAttachedOrElse(ModAttachments.SITES, List.of())) {
						if (site.kind() == Site.Kind.HANGING_BELL) {
							System.out.println("[sites] bell hunt: a hanging bell at " + site.pos().toShortString() + ", " + r + " chunks out");
							return site;
						}
					}
				}
			}
		}
		System.out.println("[sites] bell hunt: no hanging bell within " + BELL_HUNT_CHUNKS + " chunks");
		return null;
	}

	/** A player's-eye view of a site: the nearest open spot a few blocks out and up that sees it, looking at it. */
	private static Shot view(ServerLevel level, Site site, String name) {
		if (site.kind() == Site.Kind.RUNE_MONOLITH) {
			Vec3 a = Vec3.atCenterOf(site.pos());
			Vec3 b = Vec3.atCenterOf(site.ref());
			Vec3 mid = a.add(b).scale(0.5);
			Vec3 across = b.subtract(a).normalize();
			Vec3 out = new Vec3(-across.z, 0, across.x);
			for (int sign : new int[] {1, -1}) {
				Vec3 eye = mid.add(out.scale(8 * sign)).add(across.scale(3)).add(0, 2, 0);
				if (level.getBlockState(BlockPos.containing(eye)).isAir()) {
					Vec3 d = mid.subtract(eye);
					return new Shot("sitesnatural-" + name, eye, (float) Math.toDegrees(Math.atan2(-d.x, d.z)),
							(float) Math.toDegrees(Math.atan2(-d.y, Math.sqrt(d.x * d.x + d.z * d.z))));
				}
			}
		}
		Direction face = site.kind() == Site.Kind.RUNE_PATTERN ? site.runeFace(level) : null;
		for (double out = 3.5; face != null && out >= 1.5; out -= 1) {
			Vec3 runes = Vec3.atCenterOf(site.pos());
			Vec3 eye = runes.add(face.getStepX() * out, 0.4, face.getStepZ() * out);
			if (level.getBlockState(BlockPos.containing(eye)).isAir()) {
				Vec3 d = runes.subtract(eye);
				return new Shot("sitesnatural-" + name, eye, (float) Math.toDegrees(Math.atan2(-d.x, d.z)),
						(float) Math.toDegrees(Math.atan2(-d.y, Math.sqrt(d.x * d.x + d.z * d.z))));
			}
		}
		Vec3 target = Vec3.atCenterOf(site.pos()).add(0, -0.3, 0);
		for (int dist = 7; dist >= 3; dist--) {
			for (int i = 0; i < 8; i++) {
				double angle = i * Math.PI / 4;
				boolean bell = site.kind() == Site.Kind.HANGING_BELL;
				for (double up = bell ? -1.5 : 2.5; up >= (bell ? -3.5 : 0.5); up -= 1) {
					Vec3 eye = target.add(-Math.sin(angle) * dist, up, Math.cos(angle) * dist);
					BlockPos at = BlockPos.containing(eye);
					if (!level.getBlockState(at).isAir() || !level.getBlockState(at.below()).isAir()) {
						continue;
					}
					BlockHitResult hit = level.clip(new ClipContext(eye, target, ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, CollisionContext.empty()));
					if (hit.getType() == HitResult.Type.MISS || hit.getBlockPos().distSqr(site.pos()) <= 2) {
						Vec3 d = target.subtract(eye);
						float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
						float pitch = (float) Math.toDegrees(Math.atan2(-d.y, Math.sqrt(d.x * d.x + d.z * d.z)));
						return new Shot("sitesnatural-" + name, eye, yaw, pitch);
					}
				}
			}
		}
		System.out.println("[sites] no view of " + name + " at " + site.pos().toShortString());
		return null;
	}

	private static void setup(TestServerContext server) {
		server.runCommand("gamerule send_command_feedback false");
		server.runCommand("gamerule spawn_mobs false");
		server.runCommand("gamerule advance_time false");
		server.runCommand("time set noon");
		server.runCommand("weather clear");
		server.runCommand("gamemode spectator @p");
	}
}
