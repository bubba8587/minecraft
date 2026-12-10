// dte:C7,B16
package io.github.bubba8587.bubbas_reworked_mining.test;

import java.util.ArrayList;
import java.util.List;

import io.github.bubba8587.bubbas_reworked_mining.BubbasReworkedMining;
import io.github.bubba8587.bubbas_reworked_mining.curve.NoDropCue;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.client.sounds.SoundEventListener;
import net.minecraft.core.BlockPos;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/** The "won't drop" cue by eye and by ear: sparks and a tink off gold ore hit with a copper pickaxe. */
@SuppressWarnings("UnstableApiUsage")
public class NoDropClientGameTest implements FabricClientGameTest {
	private static final String ID = BubbasReworkedMining.MOD_ID;
	private static final String PACK_32X = ID + ":" + ID + "_32x";
	private static final String TINK = "minecraft:block.iron.hit";

	private record Heard(String id, float pitch) {
	}

	@Override
	public void runTest(ClientGameTestContext context) {
		if (!ClientTests.run("nodrop")) {
			return;
		}
		try (TestSingleplayerContext sp = context.worldBuilder()
				.adjustSettings(s -> s.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE))
				.create()) {
			sp.getConnection().waitForChunksRender();
			TestServerContext server = sp.getServer();
			BlockPos base = context.computeOnClient(mc -> mc.player.blockPosition());
			int x = base.getX();
			int y = base.getY();
			int z = base.getZ();
			server.runCommand("gamerule send_command_feedback false");
			server.runCommand("gamerule spawn_mobs false");
			server.runCommand("gamerule advance_time false");
			server.runCommand("gamerule show_advancement_messages false");
			server.runCommand("gamemode survival @p");
			server.runOnServer(s -> {
				var inv = s.getPlayerList().getPlayers().getFirst().getInventory();
				inv.setItem(0, new ItemStack(Items.COPPER_PICKAXE));
				inv.setItem(1, new ItemStack(Items.IRON_PICKAXE));
			});

			List<Heard> heard = new ArrayList<>();
			SoundEventListener listener = (sound, events, range, loaded) -> heard.add(new Heard(sound.getIdentifier().toString(), sound.getPitch()));
			context.runOnClient(mc -> mc.getSoundManager().addListener(listener));

			for (boolean x32 : new boolean[] {false, true}) {
				setPack(context, x32);
				String suffix = x32 ? "-32x" : "";
				build(server, x, y, z, false);
				hold(context, server, x, y, z, 0, "nodrop-day" + suffix, true);
				build(server, x, y, z, true);
				hold(context, server, x, y, z, 0, "nodrop-dark" + suffix, true);
			}
			setPack(context, false);

			build(server, x, y, z, false);
			heard.clear();
			hold(context, server, x, y, z, 0, null, true);
			List<Heard> copper = List.copyOf(heard);
			heard.clear();
			build(server, x, y, z, false);
			hold(context, server, x, y, z, 1, "nodrop-iron-day", false);
			List<Heard> iron = List.copyOf(heard);
			context.runOnClient(mc -> mc.getSoundManager().removeListener(listener));

			if (copper.isEmpty()) {
				System.out.println("[nodrop] no sounds heard at all (sound engine off?); sound check skipped");
			} else {
				if (copper.stream().noneMatch(h -> h.id().equals(TINK) && h.pitch() > 1.5F)) {
					throw new AssertionError("copper on gold ore: no " + TINK + " above pitch 1.5; heard " + copper);
				}
				if (iron.stream().anyMatch(h -> h.id().equals(TINK))) {
					throw new AssertionError("iron on gold ore: heard " + TINK + "; heard " + iron);
				}
			}

			build(server, x, y, z, false);
			context.runOnClient(mc -> mc.options.showSubtitles().set(true));
			hold(context, server, x, y, z, 0, "nodrop-subtitles", true);
			context.runOnClient(mc -> mc.options.showSubtitles().set(false));
		}
	}

	/** A stone wall with gold ore at eye height in front of the player; dark seals it in a stone box at midnight. */
	private static void build(TestServerContext server, int x, int y, int z, boolean dark) {
		server.runCommand("time set " + (dark ? "midnight" : "noon"));
		server.runCommand("fill %d %d %d %d %d %d minecraft:air".formatted(x - 6, y - 1, z - 6, x + 6, y + 6, z + 6));
		server.runCommand("fill %d %d %d %d %d %d minecraft:stone".formatted(x - 6, y - 1, z - 6, x + 6, y - 1, z + 6));
		server.runCommand("fill %d %d %d %d %d %d minecraft:stone".formatted(x - 3, y, z + 2, x + 3, y + 3, z + 2));
		server.runCommand("setblock %d %d %d minecraft:gold_ore".formatted(x, y + 1, z + 2));
		if (dark) {
			server.runCommand("fill %d %d %d %d %d %d minecraft:stone outline".formatted(x - 3, y - 1, z - 3, x + 3, y + 4, z + 3));
		}
		server.runCommand(String.format(java.util.Locale.ROOT, "tp @p %.2f %d %.2f 0 3", x + 0.5, y, z - 1 + 0.5));
	}

	/** Holds attack on the gold ore with the slot's pickaxe; with a name, screenshots the first spark burst on two ticks (or 6 ticks in, without sparks). */
	private static void hold(ClientGameTestContext context, TestServerContext server, int x, int y, int z, int slot, String shot, boolean sparks) {
		server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().getInventory().setSelectedSlot(slot));
		context.runOnClient(mc -> {
			mc.player.getInventory().setSelectedSlot(slot);
			boolean hideHud = shot != null && !shot.endsWith("subtitles");
			if (mc.gui.hud.isHidden() != hideHud) {
				mc.gui.hud.toggle();
			}
			mc.gui.toastManager().clear();
		});
		context.waitTicks(20);
		int before = NoDropCue.played();
		context.getInput().holdKey(o -> o.keyAttack);
		if (sparks) {
			context.waitFor(mc -> NoDropCue.played() > before, 60);
			context.waitTicks(1);
		} else {
			context.waitTicks(6);
		}
		if (shot != null && sparks) {
			context.takeScreenshot(shot + "-t1");
			context.waitTicks(1);
			context.takeScreenshot(shot + "-t2");
			context.waitTicks(8);
			context.takeScreenshot(shot + "-t10");
		} else if (shot != null) {
			context.takeScreenshot(shot);
		}
		context.waitTicks(sparks ? 30 : 4);
		context.getInput().releaseKey(o -> o.keyAttack);
		context.waitTicks(2);
		if (!sparks && NoDropCue.played() != before) {
			throw new AssertionError("the cue played for a pickaxe that harvests gold ore");
		}
	}

	/** Turns the built-in 32x pack on or off and waits for the reload. */
	private static void setPack(ClientGameTestContext context, boolean on) {
		boolean changed = context.computeOnClient(mc -> {
			PackRepository repo = mc.getResourcePackRepository();
			if (repo.getSelectedIds().contains(PACK_32X) == on) {
				return false;
			}
			if (on) {
				repo.addPack(PACK_32X);
			} else {
				repo.removePack(PACK_32X);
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
}
