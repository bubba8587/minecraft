// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.relic;

import java.util.Map;
import java.util.Set;

import com.mojang.serialization.MapCodec;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Loot condition {@code bubbas_totems_artifacts:in_relic_vault}: the origin stands in a relic vault's room, whichever
 * structure holds the vault (a named vault's own, or a noble crypt yard's). Used by Dig Here on vanilla's location trigger.
 */
public record InRelicVault() implements LootItemCondition.ContextUser {
	public static final InRelicVault INSTANCE = new InRelicVault();
	public static final MapCodec<InRelicVault> MAP_CODEC = MapCodec.unit(INSTANCE);

	@Override
	public MapCodec<InRelicVault> codec() {
		return MAP_CODEC;
	}

	@Override
	public Set<ContextKey<?>> requiredContextParams() {
		return Set.of(LootContextParams.ORIGIN);
	}

	@Override
	public void validate(net.minecraft.world.level.storage.loot.ValidationContext context) {
	}

	@Override
	public boolean test(LootContext context) {
		Vec3 origin = context.getOptional(LootContextParams.ORIGIN);
		return origin != null && at(context.getLevel(), BlockPos.containing(origin)) != null;
	}

	/** The vault whose room holds {@code pos}: the structures referenced by its chunk, as vanilla's structure predicate reads them. */
	public static @Nullable RelicVaultPiece at(ServerLevel level, BlockPos pos) {
		if (!level.isLoaded(pos)) {
			return null;
		}
		var structures = level.structureManager();
		for (Map.Entry<Structure, LongSet> entry : structures.getAllStructuresAt(pos).entrySet()) {
			RelicVaultPiece[] found = { null };
			structures.fillStartsForStructure(entry.getKey(), entry.getValue(), (StructureStart start) -> {
				for (StructurePiece piece : start.getPieces()) {
					if (found[0] == null && piece instanceof RelicVaultPiece vault && vault.room().isInside(pos)) {
						found[0] = vault;
					}
				}
			});
			if (found[0] != null) {
				return found[0];
			}
		}
		return null;
	}
}
