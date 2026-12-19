package io.github.bubba8587.bubbas_field_guide.test;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.bubba8587.bubbas_field_guide.book.Bookmarks;
import io.github.bubba8587.bubbas_field_guide.book.Hotspots;
import io.github.bubba8587.bubbas_field_guide.book.PageFit;
import io.github.bubba8587.bubbas_field_guide.client.ClientUnlocks;
import io.github.bubba8587.bubbas_field_guide.client.FieldGuideScreen;
import io.github.bubba8587.bubbas_field_guide.client.NewPages;
import io.github.bubba8587.bubbas_field_guide.client.OpenKey;
import io.github.bubba8587.bubbas_field_guide.client.PauseButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.packs.repository.PackRepository;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.screen.v1.Screens;

/**
 * Client part "fieldguide": the pause menu with the book button hovered and its new-page pip, at 16x and 32x; the book open on the front
 * spread, at 1280x720, 2560x1440 (pages 1:1) and 3840x2160 (a smooth fit); no pip once the book was opened; the crypt yard's advancement
 * playing one page sound and bringing the pip back (16x and 32x); the crypt yard's
 * advancement granted and the book on pp.12-13 with p.13 still locked, at 1280x720 (art shrunk to fit) and 1920x1080 (art at
 * its own size); navigation at 1920x1080 and 2560x1440 (a page tab hovered and clicked, back, Home, the mouse's back button,
 * End, the Contents bookmark hovered and clicked, a dim bookmark hovered and inert) and the bookmarks in the 32x pack; the B key
 * opening the book from play on the spread last read and closing it again. Screenshots go to build/run/clientGameTest/screenshots/.
 */
@SuppressWarnings("UnstableApiUsage")
public class BubbasFieldGuideClientGameTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		if (!ClientTests.run("fieldguide")) {
			return;
		}
		context.getInput().resizeWindow(1280, 720);
		try (TestSingleplayerContext sp = context.worldBuilder()
				.adjustSettings(s -> s.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE))
				.create()) {
			sp.getConnection().waitForChunksRender();
			TestServerContext server = sp.getServer();
			server.runCommand("gamerule send_command_feedback false");
			server.runCommand("time set 6000");
			server.runCommand("weather clear");

			// A fresh world: the always-open pages are unread until the book is opened.
			context.runOnClient(NewPages::forget);
			context.setScreen(() -> new PauseScreen(true));
			context.waitTicks(2);
			expectPip(context, true, "a world whose book was never opened");
			double[] at = context.computeOnClient(mc -> {
				AbstractWidget button = Screens.getWidgets(mc.gui.screen()).stream()
						.filter(w -> w.getMessage().getContents() instanceof TranslatableContents t && t.getKey().equals(PauseButton.KEY))
						.findFirst().orElseThrow(() -> new AssertionError("no Field Guide button on the pause menu"));
				int scale = mc.getWindow().getGuiScale();
				return new double[] {(button.getX() + button.getWidth() / 2.0) * scale, (button.getY() + button.getHeight() / 2.0) * scale};
			});
			context.getInput().setCursorPos(at[0], at[1]);
			context.waitTicks(10);
			context.takeScreenshot("fieldguide-pause");
			setPack(context, true);
			context.setScreen(() -> new PauseScreen(true));
			context.getInput().setCursorPos(at[0], at[1]);
			context.waitTicks(10);
			context.takeScreenshot("fieldguide-pause-32x");
			setPack(context, false);
			context.setScreen(() -> new PauseScreen(true));
			context.waitTicks(2);

			context.clickScreenButton(PauseButton.KEY);
			context.waitForScreen(FieldGuideScreen.class);
			context.waitTicks(5);
			context.takeScreenshot("fieldguide-front");
			bookAt(context, 2560, 1440, true, 1.0F, "fieldguide-front-1440");
			bookAt(context, 3840, 2160, false, 1854.0F / 1312, "fieldguide-front-4k");
			context.getInput().resizeWindow(1280, 720);
			context.waitTicks(5);

			// Opened once: no pip until a new page opens.
			context.setScreen(() -> new PauseScreen(true));
			context.getInput().setCursorPos(0, 0);
			context.waitTicks(5);
			expectPip(context, false, "after the book was opened");
			context.takeScreenshot("fieldguide-pause-seen");

			// A singleplayer game is paused under the book, and a paused server sends no advancement progress: grant in play.
			context.setScreen(() -> null);
			int cues = context.computeOnClient(mc -> NewPages.cues());
			server.runCommand("advancement grant @a only bubbas_reworked_mobs:dead/crypt_yard");
			context.waitTicks(10);
			int played = context.computeOnClient(mc -> NewPages.cues()) - cues;
			if (played != 1) {
				throw new AssertionError("a new page should play its sound once, played " + played);
			}
			context.setScreen(() -> new PauseScreen(true));
			context.getInput().setCursorPos(0, 0);
			context.waitTicks(5);
			expectPip(context, true, "after the crypt yard opened a page");
			context.takeScreenshot("fieldguide-pause-new");
			setPack(context, true);
			context.setScreen(() -> new PauseScreen(true));
			context.waitTicks(5);
			context.takeScreenshot("fieldguide-pause-new-32x");
			setPack(context, false);
			context.setScreen(() -> null);
			context.waitTicks(2);
			context.setScreen(() -> new FieldGuideScreen(new PauseScreen(true)));
			context.waitTicks(2);
			context.runOnClient(mc -> ((FieldGuideScreen) mc.gui.screen()).open(FieldGuideScreen.index().number("graveyards", false)));
			context.runOnClient(mc -> {
				var done = ClientUnlocks.done(mc);
				var pages = FieldGuideScreen.index().pages();
				int yard = FieldGuideScreen.index().number("graveyards", false);
				if (!pages.get(yard).unlock().unlocked(done) || pages.get(yard + 1).unlock().unlocked(done)) {
					throw new AssertionError("after the crypt yard, p.12 should be open on the client and p.13 still locked");
				}
			});
			context.waitTicks(5);
			context.takeScreenshot("fieldguide-spread-720");
			context.getInput().resizeWindow(1920, 1080);
			context.waitTicks(10);
			context.takeScreenshot("fieldguide-spread-1080");
			navigation(context, "1080", true);
			context.getInput().resizeWindow(2560, 1440);
			context.waitTicks(10);
			context.runOnClient(mc -> ((FieldGuideScreen) mc.gui.screen()).open(FieldGuideScreen.index().number("graveyards", false)));
			navigation(context, "1440", false);
			setPack(context, true);
			context.setScreen(() -> new FieldGuideScreen(new PauseScreen(true)));
			context.waitTicks(5);
			hoverBookmark(context, 0);
			context.takeScreenshot("fieldguide-nav-32x-1440");
			setPack(context, false);
			context.setScreen(() -> new FieldGuideScreen(new PauseScreen(true)));
			context.waitTicks(2);
			context.runOnClient(mc -> ((FieldGuideScreen) mc.gui.screen()).open(FieldGuideScreen.index().number("graveyards", false)));
			context.getInput().resizeWindow(1280, 720);
			context.setScreen(() -> null);

			// The key: opens the book from play at the spread last read; pressed again, back to play.
			context.waitTicks(2);
			context.getInput().pressKey(OpenKey.KEY);
			context.waitForScreen(FieldGuideScreen.class);
			context.runOnClient(mc -> {
				int left = ((FieldGuideScreen) mc.gui.screen()).left();
				int yard = FieldGuideScreen.index().number("graveyards", false);
				if (left != yard) {
					throw new AssertionError("the key opened the book on p." + left + ", not the spread last read (p." + yard + ")");
				}
			});
			context.waitTicks(5);
			context.takeScreenshot("fieldguide-key");
			context.getInput().pressKey(OpenKey.KEY);
			context.waitForScreen(null);
		}
	}

	/**
	 * On pp.12-13 with only p.12 open: hover p.12's tab to p.6, click it (lands on pp.6-7, locked), go back with Backspace;
	 * Home then the mouse's back button; hover the Contents bookmark and a dim one (Helpers, nothing open); End.
	 */
	private static void navigation(ClientGameTestContext context, String size, boolean full) {
		int yard = context.computeOnClient(mc -> FieldGuideScreen.index().number("graveyards", false));
		int camps = context.computeOnClient(mc -> FieldGuideScreen.index().number("camps", false));
		double[] tab = context.computeOnClient(mc -> {
			FieldGuideScreen book = (FieldGuideScreen) mc.gui.screen();
			Hotspots.Spot spot = FieldGuideScreen.hotspots().on(yard).stream().filter(s -> s.to() == camps).findFirst()
					.orElseThrow(() -> new AssertionError("p." + yard + " has no tab to p." + camps));
			return new double[] {book.fit().screenX(spot.x() + spot.w() / 2.0, 0), book.fit().screenY(spot.y() + spot.h() / 2.0)};
		});
		context.getInput().setCursorPos(tab[0], tab[1]);
		context.waitTicks(5);
		context.runOnClient(mc -> {
			int gui = mc.getWindow().getGuiScale();
			var hover = ((FieldGuideScreen) mc.gui.screen()).spotAt(tab[0] / gui, tab[1] / gui);
			if (hover == null || hover.spot().to() != camps) {
				throw new AssertionError(size + ": the tab to p." + camps + " isn't under the mouse: " + hover);
			}
		});
		context.takeScreenshot("fieldguide-nav-tab-" + size);
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTicks(5);
		expectSpread(context, camps, size + ": clicking the tab");
		if (full) {
			context.getInput().setCursorPos(0, 0);
			context.waitTicks(3);
			context.takeScreenshot("fieldguide-nav-jumped-" + size);
		}
		context.getInput().pressKey(InputConstants.KEY_BACKSPACE);
		context.waitTicks(5);
		expectSpread(context, yard, size + ": Backspace");
		if (full) {
			context.takeScreenshot("fieldguide-nav-back-" + size);
			context.getInput().pressKey(InputConstants.KEY_HOME);
			context.waitTicks(2);
			expectSpread(context, 2, size + ": Home");
			context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_4);
			context.waitTicks(2);
			expectSpread(context, yard, size + ": the mouse's back button");
			context.getInput().pressKey(InputConstants.KEY_END);
			context.waitTicks(2);
			int memo = context.computeOnClient(mc -> FieldGuideScreen.index().number("memo", false));
			expectSpread(context, memo, size + ": End (the memo is the last page open)");
			context.getInput().pressKey(InputConstants.KEY_BACKSPACE);
			context.waitTicks(2);
			expectSpread(context, yard, size + ": back from End");
		}
		hoverBookmark(context, 0);
		context.runOnClient(mc -> {
			FieldGuideScreen book = (FieldGuideScreen) mc.gui.screen();
			if (book.bookmarkAt(mc.mouseHandler.getScaledXPos(mc.getWindow()), mc.mouseHandler.getScaledYPos(mc.getWindow())) != 0) {
				throw new AssertionError(size + ": the Contents bookmark should answer the mouse");
			}
		});
		context.takeScreenshot("fieldguide-nav-bookmark-" + size);
		int helpers = context.computeOnClient(mc -> {
			var chapters = FieldGuideScreen.index().chapters();
			for (int i = 0; i < chapters.size(); i++) {
				if (chapters.get(i).pages().contains(FieldGuideScreen.index().number("amethyst", false))) {
					return i;
				}
			}
			throw new AssertionError("no chapter holds the Amethyst Golem");
		});
		hoverBookmark(context, helpers);
		context.runOnClient(mc -> {
			FieldGuideScreen book = (FieldGuideScreen) mc.gui.screen();
			if (book.bookmarkAt(mc.mouseHandler.getScaledXPos(mc.getWindow()), mc.mouseHandler.getScaledYPos(mc.getWindow())) != -1) {
				throw new AssertionError(size + ": a chapter with nothing open should be inert");
			}
		});
		context.takeScreenshot("fieldguide-nav-dim-" + size);
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTicks(2);
		expectSpread(context, yard, size + ": clicking a dim bookmark does nothing");
		hoverBookmark(context, 0);
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTicks(2);
		expectSpread(context, 2, size + ": the Contents bookmark");
		context.getInput().pressKey(InputConstants.KEY_BACKSPACE);
		context.waitTicks(2);
		expectSpread(context, yard, size + ": back from the Contents bookmark");
		context.getInput().setCursorPos(0, 0);
	}

	/** Puts the mouse on the middle of the shown part of the {@code i}th chapter bookmark. */
	private static void hoverBookmark(ClientGameTestContext context, int i) {
		double[] at = context.computeOnClient(mc -> {
			Bookmarks marks = ((FieldGuideScreen) mc.gui.screen()).bookmarks();
			int gui = mc.getWindow().getGuiScale();
			return new double[] {(marks.x() + Bookmarks.TUCK + (Bookmarks.W - Bookmarks.TUCK) / 2.0) * gui, (marks.y(i) + Bookmarks.H / 2.0) * gui};
		});
		context.getInput().setCursorPos(at[0], at[1]);
		context.waitTicks(5);
	}

	private static void expectSpread(ClientGameTestContext context, int left, String what) {
		int at = context.computeOnClient(mc -> ((FieldGuideScreen) mc.gui.screen()).left());
		if (at != left) {
			throw new AssertionError(what + " should show pp." + left + "-" + (left + 1) + ", shows pp." + at + "-" + (at + 1));
		}
	}

	/** Whether the pause menu's book button shows the new-page pip. */
	private static void expectPip(ClientGameTestContext context, boolean shown, String when) {
		boolean pip = context.computeOnClient(mc -> Screens.getWidgets(mc.gui.screen()).stream()
				.filter(w -> w instanceof PauseButton.BookButton).map(w -> ((PauseButton.BookButton) w).showsPip()).findFirst()
				.orElseThrow(() -> new AssertionError("no Field Guide button on the pause menu")));
		if (pip != shown) {
			throw new AssertionError("the pip should " + (shown ? "" : "not ") + "show " + when);
		}
	}

	/** The open book at a window size: its page scale, and a screenshot. */
	private static void bookAt(ClientGameTestContext context, int w, int h, boolean crisp, float scale, String shot) {
		context.getInput().resizeWindow(w, h);
		context.waitTicks(10);
		PageFit fit = context.computeOnClient(mc -> ((FieldGuideScreen) mc.gui.screen()).fit());
		if (fit.crisp() != crisp || Math.abs(fit.scale() - scale) > 1e-3F) {
			throw new AssertionError(w + "x" + h + ": pages at " + fit.scale() + (fit.crisp() ? " (crisp)" : "") + ", expected " + scale);
		}
		context.takeScreenshot(shot);
	}

	/** Turns the built-in 32x pack on or off and waits for the reload. */
	private static void setPack(ClientGameTestContext context, boolean on) {
		String pack = "bubbas_field_guide:bubbas_field_guide_32x";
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
}
