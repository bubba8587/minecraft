// dte:C4
package io.github.bubba8587.bubbas_infused_gems.effect;

import java.util.List;

/** Added to every arrow by a mixin: the gem hit it carries from the bow or crossbow that fired it. */
public interface GemArrow {
	List<GemHits.Entry> bubbas$gemHit();

	void bubbas$setGemHit(List<GemHits.Entry> entries);

	/** The arrow's trail color for its gem hit, where the arrow type has one. */
	default void bubbas$tint(List<GemHits.Entry> entries) {
	}
}
