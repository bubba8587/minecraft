// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.test;

import io.github.bubba8587.bubbas_totems_artifacts.chisel.ChiselPick;
import io.github.bubba8587.bubbas_totems_artifacts.chisel.ChiselTuning;
import io.github.bubba8587.bubbas_totems_artifacts.chisel.Runes;
import io.github.bubba8587.bubbas_totems_artifacts.registry.ModAttachments;
import io.github.bubba8587.bubbas_totems_artifacts.registry.ModComponents;
import io.github.bubba8587.bubbas_totems_artifacts.registry.ModItems;
import io.github.bubba8587.bubbas_totems_artifacts.relic.RunePanel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** The Chisel: carving, cycling, and runes going with their block. Milestone bodies; the core suite runs one. */
public class ChiselGameTest {
	/** Clicks cycle a face through every rune and back to blank; other faces stay; breaking the block clears it; None clears a face and a rune panel's cell. */
	public void chiselCyclesRunesAndBreakingClearsThem(GameTestHelper helper) {
		BlockPos rel = new BlockPos(2, 1, 2);
		helper.setBlock(rel, Blocks.STONE);
		ServerLevel level = helper.getLevel();
		BlockPos pos = helper.absolutePos(rel);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CHISEL));
		use(player, pos, Direction.NORTH);
		helper.assertTrue(Runes.at(level, pos, Direction.NORTH) == 0, "the first click carves rune 0");
		for (int k = 1; k < ChiselTuning.RUNES; k++) {
			use(player, pos, Direction.NORTH);
			helper.assertTrue(Runes.at(level, pos, Direction.NORTH) == k, "click " + (k + 1) + " carves rune " + k);
		}
		use(player, pos, Direction.NORTH);
		helper.assertTrue(Runes.at(level, pos, Direction.NORTH) == -1, "one past the last rune blanks the face");
		use(player, pos, Direction.NORTH);
		use(player, pos, Direction.UP);
		use(player, pos, Direction.UP);
		helper.assertTrue(Runes.at(level, pos, Direction.UP) == 1 && Runes.at(level, pos, Direction.NORTH) == 0, "faces keep their own runes");
		helper.setBlock(rel, Blocks.STONE_BRICKS);
		helper.assertTrue(Runes.at(level, pos, Direction.NORTH) == -1 && Runes.at(level, pos, Direction.UP) == -1,
				"a block replaced by another loses its runes");
		// A picked rune: one click carves it, the next blanks the face; back to cycling with no pick.
		io.github.bubba8587.bubbas_totems_artifacts.chisel.ChiselPick.choose(player.getMainHandItem(), 11);
		use(player, pos, Direction.NORTH);
		helper.assertTrue(Runes.at(level, pos, Direction.NORTH) == 11, "a chisel set to rune 11 carved " + Runes.at(level, pos, Direction.NORTH));
		use(player, pos, Direction.NORTH);
		helper.assertTrue(Runes.at(level, pos, Direction.NORTH) == -1, "a second click with the picked rune didn't blank it");
		ChiselPick.choose(player.getMainHandItem(), ChiselPick.CYCLE);
		use(player, pos, Direction.NORTH);
		helper.assertTrue(Runes.at(level, pos, Direction.NORTH) == 0, "set back to cycling, a click didn't carve rune 0");
		// None: each click clears the face, a blank one stays blank, other faces keep theirs.
		ChiselPick.choose(player.getMainHandItem(), 11);
		use(player, pos, Direction.NORTH);
		use(player, pos, Direction.UP);
		ChiselPick.choose(player.getMainHandItem(), ChiselPick.NONE);
		helper.assertTrue(ChiselPick.chosen(player.getMainHandItem()) == ChiselPick.NONE, "the Chisel holds None");
		use(player, pos, Direction.NORTH);
		helper.assertTrue(Runes.at(level, pos, Direction.NORTH) == -1, "None didn't clear rune 11");
		use(player, pos, Direction.NORTH);
		helper.assertTrue(Runes.at(level, pos, Direction.NORTH) == -1, "None on a blank face carved " + Runes.at(level, pos, Direction.NORTH));
		helper.assertTrue(Runes.at(level, pos, Direction.UP) == 11, "None on the north face touched the top");
		use(player, pos, Direction.UP);
		helper.assertTrue(Runes.at(level, pos, Direction.UP) == -1, "None didn't clear the top");
		// The saved pick: None and every rune load, an old save's rune too; past the last is refused.
		var codec = ModComponents.CHISEL_RUNE.codecOrThrow();
		for (int v = ChiselPick.NONE; v < ChiselTuning.RUNES; v++) {
			int value = v;
			var saved = codec.encodeStart(NbtOps.INSTANCE, value).getOrThrow();
			helper.assertTrue(codec.parse(NbtOps.INSTANCE, saved).result().filter(r -> r == value).isPresent(), "the pick " + value + " didn't round-trip");
		}
		helper.assertTrue(codec.parse(NbtOps.INSTANCE, IntTag.valueOf(ChiselTuning.RUNES)).error().isPresent()
				&& codec.parse(NbtOps.INSTANCE, IntTag.valueOf(ChiselPick.CYCLE)).error().isPresent(), "an out-of-range pick loaded");
		// A rune panel: solved, its runes light; None on one cell puts the other out.
		BlockPos a = helper.absolutePos(rel.west(1));
		BlockPos b = helper.absolutePos(rel.west(2));
		helper.setBlock(rel.west(1), Blocks.STONE);
		helper.setBlock(rel.west(2), Blocks.STONE);
		RunePanel panel = new RunePanel(java.util.List.of(a, b), Direction.NORTH, java.util.List.of(4, 9), java.util.List.of());
		var chunks = new java.util.LinkedHashSet<>(java.util.List.of(level.getChunkAt(a), level.getChunkAt(b)));
		var before = new java.util.HashMap<net.minecraft.world.level.chunk.LevelChunk, java.util.List<RunePanel>>();
		for (var chunk : chunks) {
			before.put(chunk, chunk.getAttached(ModAttachments.RUNE_PANELS));
			RunePanel.add(chunk, panel);
		}
		ChiselPick.choose(player.getMainHandItem(), 4);
		use(player, a, Direction.NORTH);
		ChiselPick.choose(player.getMainHandItem(), 9);
		use(player, b, Direction.NORTH);
		helper.assertTrue(lit(level, a) && lit(level, b), "the solved panel's runes aren't lit");
		ChiselPick.choose(player.getMainHandItem(), ChiselPick.NONE);
		use(player, a, Direction.NORTH);
		helper.assertTrue(Runes.at(level, a, Direction.NORTH) == -1 && !lit(level, b), "None on a solved panel's cell didn't put the panel out");
		for (var chunk : chunks) {
			if (before.get(chunk) == null) {
				chunk.removeAttached(ModAttachments.RUNE_PANELS);
			} else {
				chunk.setAttached(ModAttachments.RUNE_PANELS, before.get(chunk));
			}
		}
		ChiselPick.choose(player.getMainHandItem(), ChiselPick.CYCLE);
		for (var partial : java.util.List.of(Blocks.STONE_SLAB, Blocks.STONE_STAIRS, Blocks.OAK_FENCE)) {
			BlockPos side = rel.east(2);
			helper.setBlock(side, partial);
			use(player, helper.absolutePos(side), Direction.UP);
			helper.assertTrue(Runes.at(level, helper.absolutePos(side), Direction.UP) == -1, "a rune was carved on " + partial);
		}
		helper.succeed();
	}

	private static boolean lit(ServerLevel level, BlockPos pos) {
		var list = level.getChunkAt(pos).getAttached(ModAttachments.RUNES);
		return list != null && list.stream().anyMatch(c -> c.pos().equals(pos) && c.face() == Direction.NORTH && c.lit());
	}

	private static void use(Player player, BlockPos pos, Direction face) {
		Vec3 hit = Vec3.atCenterOf(pos).add(Vec3.atLowerCornerOf(face.getUnitVec3i()).scale(0.5));
		ItemStack stack = player.getMainHandItem();
		stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(hit, face, pos, false)));
	}
}
