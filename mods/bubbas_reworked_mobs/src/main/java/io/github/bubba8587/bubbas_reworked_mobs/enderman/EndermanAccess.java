// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.enderman;

import net.minecraft.core.BlockPos;
import org.jspecify.annotations.Nullable;

/** Added to every enderman by mixin/EndermanMixin; the mind is null for endermen that stay vanilla. */
public interface EndermanAccess {
	@Nullable EndermanMind brm$enderMind();

	/** Gives this enderman back vanilla's block goals and drops its caretaker mind (for good: saved). */
	void brm$makeVanilla();

	/** Marks an enderman the cairn spawner is about to finalize, so its NATURAL spawn reason doesn't make it vanilla. */
	void brm$markCairnSpawn();

	boolean brm$isCairnSpawn();

	/** The origin of the cairn site it belongs to (spawned there or summoned as its builder), or null; saved. */
	@Nullable BlockPos brm$home();

	void brm$setHome(@Nullable BlockPos home);
}
