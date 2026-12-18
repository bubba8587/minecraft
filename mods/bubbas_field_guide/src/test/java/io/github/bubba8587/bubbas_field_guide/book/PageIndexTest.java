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
		for (String page : unlocks.keySet()) {
			assertTrue(BOOK.pages().containsKey(Integer.parseInt(page)), "unlocks.json names page " + page + ", which isn't in the book");
		}
	}

	@Test
	void frontPagesAndMemoAreAlwaysOpen() {
		assertEquals(List.of(2, 3, 50, 51), BOOK.unlocked(NOTHING));
	}

	@Test
	void theBeginningOpensOnlyThroughItsOwnGateAndFinality() {
		assertEquals(List.of(Identifier.parse("bubbas_totems_artifacts:enter_the_beginning")), BOOK.pages().get(44).unlock().any());
		assertEquals(List.of(Identifier.parse("bubbas_totems_artifacts:the_beginning_finality")), BOOK.pages().get(45).unlock().any());
	}

	@Test
	void oneAdvancementOpensItsPage() {
		Identifier cryptYard = Identifier.parse("bubbas_reworked_mobs:dead/crypt_yard");
		List<Integer> open = BOOK.unlocked(cryptYard::equals);
		assertTrue(open.contains(12), "crypt yard should open p.12: " + open);
		assertFalse(open.contains(13), "crypt yard shouldn't open p.13: " + open);
	}

	@Test
	void fiveSecretsOpenTheSecondSecretsPage() {
		Unlock first = BOOK.pages().get(46).unlock();
		Unlock five = BOOK.pages().get(47).unlock();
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

	private static String read(String path) {
		try (var in = PageIndex.class.getResourceAsStream(path)) {
			return new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
		} catch (java.io.IOException e) {
			throw new IllegalStateException(e);
		}
	}
}
