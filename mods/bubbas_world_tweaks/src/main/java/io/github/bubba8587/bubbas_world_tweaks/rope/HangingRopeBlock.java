// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.rope;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Free-hanging climbable Rope or Swinging Vine segment; right-clicking the bottom end grabs it to swing. */
public class HangingRopeBlock extends Block implements SimpleWaterloggedBlock {
	public static final BooleanProperty END = BooleanProperty.create("end");
	public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
	private static final VoxelShape ROPE_SHAPE = Block.box(6.0, 0.0, 6.0, 10.0, 16.0, 10.0);
	private static final VoxelShape VINE_SHAPE = Block.box(5.0, 0.0, 5.0, 11.0, 16.0, 11.0);
	private final boolean vine;

	public HangingRopeBlock(boolean vine, Properties properties) {
		super(properties);
		this.vine = vine;
		this.registerDefaultState(this.stateDefinition.any().setValue(END, false).setValue(WATERLOGGED, false));
	}

	public boolean isVine() {
		return this.vine;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(END, WATERLOGGED);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return this.vine ? VINE_SHAPE : ROPE_SHAPE;
	}

	@Override
	protected FluidState getFluidState(BlockState state) {
		return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
	}

	/** Whether a rope can hang through this block: air, water, or its own block. */
	public boolean canHangIn(BlockState state) {
		return state.isAir() || state.is(Blocks.WATER) || state.is(this);
	}

	/** This block as it hangs in the given spot: waterlogged in a water source. */
	public BlockState hangingIn(BlockState replaced, boolean end) {
		return this.defaultBlockState().setValue(END, end).setValue(WATERLOGGED, replaced.getFluidState().isSourceOfType(Fluids.WATER));
	}

	@Override
	protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return Shapes.empty();
	}

	@Override
	protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
		return new ItemStack(this.vine ? Ropes.SWINGING_VINE : Ropes.ROPE);
	}

	@Override
	protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		BlockState above = level.getBlockState(pos.above());
		return above.is(this) || Ropes.isValidAnchorBlock(above, this.vine);
	}

	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
			Direction dir, BlockPos neighborPos, BlockState neighborState, RandomSource random) {
		if (state.getValue(WATERLOGGED)) {
			ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
		}
		if (dir == Direction.UP && !state.canSurvive(level, pos)) {
			return state.getFluidState().createLegacyBlock();
		}
		if (dir == Direction.DOWN) {
			boolean isEnd = !neighborState.is(this);
			if (state.getValue(END) != isEnd) {
				return state.setValue(END, isEnd);
			}
		}
		return super.updateShape(state, level, ticks, pos, dir, neighborPos, neighborState, random);
	}

	@Override
	protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
		RopeAnchorEntity anchor = Ropes.findAnchorAbove(level, pos, this.vine);
		if (anchor != null) {
			anchor.cutAt(pos);
		}
		super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (!state.getValue(END)) {
			return InteractionResult.PASS;
		}
		if (level.isClientSide()) {
			return InteractionResult.SUCCESS;
		}
		RopeAnchorEntity anchor = Ropes.findAnchorAbove(level, pos, this.vine);
		if (anchor != null && anchor.startSwing(player)) {
			return InteractionResult.SUCCESS;
		}
		return InteractionResult.PASS;
	}
}
