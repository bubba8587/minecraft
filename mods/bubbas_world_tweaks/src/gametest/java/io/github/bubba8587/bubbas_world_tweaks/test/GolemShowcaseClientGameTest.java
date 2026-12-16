// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.test;

import java.util.List;
import java.util.function.Predicate;

import com.mojang.datafixers.util.Pair;

import io.github.bubba8587.bubbas_world_tweaks.golem.AmethystGolem;
import io.github.bubba8587.bubbas_world_tweaks.golem.AmethystGolems;
import io.github.bubba8587.bubbas_world_tweaks.golem.GolemSong;
import io.github.bubba8587.bubbas_world_tweaks.golem.scuttler.ScuttlerGolem;
import io.github.bubba8587.bubbas_world_tweaks.golem.scuttler.ScuttlerGolems;
import io.github.bubba8587.bubbas_world_tweaks.golem.scuttler.ScuttlerTransit;
import io.github.bubba8587.bubbas_world_tweaks.golem.stoker.StokerGolem;
import io.github.bubba8587.bubbas_world_tweaks.golem.stoker.StokerGolems;
import io.github.bubba8587.bubbas_world_tweaks.golem.stoker.StokerWork;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;

/**
 * Showcase screenshots of the three golems at their stations in a generated cherry grove, 1920x1080
 * (client test part "showcase", only when named: -PclientTests=showcase, or showcase-amethyst / -stoker / -scuttler / -group).
 */
@SuppressWarnings("UnstableApiUsage")
public class GolemShowcaseClientGameTest implements FabricClientGameTest {
	private static final String SEED = "scuttler";
	private static final int NOTE_SPACING = 16;
	private static final int MID_TICKS = 8;
	private static final List<int[]> USED = new java.util.ArrayList<>();
	private static TestServerContext SERVER;
	private static final String[] SCENES = {"amethyst", "stoker", "scuttler", "group"};

	@Override
	public void runTest(ClientGameTestContext context) {
		if (!ClientTests.named("showcase")) {
			return;
		}
		try (TestSingleplayerContext sp = context.worldBuilder()
				.setUseConsistentSettings(false)
				.adjustSettings(s -> {
					s.setSeed(SEED);
					s.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE);
				})
				.create()) {
			TestServerContext server = sp.getServer();
			server.runCommand("gamerule send_command_feedback false");
			server.runCommand("gamerule spawn_mobs false");
			server.runCommand("gamerule advance_time false");
			server.runCommand("gamerule advance_weather false");
			server.runCommand("time set 500");
			server.runCommand("weather clear");
			server.runCommand("gamemode spectator @p");
			options(context);
			BubbasWorldTweaksClientGameTest.hud(context, false);

			// The cherry grove nearest spawn
			BlockPos spawn = context.computeOnClient(mc -> mc.player.blockPosition());
			BlockPos grove = server.computeOnServer(s -> {
				Pair<BlockPos, Holder<Biome>> p = s.overworld().findClosestBiome3d(h -> h.is(Biomes.CHERRY_GROVE), spawn.atY(80), 3000, 32, 64);
				return p == null ? null : p.getFirst();
			});
			if (grove == null) {
				throw new AssertionError("no cherry grove near spawn for seed " + SEED);
			}
			int cx = grove.getX();
			int cz = grove.getZ();
			int cy = server.computeOnServer(s -> surface(s.overworld(), cx, cz));
			System.out.println("[showcase] seed " + SEED + " cherry grove " + cx + " " + cy + " " + cz);
			server.runCommand("tp @p %d %d %d".formatted(cx, cy + 6, cz - 8));
			context.waitTicks(300);
			try {
				sp.getConnection().waitForChunksRender(false, 200);
			} catch (AssertionError notYet) {
				System.out.println("[showcase] chunks still rendering");
			}

			SERVER = server;
			USED.clear();
			if (scene("amethyst")) {
				BlockPos a = openSpot(server, cx, cz, 7, 5);
				amethyst(context, server, a.getX() + 3, a.getZ() + 1);
			}
			if (scene("stoker")) {
				BlockPos a = openSpot(server, cx, cz, 9, 6);
				stoker(context, server, a.getX() + 4, a.getZ() + 2);
			}
			if (scene("scuttler")) {
				BlockPos a = openSpot(server, cx, cz, 7, 5);
				BlockPos b = openSpot(server, a.getX(), a.getZ() + 10, 7, 5);
				scuttler(context, server, a.getX() + 2, a.getZ() + 2, b.getX() + 2, b.getZ() + 1);
			}
			if (scene("group")) {
				BlockPos a = openSpot(server, cx, cz, 7, 3);
				group(context, server, a.getX() + 3, a.getZ() + 7);
			}
			server.runOnServer(s -> s.tickRateManager().setFrozen(false));
			BubbasWorldTweaksClientGameTest.setPack(context, false);
			BubbasWorldTweaksClientGameTest.hud(context, true);
		} finally {
			context.restoreDefaultGameOptions();
		}
	}

	/** A scene runs when named, or when no scene is named. */
	private static boolean scene(String name) {
		boolean any = false;
		for (String s : SCENES) {
			any |= ClientTests.named("showcase-" + s);
		}
		return !any || ClientTests.named("showcase-" + name);
	}

	private static void options(ClientGameTestContext context) {
		context.runOnClient(mc -> {
			mc.options.renderDistance().set(12);
			mc.options.simulationDistance().set(8);
			mc.options.fov().set(65);
			mc.options.cloudStatus().set(CloudStatus.FANCY);
			mc.options.bobView().set(false);
			mc.options.broadcastOptions();
		});
	}

	// Amethyst Golem: a two-golem choir on jukeboxes beside a little note block keyboard

	private static void amethyst(ClientGameTestContext context, TestServerContext server, int x, int z) {
		int y = server.computeOnServer(s -> surface(s.overworld(), x, z));
		pad(server, x - 3, z - 1, x + 3, z + 3, y);
		server.runCommand("setblock %d %d %d minecraft:jukebox".formatted(x, y, z + 1));
		server.runCommand("setblock %d %d %d minecraft:jukebox".formatted(x + 1, y, z + 1));
		for (int i = 0; i < 3; i++) {
			server.runCommand("setblock %d %d %d minecraft:note_block[note=%d]".formatted(x - 3 + i, y, z + 2, 4 + i * 5));
			server.runCommand("setblock %d %d %d minecraft:cherry_button[face=wall,facing=north]".formatted(x - 3 + i, y, z + 1));
		}
		server.runCommand("setblock %d %d %d minecraft:pink_petals[flower_amount=4,facing=east]".formatted(x + 3, y, z - 1));
		server.runCommand("setblock %d %d %d minecraft:pink_petals[flower_amount=3,facing=south]".formatted(x - 2, y, z - 1));
		server.runCommand("summon bubbas_world_tweaks:amethyst_golem %.1f %d %.1f {NoAI:1b,Rotation:[180f,0f]}".formatted(x + 0.5, y + 1, z + 1.5));
		server.runCommand("summon bubbas_world_tweaks:amethyst_golem %.1f %d %.1f {NoAI:1b,Rotation:[160f,0f]}".formatted(x + 1.5, y + 1, z + 1.5));
		context.waitTicks(10);

		int[] tune = {4, 12, 20, 9, 16, 24, 7, 14, 22, 11};
		int[] notes = new int[tune.length * 3];
		for (int i = 0; i < notes.length; i++) {
			notes[i] = GolemSong.pack(i * NOTE_SPACING, tune[i % tune.length]);
		}
		GolemSong song = new GolemSong(notes);
		server.runOnServer(s -> {
			for (AmethystGolem g : amethysts(s)) {
				g.setSong(song);
				if (!g.claimJukebox(s.overworld())) {
					throw new AssertionError("amethyst golem could not claim a jukebox");
				}
			}
		});
		context.waitTicks(10);

		double gx = x + 1.0;
		double gz = z + 1.5;
		int gy = y + 1;
		freezeAfterNote(context, server, 1);
		shot(context, gx, gy, gz, -25.0F, 3.6, 0.9, 0.7, 4.0F, "amethyst-choir-cherry-grove");
		shot(context, x + 0.5, gy, gz, 20.0F, 1.6, 0.85, 0.75, 0.0F, "amethyst-singing-close");
		shot(context, gx - 1.0, gy, gz, -55.0F, 5.0, 1.6, 0.4, -6.0F, "amethyst-choir-keyboard");
		BubbasWorldTweaksClientGameTest.setPack(context, true);
		shot(context, gx, gy, gz, -25.0F, 3.6, 0.9, 0.7, 4.0F, "amethyst-choir-cherry-grove-32x");
		shot(context, x + 0.5, gy, gz, 20.0F, 1.6, 0.85, 0.75, 0.0F, "amethyst-singing-close-32x");
		BubbasWorldTweaksClientGameTest.setPack(context, false);
		server.runOnServer(s -> s.tickRateManager().setFrozen(false));

		// A disc in the left jukebox: they dance
		server.runOnServer(s -> {
			if (s.overworld().getBlockEntity(new BlockPos(x, y, z + 1)) instanceof JukeboxBlockEntity jukebox) {
				jukebox.setTheItem(new ItemStack(Items.MUSIC_DISC_CAT));
			}
		});
		context.waitTicks(14);
		server.runOnServer(s -> s.tickRateManager().setFrozen(true));
		context.waitTicks(2);
		shot(context, gx, gy, gz, 15.0F, 3.4, 1.0, 0.7, 4.0F, "amethyst-dancing-disc");
		server.runOnServer(s -> {
			s.tickRateManager().setFrozen(false);
			if (s.overworld().getBlockEntity(new BlockPos(x, y, z + 1)) instanceof JukeboxBlockEntity jukebox) {
				jukebox.setTheItem(ItemStack.EMPTY);
			}
		});
	}

	private static List<? extends AmethystGolem> amethysts(MinecraftServer s) {
		return s.overworld().getEntities(AmethystGolems.AMETHYST_GOLEM, e -> true);
	}

	private static void freezeAfterNote(ClientGameTestContext context, TestServerContext server, int since) {
		for (int i = 0; i < 600; i++) {
			if (server.computeOnServer(s -> {
				AmethystGolem golem = amethysts(s).getFirst();
				if (!golem.isSinging() || golem.tickCount - golem.noteTick() != since) {
					return false;
				}
				s.tickRateManager().setFrozen(true);
				return true;
			})) {
				context.waitTicks(3);
				return;
			}
			context.waitTick();
		}
		System.out.println("[showcase] amethyst golem sang no note to freeze on");
	}

	// Stoker Golem: a little forge on a deepslate floor, chests and three furnaces

	private static void stoker(ClientGameTestContext context, TestServerContext server, int x, int z) {
		int y = server.computeOnServer(s -> surface(s.overworld(), x, z));
		pad(server, x - 4, z - 2, x + 4, z + 3, y);
		server.runCommand("fill %d %d %d %d %d %d minecraft:polished_deepslate".formatted(x - 3, y - 1, z - 1, x + 3, y - 1, z + 3));
		server.runCommand("fill %d %d %d %d %d %d minecraft:deepslate_tiles".formatted(x - 2, y - 1, z, x + 2, y - 1, z + 1));
		String[] row = {"chest", "blast_furnace", "furnace", "smoker", "chest"};
		for (int i = 0; i < row.length; i++) {
			server.runCommand("setblock %d %d %d minecraft:%s[facing=north]".formatted(x - 2 + i, y, z + 2, row[i]));
		}
		server.runCommand("setblock %d %d %d minecraft:polished_blackstone_brick_wall".formatted(x - 3, y, z + 2));
		server.runCommand("setblock %d %d %d minecraft:lantern".formatted(x - 3, y + 1, z + 2));
		server.runCommand("setblock %d %d %d minecraft:polished_blackstone_brick_wall".formatted(x + 3, y, z + 2));
		server.runCommand("setblock %d %d %d minecraft:lantern".formatted(x + 3, y + 1, z + 2));
		server.runCommand("setblock %d %d %d minecraft:barrel[facing=up]".formatted(x + 3, y, z + 3));
		server.runCommand("setblock %d %d %d minecraft:cobbled_deepslate_slab".formatted(x - 3, y, z + 3));
		server.runOnServer(s -> {
			if (s.overworld().getBlockEntity(new BlockPos(x - 2, y, z + 2)) instanceof ChestBlockEntity chest) {
				chest.setItem(0, new ItemStack(Items.RAW_IRON, 12));
				chest.setItem(1, new ItemStack(Items.BEEF, 6));
				chest.setItem(2, new ItemStack(Items.COAL, 16));
			}
		});
		server.runCommand("summon bubbas_world_tweaks:stoker_golem %.1f %d %.1f {Rotation:[0f,0f]}".formatted(x + 0.5, y, z + 0.5));
		context.waitTicks(5);

		// Walking with a stack to a furnace
		if (freezeWhen(context, server, s -> {
			StokerGolem g = stokerGolem(s);
			return g.task() != null && g.task().transfer() == StokerWork.Transfer.LOAD && !g.getMainHandItem().isEmpty()
					&& g.action() == StokerGolem.ACTION_NONE && g.position().distanceTo(Vec3.atCenterOf(g.task().pos())) > 2.0;
		})) {
			Vec3 at = server.computeOnServer(s -> stokerGolem(s).position());
			shot(context, at.x, (int) Math.floor(at.y), at.z, -30.0F, 3.4, 1.4, 0.8, 0.0F, "stoker-carrying-forge");
			server.runOnServer(s -> s.tickRateManager().setFrozen(false));
		}
		// Stoking: door open, fire glowing
		if (freezeWhen(context, server, s -> stokerGolem(s).action() == StokerGolem.ACTION_STOKING)) {
			server.runOnServer(s -> s.tickRateManager().setFrozen(false));
			context.waitTicks(12);
			server.runOnServer(s -> s.tickRateManager().setFrozen(true));
			context.waitTicks(2);
			Vec3 at = server.computeOnServer(s -> stokerGolem(s).position());
			shot(context, at.x, (int) Math.floor(at.y), at.z, -45.0F, 3.0, 1.3, 0.8, 0.0F, "stoker-stoking-forge");
			BubbasWorldTweaksClientGameTest.setPack(context, true);
			shot(context, at.x, (int) Math.floor(at.y), at.z, -45.0F, 3.0, 1.3, 0.8, 0.0F, "stoker-stoking-forge-32x");
			BubbasWorldTweaksClientGameTest.setPack(context, false);
			server.runOnServer(s -> s.tickRateManager().setFrozen(false));
		}
		// Evening: the forge lit, the golem glowing, stoking the middle furnace
		server.runCommand("time set 13800");
		server.runCommand("execute as @e[type=bubbas_world_tweaks:stoker_golem] run data merge entity @s {NoAI:1b}");
		server.runCommand("tp @e[type=bubbas_world_tweaks:stoker_golem] %.1f %d %.1f 180 0".formatted(x + 0.5, y, z + 0.5));
		for (int i = -1; i <= 1; i++) {
			server.runCommand("setblock %d %d %d minecraft:%s[facing=north,lit=true]".formatted(x + i, y, z + 2, row[i + 2]));
		}
		server.runOnServer(s -> {
			stokerGolem(s).kindle(s.overworld());
			stokerGolem(s).showAction(StokerGolem.ACTION_STOKING);
		});
		context.waitTicks(20);
		server.runOnServer(s -> s.tickRateManager().setFrozen(true));
		context.waitTicks(2);
		shot(context, x + 0.5, y, z + 0.5, -25.0F, 3.2, 1.3, 0.8, 0.0F, "stoker-forge-night");
		shot(context, x + 0.5, y, z + 0.5, 30.0F, 5.5, 2.4, 0.6, 0.0F, "stoker-forge-night-wide");
		server.runOnServer(s -> s.tickRateManager().setFrozen(false));
		server.runCommand("time set 500");
	}

	private static StokerGolem stokerGolem(MinecraftServer s) {
		return s.overworld().getEntities(StokerGolems.STOKER_GOLEM, e -> true).getFirst();
	}

	private static boolean moving(Entity e) {
		return e.getDeltaMovement().horizontalDistanceSqr() > 1.0E-4;
	}

	// Scuttler Golem: barrel on sculk with its patch, and a drop-off with its own patch further down the grove

	private static void scuttler(ClientGameTestContext context, TestServerContext server, int x, int z, int dx, int dz) {
		int y = server.computeOnServer(s -> surface(s.overworld(), x, z));
		pad(server, x - 2, z - 2, x + 4, z + 2, y);
		BlockPos pickup = new BlockPos(x, y, z);
		BlockPos patch1 = new BlockPos(x + 2, y - 1, z);
		server.runCommand("setblock %d %d %d minecraft:barrel[facing=up]".formatted(x, y, z));
		server.runCommand("setblock %d %d %d minecraft:stone".formatted(x, y + 3, z));
		server.runCommand("fill %d %d %d %d %d %d minecraft:sculk".formatted(x + 2, y - 1, z, x + 3, y - 1, z + 1));
		server.runOnServer(s -> {
			if (s.overworld().getBlockEntity(pickup) instanceof net.minecraft.world.Container barrel) {
				for (int i = 0; i < barrel.getContainerSize(); i++) {
					barrel.setItem(i, new ItemStack(i % 3 == 0 ? Items.RAW_COPPER : Items.COBBLESTONE, 64));
				}
			}
		});

		int dy = server.computeOnServer(s -> surface(s.overworld(), dx, dz));
		pad(server, dx - 2, dz - 1, dx + 4, dz + 3, dy);
		BlockPos dropoff = new BlockPos(dx, dy, dz);
		BlockPos patch2 = new BlockPos(dx + 2, dy - 1, dz);
		server.runCommand("setblock %d %d %d minecraft:stone".formatted(dx, dy + 3, dz));
		server.runCommand("fill %d %d %d %d %d %d minecraft:sculk".formatted(dx + 2, dy - 1, dz, dx + 3, dy - 1, dz + 1));
		server.runCommand("setblock %d %d %d minecraft:barrel[facing=up]".formatted(dx - 1, dy, dz + 1));
		server.runCommand("setblock %d %d %d minecraft:lantern".formatted(dx - 1, dy + 1, dz + 1));
		server.runCommand("setblock %d %d %d minecraft:chest[facing=north]".formatted(dx, dy, dz + 2));

		server.runCommand("summon bubbas_world_tweaks:scuttler_golem %.1f %d %.1f {Rotation:[90f,0f]}".formatted(x + 3.0, y, z + 1.0));
		context.waitTicks(5);
		server.runOnServer(s -> {
			net.minecraft.server.level.ServerLevel level = s.overworld();
			TestScuttlerRunes.carve(level, patch1, net.minecraft.core.Direction.UP, 2);
			TestScuttlerRunes.carve(level, patch2, net.minecraft.core.Direction.UP, 2);
			TestScuttlerRunes.carve(level, pickup.above(3), net.minecraft.core.Direction.DOWN, 0);
			TestScuttlerRunes.carve(level, dropoff.above(3), net.minecraft.core.Direction.DOWN, 0);
			scuttlerGolem(s).assignHomePatch(level, patch1);
		});

		// Hauling the barrel to its patch
		if (freezeWhen(context, server, s -> {
			ScuttlerGolem g = scuttlerOrNull(s);
			return g != null && g.isCarrying() && g.phase() == ScuttlerGolem.State.GOING && moving(g);
		})) {
			Vec3 at = server.computeOnServer(s -> scuttlerGolem(s).position());
			shot(context, at.x, (int) Math.floor(at.y), at.z, -40.0F, 3.2, 0.7, 0.9, 0.0F, "scuttler-hauling-low");
			shot(context, at.x, (int) Math.floor(at.y), at.z, -75.0F, 3.6, 1.3, 0.8, 0.0F, "scuttler-hauling-side");
			BubbasWorldTweaksClientGameTest.setPack(context, true);
			shot(context, at.x, (int) Math.floor(at.y), at.z, -40.0F, 3.2, 0.7, 0.9, 0.0F, "scuttler-hauling-low-32x");
			BubbasWorldTweaksClientGameTest.setPack(context, false);
			server.runOnServer(s -> s.tickRateManager().setFrozen(false));
		}
		// Sinking into the patch
		if (freezeWhen(context, server, s -> {
			ScuttlerGolem g = scuttlerOrNull(s);
			return g != null && g.phase() == ScuttlerGolem.State.SINKING && g.sunk(0.0F) > 0.0F;
		})) {
			server.runOnServer(s -> s.tickRateManager().setFrozen(false));
			context.waitTicks(MID_TICKS);
			server.runOnServer(s -> s.tickRateManager().setFrozen(true));
			context.waitTicks(3);
			Vec3 at = server.computeOnServer(s -> scuttlerGolem(s).position());
			shot(context, at.x, (int) Math.floor(at.y), at.z, -35.0F, 3.4, 1.6, 0.4, 0.0F, "scuttler-sinking-sculk");
			server.runOnServer(s -> s.tickRateManager().setFrozen(false));
		}
		// Surfacing at the drop-off
		for (int i = 0; i < 200 && server.computeOnServer(s -> scuttlerOrNull(s) != null); i++) {
			context.waitTick();
		}
		server.runOnServer(s -> {
			ScuttlerTransit transit = ScuttlerTransit.get(s.overworld());
			if (!transit.travellers().isEmpty()) {
				transit.arriveNow(s.overworld(), transit.travellers().getFirst().id);
			}
		});
		if (freezeWhen(context, server, s -> {
			ScuttlerGolem g = scuttlerOrNull(s);
			return g != null && g.phase() == ScuttlerGolem.State.SURFACING;
		})) {
			server.runOnServer(s -> s.tickRateManager().setFrozen(false));
			context.waitTicks(MID_TICKS + 4);
			server.runOnServer(s -> s.tickRateManager().setFrozen(true));
			context.waitTicks(3);
			Vec3 at = server.computeOnServer(s -> scuttlerGolem(s).position());
			shot(context, at.x, (int) Math.floor(at.y), at.z, 35.0F, 3.4, 1.4, 0.4, 0.0F, "scuttler-surfacing-dropoff");
			server.runOnServer(s -> s.tickRateManager().setFrozen(false));
		}
		// Barrel set down
		BlockPos spot = dropoff.above();
		for (int i = 0; i < 300 && !server.computeOnServer(s -> s.overworld().getBlockState(spot).is(Blocks.BARREL)); i++) {
			context.waitTick();
		}
		context.waitTicks(3);
		server.runOnServer(s -> s.tickRateManager().setFrozen(true));
		context.waitTicks(2);
		shot(context, spot.getX() + 1.0, spot.getY(), spot.getZ() + 0.5, -30.0F, 4.6, 2.0, 0.5, 0.0F, "scuttler-delivered");
		server.runOnServer(s -> s.tickRateManager().setFrozen(false));
	}

	private static @Nullable ScuttlerGolem scuttlerOrNull(MinecraftServer s) {
		var all = s.overworld().getEntities(ScuttlerGolems.SCUTTLER_GOLEM, e -> true);
		return all.isEmpty() ? null : all.getFirst();
	}

	private static ScuttlerGolem scuttlerGolem(MinecraftServer s) {
		ScuttlerGolem g = scuttlerOrNull(s);
		if (g == null) {
			throw new AssertionError("no scuttler golem");
		}
		return g;
	}

	// All three together

	private static void group(ClientGameTestContext context, TestServerContext server, int x, int z) {
		int gz = z - 6;
		int y = server.computeOnServer(s -> surface(s.overworld(), x, gz));
		pad(server, x - 3, gz - 1, x + 3, gz + 1, y);
		server.runCommand("kill @e[type=bubbas_world_tweaks:scuttler_golem]");
		server.runCommand("summon bubbas_world_tweaks:scuttler_golem %.1f %d %.1f {NoAI:1b,Rotation:[200f,0f]}".formatted(x - 1.5, y, gz + 0.5));
		server.runCommand("summon bubbas_world_tweaks:amethyst_golem %.1f %d %.1f {NoAI:1b,Rotation:[180f,0f]}".formatted(x + 0.5, y, gz + 0.5));
		server.runCommand("summon bubbas_world_tweaks:stoker_golem %.1f %d %.1f {NoAI:1b,Rotation:[160f,0f]}".formatted(x + 2.0, y, gz + 0.5));
		context.waitTicks(5);
		server.runOnServer(s -> {
			for (ScuttlerGolem g : s.overworld().getEntities(ScuttlerGolems.SCUTTLER_GOLEM, e -> e.isAlive())) {
				g.setCarried(new ItemStack(Items.BARREL));
			}
			for (StokerGolem g : s.overworld().getEntities(StokerGolems.STOKER_GOLEM, e -> e.getZ() < gz + 2)) {
				g.kindle(s.overworld());
			}
		});
		context.waitTicks(20);
		shot(context, x + 0.3, y, gz + 0.5, 0.0F, 5.2, 1.4, 0.6, 0.0F, "group-cherry-grove");
		BubbasWorldTweaksClientGameTest.setPack(context, true);
		shot(context, x + 0.3, y, gz + 0.5, 0.0F, 5.2, 1.4, 0.6, 0.0F, "group-cherry-grove-32x");
		BubbasWorldTweaksClientGameTest.setPack(context, false);
	}

	// Helpers

	/** Levels a small pad at y (grass top, dirt under, air above) so a station sits on real ground. */
	private static void pad(TestServerContext server, int x0, int z0, int x1, int z1, int y) {
		server.runCommand("fill %d %d %d %d %d %d minecraft:dirt".formatted(x0, y - 4, z0, x1, y - 2, z1));
		server.runCommand("fill %d %d %d %d %d %d minecraft:grass_block".formatted(x0, y - 1, z0, x1, y - 1, z1));
		server.runCommand("fill %d %d %d %d %d %d minecraft:air".formatted(x0, y, z0, x1, y + 3, z1));
	}

	/** Runs the server until the condition holds, then freezes it; false if it never did. */
	private static boolean freezeWhen(ClientGameTestContext context, TestServerContext server, Predicate<MinecraftServer> when) {
		for (int i = 0; i < 1200; i++) {
			if (server.computeOnServer(s -> {
				if (!when.test(s)) {
					return false;
				}
				s.tickRateManager().setFrozen(true);
				return true;
			})) {
				context.waitTicks(3);
				return true;
			}
			context.waitTick();
		}
		System.out.println("[showcase] state never reached");
		return false;
	}

	/**
	 * Camera at a yaw around a point, dist blocks away and camHeight above its feet, looking at lookHeight above its feet,
	 * turned by offsetYaw so the subject sits off centre.
	 */
	private static void shot(ClientGameTestContext context, double gx, int gy, double gz, float yaw, double dist, double camHeight,
			double lookHeight, float offsetYaw, String name) {
		float[] tries = {0, 20, -20, 40, -40, 70, -70, 110, -110, 180};
		float chosen = yaw;
		for (float t : tries) {
			float y2 = yaw + t;
			double r2 = Math.toRadians(y2);
			Vec3 cam = new Vec3(gx + Math.sin(r2) * dist, gy + camHeight, gz - Math.cos(r2) * dist);
			Vec3 look = new Vec3(gx, gy + lookHeight, gz);
			if (SERVER.computeOnServer(s -> clear(s.overworld(), cam, look))) {
				chosen = y2;
				break;
			}
		}
		if (chosen != yaw) {
			System.out.println("[showcase] " + name + ": view blocked at yaw " + yaw + ", using " + chosen);
		}
		float useYaw = chosen;
		double rad = Math.toRadians(useYaw);
		double cx = gx + Math.sin(rad) * dist;
		double cz = gz - Math.cos(rad) * dist;
		float pitch = (float) Math.toDegrees(Math.atan2(camHeight - lookHeight, dist));
		context.runOnClient(mc -> mc.player.snapTo(cx, gy + camHeight - mc.player.getEyeHeight(), cz, useYaw + offsetYaw, pitch));
		context.waitTicks(4);
		context.takeScreenshot(TestScreenshotOptions.of("showcase-" + name).withSize(1920, 1080));
	}

	/** Nothing solid (leaves included) at the camera or between it and the subject. */
	private static boolean clear(ServerLevel level, Vec3 cam, Vec3 look) {
		BlockPos at = BlockPos.containing(cam);
		if (!level.getBlockState(at).getCollisionShape(level, at).isEmpty()
				|| !level.getBlockState(at.above()).getCollisionShape(level, at.above()).isEmpty()) {
			return false;
		}
		Vec3 stop = cam.add(look.subtract(cam).scale(0.85));
		return level.clip(new net.minecraft.world.level.ClipContext(cam, stop, net.minecraft.world.level.ClipContext.Block.COLLIDER,
				net.minecraft.world.level.ClipContext.Fluid.NONE, net.minecraft.world.phys.shapes.CollisionContext.empty())).getType()
				== net.minecraft.world.phys.HitResult.Type.MISS;
	}

	/**
	 * The nearest open grassy footprint (w x d, north-west corner returned, y = ground) to a point: under open sky (no leaves
	 * above), nearly flat, not near a footprint already used.
	 */
	private static BlockPos openSpot(TestServerContext server, int cx, int cz, int w, int d) {
		BlockPos found = server.computeOnServer(s -> {
			ServerLevel level = s.overworld();
			for (int r = 0; r <= 48; r += 2) {
				for (int ox = -r; ox <= r; ox += 2) {
					for (int oz = -r; oz <= r; oz += 2) {
						if (Math.max(Math.abs(ox), Math.abs(oz)) != r) {
							continue;
						}
						int x0 = cx + ox;
						int z0 = cz + oz;
						if (overlaps(x0, z0, w, d)) {
							continue;
						}
						int min = Integer.MAX_VALUE;
						int max = Integer.MIN_VALUE;
						boolean ok = true;
						for (int x = x0 - 1; x <= x0 + w && ok; x++) {
							for (int z = z0 - 1; z <= z0 + d && ok; z++) {
								level.getChunk(x >> 4, z >> 4);
								int h = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
								int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
								ok = h == top && level.getBlockState(new BlockPos(x, h - 1, z)).is(Blocks.GRASS_BLOCK);
								min = Math.min(min, h);
								max = Math.max(max, h);
							}
						}
						if (ok && max - min <= 1) {
							return new BlockPos(x0, max, z0);
						}
					}
				}
			}
			return null;
		});
		if (found == null) {
			throw new AssertionError("no open spot near " + cx + " " + cz);
		}
		USED.add(new int[] {found.getX(), found.getZ(), w, d});
		System.out.println("[showcase] open spot " + found.toShortString() + " (" + w + "x" + d + ")");
		return found;
	}

	private static boolean overlaps(int x0, int z0, int w, int d) {
		for (int[] u : USED) {
			if (x0 < u[0] + u[2] + 3 && u[0] < x0 + w + 3 && z0 < u[1] + u[3] + 3 && u[1] < z0 + d + 3) {
				return true;
			}
		}
		return false;
	}

	static int surface(ServerLevel level, int x, int z) {
		level.getChunk(x >> 4, z >> 4);
		return level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
	}
}
