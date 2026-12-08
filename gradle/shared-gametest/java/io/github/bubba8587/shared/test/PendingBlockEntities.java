// dte:A2
package io.github.bubba8587.shared.test;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.LevelChunk;

/** A worldgen pending block entity planted where a command build will go, and the check that the build left none. */
public final class PendingBlockEntities {
	private PendingBlockEntities() {
	}

	/**
	 * Puts a sculk sensor at {@code pos} whose block entity is still a pending tag, as an unticked worldgen chunk holds it;
	 * the block there is put back when the test is done. Plant it where the build leaves the block alone (under the
	 * piece's box, in one of its chunks), so only the build's promotion can make it real.
	 */
	public static LevelChunk plant(GameTestHelper helper, BlockPos pos) {
		ServerLevel level = helper.getLevel();
		LevelChunk chunk = level.getChunkAt(pos);
		net.minecraft.world.level.block.state.BlockState was = level.getBlockState(pos);
		TestCleanup.whenDone(helper, () -> level.setBlock(pos, was, Block.UPDATE_CLIENTS));
		level.setBlock(pos, Blocks.SCULK_SENSOR.defaultBlockState(), Block.UPDATE_CLIENTS);
		chunk.removeBlockEntity(pos);
		CompoundTag tag = new CompoundTag();
		tag.putInt("x", pos.getX());
		tag.putInt("y", pos.getY());
		tag.putInt("z", pos.getZ());
		tag.putString("id", "DUMMY");
		chunk.setBlockEntityNbt(tag);
		helper.assertTrue(left(chunk) > 0, "set up: a pending block entity at " + pos);
		return chunk;
	}

	/** Fails when {@code chunk} still holds a pending block entity. */
	public static void assertNoneLeft(GameTestHelper helper, LevelChunk chunk) {
		helper.assertTrue(left(chunk) == 0, left(chunk) + " pending block entities left in " + chunk.getPos());
	}

	private static int left(LevelChunk chunk) {
		return chunk.getBlockEntitiesPos().size() - chunk.getBlockEntities().size();
	}
}
