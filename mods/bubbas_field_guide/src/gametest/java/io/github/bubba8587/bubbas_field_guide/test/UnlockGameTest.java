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

	/** Reworked Mobs' moments the book listens for: a sleeper groans, wakes, a nest drops, the Boss Piglin runs, a Wither Captain is seen. */
	@GameTest
	public void reworkedMobsEventsOpenTheirPages(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		int[] pages = {10, 11, 16, 31, 32};
		String[] events = {"sleeper_stirred", "sleeper_woken", "spider_nest_drop", "boss_piglin_fled", "wither_captain_seen"};
		for (int i = 0; i < pages.length; i++) {
			helper.assertFalse(opens(player, pages[i]), "p." + pages[i] + " open before " + events[i]);
			EventTrigger.award(player, events[i]);
			helper.assertTrue(opens(player, pages[i]), events[i] + " didn't open p." + pages[i]);
		}
		helper.succeed();
	}

	/** Opening a Fabricator's buried chest (one of its secrets) opens p.21, its secrets page, and not p.20. */
	@GameTest
	public void aFabricatorBuriedChestOpensItsSecretsPage(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		helper.setBlock(1, 1, 1, Blocks.CHEST);
		ChestBlockEntity chest = helper.getBlockEntity(new BlockPos(1, 1, 1), ChestBlockEntity.class);
		chest.setLootTable(ResourceKey.create(Registries.LOOT_TABLE, Identifier.parse("bubbas_reworked_mobs:chests/fabricator_buried")), 1L);
		helper.assertFalse(opens(player, 21), "p.21 open before any secret");
		chest.unpackLootTable(player);
		helper.assertTrue(opens(player, 21), "a buried chest didn't open p.21");
		helper.assertFalse(opens(player, 20), "a buried chest opened p.20");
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
