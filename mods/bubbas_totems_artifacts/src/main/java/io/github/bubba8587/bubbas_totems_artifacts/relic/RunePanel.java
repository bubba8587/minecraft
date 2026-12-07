// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.relic;

import io.github.bubba8587.bubbas_totems_artifacts.registry.ModAttachments;
import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.github.bubba8587.bubbas_totems_artifacts.BubbasTotemsArtifacts;
import io.github.bubba8587.bubbas_totems_artifacts.chisel.Runes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.vault.VaultBlockEntity;
import net.minecraft.world.level.block.entity.vault.VaultConfig;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.storage.loot.LootTable;


/** A relic vault's rune panel: its cells, their face, the code and the vaults it opens (specs/totems-artifacts/relics.md). */
public record RunePanel(List<BlockPos> cells, Direction face, List<Integer> runes, List<BlockPos> vaults) {
	public static final Codec<RunePanel> CODEC = RecordCodecBuilder.create(i -> i.group(
			BlockPos.CODEC.listOf().fieldOf("cells").forGetter(RunePanel::cells),
			Direction.CODEC.fieldOf("face").forGetter(RunePanel::face),
			Codec.INT.listOf().fieldOf("runes").forGetter(RunePanel::runes),
			BlockPos.CODEC.listOf().fieldOf("vaults").forGetter(RunePanel::vaults)).apply(i, RunePanel::new));


	/** The vaults' key: an item no survival player has, so the runes are the only way in. */
	public static ItemStack key() {
		ItemStack key = new ItemStack(Items.STRUCTURE_VOID);
		key.set(DataComponents.ITEM_NAME, Component.translatable("item." + BubbasTotemsArtifacts.MOD_ID + ".rune_seal"));
		return key;
	}

	/** A relic vault's vault config: its loot, the rune seal as key, and wide enough to wake for anyone in the room. */
	public static VaultConfig vaultConfig(ResourceKey<LootTable> loot) {
		return new VaultConfig(loot, RelicTuning.VAULT_ACTIVATION_RANGE, RelicTuning.VAULT_ACTIVATION_RANGE + 0.5, key(), java.util.Optional.empty());
	}

	/** Records the panel on a chunk (worldgen, for each chunk holding one of its cells). */
	public static void add(ChunkAccess chunk, RunePanel panel) {
		List<RunePanel> list = new ArrayList<>(chunk.getAttachedOrElse(ModAttachments.RUNE_PANELS, List.of()));
		list.add(panel);
		chunk.setAttached(ModAttachments.RUNE_PANELS, List.copyOf(list));
	}

	public boolean solved(Level level) {
		for (int i = 0; i < cells.size(); i++) {
			if (Runes.at(level, cells.get(i), face) != runes.get(i)) {
				return false;
			}
		}
		return true;
	}

	/** After a carving at {@code pos}: a solved panel's runes light and its vaults open for the carver; an unsolved one's go out. */
	public static void carved(ServerLevel level, Player player, BlockPos pos, Direction face) {
		List<RunePanel> panels = level.getChunkAt(pos).getAttached(ModAttachments.RUNE_PANELS);
		if (panels == null) {
			return;
		}
		for (RunePanel panel : panels) {
			if (panel.face != face || !panel.cells.contains(pos)) {
				continue;
			}
			boolean solved = panel.solved(level);
			panel.light(level, solved);
			if (solved) {
				panel.open(level, player);
			}
		}
	}

	/** Lights or puts out every cell's rune; each lit one is toward the panel's nearest vault (its enchanting particles fly there). */
	public void light(Level level, boolean lit) {
		for (BlockPos cell : cells) {
			BlockPos nearest = vaults.stream().min(java.util.Comparator.comparingDouble(v -> v.distSqr(cell))).orElse(null);
			Runes.light(level, cell, face, lit, nearest);
		}
	}

	private void open(ServerLevel level, Player player) {
		for (BlockPos pos : vaults) {
			if (level.getBlockEntity(pos) instanceof VaultBlockEntity vault && vault.getServerData() != null) {
				VaultBlockEntity.Server.tryInsertKey(level, pos, level.getBlockState(pos), vault.getConfig(), vault.getServerData(),
						vault.getSharedData(), player, key());
			}
		}
	}
}
