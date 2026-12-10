// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.relic;

import io.github.bubba8587.bubbas_totems_artifacts.registry.ModAttachments;
import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.github.bubba8587.bubbas_totems_artifacts.BubbasTotemsArtifacts;
import io.github.bubba8587.bubbas_totems_artifacts.chisel.Runes;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.VaultBlock;
import net.minecraft.world.level.block.entity.vault.VaultBlockEntity;
import net.minecraft.world.level.block.entity.vault.VaultConfig;
import net.minecraft.world.level.block.entity.vault.VaultState;
import net.minecraft.world.level.block.state.BlockState;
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

	/** After a block's runes are cleared (broken, replaced, or reshaped): any panel watching it goes out if no longer solved. */
	public static void cleared(ServerLevel level, BlockPos pos) {
		List<RunePanel> panels = level.getChunkAt(pos).getAttached(ModAttachments.RUNE_PANELS);
		if (panels == null) {
			return;
		}
		for (RunePanel panel : panels) {
			if (panel.cells.contains(pos)) {
				panel.light(level, panel.solved(level));
			}
		}
	}

	/** Lights or puts out every cell's rune; each lit one is toward the panel's nearest vault (its enchanting particles fly there). */
	public void light(Level level, boolean lit) {
		java.util.Map<BlockPos, BlockPos> toward = new java.util.HashMap<>();
		for (BlockPos cell : cells) {
			toward.put(cell, vaults.stream().min(java.util.Comparator.comparingDouble(v -> v.distSqr(cell))).orElse(null));
		}
		Runes.lightAll(level, face, lit, toward, true);
	}

	/** A player using a vault whose panel is solved and lit: it opens for them, as a trial vault does for a key (once per player, vanilla's rewarded list). */
	public static boolean used(ServerLevel level, Player player, BlockPos vault) {
		for (net.minecraft.world.level.ChunkPos c : (Iterable<net.minecraft.world.level.ChunkPos>) net.minecraft.world.level.ChunkPos.rangeClosed(
				net.minecraft.world.level.ChunkPos.containing(vault), 1)::iterator) {
			List<RunePanel> panels = level.hasChunk(c.x(), c.z()) ? level.getChunk(c.x(), c.z()).getAttached(ModAttachments.RUNE_PANELS) : null;
			for (RunePanel panel : panels == null ? List.<RunePanel>of() : panels) {
				if (panel.vaults.contains(vault) && panel.solved(level)) {
					openOne(level, player, vault);
					return true;
				}
			}
		}
		return false;
	}

	private void open(ServerLevel level, Player player) {
		for (BlockPos pos : vaults) {
			openOne(level, player, pos);
		}
	}

	private static void openOne(ServerLevel level, Player player, BlockPos pos) {
		{
			BlockState state = level.getBlockState(pos);
			if (!(state.getBlock() instanceof VaultBlock) || !(level.getBlockEntity(pos) instanceof VaultBlockEntity vault) || vault.getServerData() == null) {
				return;
			}
			VaultState vs = state.getValue(VaultBlock.STATE);
			if (vs == VaultState.UNLOCKING || vs == VaultState.EJECTING) {
				return;
			}
			boolean woke = vs == VaultState.INACTIVE;
			BlockState active = woke ? state.setValue(VaultBlock.STATE, VaultState.ACTIVE) : state;
			if (woke) {
				level.setBlock(pos, active, Block.UPDATE_ALL);
			}
			VaultBlockEntity.Server.tryInsertKey(level, pos, active, vault.getConfig(), vault.getServerData(),
					vault.getSharedData(), player, key());
			BlockState after = level.getBlockState(pos);
			if (after.getBlock() instanceof VaultBlock && after.getValue(VaultBlock.STATE) == VaultState.UNLOCKING) {
				if (player instanceof ServerPlayer serverPlayer) {
					CriteriaTriggers.GENERATE_LOOT.trigger(serverPlayer, vault.getConfig().lootTable());
				}
			} else if (woke) {
				level.setBlock(pos, state, Block.UPDATE_ALL);
			}
		}
	}
}
