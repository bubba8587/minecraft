package io.github.bubba8587.bubbas_field_guide.test;

import java.util.List;

import io.github.bubba8587.bubbas_field_guide.book.PageIndex;
import io.github.bubba8587.bubbas_reworked_mobs.advancement.EventTrigger;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

/** Pages unlock from a player's advancements (specs/field-guide-mod.md "Unlocks"). */
public class UnlockGameTest {
	private static final PageIndex BOOK = PageIndex.load();

	/** Core: a page opens once its advancement is granted, and not before. */
	public void grantingAnAdvancementUnlocksItsPage(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		int yard = BOOK.number("graveyards", false);
		helper.assertFalse(opens(player, yard), "p." + yard + " open before the crypt yard");
		grant(helper, player, Identifier.parse("bubbas_reworked_mobs:dead/crypt_yard"));
		helper.assertTrue(opens(player, yard), "granting Here Lies Nobody didn't open p." + yard);
		helper.assertFalse(opens(player, yard + 1), "the crypt yard opened p." + (yard + 1) + " too");
		helper.succeed();
	}

	/** The second Hidden Secrets page needs five of the secret advancements; one opens the first. */
	@GameTest
	public void fiveSecretsOpenTheSecondSecretsPage(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		int first = BOOK.number("secrets", false);
		int second = BOOK.number("secrets", true);
		List<Identifier> secrets = BOOK.pages().get(second).unlock().any();
		for (int i = 0; i < 4; i++) {
			grant(helper, player, secrets.get(i));
		}
		helper.assertTrue(opens(player, first), "a secret should open p." + first);
		helper.assertFalse(opens(player, second), "four secrets opened p." + second);
		grant(helper, player, secrets.get(4));
		helper.assertTrue(opens(player, second), "five secrets didn't open p." + second);
		helper.succeed();
	}

	/** Reworked Mobs' moments the book listens for: a sleeper groans, wakes, a nest drops, the Boss Piglin runs, a Wither Captain is seen. */
	@GameTest
	public void reworkedMobsEventsOpenTheirPages(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		int[] pages = {BOOK.number("undead", false), BOOK.number("undead", true), BOOK.number("spiders_slimes", false),
				BOOK.number("boss_piglin", true), BOOK.number("wither_captain", false)};
		String[] events = {"sleeper_stirred", "sleeper_woken", "spider_nest_drop", "boss_piglin_fled", "wither_captain_seen"};
		for (int i = 0; i < pages.length; i++) {
			helper.assertFalse(opens(player, pages[i]), "p." + pages[i] + " open before " + events[i]);
			EventTrigger.award(player, events[i]);
			helper.assertTrue(opens(player, pages[i]), events[i] + " didn't open p." + pages[i]);
		}
		helper.succeed();
	}

	/** Opening a Fabricator's buried chest (one of its secrets) opens its secrets page, and not its first page. */
	@GameTest
	public void aFabricatorBuriedChestOpensItsSecretsPage(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		helper.setBlock(1, 1, 1, Blocks.CHEST);
		ChestBlockEntity chest = helper.getBlockEntity(new BlockPos(1, 1, 1), ChestBlockEntity.class);
		chest.setLootTable(ResourceKey.create(Registries.LOOT_TABLE, Identifier.parse("bubbas_reworked_mobs:chests/fabricator_buried")), 1L);
		int secretsPage = BOOK.number("fabricators", true);
		helper.assertFalse(opens(player, secretsPage), "p." + secretsPage + " open before any secret");
		chest.unpackLootTable(player);
		helper.assertTrue(opens(player, secretsPage), "a buried chest didn't open p." + secretsPage);
		helper.assertFalse(opens(player, secretsPage - 1), "a buried chest opened p." + (secretsPage - 1));
		helper.succeed();
	}

	/** World Tweaks' moments: turning an Allay opens the Glimmer's first page, its first full light the second. */
	@GameTest
	public void glimmerMomentsOpenTheGlimmerPages(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		int made = BOOK.number("glimmer", false);
		helper.assertFalse(opens(player, made), "p." + made + " open before any Glimmer");
		worldTweaksEvent(player, "glimmer_made");
		helper.assertTrue(opens(player, made), "turning an Allay didn't open p." + made);
		helper.assertFalse(opens(player, made + 1), "turning an Allay opened p." + (made + 1));
		worldTweaksEvent(player, "glimmer_lit");
		helper.assertTrue(opens(player, made + 1), "a Glimmer's light didn't open p." + (made + 1));
		helper.succeed();
	}

	/** A generator making a stone vanilla's wouldn't opens the fortresses-and-stone page, and not the Glider's. */
	@GameTest
	public void generatorStoneOpensTheFortressPage(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		int page = BOOK.number("fortresses_glider", false);
		helper.assertFalse(opens(player, page), "p." + page + " open before any generator stone");
		worldTweaksEvent(player, "custom_stone_generated");
		helper.assertTrue(opens(player, page), "generator stone didn't open p." + page);
		helper.assertFalse(opens(player, page + 1), "generator stone opened the Glider's page");
		helper.succeed();
	}

	/** Standing inside a Deep-Sea Fortress (Sunken Stronghold) opens the same page. */
	@GameTest
	public void aDeepSeaFortressOpensTheFortressPage(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		int page = BOOK.number("fortresses_glider", false);
		grant(helper, player, Identifier.parse("bubbas_world_tweaks:deepsea_fortress"));
		helper.assertTrue(opens(player, page), "Sunken Stronghold didn't open p." + page);
		helper.assertFalse(opens(player, page + 1), "Sunken Stronghold opened the Glider's page");
		helper.succeed();
	}

	/** Gliding on a Glider (Don't Look Down) opens the Glider's page, and not the fortresses'. */
	@GameTest
	public void aGliderFlightOpensTheGliderPage(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		int page = BOOK.number("fortresses_glider", true);
		helper.assertFalse(opens(player, page), "p." + page + " open before any flight");
		grant(helper, player, Identifier.parse("bubbas_extra_recipes:adventure/dont_look_down"));
		helper.assertTrue(opens(player, page), "Don't Look Down didn't open p." + page);
		helper.assertFalse(opens(player, page - 1), "a Glider flight opened the fortresses' page");
		helper.succeed();
	}

	/** World Tweaks' own event trigger, as its hooks fire it in play. */
	static void worldTweaksEvent(ServerPlayer player, String event) {
		io.github.bubba8587.bubbas_world_tweaks.advancement.EventTrigger.award(player, event);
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
