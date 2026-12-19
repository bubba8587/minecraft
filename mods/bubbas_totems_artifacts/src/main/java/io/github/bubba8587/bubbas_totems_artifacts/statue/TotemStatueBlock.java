// dte:C6,B15
package io.github.bubba8587.bubbas_totems_artifacts.statue;

import io.github.bubba8587.bubbas_totems_artifacts.registry.ModBlocks;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.phys.BlockHitResult;
import io.github.bubba8587.bubbas_totems_artifacts.seeking.SeekingMap;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import java.util.ArrayList;
import java.util.List;

/** A totem set down as a statue. */
public class TotemStatueBlock extends HorizontalDirectionalBlock {
	public static final EnumProperty<TotemType> TOTEM = EnumProperty.create("totem", TotemType.class);
	/** The statue. */
	private static final VoxelShape SHAPE = Block.column(10.0, 0.0, 16.0);

	public TotemStatueBlock(BlockBehaviour.Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(FACING, net.minecraft.core.Direction.NORTH));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, TOTEM);
	}

	/** Which totem this statue shows. */
	public static TotemType type(BlockState state) {
		return state.getValue(TOTEM);
	}

	/** The statue state for type. */
	public static BlockState stateFor(TotemType type) {
		return ModBlocks.TOTEM_STATUE.defaultBlockState().setValue(TOTEM, type);
	}

	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
		if (!level.isClientSide() && StatueEffects.pulses(type(state))) {
			level.scheduleTick(pos, this, 1);
		}
	}

	@Override
	protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		TotemType type = type(state);
		if (StatueEffects.pulses(type)) {
			StatueEffects.pulse(level, pos, type);
			level.scheduleTick(pos, this, io.github.bubba8587.bubbas_totems_artifacts.totems.TotemsTuning.STATUE_PULSE_TICKS);
		}
	}

	@Override
	protected boolean isRandomlyTicking(BlockState state) {
		return StatueEffects.pulses(type(state));
	}

	@Override
	protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		if (!level.getBlockTicks().hasScheduledTick(pos, this)) {
			level.scheduleTick(pos, this, 1);
		}
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
		if (type(state) != TotemType.SEEKING || !SeekingMap.accepts(stack)) {
			return InteractionResult.TRY_WITH_EMPTY_HAND;
		}
		if (level instanceof ServerLevel serverLevel) {
			return SeekingMap.insert(serverLevel, pos, player, hand) ? InteractionResult.SUCCESS : InteractionResult.FAIL;
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (type(state) == TotemType.CLEAR_SKIES) {
			boolean ended = level instanceof ServerLevel server && player instanceof ServerPlayer clicker
					? io.github.bubba8587.bubbas_totems_artifacts.skies.StormEnding.byStatue(server, pos, clicker)
					: level.isRaining();
			return ended ? InteractionResult.SUCCESS : InteractionResult.PASS;
		}
		if (type(state) != TotemType.WARDING) {
			return InteractionResult.PASS;
		}
		if (player instanceof ServerPlayer serverPlayer) {
			io.github.bubba8587.bubbas_totems_artifacts.warding.WardLinks.show(serverPlayer, pos);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
		StatueEffects.removed(level, pos, type(state));
		io.github.bubba8587.bubbas_totems_artifacts.thebeginning.BeginningSanctuary.onStatueRemoved(level, pos);
	}

	/** The loot table's totem, as the totem it was set down from when that carried data (StatueStacks). */
	@Override
	protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
		List<ItemStack> drops = super.getDrops(state, params);
		Vec3 origin = params.getOptionalParameter(LootContextParams.ORIGIN);
		if (origin == null) {
			return drops;
		}
		ItemStack kept = StatueStacks.take(params.getLevel(), BlockPos.containing(origin));
		if (kept == null || !kept.is(type(state).item())) {
			return drops;
		}
		List<ItemStack> out = new ArrayList<>(drops);
		for (int i = 0; i < out.size(); i++) {
			if (out.get(i).is(kept.getItem())) {
				out.set(i, kept);
				break;
			}
		}
		return out;
	}

	/** Pick block: the statue's totem. */
	@Override
	protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
		return new ItemStack(type(state).item());
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

	/** Stands on a floor, like a torch: the block below holds up its middle. */
	@Override
	protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		return canSupportCenter(level, pos.below(), Direction.UP);
	}

	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction directionToNeighbour,
			BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
		return directionToNeighbour == Direction.DOWN && !canSurvive(state, level, pos)
				? Blocks.AIR.defaultBlockState()
				: super.updateShape(state, level, ticks, pos, directionToNeighbour, neighbourPos, neighbourState, random);
	}

	/** A totem item used on a block: sneaking sets down its statue (off hand only with an empty main hand; never while gliding). */
	public static InteractionResult placeFrom(UseOnContext use, TotemType type) {
		Player player = use.getPlayer();
		if (player == null || !player.isSecondaryUseActive() || player.isFallFlying()
				|| (use.getHand() == InteractionHand.OFF_HAND && !player.getMainHandItem().isEmpty())) {
			return InteractionResult.PASS;
		}
		BlockPlaceContext context = new BlockPlaceContext(use);
		if (!context.canPlace()) {
			return InteractionResult.FAIL;
		}
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		if (!player.getAbilities().mayBuild || !player.mayUseItemAt(pos, use.getClickedFace(), use.getItemInHand())) {
			return InteractionResult.FAIL;
		}
		// In The Beginning only the server knows whether this plinth takes this totem: the client doesn't guess
		if (level.isClientSide() && io.github.bubba8587.bubbas_totems_artifacts.thebeginning.BeginningTuning.isBeginning(level)) {
			return InteractionResult.SUCCESS;
		}
		if (level instanceof ServerLevel serverLevel && !io.github.bubba8587.bubbas_totems_artifacts.thebeginning.BeginningSanctuary.canPlaceStatue(
				serverLevel, pos, type, player instanceof ServerPlayer sp ? sp : null)) {
			if (player instanceof ServerPlayer sp) {
				sp.containerMenu.sendAllDataToRemote();
			}
			return InteractionResult.FAIL;
		}
		BlockState state = stateFor(type).setValue(FACING, context.getHorizontalDirection().getOpposite());
		if (!state.canSurvive(level, pos) || !level.isUnobstructed(state, pos, CollisionContext.placementContext(player))
				|| !level.setBlock(pos, state, Block.UPDATE_ALL_IMMEDIATE)) {
			return InteractionResult.FAIL;
		}
		ItemStack stack = context.getItemInHand();
		if (!level.isClientSide()) {
			StatueStacks.put(level, pos, stack);
		}
		if (player instanceof ServerPlayer serverPlayer) {
			CriteriaTriggers.PLACED_BLOCK.trigger(serverPlayer, pos, stack);
		}
		if (level instanceof ServerLevel serverLevel) {
			io.github.bubba8587.bubbas_totems_artifacts.thebeginning.BeginningSanctuary.onStatuePlaced(serverLevel, pos, type);
		}
		BlockSoundSet sound = state.getSounds(level);
		sound.placeSound().ifPresent(s -> level.playSound(player, pos, s, SoundSource.BLOCKS, (sound.volume() + 1.0F) / 2.0F, sound.pitch() * 0.8F));
		level.gameEvent(GameEvent.BLOCK_PLACE, pos, GameEvent.Context.of(player, state));
		stack.consume(1, player);
		return InteractionResult.SUCCESS;
	}
}
