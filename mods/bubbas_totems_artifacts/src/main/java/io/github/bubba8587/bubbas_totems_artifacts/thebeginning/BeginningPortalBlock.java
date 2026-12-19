// dte:C6,B15
package io.github.bubba8587.bubbas_totems_artifacts.thebeginning;

import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Portal;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * Pure luminous white portal pane inside a lit 14-rune Beginning Gate (B15 justified block,
 * specs/totems-artifacts/the-beginning.md).
 */
public class BeginningPortalBlock extends Block implements Portal {
	public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
	private static final Map<Direction.Axis, VoxelShape> SHAPES = Shapes.rotateHorizontalAxis(Block.column(4.0, 16.0, 0.0, 16.0));

	public BeginningPortalBlock(BlockBehaviour.Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.X));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(AXIS);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPES.get(state.getValue(AXIS));
	}

	@Override
	protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
		return new ItemStack(io.github.bubba8587.bubbas_totems_artifacts.registry.ModItems.TOTEM_OF_UNENDING);
	}

	@Override
	protected BlockState rotate(BlockState state, Rotation rotation) {
		return switch (rotation) {
			case COUNTERCLOCKWISE_90, CLOCKWISE_90 -> switch (state.getValue(AXIS)) {
				case X -> state.setValue(AXIS, Direction.Axis.Z);
				case Z -> state.setValue(AXIS, Direction.Axis.X);
				default -> state;
			};
			default -> state;
		};
	}

	@Override
	protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity,
			InsideBlockEffectApplier effectApplier, boolean isPrecise) {
		// Players only: mobs, Echoes and vehicles stay on their side
		if (entity instanceof Player && entity.canUsePortal(false)) {
			entity.setAsInsidePortal(this, pos);
		}
	}

	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
			Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
		// A changed neighbour (explosion, piston, fire) re-checks the frame next tick
		ticks.scheduleTick(pos, this, 1);
		return state;
	}

	@Override
	protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		BeginningGates.checkPortal(level, pos);
	}

	@Override
	public int getPortalTransitionTime(ServerLevel level, Entity entity) {
		if (entity instanceof Player player && (player.isCreative() || player.isSpectator())) {
			return 0;
		}
		return BeginningTuning.PORTAL_TRANSITION_TICKS;
	}

	@Override
	public Portal.Transition getLocalTransition() {
		return Portal.Transition.NONE;
	}

	@Override
	public @Nullable TeleportTransition getPortalDestination(ServerLevel currentLevel, Entity entity, BlockPos portalEntryPos) {
		if (BeginningTuning.isBeginning(currentLevel)) {
			return leaveBeginning(currentLevel, entity, portalEntryPos);
		}
		return enterBeginning(currentLevel, entity, portalEntryPos);
	}

	private @Nullable TeleportTransition enterBeginning(ServerLevel currentLevel, Entity entity, BlockPos portalEntryPos) {
		ServerLevel beginning = BeginningSanctuary.level(currentLevel.getServer());
		if (beginning == null) {
			return null;
		}
		Identifier sourceDim = currentLevel.dimension().identifier();
		boolean pocket = BeginningState.get(currentLevel.getServer()).isTempPortalBlock(sourceDim, portalEntryPos);
		if (!pocket && !BeginningGates.checkPortal(currentLevel, portalEntryPos)) {
			return null;
		}
		BeginningSanctuary.onDimensionLinked(currentLevel.getServer(), sourceDim, portalEntryPos, entity.getUUID(), pocket);

		BeginningSanctuaryBuilder.CardinalGate gate = BeginningSanctuaryBuilder.gateForDimension(sourceDim);
		BlockPos landing = gate != null ? gate.landingPos() : BeginningSanctuaryBuilder.PLAZA_SPAWN;
		float yaw = gate != null ? gate.frontFace().toYRot() : 180.0F;
		Vec3 dest = new Vec3(landing.getX() + 0.5, landing.getY() + 0.1, landing.getZ() + 0.5);
		return new TeleportTransition(beginning, dest, Vec3.ZERO, yaw, 0.0F,
				BeginningPortalBlock.PLAY_ARRIVAL.then(TeleportTransition.PLACE_PORTAL_TICKET).then(e -> {
					if (e instanceof net.minecraft.server.level.ServerPlayer sp) {
						io.github.bubba8587.bubbas_totems_artifacts.advancement.EventTrigger.award(sp, "enter_the_beginning");
						if (!BeginningTuning.OVERWORLD_ID.equals(sourceDim)) {
							io.github.bubba8587.bubbas_totems_artifacts.advancement.EventTrigger.award(sp, "link_another_dimension");
						}
					}
				}));
	}

	private @Nullable TeleportTransition leaveBeginning(ServerLevel beginning, Entity entity, BlockPos portalEntryPos) {
		BeginningSanctuaryBuilder.CardinalGate gate = BeginningSanctuaryBuilder.gateForInterior(portalEntryPos);
		if (gate == null) {
			return null;
		}
		ResourceKey<Level> targetKey = ResourceKey.create(Registries.DIMENSION, gate.dimensionId());
		ServerLevel targetLevel = beginning.getServer().getLevel(targetKey);
		if (targetLevel == null) {
			return null;
		}
		BeginningState state = BeginningState.get(beginning.getServer());
		BlockPos own = state.getReturnGate(entity.getUUID(), gate.dimensionId());
		BlockPos shared = state.getReturnGate(gate.dimensionId());
		BlockPos destPos = own != null ? safeExitNear(targetLevel, own) : null;
		if (destPos == null && shared != null && !shared.equals(own)) {
			destPos = safeExitNear(targetLevel, shared);
		}
		if (destPos == null) {
			destPos = fallbackExit(targetLevel, entity);
		}
		Vec3 dest = new Vec3(destPos.getX() + 0.5, destPos.getY() + 0.1, destPos.getZ() + 0.5);
		return new TeleportTransition(targetLevel, dest, Vec3.ZERO, entity.getYRot(), entity.getXRot(),
				BeginningPortalBlock.PLAY_ARRIVAL.then(TeleportTransition.PLACE_PORTAL_TICKET));
	}

	/** A safe standing spot beside the return gate (or in it), or null when there is none (the gate was buried or flooded). */
	public static @Nullable BlockPos safeExitNear(ServerLevel level, BlockPos gatePos) {
		// Step down to floor level of the portal interior if we recorded an upper interior block
		BlockPos base = gatePos;
		for (int i = 0; i < 3; i++) {
			if (level.getBlockState(base.below()).is(net.minecraft.world.level.block.Blocks.AIR)
					|| level.getBlockState(base.below()).is(thisBlock())) {
				base = base.below();
			} else {
				break;
			}
		}
		for (Direction dir : Direction.Plane.HORIZONTAL) {
			BlockPos beside = base.relative(dir);
			if (isSafe(level, beside)) {
				return beside;
			}
		}
		return isSafe(level, base) ? base : null;
	}

	/** No gate to come out of: the End's spawn platform (as an End portal makes it), else the first safe spot down the spawn column. */
	private static BlockPos fallbackExit(ServerLevel level, Entity entity) {
		if (level.dimension() == Level.END) {
			BlockPos spawn = ServerLevel.END_SPAWN_POINT;
			if (!entity.isSpectator()) {
				net.minecraft.world.level.levelgen.feature.EndPlatformFeature.createEndPlatform(level, spawn.below(), true);
			}
			return spawn;
		}
		BlockPos spawn = level.getRespawnData().pos();
		int top = level.dimensionType().hasCeiling() ? level.getMinY() + level.dimensionType().logicalHeight() - 2
				: level.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, spawn).getY();
		for (int y = top; y > level.getMinY(); y--) {
			BlockPos feet = new BlockPos(spawn.getX(), y, spawn.getZ());
			if (isSafe(level, feet)) {
				return feet;
			}
		}
		return new BlockPos(spawn.getX(), top, spawn.getZ());
	}

	private static Block thisBlock() {
		return io.github.bubba8587.bubbas_totems_artifacts.registry.ModBlocks.BEGINNING_PORTAL;
	}

	/** Room to stand (no collision, no fluid, feet and head) on a sturdy floor. */
	private static boolean isSafe(ServerLevel level, BlockPos feet) {
		BlockPos head = feet.above();
		BlockPos floor = feet.below();
		return level.getBlockState(feet).getCollisionShape(level, feet).isEmpty() && level.getFluidState(feet).isEmpty()
				&& level.getBlockState(head).getCollisionShape(level, head).isEmpty() && level.getFluidState(head).isEmpty()
				&& level.getBlockState(floor).isFaceSturdy(level, floor, Direction.UP);
	}

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		if (random.nextInt(4) == 0) {
			double x = pos.getX() + random.nextDouble();
			double y = pos.getY() + random.nextDouble();
			double z = pos.getZ() + random.nextDouble();
			level.addParticle(ParticleTypes.END_ROD, x, y, z, 0.0, 0.02, 0.0);
		}
		if (random.nextInt(8) == 0) {
			double x = pos.getX() + random.nextDouble();
			double y = pos.getY() + random.nextDouble();
			double z = pos.getZ() + random.nextDouble();
			level.addParticle(ParticleTypes.ENCHANT, x, y, z, (random.nextDouble() - 0.5) * 0.2, 0.05, (random.nextDouble() - 0.5) * 0.2);
		}
	}

	/** The arrival sound, as a post-teleport step. */
	public static final net.minecraft.world.level.portal.TeleportTransition.PostTeleportTransition PLAY_ARRIVAL = BeginningPortalBlock::playArrival;

	/** Arriving through a Beginning gate: a beacon's swell, for the traveler alone (vanilla's portal travel sound is sent the same way). */
	public static void playArrival(net.minecraft.world.entity.Entity entity) {
		if (entity instanceof net.minecraft.server.level.ServerPlayer player) {
			player.connection.send(new net.minecraft.network.protocol.game.ClientboundSoundPacket(
					net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.wrapAsHolder(net.minecraft.sounds.SoundEvents.BEACON_ACTIVATE),
					net.minecraft.sounds.SoundSource.AMBIENT, player.getX(), player.getY(), player.getZ(),
					BeginningTuning.GATE_ARRIVE_VOLUME, BeginningTuning.GATE_ARRIVE_PITCH, player.getRandom().nextLong()));
		}
	}
}
