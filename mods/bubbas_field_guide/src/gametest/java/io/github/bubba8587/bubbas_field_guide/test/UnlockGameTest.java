package io.github.bubba8587.bubbas_field_guide.test;

import java.util.List;

import io.github.bubba8587.bubbas_field_guide.book.PageIndex;
import io.github.bubba8587.bubbas_reworked_mobs.advancement.EventTrigger;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

/** Pages unlock from a player's advancements (specs/field-guide-mod.md "Unlocks"). */
public class UnlockGameTest {
	private static final PageIndex BOOK = PageIndex.load();

	/** Core: a page opens once its advancement is granted, and not before. */
	public void grantingAnAdvancementUnlocksItsPage(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		helper.assertFalse(opens(player, 12), "p.12 open before the crypt yard");
		grant(helper, player, Identifier.parse("bubbas_reworked_mobs:dead/crypt_yard"));
		helper.assertTrue(opens(player, 12), "granting Here Lies Nobody didn't open p.12");
		helper.assertFalse(opens(player, 13), "the crypt yard opened p.13 too");
		helper.succeed();
	}

	/** The second Hidden Secrets page needs five of the secret advancements; one opens the first. */
	@GameTest
	public void fiveSecretsOpenTheSecondSecretsPage(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		List<Identifier> secrets = BOOK.pages().get(47).unlock().any();
		for (int i = 0; i < 4; i++) {
			grant(helper, player, secrets.get(i));
		}
		helper.assertTrue(opens(player, 46), "a secret should open p.46");
		helper.assertFalse(opens(player, 47), "four secrets opened p.47");
		grant(helper, player, secrets.get(4));
		helper.assertTrue(opens(player, 47), "five secrets didn't open p.47");
		helper.succeed();
	}

	/** Reworked Mobs' moments the book listens for: a sleeper groans, a sleeper wakes, the Boss Piglin runs. */
	@GameTest
	public void reworkedMobsEventsOpenTheirPages(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		int[] pages = {10, 11, 31};
		String[] events = {"sleeper_stirred", "sleeper_woken", "boss_piglin_fled"};
		for (int i = 0; i < pages.length; i++) {
			helper.assertFalse(opens(player, pages[i]), "p." + pages[i] + " open before " + events[i]);
			EventTrigger.award(player, events[i]);
			helper.assertTrue(opens(player, pages[i]), events[i] + " didn't open p." + pages[i]);
		}
		helper.succeed();
	}

	static boolean opens(ServerPlayer player, int page) {
		var advancements = player.level().getServer().getAdvancements();
		return BOOK.pages().get(page).unlock().unlocked(id -> {
			AdvancementHolder holder = advancements.get(id);
			return holder != null && player.getAdvancements().getOrStartProgress(holder).isDone();
		});
	}

	static void grant(GameTestHelper helper, ServerPlayer player, Identifier id) {
		AdvancementHolder holder = helper.getLevel().getServer().getAdvancements().get(id);
		helper.assertTrue(holder != null, "no advancement " + id);
		for (String criterion : player.getAdvancements().getOrStartProgress(holder).getRemainingCriteria()) {
			player.getAdvancements().award(holder, criterion);
		}
	}
}
