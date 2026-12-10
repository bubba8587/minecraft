// dte:B15
package io.github.bubba8587.bubbas_wanderings.test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import io.github.bubba8587.bubbas_wanderings.WanderingsTuning;
import io.github.bubba8587.bubbas_wanderings.registry.ModAttachments;
import io.github.bubba8587.bubbas_wanderings.site.Site;
import io.github.bubba8587.bubbas_wanderings.structure.ModStructures;
import io.github.bubba8587.bubbas_wanderings.structure.SitePiece;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/**
 * Client parts: "structures", each structure kind's pieces built on islands in the sky, with the Spyglass view through an
 * arch at a pumpkin 130 blocks off; "structuresnatural", the nearest generated wishing well, flagpole, look-through, glide ring and aerial course in a
 * normal world at a fixed seed (with the Spyglass view from the arch), and how often each generates there.
 */
@SuppressWarnings("UnstableApiUsage")
public class StructuresClientGameTest implements FabricClientGameTest {
	private static final int Y = 200;
	/** structuresnatural: the survey square's half-size in chunks, for how often each structure generates. */
	private static final int SURVEY_CHUNKS = 96;
	/** The fewest regions out the survey reaches, so a widely spaced structure still gets enough tries. */
	private static final int SURVEY_MIN_REGIONS = 9;
	/** The Spyglass shot's render distance: enough for a pumpkin 160 blocks off. */
	private static final int SPYGLASS_RENDER_CHUNKS = 11;
	/** The glide course shots' render distance: a whole course, up to about 250 blocks. */
	private static final int COURSE_RENDER_CHUNKS = 14;

	@Override
	public void runTest(ClientGameTestContext context) {
		context.getInput().resizeWindow(1280, 720);
		if (ClientTests.run("structures")) {
			islands(context);
		}
		if (ClientTests.run("structuresnatural")) {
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
			BlockPos base = context.computeOnClient(mc -> mc.player.blockPosition()).atY(Y);
			// A wishing well, from the side and looking down its shaft.
			BlockPos well = base.offset(0, 0, 40);
			server.runOnServer(s -> {
				ServerLevel level = s.overworld();
				island(level, well, 8, WanderingsTuning.WELL_DEPTH + 4, false);
				new SitePiece(SitePiece.Part.WELL, well.offset(-1, 1, -1), well.offset(-1, 1, -1), Direction.EAST, 0, 3L).buildNow(level);
			});
			shot(context, sp, server, Vec3.atCenterOf(well).add(1, 4.5, -7.5), Vec3.atCenterOf(well).add(1, 1, 1), "structures-well");
			shot(context, sp, server, Vec3.atCenterOf(well).add(1, 4.5, 0.2), Vec3.atCenterOf(well).add(1, -8, 1), "structures-well-shaft");
			// A spruce well with no frame.
			BlockPos well2 = base.offset(30, 0, 40);
			server.runOnServer(s -> {
				ServerLevel level = s.overworld();
				island(level, well2, 8, WanderingsTuning.WELL_DEPTH + 4, false);
				new SitePiece(SitePiece.Part.WELL, well2.offset(-1, 1, -1), well2.offset(-1, 1, -1), Direction.SOUTH, 1, 11L).buildNow(level);
			});
			shot(context, sp, server, Vec3.atCenterOf(well2).add(-5, 4, -6), Vec3.atCenterOf(well2).add(1, 1, 1), "structures-well-spruce");
			// A flagpole on a stone summit, lantern on the ground (and a resting dead with Reworked Mobs).
			BlockPos pole = base.offset(60, 0, 40);
			server.runOnServer(s -> {
				ServerLevel level = s.overworld();
				island(level, pole, 6, 3, true);
				new SitePiece(SitePiece.Part.FLAGPOLE, pole.above(), pole.above(), Direction.WEST, 0, 5L).buildNow(level);
			});
			shot(context, sp, server, Vec3.atCenterOf(pole).add(5, 4, -6), Vec3.atCenterOf(pole).add(0, 2, 0), "structures-flagpole");
			// Arches (big stone, small stone, big sandstone, big snow brick), each with its pumpkin on a boulder.
			int n = 0;
			for (Object[] arch : new Object[][] {{SitePiece.Part.ARCH, SitePiece.STONE}, {SitePiece.Part.SMALL_ARCH, SitePiece.STONE},
					{SitePiece.Part.ARCH, SitePiece.SANDSTONE}, {SitePiece.Part.ARCH, SitePiece.SNOW}}) {
				SitePiece.Part part = (SitePiece.Part) arch[0];
				int stone = (int) arch[1];
				BlockPos a = base.offset(0, 0, -40 - 40 * n);
				BlockPos p = a.offset(130, 0, 0);
				BlockPos pumpkin = p.above(3);
				server.runOnServer(s -> {
					ServerLevel level = s.overworld();
					island(level, a, 7, 3, false);
					island(level, p, 5, 3, false);
					new SitePiece(SitePiece.Part.PUMPKIN, pumpkin, p.above(1), Direction.WEST, stone, 13L).buildNow(level);
					new SitePiece(part, a.above(), pumpkin, Direction.EAST, stone, 17L).buildNow(level);
				});
				String name = "structures-" + (part == SitePiece.Part.ARCH ? "arch" : "small-arch") + (stone == SitePiece.SANDSTONE ? "-sandstone" : stone == SitePiece.SNOW ? "-snow" : "");
				shot(context, sp, server, Vec3.atCenterOf(a).add(-5, 3, -6), Vec3.atCenterOf(a).add(0, 2.5, 0), name);
				shot(context, sp, server, Vec3.atCenterOf(a).add(-7, 2.6, 0.01), Vec3.atCenterOf(pumpkin), name + "-behind");
				shot(context, sp, server, Vec3.atCenterOf(pumpkin).add(-5, 2, -5), Vec3.atCenterOf(pumpkin), "structures-pumpkin" + (n == 0 ? "" : "-" + n));
				if (n == 0) {
					spyglass(context, sp, server, a.above(), p.above(3), "structures-spyglass");
				}
				n++;
			}
			// Glide rings: a grounded stone ring, a floating diagonal sandstone ring and a floating flat red sandstone ring.
			int[][] rings = {{0, 0, 0}, {7, 1, 1}, {io.github.bubba8587.bubbas_wanderings.structure.GlideCourse.VERTICAL, 2, 1}};
			String[] names = {"structures-glide-ring", "structures-glide-ring-diagonal", "structures-glide-ring-flat"};
			for (int i = 0; i < rings.length; i++) {
				int[] ring = rings[i];
				BlockPos g = base.offset(-60 - 40 * i, 0, 40);
				BlockPos centre = g.above(ring[2] == 1 ? 12 : 4);
				server.runOnServer(s -> {
					ServerLevel level = s.overworld();
					island(level, g, 7, 3, false);
					new io.github.bubba8587.bubbas_wanderings.structure.GlideRingPiece(centre, centre, ring[0], ring[1], ring[2] == 1, 21L, List.of()).buildNow(level);
				});
				Vec3 c = Vec3.atCenterOf(centre);
				Vec3 eye = ring[0] == io.github.bubba8587.bubbas_wanderings.structure.GlideCourse.VERTICAL ? c.add(-7, 6, -7) : c.add(-6, 1.5, -10);
				shot(context, sp, server, eye, c, names[i]);
			}
			// Tilted rings: climbed through (snow brick) and dived through on a diagonal (stone), each along its path and from the side.
			int[][] tilted = {{io.github.bubba8587.bubbas_wanderings.structure.GlideCourse.tilted(0, false), 3},
					{io.github.bubba8587.bubbas_wanderings.structure.GlideCourse.tilted(3, true), 0}};
			String[] tiltedNames = {"structures-glide-ring-tilted-up", "structures-glide-ring-tilted-down"};
			for (int i = 0; i < tilted.length; i++) {
				int[] ring = tilted[i];
				BlockPos g = base.offset(-60 - 40 * i, 0, 90);
				BlockPos centre = g.above(12);
				server.runOnServer(s -> {
					ServerLevel level = s.overworld();
					island(level, g, 7, 3, false);
					new io.github.bubba8587.bubbas_wanderings.structure.GlideRingPiece(centre, centre, ring[0], ring[1], true, 23L, List.of()).buildNow(level);
				});
				Vec3 c = Vec3.atCenterOf(centre);
				Vec3 flown = io.github.bubba8587.bubbas_wanderings.structure.GlideCourse.dir(ring[0]);
				Vec3 across = new Vec3(-flown.z, 0.0, flown.x).normalize();
				shot(context, sp, server, c.subtract(flown.scale(11)), c, tiltedNames[i] + "-along");
				shot(context, sp, server, c.add(across.scale(11)), c, tiltedNames[i] + "-side");
			}
			// Overgrown rings by biome (heavy dressing), each floating over its own biome.
			long heavy = 0;
			while (io.github.bubba8587.bubbas_wanderings.structure.GlideRingDressing.intensity(heavy) != 2) {
				heavy++;
			}
			long heavySeed = heavy;
			String[] biomes = {"plains", "cherry_grove", "snowy_slopes", "badlands", "desert"};
			for (int i = 0; i < biomes.length; i++) {
				BlockPos centre = base.offset(-60 - 30 * i, 12, 140);
				String biome = biomes[i];
				server.runCommand(String.format(Locale.ROOT, "fillbiome %d %d %d %d %d %d minecraft:%s", centre.getX() - 8, centre.getY() - 10, centre.getZ() - 8,
						centre.getX() + 8, centre.getY() + 8, centre.getZ() + 8, biome));
				server.runOnServer(s -> {
					ServerLevel level = s.overworld();
					int style = io.github.bubba8587.bubbas_wanderings.structure.ModStructures.stone(level.getBiome(centre));
					new io.github.bubba8587.bubbas_wanderings.structure.GlideRingPiece(centre, centre, 0, style, true, heavySeed, List.of()).buildNow(level);
				});
				Vec3 c = Vec3.atCenterOf(centre);
				shot(context, sp, server, c.add(-7, -1, -9), c, "structures-glide-ring-overgrown-" + biome);
			}
			// More overgrowth: other biomes heavy, plains light, a tilted and a diagonal ring heavy, and one from below.
			long light = 0;
			while (io.github.bubba8587.bubbas_wanderings.structure.GlideRingDressing.intensity(light) != 1) {
				light++;
			}
			long lightSeed = light;
			String[][] more = {{"meadow", "0", "h"}, {"mushroom_fields", "0", "h"}, {"ocean", "0", "h"}, {"savanna", "0", "h"}, {"grove", "0", "h"},
					{"frozen_ocean", "0", "h"}, {"plains", "0", "l"}, {"lush_tilted", "t", "h"}, {"cherry_diagonal", "d", "h"}};
			for (int i = 0; i < more.length; i++) {
				BlockPos centre = base.offset(-60 - 30 * i, 12, 190);
				String name = more[i][0];
				String biome = name.equals("lush_tilted") ? "plains" : name.equals("cherry_diagonal") ? "cherry_grove" : name;
				int facing = more[i][1].equals("t") ? io.github.bubba8587.bubbas_wanderings.structure.GlideCourse.tilted(0, false) : more[i][1].equals("d") ? 1 : 0;
				long ringSeed = more[i][2].equals("h") ? heavySeed : lightSeed;
				server.runCommand(String.format(Locale.ROOT, "fillbiome %d %d %d %d %d %d minecraft:%s", centre.getX() - 8, centre.getY() - 10, centre.getZ() - 8,
						centre.getX() + 8, centre.getY() + 8, centre.getZ() + 8, biome));
				server.runOnServer(s -> {
					ServerLevel level = s.overworld();
					int style = io.github.bubba8587.bubbas_wanderings.structure.ModStructures.stone(level.getBiome(centre));
					new io.github.bubba8587.bubbas_wanderings.structure.GlideRingPiece(centre, centre, facing, style, true, ringSeed, List.of()).buildNow(level);
				});
				Vec3 c = Vec3.atCenterOf(centre);
				String label = "structures-glide-ring-overgrown-" + name + (more[i][2].equals("l") ? "-light" : "");
				shot(context, sp, server, c.add(-7, 1, -9), c, label);
				if (name.equals("lush_tilted") || name.equals("meadow")) {
					shot(context, sp, server, c.add(-5, -9, -6), c, label + "-below");
				}
			}
			// Mountainsides: a steep slope (the ring cuts a ramp behind it) and terraces (the ring slides forward onto a shelf).
			for (int scene = 0; scene < 2; scene++) {
				BlockPos foot = base.offset(-60 - 50 * scene, 0, 250);
				BlockPos[] placed = new BlockPos[1];
				boolean terraced = scene == 1;
				server.runOnServer(s -> {
					ServerLevel level = s.overworld();
					for (int x = -8; x <= 8; x++) {
						for (int dz = -20; dz <= 10; dz++) {
							int top = dz >= 0 ? 0 : terraced ? 5 * ((-dz + 5) / 6) : 2 * -dz;
							for (int y = -4; y <= top; y++) {
								level.setBlockAndUpdate(foot.offset(x, y, dz), (y == top ? Blocks.GRASS_BLOCK : Blocks.STONE).defaultBlockState());
							}
						}
					}
					io.github.bubba8587.bubbas_wanderings.structure.Plans.Terrain t = new io.github.bubba8587.bubbas_wanderings.structure.Plans.Terrain() {
						@Override
						public int surface(int x, int z) {
							return level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, x, z);
						}

						@Override
						public int floor(int x, int z) {
							return surface(x, z);
						}

						@Override
						public boolean open(int x, int y, int z) {
							return true;
						}
					};
					// first spot: on the slope 9 blocks back, just in front of a riser on the terraces
					BlockPos first = foot.offset(0, 0, -9);
					first = first.atY(t.surface(first.getX(), first.getZ()) + 3);
					BlockPos at = terraced ? io.github.bubba8587.bubbas_wanderings.structure.GlideCourse.slide(t, first, 0, 1, (x, y, z) -> true) : first;
					if (terraced) {
						level.setBlockAndUpdate(first.below(3), Blocks.WOOL.pick(net.minecraft.world.item.DyeColor.RED).defaultBlockState());
					}
					new io.github.bubba8587.bubbas_wanderings.structure.GlideRingPiece(at, at, 0, 0, false, 31L, List.of()).buildNow(level);
					placed[0] = at;
					System.out.println("[structures] mountain " + (terraced ? "terraces" : "steep") + ": first spot " + first.subtract(foot).toShortString()
							+ ", ring at " + at.subtract(foot).toShortString());
				});
				Vec3 c = Vec3.atCenterOf(placed[0]);
				String name = "structures-glide-launch-" + (terraced ? "terraces" : "steep");
				shot(context, sp, server, c.add(13, 6, 13), c, name + "-front");
				shot(context, sp, server, c.add(9, 9, -2), c, name + "-side");
			}
		}
	}

	/** A grass (or stone) island of this half-size and depth under {@code c}, its top at c's height. */
	private static void island(ServerLevel level, BlockPos c, int r, int depth, boolean stone) {
		BlockPos.betweenClosed(c.offset(-r, -depth, -r), c.offset(r, -1, r))
				.forEach(p -> level.setBlockAndUpdate(p, (stone ? Blocks.STONE : Blocks.DIRT).defaultBlockState()));
		BlockPos.betweenClosed(c.offset(-r, 0, -r), c.offset(r, 0, r))
				.forEach(p -> level.setBlockAndUpdate(p, (stone ? Blocks.STONE : Blocks.GRASS_BLOCK).defaultBlockState()));
	}

	/** A spectator's shot from {@code eye} looking at {@code at}. */
	private static void shot(ClientGameTestContext context, TestSingleplayerContext sp, TestServerContext server, Vec3 eye, Vec3 at, String name) {
		float[] r = rotation(eye, at);
		server.runCommand(String.format(Locale.ROOT, "tp @p %.2f %.2f %.2f %.1f %.1f", eye.x, eye.y - 1.62, eye.z, r[0], r[1]));
		context.waitTicks(20);
		sp.getConnection().waitForChunksRender();
		context.takeScreenshot(name);
	}

	/**
	 * The Spyglass view from behind the opening at the pumpkin: the player stands on the line, scopes for two seconds, the paid
	 * Wanderite floating in the opening is cleared, and the shot is taken; the site should be solved by then (printed).
	 */
	private static void spyglass(ClientGameTestContext context, TestSingleplayerContext sp, TestServerContext server, BlockPos opening, BlockPos pumpkin,
			String name) {
		Vec3 o = Vec3.atCenterOf(opening);
		Vec3 p = Vec3.atCenterOf(pumpkin);
		Vec3 eye = o.add(o.subtract(p).normalize().scale(2.5));
		float[] r = rotation(eye, p);
		server.runCommand("gamemode creative @p");
		server.runOnServer(s -> {
			var player = s.getPlayerList().getPlayers().getFirst();
			player.getAbilities().flying = true;
			player.onUpdateAbilities();
			player.getInventory().setItem(0, new ItemStack(Items.SPYGLASS));
			player.getInventory().setSelectedSlot(0);
		});
		server.runCommand(String.format(Locale.ROOT, "tp @p %.3f %.3f %.3f %.2f %.2f", eye.x, eye.y - 1.62, eye.z, r[0], r[1]));
		context.waitTicks(10);
		sp.getConnection().waitForChunksRender();
		int distance = context.computeOnClient(mc -> {
			int was = mc.options.renderDistance().get();
			mc.options.fov().set(70);
			mc.options.renderDistance().set(SPYGLASS_RENDER_CHUNKS);
			mc.options.broadcastOptions();
			return was;
		});
		System.out.println("[structures] render distance was " + distance + ", " + SPYGLASS_RENDER_CHUNKS + " for the Spyglass shot");
		context.waitTicks(40);
		try {
			context.waitFor(mc -> mc.levelRenderer.isSectionCompiledAndVisible(pumpkin, 0L), 1200);
		} catch (AssertionError e) {
			System.out.println("[structures] " + name + ": the pumpkin's section never rendered");
		}
		context.takeScreenshot(name + "-plain");
		context.getInput().holdKey(o2 -> o2.keyUse);
		context.waitTicks(50);
		server.runCommand("kill @e[type=item]");
		context.runOnClient(mc -> mc.particleEngine.clearParticles());
		context.waitTicks(3);
		context.takeScreenshot(name);
		context.getInput().releaseKey(o2 -> o2.keyUse);
		context.runOnClient(mc -> {
			mc.options.fov().set(90);
			mc.options.renderDistance().set(distance);
			mc.options.broadcastOptions();
		});
		boolean solved = server.computeOnServer(s -> s.overworld().getChunkAt(opening).getAttachedOrElse(ModAttachments.SITES, List.<Site>of())
				.stream().anyMatch(site -> site.kind() == Site.Kind.LOOK_THROUGH && site.solved()));
		System.out.println("[structures] " + name + ": look-through solved by the Spyglass: " + solved);
		String line = server.computeOnServer(s -> {
			ServerLevel level = s.overworld();
			var player = s.getPlayerList().getPlayers().getFirst();
			Vec3 from = player.getEyePosition();
			BlockHitResult hit = level.clip(new ClipContext(from, p, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
			StringBuilder b = new StringBuilder(String.format(Locale.ROOT, "eye %.1f %.1f %.1f, pumpkin chunk loaded %s, ", from.x, from.y, from.z,
					level.getChunkSource().getChunkNow(pumpkin.getX() >> 4, pumpkin.getZ() >> 4) != null));
			if (hit.getType() == HitResult.Type.MISS) {
				b.append("clear line");
			} else {
				b.append("line hits ").append(level.getBlockState(hit.getBlockPos()).getBlock().getName().getString()).append(" at ")
						.append(hit.getBlockPos().toShortString()).append(String.format(Locale.ROOT, ", %.0f blocks out", from.distanceTo(hit.getLocation())));
			}
			return b.toString();
		});
		System.out.println("[structures] " + name + ": " + line);
		server.runCommand("gamemode spectator @p");
	}

	private static float[] rotation(Vec3 eye, Vec3 at) {
		Vec3 d = at.subtract(eye);
		float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
		float pitch = (float) Math.toDegrees(Math.atan2(-d.y, Math.sqrt(d.x * d.x + d.z * d.z)));
		return new float[] {yaw, pitch};
	}

	// --- natural ---------------------------------------------------------------------------------------

	private static void natural(ClientGameTestContext context) {
		try (TestSingleplayerContext sp = context.worldBuilder()
				.adjustSettings(s -> {
					s.setWorldType(new WorldCreationUiState.WorldTypeEntry(
							s.getSettings().worldgenLoadContext().lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.NORMAL)));
					s.setSeed("20261207");
					s.setGenerateStructures(true);
					s.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE);
				})
				.create()) {
			sp.getConnection().waitForChunksRender();
			TestServerContext server = sp.getServer();
			setup(server);
			server.runOnServer(s -> survey(s.overworld()));
			for (ResourceKey<Structure> key : List.of(ModStructures.WISHING_WELL_KEY, ModStructures.FLAGPOLE_KEY, ModStructures.LOOK_THROUGH_KEY)) {
				List<Site> sites = server.computeOnServer(s -> locate(s.overworld(), key));
				for (Site site : sites) {
					String kind = site.kind().getSerializedName().replace('_', '-');
					if (site.kind() == Site.Kind.LOOK_THROUGH) {
						Vec3 o = Vec3.atCenterOf(site.pos());
						Vec3 p = Vec3.atCenterOf(site.ref());
						Vec3 away = o.subtract(p).normalize();
						Vec3 side = new Vec3(-away.z, 0, away.x);
						shot(context, sp, server, o.add(away.scale(6)).add(side.scale(4)).add(0, 1.5, 0), o, "structuresnatural-" + kind + "-arch");
						shot(context, sp, server, o.add(away.scale(8)).add(0, 1.5, 0), p, "structuresnatural-" + kind + "-behind");
						shot(context, sp, server, p.add(-away.x * -6 + 3, 3, -away.z * -6 + 3), p, "structuresnatural-" + kind + "-pumpkin");
						spyglass(context, sp, server, site.pos(), site.ref(), "structuresnatural-" + kind + "-spyglass");
					} else {
						Vec3 at = Vec3.atCenterOf(site.pos());
						Vec3 eye = server.computeOnServer(s -> viewpoint(s.overworld(), at));
						shot(context, sp, server, eye, at.add(0, -0.5, 0), "structuresnatural-" + kind);
					}
				}
			}
			for (int mode = 0; mode < 3; mode++) {
				boolean course = mode > 0;
				boolean diagonal = mode == 2;
				List<Site> rings = server.computeOnServer(s -> locateGlide(s.overworld(), course, diagonal));
				if (rings.isEmpty()) {
					continue;
				}
				String name = "structuresnatural-glide-" + (diagonal ? "vertical-course" : course ? "course" : "arch");
				Site first = rings.getFirst();
				Vec3 axis = course ? io.github.bubba8587.bubbas_wanderings.structure.GlideCourse.dir(
						io.github.bubba8587.bubbas_wanderings.structure.GlideCourse.axis(first.fallen(), 0)) : Vec3.atLowerCornerOf(first.face().getUnitVec3i());
				Vec3 side = new Vec3(-axis.z, 0, axis.x);
				Vec3 c = Vec3.atCenterOf(first.ref());
				if (!course) {
					shot(context, sp, server, c.add(axis.scale(14)).add(0, 2, 0), c, name + "-from-the-air");
					shot(context, sp, server, c.add(side.scale(16)).add(0, 4, 0), c, name + "-side");
					continue;
				}
				int distance = context.computeOnClient(mc -> {
					int was = mc.options.renderDistance().get();
					mc.options.renderDistance().set(COURSE_RENDER_CHUNKS);
					mc.options.broadcastOptions();
					return was;
				});
				Vec3 last = Vec3.atCenterOf(rings.getLast().ref());
				Vec3 mid = c.add(last).scale(0.5);
				double span = c.distanceTo(last);
				courseShot(context, server, rings, c.add(axis.scale(14)).add(0, 2, 0), c, name + "-launch");
				courseShot(context, server, rings, c.add(0, 1, 0), Vec3.atCenterOf(rings.get(1).ref()), name + "-pilot");
				Vec3 eye = server.computeOnServer(sv -> overview(sv.overworld(), rings));
				courseShot(context, server, rings, eye, mid, name + "-overview");
				courseShot(context, server, rings, mid.add(0.01, span * 0.6, 0), mid, name + "-top-down");
				for (int i = 1; i < rings.size(); i++) {
					if (io.github.bubba8587.bubbas_wanderings.structure.GlideCourse.axis(first.fallen(), i) == io.github.bubba8587.bubbas_wanderings.structure.GlideCourse.VERTICAL) {
						Vec3 ring = Vec3.atCenterOf(rings.get(i).ref());
						courseShot(context, server, rings, ring.add(side.scale(22)).add(0, -4, 0), ring, name + "-vertical-ring");
						break;
					}
				}
				for (int i = 1; i < rings.size(); i++) {
					int o = io.github.bubba8587.bubbas_wanderings.structure.GlideCourse.axis(first.fallen(), i);
					if (o < io.github.bubba8587.bubbas_wanderings.structure.GlideCourse.VERTICAL && o % 2 == 1) {
						Vec3 ring = Vec3.atCenterOf(rings.get(i).ref());
						Vec3 n = io.github.bubba8587.bubbas_wanderings.structure.GlideCourse.dir(o);
						Vec3 across = new Vec3(-n.z, 0, n.x);
						courseShot(context, server, rings, ring.subtract(n.scale(10)).add(across.scale(5)).add(0, 2, 0), ring, name + "-diagonal-ring");
						break;
					}
				}
				context.runOnClient(mc -> {
					mc.options.renderDistance().set(distance);
					mc.options.broadcastOptions();
				});
			}
		}
	}

	/** The nearest generated structure of this kind to spawn, built, and the sites it recorded. */
	private static List<Site> locate(ServerLevel level, ResourceKey<Structure> key) {
		var holder = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getOrThrow(key);
		var found = level.getChunkSource().getGenerator().findNearestMapStructure(level, HolderSet.direct(holder), BlockPos.ZERO, 100, false);
		if (found == null) {
			System.out.println("[structures] no " + key.identifier() + " within 100 regions of spawn");
			return List.of();
		}
		BlockPos at = found.getFirst();
		int reach = key == ModStructures.FLAGPOLE_KEY ? 2 : key == ModStructures.LOOK_THROUGH_KEY ? 7 : 1;
		List<Site> sites = new ArrayList<>();
		for (int dx = -reach; dx <= reach; dx++) {
			for (int dz = -reach; dz <= reach; dz++) {
				level.getChunk((at.getX() >> 4) + dx, (at.getZ() >> 4) + dz);
			}
		}
		for (int dx = -reach; dx <= reach; dx++) {
			for (int dz = -reach; dz <= reach; dz++) {
				for (Site s : level.getChunk((at.getX() >> 4) + dx, (at.getZ() >> 4) + dz).getAttachedOrElse(ModAttachments.SITES, List.<Site>of())) {
					if (s.kind() == Site.Kind.WISHING_WELL || s.kind() == Site.Kind.FLAGPOLE || s.kind() == Site.Kind.LOOK_THROUGH) {
						sites.add(s);
					}
				}
			}
		}
		for (Site s : sites) {
			String extra = s.kind() == Site.Kind.LOOK_THROUGH ? String.format(Locale.ROOT, " pumpkin %s (%s), %.0f blocks, biome %s", s.ref().toShortString(),
					level.getBlockState(s.ref().below()).getBlock().getName().getString(), Math.sqrt(s.pos().distSqr(s.ref())),
					level.getBiome(s.pos()).getRegisteredName()) : " biome " + level.getBiome(s.pos()).getRegisteredName();
			System.out.println("[structures] " + key.identifier().getPath() + " located at " + at.toShortString() + ": " + s.kind() + " at "
					+ s.pos().toShortString() + extra);
		}
		return sites;
	}

	/**
	 * The nearest glide arch to spawn that is a single ring, or an aerial course: placement and start checked without
	 * building, then its chunks built and its ring sites returned in course order.
	 */
	private static List<Site> locateGlide(ServerLevel level, boolean course, boolean diagonal) {
		var generator = level.getChunkSource().getGenerator();
		var state = level.getChunkSource().getGeneratorState();
		var randomState = level.getChunkSource().randomState();
		var set = level.registryAccess().lookupOrThrow(Registries.STRUCTURE_SET)
				.getValueOrThrow(ResourceKey.create(Registries.STRUCTURE_SET, io.github.bubba8587.bubbas_wanderings.BubbasWanderings.id("glide_arches")));
		var spread = (RandomSpreadStructurePlacement) set.placement();
		var holder = set.structures().getFirst().structure();
		for (int ring = 0; ring <= 40; ring++) {
			for (int rx = -ring; rx <= ring; rx++) {
				for (int rz = -ring; rz <= ring; rz++) {
					if (Math.max(Math.abs(rx), Math.abs(rz)) != ring) {
						continue;
					}
					ChunkPos c = spread.getPotentialStructureChunk(state.getLevelSeed(), rx * spread.spacing(), rz * spread.spacing());
					if (!spread.isStructureChunk(state, c.x(), c.z())) {
						continue;
					}
					var start = holder.value().generate(holder, level.dimension(), level.registryAccess(), generator, generator.getBiomeSource(),
							randomState.createClimateSampler(net.minecraft.world.level.levelgen.densityfunction.SamplerContext.EMPTY_UNCACHED), randomState,
							level.getStructureTemplateManager(), state.getLevelSeed(), c, level, b -> holder.value().biomes().contains(b));
					if (start == null || (start.getPieces().size() > 1) != course) {
						continue;
					}
					BoundingBox box = start.getBoundingBox();
					for (int cx = (box.minX() >> 4) - 1; cx <= (box.maxX() >> 4) + 1; cx++) {
						for (int cz = (box.minZ() >> 4) - 1; cz <= (box.maxZ() >> 4) + 1; cz++) {
							level.getChunk(cx, cz);
						}
					}
					List<Site> rings = new ArrayList<>();
					for (int cx = (box.minX() >> 4) - 1; cx <= (box.maxX() >> 4) + 1; cx++) {
						for (int cz = (box.minZ() >> 4) - 1; cz <= (box.maxZ() >> 4) + 1; cz++) {
							for (Site s : level.getChunk(cx, cz).getAttachedOrElse(ModAttachments.SITES, List.<Site>of())) {
								if (s.kind() == Site.Kind.GLIDE_ARCH && box.isInside(s.ref())) {
									rings.add(s);
								}
							}
						}
					}
					if (rings.isEmpty()) {
						continue;
					}
					List<BlockPos> order = rings.getFirst().fallen();
					if (diagonal && java.util.stream.IntStream.range(0, order.size())
							.noneMatch(k -> io.github.bubba8587.bubbas_wanderings.structure.GlideCourse.axis(order, k) == io.github.bubba8587.bubbas_wanderings.structure.GlideCourse.VERTICAL)) {
						continue;
					}
					rings.sort(java.util.Comparator.comparingInt(s -> order.indexOf(s.ref())));
					StringBuilder facings = new StringBuilder();
					for (int k = 0; k < order.size(); k++) {
						facings.append(' ').append(order.isEmpty() ? "" : io.github.bubba8587.bubbas_wanderings.structure.GlideCourse.axis(order, k));
					}
					System.out.println("[structures] glide_arch " + (course ? "course of " + rings.size() + " rings" : "single ring") + " at "
							+ rings.getFirst().ref().toShortString() + ", biome " + level.getBiome(rings.getFirst().ref()).getRegisteredName()
							+ (course ? ", rings " + rings.stream().map(r -> r.ref().toShortString()).toList() + ", facing octants" + facings : ""));
					return rings;
				}
			}
		}
		System.out.println("[structures] no glide_arch " + (course ? "course" : "single ring") + " within 40 regions of spawn");
		return List.of();
	}

	/** A course shot: waits until every ring's section has rendered (not the chunk square, which a far render distance never fills). */
	private static void courseShot(ClientGameTestContext context, TestServerContext server, List<Site> rings, Vec3 eye, Vec3 at, String name) {
		float[] r = rotation(eye, at);
		server.runCommand(String.format(Locale.ROOT, "tp @p %.2f %.2f %.2f %.1f %.1f", eye.x, eye.y - 1.62, eye.z, r[0], r[1]));
		context.waitTicks(40);
		try {
			context.waitFor(mc -> rings.stream().allMatch(s -> mc.levelRenderer.isSectionCompiledAndVisible(s.ref(), 0L)), 300);
		} catch (AssertionError e) {
			System.out.println("[structures] " + name + ": not every ring rendered");
		}
		context.waitTicks(20);
		context.takeScreenshot(name);
	}

	/** A spot that sees a course's first, middle and last rings: high behind its launch, else off to the side and above. */
	private static Vec3 overview(ServerLevel level, List<Site> rings) {
		Vec3 first = Vec3.atCenterOf(rings.getFirst().ref());
		Vec3 last = Vec3.atCenterOf(rings.getLast().ref());
		Vec3 mid = first.add(last).scale(0.5);
		Vec3 along = last.subtract(first);
		double span = along.length();
		Vec3 side = new Vec3(-along.z, 0, along.x).normalize();
		List<Vec3> look = List.of(first, mid, last);
		Vec3 ahead = along.multiply(1, 0, 1).normalize();
		for (double up = 16; up <= 64; up += 8) {
			Vec3 eye = first.subtract(ahead.scale(24)).add(0, up, 0);
			boolean clear = level.getBlockState(BlockPos.containing(eye)).isAir();
			for (Vec3 at : look) {
				clear &= level.clip(new ClipContext(eye, at, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()))
						.getBlockPos().distToCenterSqr(at) <= 25;
			}
			if (clear) {
				return eye;
			}
		}
		for (double up : new double[] {0.25, 0.45, 0.7}) {
			for (double out : new double[] {0.7, 1.0, 1.3}) {
				for (int sign : new int[] {1, -1}) {
					Vec3 eye = mid.add(side.scale(span * out * sign)).add(0, span * up, 0);
					boolean clear = level.getBlockState(BlockPos.containing(eye)).isAir();
					for (Vec3 at : look) {
						clear &= level.clip(new ClipContext(eye, at, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()))
								.getBlockPos().distToCenterSqr(at) <= 25;
					}
					if (clear) {
						return eye;
					}
				}
			}
		}
		return mid.add(0, span * 0.8, 0);
	}

	/** A player's-eye spot a few blocks out and up that sees this point. */
	private static Vec3 viewpoint(ServerLevel level, Vec3 target) {
		for (int dist = 7; dist >= 3; dist--) {
			for (int i = 0; i < 8; i++) {
				double angle = i * Math.PI / 4;
				for (double up = 3.5; up >= 0.5; up -= 1) {
					Vec3 eye = target.add(-Math.sin(angle) * dist, up, Math.cos(angle) * dist);
					BlockPos at = BlockPos.containing(eye);
					if (!level.getBlockState(at).isAir() || !level.getBlockState(at.below()).isAir()) {
						continue;
					}
					BlockHitResult hit = level.clip(new ClipContext(eye, target, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
					if (hit.getType() == HitResult.Type.MISS || hit.getBlockPos().distToCenterSqr(target) <= 2) {
						return eye;
					}
				}
			}
		}
		return target.add(0, 6, -6);
	}

	/**
	 * How often each structure generates in a square around spawn (the real biome and terrain checks, as worldgen runs
	 * them), and the terrain's heights next to the flagpole's minimum.
	 */
	/** Grounded glide rings the survey picked to show: the farthest slid and one that needed a ramp. */
	private static final List<io.github.bubba8587.bubbas_wanderings.structure.GlideRingPiece> LAUNCH_EXAMPLES = new java.util.ArrayList<>();

	private static void survey(ServerLevel level) {
		LAUNCH_EXAMPLES.clear();
		int[] launch = new int[5]; // grounded rings, clear where found, slid, slid total, still a ramp
		io.github.bubba8587.bubbas_wanderings.structure.GlideRingPiece[] farthest = new io.github.bubba8587.bubbas_wanderings.structure.GlideRingPiece[1];
		io.github.bubba8587.bubbas_wanderings.structure.GlideRingPiece[] ramped = new io.github.bubba8587.bubbas_wanderings.structure.GlideRingPiece[1];
		var generator = level.getChunkSource().getGenerator();
		var state = level.getChunkSource().getGeneratorState();
		var randomState = level.getChunkSource().randomState();
		var sets = level.registryAccess().lookupOrThrow(Registries.STRUCTURE_SET);
		long chunks = (2L * SURVEY_CHUNKS + 1) * (2L * SURVEY_CHUNKS + 1);
		List<SpacingChecks.Built> everyBuilt = new java.util.ArrayList<>();
		int common = Integer.MAX_VALUE;
		for (String name : List.of("wishing_wells", "flagpoles", "look_throughs", "glide_arches")) {
			var set = sets.getValueOrThrow(ResourceKey.create(Registries.STRUCTURE_SET, io.github.bubba8587.bubbas_wanderings.BubbasWanderings.id(name)));
			var spread = (RandomSpreadStructurePlacement) set.placement();
			var holder = set.structures().getFirst().structure();
			int attempts = 0;
			int built = 0;
			int extra = 0;
			java.util.Map<String, int[]> byBiome = new java.util.TreeMap<>();
			int regions = Math.max(SURVEY_CHUNKS / spread.spacing(), SURVEY_MIN_REGIONS);
			common = Math.min(common, regions * spread.spacing());
			int high = 0;
			int highCourses = 0;
			for (int rx = -regions; rx <= regions; rx++) {
				for (int rz = -regions; rz <= regions; rz++) {
					ChunkPos c = spread.getPotentialStructureChunk(state.getLevelSeed(), rx * spread.spacing(), rz * spread.spacing());
					attempts++;
					if (!spread.isStructureChunk(state, c.x(), c.z())) {
						continue;
					}
					String biome = level.getUncachedBiome(c.getMiddleBlockX(), 64, c.getMiddleBlockZ()).unwrapKey().orElseThrow().identifier().getPath();
					int[] tally = byBiome.computeIfAbsent(biome, b -> new int[2]);
					tally[0]++;
					var start = holder.value().generate(holder, level.dimension(), level.registryAccess(), generator, generator.getBiomeSource(),
							randomState.createClimateSampler(net.minecraft.world.level.levelgen.densityfunction.SamplerContext.EMPTY_UNCACHED), randomState, level.getStructureTemplateManager(), state.getLevelSeed(), c, level, b -> holder.value().biomes().contains(b));
					boolean glide = holder.value() instanceof io.github.bubba8587.bubbas_wanderings.structure.GlideArchStructure;
					boolean onHigh = glide && generator.getFirstFreeHeight(c.getMiddleBlockX(), c.getMiddleBlockZ(), net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE_WG,
							level, randomState) >= io.github.bubba8587.bubbas_wanderings.WanderingsTuning.GLIDE_COURSE_LAUNCH_MIN_Y;
					high += onHigh ? 1 : 0;
					if (start != null && glide && start.getPieces().getFirst() instanceof io.github.bubba8587.bubbas_wanderings.structure.GlideRingPiece ring) {
						launch[0]++;
						if (ring.ramp()) {
							launch[4]++;
							if (ramped[0] == null) {
								ramped[0] = ring;
							}
						} else if (ring.slid() > 0) {
							launch[2]++;
							launch[3] += ring.slid();
							if (farthest[0] == null || ring.slid() > farthest[0].slid()) {
								farthest[0] = ring;
							}
						} else {
							launch[1]++;
						}
					}
					if (start != null) {
						built++;
						tally[1]++;
						everyBuilt.add(new SpacingChecks.Built(name, c.getWorldPosition(),
								start.getPieces().stream().map(net.minecraft.world.level.levelgen.structure.StructurePiece::getBoundingBox).toList()));
						if (start.getPieces().size() > 1 && (holder.value() instanceof io.github.bubba8587.bubbas_wanderings.structure.FlagpoleStructure || glide)) {
							extra++;
							highCourses += onHigh ? 1 : 0;
						}
					}
				}
			}
			double area = Math.pow(attempts * (double) spread.spacing() * spread.spacing(), 1);
			System.out.println(String.format(Locale.ROOT, "[structures] %s: %d of %d attempts built (%.0f%%), 1 in %.0f chunks%s", name, built, attempts,
					100.0 * built / attempts, built == 0 ? Double.POSITIVE_INFINITY : area / built,
					extra > 0 ? ", " + extra + (name.equals("glide_arches") ? " of them aerial courses (1 in " + Math.round(area / extra) + " chunks)" : " with a look-through from the peak") : ""));
			if (name.equals("glide_arches")) {
				System.out.println(String.format(Locale.ROOT, "[structures]   glide ring footings: %d grounded rings; %d had room behind where found, %d slid forward to it (%.1f blocks on average), %d still cut a ramp",
						launch[0], launch[1], launch[2], launch[2] == 0 ? 0.0 : launch[3] / (double) launch[2], launch[4]));
				if (farthest[0] != null) {
					LAUNCH_EXAMPLES.add(farthest[0]);
				}
				if (ramped[0] != null) {
					LAUNCH_EXAMPLES.add(ramped[0]);
				}
				System.out.println(String.format(Locale.ROOT, "[structures]   glide_arches tries whose chunk is at y%d+: %d of %d, %d of them aerial courses",
						io.github.bubba8587.bubbas_wanderings.WanderingsTuning.GLIDE_COURSE_LAUNCH_MIN_Y, high, attempts, highCourses));
			}
			byBiome.forEach((b, t) -> {
				if (t[0] >= 8 && t[1] > 0) {
					System.out.println(String.format(Locale.ROOT, "[structures]   %s in %s: %d of %d tries built (%.0f%%), there 1 in %.0f chunks", name, b, t[1], t[0],
							100.0 * t[1] / t[0], spread.spacing() * (double) spread.spacing() * t[0] / t[1]));
				}
			});
		}
		int edge = common * 16;
		SpacingChecks.structures(everyBuilt.stream().filter(b -> Math.abs(b.start().getX()) <= edge && Math.abs(b.start().getZ()) <= edge).toList());
		int[] heights = new int[(2 * SURVEY_CHUNKS + 1) * (2 * SURVEY_CHUNKS + 1)];
		int i = 0;
		for (int cx = -SURVEY_CHUNKS; cx <= SURVEY_CHUNKS; cx++) {
			for (int cz = -SURVEY_CHUNKS; cz <= SURVEY_CHUNKS; cz++) {
				heights[i++] = generator.getFirstFreeHeight(cx * 16 + 8, cz * 16 + 8, Heightmap.Types.WORLD_SURFACE_WG, level, randomState) - 1;
			}
		}
		Arrays.sort(heights);
		long high = Arrays.stream(heights).filter(h -> h >= WanderingsTuning.FLAGPOLE_MIN_Y).count();
		System.out.println(String.format(Locale.ROOT, "[structures] ground height over %d chunks: 10%% %d, median %d, 90%% %d, 99%% %d, max %d; at y %d or more: %.1f%%",
				chunks, heights[heights.length / 10], heights[heights.length / 2], heights[heights.length * 9 / 10], heights[heights.length * 99 / 100],
				heights[heights.length - 1], WanderingsTuning.FLAGPOLE_MIN_Y, 100.0 * high / heights.length));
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
