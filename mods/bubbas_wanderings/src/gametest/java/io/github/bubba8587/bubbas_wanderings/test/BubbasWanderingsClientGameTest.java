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
import io.github.bubba8587.bubbas_wanderings.site.Site;
import io.github.bubba8587.bubbas_wanderings.site.SitePlacer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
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
			shoot(context, sp, server, base.offset(0, 0, 120), Site.Kind.TRILITHON, false, null, "sites-trilithon");
			shoot(context, sp, server, base.offset(30, 0, 120), Site.Kind.TWIN_BOULDERS, false, null, "sites-twin-boulders");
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
		Map<Site.Kind, int[]> counts = new EnumMap<>(Site.Kind.class);
		List<Shot> shots = new ArrayList<>();
		sites.sort(Comparator.comparingDouble(s -> s.pos().distSqr(BlockPos.ZERO)));
		for (Site site : sites) {
			boolean surfaceOnly = site.kind() == Site.Kind.FLOWER_RING || site.kind() == Site.Kind.STANDING_STONES || site.kind() == Site.Kind.TRILITHON
					|| site.kind() == Site.Kind.TWIN_BOULDERS;
			boolean cave = !surfaceOnly && site.pos().getY() < level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, site.pos().getX(), site.pos().getZ()) - 2;
			int[] n = counts.computeIfAbsent(site.kind(), k -> new int[2]);
			if (n[cave ? 1 : 0]++ == 0) {
				Shot shot = view(level, site, site.kind().getSerializedName().replace('_', '-') + (cave ? "-cave" : "-surface"));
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

	/** A player's-eye view of a site: the nearest open spot a few blocks out and up that sees it, looking at it. */
	private static Shot view(ServerLevel level, Site site, String name) {
		Vec3 target = Vec3.atCenterOf(site.pos()).add(0, -0.3, 0);
		for (int dist = 7; dist >= 3; dist--) {
			for (int i = 0; i < 8; i++) {
				double angle = i * Math.PI / 4;
				for (double up = 2.5; up >= 0.5; up -= 1) {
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
