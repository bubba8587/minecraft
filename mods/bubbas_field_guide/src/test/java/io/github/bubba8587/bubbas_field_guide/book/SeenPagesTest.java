package io.github.bubba8587.bubbas_field_guide.book;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;

import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

/** The unread-page mark's memory (specs/field-guide-mod.md "New-page cue"). */
class SeenPagesTest {
	private static final PageIndex BOOK = PageIndex.load();

	@Test
	void aNewPageIsUnreadUntilTheBookIsOpened() {
		SeenPages seen = new SeenPages();
		Set<String> front = SeenPages.open(BOOK, id -> false);
		assertTrue(seen.unread("world:a", front), "a world never opened has unread pages");
		assertTrue(seen.markSeen("world:a", front));
		assertFalse(seen.unread("world:a", front));
		Identifier yard = Identifier.parse("bubbas_reworked_mobs:dead/crypt_yard");
		Set<String> more = SeenPages.open(BOOK, yard::equals);
		assertEquals(List.of("graveyards/left"), SeenPages.newlyOpen(front, more));
		assertTrue(seen.unread("world:a", more));
		assertFalse(seen.markSeen("world:a", front), "nothing new to mark");
		seen.markSeen("world:a", more);
		assertFalse(seen.unread("world:a", more));
	}

	@Test
	void eachWorldKeepsItsOwn() {
		SeenPages seen = new SeenPages();
		Set<String> front = SeenPages.open(BOOK, id -> false);
		seen.markSeen("world:a", front);
		assertTrue(seen.unread("server:play.example.net", front));
		seen.forget("world:a");
		assertTrue(seen.unread("world:a", front));
	}

	@Test
	void savesAndLoads() {
		SeenPages seen = new SeenPages();
		seen.markSeen("world:a", Set.of("graveyards/left", "front/left"));
		SeenPages back = SeenPages.fromJson(seen.toJson());
		assertFalse(back.unread("world:a", Set.of("front/left", "graveyards/left")));
		assertTrue(back.unread("world:a", Set.of("graveyards/right")));
	}
}
