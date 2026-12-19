package io.github.bubba8587.bubbas_field_guide.book;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

import com.google.gson.JsonParser;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

/** The pages index and its unlocks (specs/field-guide-mod.md "Unlocks"). */
class PageIndexTest {
	private static final PageIndex BOOK = PageIndex.load();
	private static final Predicate<Identifier> NOTHING = id -> false;

	@Test
	void everyPageHasItsArtAndAnUnlock() {
		assertFalse(BOOK.pages().isEmpty());
		for (PageIndex.Page page : BOOK.pages().values()) {
			String path = "/assets/" + page.texture().getNamespace() + "/" + page.texture().getPath();
			assertNotNull(PageIndex.class.getResource(path), "page " + page.number() + ": no art at " + path);
		}
	}

	@Test
	void everyUnlockNamesABuiltPage() {
		var unlocks = JsonParser.parseString(read(PageIndex.UNLOCKS)).getAsJsonObject().getAsJsonObject("pages");
		for (String subject : unlocks.keySet()) {
			for (String side : unlocks.getAsJsonObject(subject).keySet()) {
				assertTrue(side.equals("left") || side.equals("right"), subject + ": a side is left or right, not " + side);
				assertNotNull(BOOK.number(subject, side.equals("right")), "unlocks.json names " + subject + " " + side + ", which isn't in the book");
			}
		}
	}

	@Test
	void frontPagesAndMemoAreAlwaysOpen() {
		assertEquals(List.of(BOOK.number("front", false), BOOK.number("front", true), BOOK.number("memo", false), BOOK.number("memo", true)),
				BOOK.unlocked(NOTHING));
	}

	@Test
	void theBeginningOpensOnlyThroughItsOwnGateAndFinality() {
		assertEquals(List.of(Identifier.parse("bubbas_totems_artifacts:enter_the_beginning")), BOOK.pages().get(BOOK.number("beginning", false)).unlock().any());
		assertEquals(List.of(Identifier.parse("bubbas_totems_artifacts:the_beginning_finality")), BOOK.pages().get(BOOK.number("beginning", true)).unlock().any());
		assertEquals(List.of(Identifier.parse("bubbas_totems_artifacts:the_beginning_finality")), BOOK.pages().get(BOOK.number("after", false)).unlock().any());
		assertEquals(List.of(Identifier.parse("bubbas_totems_artifacts:echo_slain"), Identifier.parse("bubbas_totems_artifacts:finality_echo")), BOOK.pages().get(BOOK.number("after", true)).unlock().any());
	}

	@Test
	void theWeatheredGatesPageOpensOnTheFirstGateAndHasNoPartner() {
		int gates = BOOK.number("gates", false);
		assertEquals(List.of(Identifier.parse("bubbas_totems_artifacts:weathered_gate")), BOOK.pages().get(gates).unlock().any());
		assertFalse(BOOK.pages().containsKey(gates + 1), "the page facing the weathered gates is missing on purpose");
		assertTrue(BOOK.spreads().contains(gates));
	}

	@Test
	void oneAdvancementOpensItsPage() {
		Identifier cryptYard = Identifier.parse("bubbas_reworked_mobs:dead/crypt_yard");
		List<Integer> open = BOOK.unlocked(cryptYard::equals);
		assertTrue(open.contains(BOOK.number("graveyards", false)), "crypt yard should open the crypt yard page: " + open);
		assertFalse(open.contains(BOOK.number("graveyards", true)), "crypt yard shouldn't open the crypts page: " + open);
	}

	@Test
	void unlocksFollowTheirSubjectWhereverItsPagesAre() {
		var pages = JsonParser.parseString(read(PageIndex.PAGES)).getAsJsonObject();
		var unlocks = JsonParser.parseString(read(PageIndex.UNLOCKS)).getAsJsonObject();
		PageIndex book = PageIndex.parse(pages, unlocks);
		for (var e : pages.getAsJsonArray("pages")) {
			e.getAsJsonObject().addProperty("page", e.getAsJsonObject().get("page").getAsInt() + 2);
		}
		PageIndex moved = PageIndex.parse(pages, unlocks);
		assertEquals(book.number("glimmer", true) + 2, moved.number("glimmer", true));
		assertEquals(book.pages().get(book.number("glimmer", true)).unlock(), moved.pages().get(moved.number("glimmer", true)).unlock());
	}

	@Test
	void fiveSecretsOpenTheSecondSecretsPage() {
		Unlock first = BOOK.pages().get(BOOK.number("secrets", false)).unlock();
		Unlock five = BOOK.pages().get(BOOK.number("secrets", true)).unlock();
		assertEquals(first.any(), five.any());
		assertEquals(5, five.count());
		Set<Identifier> four = Set.copyOf(five.any().subList(0, 4));
		assertTrue(first.unlocked(four::contains));
		assertFalse(five.unlocked(four::contains));
		Set<Identifier> all5 = Set.copyOf(five.any().subList(0, 5));
		assertTrue(five.unlocked(all5::contains));
	}

	@Test
	void unlockForms() {
		assertTrue(Unlock.parse(JsonParser.parseString("\"always\"")).unlocked(NOTHING));
		Unlock list = Unlock.parse(JsonParser.parseString("[\"a:b\", \"a:c\"]"));
		assertEquals(1, list.count());
		assertTrue(list.unlocked(Identifier.parse("a:c")::equals));
		assertFalse(list.unlocked(NOTHING));
		Unlock two = Unlock.parse(JsonParser.parseString("{\"any\": [\"a:b\", \"a:c\", \"a:d\"], \"count\": 2}"));
		assertFalse(two.unlocked(Identifier.parse("a:b")::equals));
		assertTrue(two.unlocked(id -> !id.getPath().equals("d")));
		assertThrows(IllegalArgumentException.class, () -> Unlock.parse(JsonParser.parseString("{\"any\": [\"a:b\"], \"count\": 2}")));
		assertThrows(IllegalArgumentException.class, () -> Unlock.parse(JsonParser.parseString("[]")));
	}

	@Test
	void spreadsPairAnEvenPageWithTheOddOneAfter() {
		List<Integer> spreads = BOOK.spreads();
		assertEquals(2, spreads.getFirst());
		assertTrue(spreads.stream().allMatch(n -> n % 2 == 0));
		for (int n : BOOK.pages().keySet()) {
			assertTrue(spreads.contains(n - n % 2), "page " + n + " has no spread");
		}
	}

	@Test
	void everyPageTabLeadsToABuiltPageOrAKnownMissingOne() {
		Hotspots spots = Hotspots.load();
		assertFalse(spots.pages().isEmpty());
		for (var page : spots.pages().entrySet()) {
			assertTrue(BOOK.pages().containsKey(page.getKey()), "tabs on p." + page.getKey() + ", which isn't built");
			for (Hotspots.Spot spot : page.getValue()) {
				int to = spot.to();
				assertTrue(BOOK.pages().containsKey(to) || BOOK.spreads().contains(to - to % 2),
						"p." + page.getKey() + " has a tab to p." + to + ", in no spread of the book");
				assertTrue(spot.x() >= 0 && spot.y() >= 0 && spot.x() + spot.w() <= BOOK.pageWidth() && spot.y() + spot.h() <= BOOK.pageHeight(),
						"p." + page.getKey() + " tab to " + to + " is on the page");
			}
		}
		assertEquals(Set.of(4, 8, 10, 12, 14, 16, 20, 22, 32, 36, 42, 44, 46, 54, 58),
				Set.copyOf(spots.on(BOOK.number("front", false)).stream().filter(s -> s.kind().equals("contents")).map(Hotspots.Spot::to).toList()),
				"each contents line but the Beginning's (\"??\") goes to its first page");
	}

	@Test
	void chaptersCoverEveryPageInOrder() {
		List<Integer> all = BOOK.chapters().stream().flatMap(c -> c.pages().stream()).toList();
		assertEquals(List.copyOf(BOOK.pages().keySet()), all);
		assertEquals(9, BOOK.chapters().size());
		assertTrue(BOOK.chapters().stream().filter(c -> c.firstOpen(BOOK, NOTHING) >= 0).map(PageIndex.Chapter::name).toList().size() == 2,
				"with nothing done only the contents and the back pages (the memo) have a page open");
	}

	private static String read(String path) {
		try (var in = PageIndex.class.getResourceAsStream(path)) {
			return new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
		} catch (java.io.IOException e) {
			throw new IllegalStateException(e);
		}
	}
}
