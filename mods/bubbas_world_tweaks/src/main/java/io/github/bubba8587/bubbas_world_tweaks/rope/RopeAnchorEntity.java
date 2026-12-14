// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.rope;

import org.joml.Vector3f;
import org.joml.Vector3fc;
import java.util.UUID;

import io.github.bubba8587.bubbas_world_tweaks.WorldTweaksTuning;
import net.minecraft.util.Mth;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.TripWireHookBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Invisible anchor controller for a hanging, swinging, or spanned Rope / Swinging Vine. */
public class RopeAnchorEntity extends Entity {
	public static final byte MODE_HANGING = 0;
	public static final byte MODE_SWINGING = 1;
	public static final byte MODE_SPANNED = 2;
	public static final byte MODE_SETTLING = 3;
	private static final EntityDimensions SETTLING_GRAB = EntityDimensions.fixed(0.9F, 1.2F);

	private static final EntityDataAccessor<Boolean> DATA_VINE = SynchedEntityData.defineId(RopeAnchorEntity.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Byte> DATA_MODE = SynchedEntityData.defineId(RopeAnchorEntity.class, EntityDataSerializers.BYTE);
	private static final EntityDataAccessor<Integer> DATA_LENGTH = SynchedEntityData.defineId(RopeAnchorEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<BlockPos> DATA_ANCHOR = SynchedEntityData.defineId(RopeAnchorEntity.class, EntityDataSerializers.BLOCK_POS);
	private static final EntityDataAccessor<BlockPos> DATA_FAR_ANCHOR = SynchedEntityData.defineId(RopeAnchorEntity.class, EntityDataSerializers.BLOCK_POS);
	private static final EntityDataAccessor<Integer> DATA_HOLDER_ID = SynchedEntityData.defineId(RopeAnchorEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Vector3fc> DATA_RELEASE = SynchedEntityData.defineId(RopeAnchorEntity.class, EntityDataSerializers.VECTOR3);

	private int breakChance;
	private boolean natural;
	private int swungTicks;
	private int swingTicks;
	private boolean breakRolled;
	private int deployedCount;
	private boolean redeployOnLoad;
	private boolean clearing;
	private int settleTicks;
	private int tautTick = -1000;
	private double grip = -1.0;
	private byte lastMode = -1;
	private int hangOverlap;
	private int releasedTick = -1000;
	private static final Vec3 DOWN = new Vec3(0.0, -1.0, 0.0);
	private @Nullable Vec3 tailEnd;
	private Vec3 tailEndO = Vec3.ZERO;
	private Vec3 tailDirection = DOWN;
	private Vec3 tailDirectionO = DOWN;
	private double holderSpeed;
	private int paidLength;
	private int paidOnNatural;
	private @Nullable UUID holderUuid;

	public RopeAnchorEntity(EntityType<? extends RopeAnchorEntity> type, Level level) {
		super(type, level);
		this.noPhysics = true;
		this.setNoGravity(true);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(DATA_VINE, false);
		builder.define(DATA_MODE, MODE_HANGING);
		builder.define(DATA_LENGTH, WorldTweaksTuning.ROPE_SEGMENT_LENGTH);
		builder.define(DATA_ANCHOR, BlockPos.ZERO);
		builder.define(DATA_FAR_ANCHOR, BlockPos.ZERO);
		builder.define(DATA_HOLDER_ID, -1);
		builder.define(DATA_RELEASE, new Vector3f());
	}

	public void configure(BlockPos anchor, boolean vine, int length, int breakChance, boolean natural) {
		BlockPos imm = anchor.immutable();
		this.entityData.set(DATA_ANCHOR, imm);
		this.entityData.set(DATA_VINE, vine);
		this.entityData.set(DATA_LENGTH, Math.max(2, Math.min(WorldTweaksTuning.ROPE_MAX_LENGTH, length)));
		this.entityData.set(DATA_MODE, MODE_HANGING);
		this.entityData.set(DATA_FAR_ANCHOR, imm);
		this.entityData.set(DATA_HOLDER_ID, -1);
		this.breakChance = breakChance;
		this.natural = natural;
		this.paidLength = this.ropeLength();
		this.paidOnNatural = 0;
		this.setPos(imm.getX() + 0.5, imm.getY() + 0.5, imm.getZ() + 0.5);
	}

	public boolean isVine() {
		return this.entityData.get(DATA_VINE);
	}

	public byte mode() {
		return this.entityData.get(DATA_MODE);
	}

	public int ropeLength() {
		return this.entityData.get(DATA_LENGTH);
	}

	public BlockPos anchorPos() {
		return this.entityData.get(DATA_ANCHOR);
	}

	public BlockPos farAnchorPos() {
		return this.entityData.get(DATA_FAR_ANCHOR);
	}

	public int holderId() {
		return this.entityData.get(DATA_HOLDER_ID);
	}

	public int breakChance() {
		return this.breakChance;
	}

	/** Counts one more tick of its holder swinging on it, and says whether that makes a real swing. */
	public boolean countSwingTick() {
		return ++this.swungTicks == WorldTweaksTuning.ROPE_SWING_ADVANCEMENT_TICKS;
	}

	public boolean isNatural() {
		return this.natural;
	}

	public Vec3 anchorPoint() {
		return anchorPointOf(this.level(), this.anchorPos());
	}

	public Vec3 farAnchorPoint() {
		return anchorPointOf(this.level(), this.farAnchorPos());
	}

	public static Vec3 anchorPointOf(Level level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if (state.is(Blocks.TRIPWIRE_HOOK)) {
			return new Vec3(pos.getX() + 0.5, pos.getY() + 0.28, pos.getZ() + 0.5);
		}
		return new Vec3(pos.getX() + 0.5, pos.getY() + 0.08, pos.getZ() + 0.5);
	}

	public HangingRopeBlock ropeBlock() {
		return (HangingRopeBlock) (this.isVine() ? Ropes.HANGING_VINE : Ropes.HANGING_ROPE);
	}

	/** Extends a hanging rope/vine by one segment (8 blocks). Returns true if extended. */
	public boolean extend() {
		if (this.mode() != MODE_HANGING) {
			return false;
		}
		int cur = this.ropeLength();
		if (this.deployedCount < cur) {
			this.deployHanging();
		}
		if (cur >= WorldTweaksTuning.ROPE_MAX_LENGTH || this.deployedCount < cur || !this.roomBelowEnd()) {
			return false;
		}
		this.entityData.set(DATA_LENGTH, Math.min(WorldTweaksTuning.ROPE_MAX_LENGTH, cur + WorldTweaksTuning.ROPE_SEGMENT_LENGTH));
		if (this.natural) {
			this.paidOnNatural += WorldTweaksTuning.ROPE_SEGMENT_LENGTH;
		} else {
			this.paidLength = Math.max(this.paidLength, cur) + WorldTweaksTuning.ROPE_SEGMENT_LENGTH;
		}
		this.deployHanging();
		return true;
	}

	/** Whether the block under the rope's lowest hanging block is free for more rope. */
	private boolean roomBelowEnd() {
		BlockPos next = this.anchorPos().below(this.deployedCount + 1);
		if (next.getY() < this.level().getMinY()) {
			return false;
		}
		BlockState below = this.level().getBlockState(next);
		return below.isAir() || below.is(Blocks.WATER);
	}

	public void deployHanging() {
		if (this.level().isClientSide()) {
			return;
		}
		this.clearHanging();
		this.goHome();
		BlockPos start = this.anchorPos().below();
		HangingRopeBlock block = this.ropeBlock();
		int len = this.ropeLength();
		int placed = 0;
		for (int i = 0; i < len; i++) {
			BlockPos p = start.below(i);
			if (p.getY() < this.level().getMinY()) {
				break;
			}
			BlockState cur = this.level().getBlockState(p);
			if (!block.canHangIn(cur)) {
				break;
			}
			this.level().setBlock(p, block.hangingIn(cur, false), Block.UPDATE_ALL);
			placed++;
		}
		if (placed > 0) {
			BlockPos bottom = start.below(placed - 1);
			this.level().setBlock(bottom, this.level().getBlockState(bottom).setValue(HangingRopeBlock.END, true), Block.UPDATE_ALL);
		}
		this.deployedCount = placed;
		this.setHookState(this.anchorPos(), true);
	}

	/** Removes all deployed vertical rope blocks beneath anchorPos. */
	public void clearHanging() {
		if (this.level().isClientSide()) {
			return;
		}
		BlockPos start = this.anchorPos().below();
		HangingRopeBlock block = this.ropeBlock();
		int limit = Math.max(this.deployedCount, this.ropeLength()) + 2;
		this.clearing = true;
		for (int i = 0; i < limit; i++) {
			BlockPos p = start.below(i);
			BlockState hanging = this.level().getBlockState(p);
			if (hanging.is(block)) {
				this.level().setBlock(p, hanging.getFluidState().createLegacyBlock(), Block.UPDATE_ALL);
			} else if (i >= this.deployedCount) {
				break;
			}
		}
		this.clearing = false;
		this.deployedCount = 0;
	}

	/** A hanging block of this rope was broken: the rope ends above it from now on. */
	public void cutAt(BlockPos broken) {
		if (this.clearing || this.mode() != MODE_HANGING) {
			return;
		}
		int kept = this.anchorPos().getY() - 1 - broken.getY();
		if (kept < 0 || kept >= this.deployedCount) {
			return;
		}
		if (kept == 0) {
			this.gather(null);
			return;
		}
		this.entityData.set(DATA_LENGTH, kept);
		this.deployedCount = kept;
	}

	/** Whether this player may take this rope now: not a spectator, riding or asleep, and not holding another rope. */
	private boolean canTake(Player player) {
		if (this.level().isClientSide() || !EntitySelector.NO_SPECTATORS.test(player) || player.isPassenger() || player.isSleeping()) {
			return false;
		}
		RopeAnchorEntity existing = RopeSwingPhysics.activeSwing(player);
		return existing == null || existing == this;
	}

	/** Grabs the rope/vine end so the given player begins swinging from anchorPos. */
	public boolean startSwing(Player player) {
		if (!this.canTake(player)) {
			return false;
		}
		if (RopeSwingPhysics.activeSwing(player) == null) {
			this.swungTicks = 0;
		}
		Vec3 hands = player.position().add(0.0, player.getBbHeight() * 0.75, 0.0);
		boolean inReach = hands.distanceTo(this.anchorPoint()) <= this.heldLength() + WorldTweaksTuning.ROPE_GRAB_REACH;
		if (!inReach && this.mode() != MODE_SPANNED) {
			return false;
		}
		if (this.mode() == MODE_HANGING) {
			this.clearHanging();
		} else if (this.mode() == MODE_SPANNED) {
			Vec3 farOffset = this.farAnchorPoint().subtract(this.anchorPoint());
			this.setHookState(this.farAnchorPos(), false);
			this.entityData.set(DATA_FAR_ANCHOR, this.anchorPos());
			if (!inReach) {
				// Unhooked from too far off to hold: the end drops and sways down
				this.goHome();
				this.settleFrom(farOffset.length() > this.heldLength() ? farOffset.normalize().scale(this.heldLength()) : farOffset);
				this.level().playSound(null, player.blockPosition(), this.isVine() ? SoundEvents.VINE.stepSound().orElseThrow().value() : SoundEvents.LEAD_TIED, SoundSource.PLAYERS, 0.8F, 1.1F);
				return true;
			}
		}
		RopeSwingPhysics.endGlide(player);
		this.goHome();
		this.entityData.set(DATA_MODE, MODE_SWINGING);
		this.entityData.set(DATA_HOLDER_ID, player.getId());
		this.holderUuid = player.getUUID();
		this.swingTicks = 0;
		this.breakRolled = false;
		this.tautTick = -1000;
		this.grip = -1.0;
		this.holderSpeed = 0.0;
		RopeSwingPhysics.registerSwing(player, this);
		this.level().playSound(null, player.blockPosition(), this.isVine() ? SoundEvents.VINE.stepSound().orElseThrow().value() : SoundEvents.LEAD_TIED, SoundSource.PLAYERS, 0.8F, 1.1F);
		return true;
	}

	/** Detaches a specific end of a SPANNED rope so the player swings from the opposite anchor. */
	public boolean detachEndToSwing(BlockPos clickedAnchor, Player player) {
		if (this.mode() != MODE_SPANNED || !this.canTake(player)) {
			return false;
		}
		if (clickedAnchor.equals(this.anchorPos())) {
			// Flip anchor so the far end becomes the pivot
			BlockPos pivot = this.farAnchorPos();
			this.setHookState(clickedAnchor, false);
			this.entityData.set(DATA_ANCHOR, pivot);
			this.entityData.set(DATA_FAR_ANCHOR, pivot);
			this.setPos(pivot.getX() + 0.5, pivot.getY() + 0.5, pivot.getZ() + 0.5);
		}
		return this.startSwing(player);
	}

	/** How far down the rope the holder's hands are (blocks from the anchor), or below zero before the first swing tick. */
	public double grip() {
		return this.grip;
	}

	public void setGrip(double grip) {
		this.grip = grip;
	}

	/** This client's own player has leapt off; the rope stops holding them at once, before the server says so. */
	public void releaseLocally() {
		this.releasedTick = this.tickCount;
	}

	public boolean releasedLocally() {
		return this.tickCount - this.releasedTick <= WorldTweaksTuning.ROPE_LOCAL_RELEASE_TICKS;
	}

	/** Client: just turned back into blocks, the rope is still drawn over them for a moment so nothing blinks. */
	public boolean overlappingItsBlocks() {
		return this.mode() == MODE_HANGING && this.hangOverlap > 0;
	}

	/** The holder's sideways speed last tick (blocks a tick). */
	public double holderSpeed() {
		return this.holderSpeed;
	}

	public void setHolderSpeed(double speed) {
		this.holderSpeed = speed;
	}

	/** The rope went taut under an airborne holder this tick. */
	public void markTaut() {
		this.tautTick = this.tickCount;
	}

	/** The rope has carried its holder's weight within the last few ticks. */
	public boolean bearingWeight() {
		return this.tickCount - this.tautTick <= WorldTweaksTuning.ROPE_TAUT_MEMORY_TICKS;
	}

	/** Whether the holder pressed jump this tick, having not held it the tick before. */

	/** Releases the currently swinging player and returns the rope to hanging mode. */
	public void stopSwing() {
		if (this.mode() != MODE_SWINGING) {
			return;
		}
		Entity holder = this.level().getEntity(this.holderId());
		if (holder instanceof Player player) {
			RopeSwingPhysics.unregisterSwing(player);
		}
		this.entityData.set(DATA_HOLDER_ID, -1);
		this.holderUuid = null;
		this.swingTicks = 0;
		if (this.level().isClientSide()) {
			return;
		}
		this.settleFrom(holder == null ? Vec3.ZERO : holder.getRopeHoldPosition(1.0F).subtract(this.anchorPoint()));
	}

	/** Lets the loose end go from {@code offset} off the anchor: it sways back, or hangs at once if it is near enough vertical. */
	public void settleFrom(Vec3 offset) {
		if (offset.horizontalDistanceSqr() < WorldTweaksTuning.ROPE_SETTLE_MIN_SWAY * WorldTweaksTuning.ROPE_SETTLE_MIN_SWAY) {
			this.entityData.set(DATA_MODE, MODE_HANGING);
			this.deployHanging();
			return;
		}
		this.clearHanging();
		this.entityData.set(DATA_RELEASE, new Vector3f((float) offset.x, (float) offset.y, (float) offset.z));
		this.settleTicks = 0;
		this.entityData.set(DATA_MODE, MODE_SETTLING);
		this.setHookState(this.anchorPos(), true);
	}

	/** Back to its place on the anchor block (settling, it rides the loose end so the end can be grabbed). */
	private void goHome() {
		BlockPos anchor = this.anchorPos();
		this.setPos(anchor.getX() + 0.5, anchor.getY() + 0.5, anchor.getZ() + 0.5);
	}

	@Override
	public EntityDimensions getDimensions(Pose pose) {
		return this.mode() == MODE_SETTLING ? SETTLING_GRAB : super.getDimensions(pose);
	}

	@Override
	public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
		super.onSyncedDataUpdated(accessor);
		if (DATA_MODE.equals(accessor)) {
			byte now = this.mode();
			this.hangOverlap = now == MODE_HANGING && (this.lastMode == MODE_SETTLING || this.lastMode == MODE_SWINGING)
					? WorldTweaksTuning.ROPE_HANG_OVERLAP_TICKS : 0;
			this.lastMode = now;
			this.grip = -1.0;
			this.releasedTick = -1000;
			this.refreshDimensions();
		}
	}

	@Override
	public boolean isPickable() {
		return this.mode() == MODE_SETTLING;
	}

	@Override
	public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
		if (this.mode() != MODE_SETTLING) {
			return InteractionResult.PASS;
		}
		if (this.level().isClientSide()) {
			return InteractionResult.SUCCESS;
		}
		return this.startSwing(player) ? InteractionResult.SUCCESS : InteractionResult.PASS;
	}

	/** Client: the loose rope below the hands swings from them as a pendulum (looks only). */
	private void swingTail(@Nullable Vec3 hands) {
		double length = hands == null ? 0.0
				: (this.mode() == MODE_SETTLING ? this.hangReach() : this.heldLength()) - hands.distanceTo(this.anchorPoint());
		if (hands == null || length < 0.05) {
			this.tailEnd = null;
			this.tailDirection = DOWN;
			this.tailDirectionO = DOWN;
			return;
		}
		Vec3 end = this.tailEnd == null ? hands.add(0.0, -length, 0.0) : this.tailEnd;
		Vec3 speed = this.tailEnd == null ? Vec3.ZERO : end.subtract(this.tailEndO).scale(WorldTweaksTuning.ROPE_TAIL_DRAG);
		Vec3 pull = end.add(speed).add(0.0, -WorldTweaksTuning.ROPE_TAIL_GRAVITY, 0.0).subtract(hands);
		Vec3 direction = pull.lengthSqr() < 1.0e-6 ? DOWN : pull.normalize();
		if (this.mode() == MODE_SETTLING) {
			double done = Math.min(1.0, this.settleTicks / (double) this.settleTime());
			direction = direction.lerp(DOWN, done * done).normalize();
		}
		this.tailEndO = end;
		this.tailEnd = hands.add(direction.scale(length));
		this.tailDirectionO = this.tailDirection;
		this.tailDirection = direction;
	}

	/** Client: which way the loose rope below the hands points right now (a unit vector; straight down at rest). */
	public Vec3 tailDirection(float partialTicks) {
		return this.tailDirectionO.lerp(this.tailDirection, partialTicks).normalize();
	}

	/** How long this rope sways back for once let go (ticks). */
	public int settleTime() {
		return WorldTweaksTuning.ropeSettleTicks(this.ropeLength());
	}

	/** The rope's whole length while held, measured from its anchor point: exactly where its hanging blocks would end (blocks). */
	public double heldLength() {
		return Math.max(WorldTweaksTuning.ROPE_MIN_HELD_LENGTH, this.ropeLength() + this.anchorRise());
	}

	/** How far below its anchor point this rope reaches when it hangs as blocks (blocks). */
	public double hangReach() {
		return this.hangLength() + this.anchorRise();
	}

	/** How far the anchor point sits above the top of the first hanging block. */
	private double anchorRise() {
		return this.anchorPoint().y - this.anchorPos().getY();
	}

	/** How far this rope hangs as blocks: its length, or less where a block stops it (blocks below the anchor). */
	public int hangLength() {
		HangingRopeBlock block = this.ropeBlock();
		BlockPos start = this.anchorPos().below();
		int len = this.ropeLength();
		for (int i = 0; i < len; i++) {
			BlockPos p = start.below(i);
			if (p.getY() < this.level().getMinY() || !block.canHangIn(this.level().getBlockState(p))) {
				return i;
			}
		}
		return len;
	}

	/** The loose end of a rope swaying back to vertical after it was let go. */
	public Vec3 settlingEnd(float partialTicks) {
		Vector3fc release = this.entityData.get(DATA_RELEASE);
		double t = this.settleTicks + partialTicks;
		double fade = Math.max(0.0, 1.0 - t / this.settleTime());
		double held = Math.max(1.0, release.length());
		double length = Mth.lerp(fade, Math.min(held, this.hangReach()), held);
		double sway = fade * fade * Math.cos(Math.PI * 2.0 * t / WorldTweaksTuning.ropeSwayTicks(this.ropeLength()));
		double x = release.x() * sway;
		double z = release.z() * sway;
		double flat = Math.min(length, Math.sqrt(x * x + z * z));
		return this.anchorPoint().add(x, -Math.sqrt(length * length - flat * flat), z);
	}

	/** Whether {@link #attachFarEnd} would hook the held end to this block, as far as either side can tell. */
	public boolean couldAttachFarEnd(BlockPos farPos) {
		return this.mode() == MODE_SWINGING && !farPos.equals(this.anchorPos())
				&& Ropes.isValidAnchorBlock(this.level().getBlockState(farPos), this.isVine())
				&& Ropes.findAnchorAt(this.level(), farPos) == null
				&& Math.sqrt(farPos.distSqr(this.anchorPos())) <= this.ropeLength() + 1.5;
	}

	/** Connects the swinging rope's held end to a second valid anchor, forming a sagging span. */
	public boolean attachFarEnd(BlockPos farPos) {
		if (this.level().isClientSide() || this.mode() != MODE_SWINGING) {
			return false;
		}
		BlockPos imm = farPos.immutable();
		if (imm.equals(this.anchorPos()) || !Ropes.isValidAnchorBlock(this.level().getBlockState(imm), this.isVine())
				|| Ropes.findAnchorAt(this.level(), imm) != null) {
			return false;
		}
		double dist = Math.sqrt(imm.distSqr(this.anchorPos()));
		Entity holder = this.level().getEntity(this.holderId());
		if (dist > this.ropeLength() + 1.5) {
			if (this.level() instanceof net.minecraft.server.level.ServerLevel server) {
				server.playSound(null, imm, net.minecraft.sounds.SoundEvents.LEAD_BREAK, net.minecraft.sounds.SoundSource.PLAYERS, 0.8F, 1.2F);
				server.sendParticles(net.minecraft.core.particles.ParticleTypes.SMOKE, imm.getX() + 0.5, imm.getY() + 0.5, imm.getZ() + 0.5, 6, 0.15, 0.15, 0.15, 0.01);
			}
			return false;
		}
		if (holder instanceof Player player) {
			RopeSwingPhysics.unregisterSwing(player);
		}
		if (holder instanceof net.minecraft.server.level.ServerPlayer spanner) {
			io.github.bubba8587.bubbas_world_tweaks.advancement.EventTrigger.award(spanner, "rope_spanned");
		}
		this.entityData.set(DATA_HOLDER_ID, -1);
		this.holderUuid = null;
		this.entityData.set(DATA_FAR_ANCHOR, imm);
		this.entityData.set(DATA_MODE, MODE_SPANNED);
		this.setHookState(this.anchorPos(), true);
		this.setHookState(imm, true);
		this.level().playSound(null, imm, this.isVine() ? SoundEvents.VINE.placeSound().orElseThrow().value() : SoundEvents.LEAD_TIED, SoundSource.BLOCKS, 0.9F, 1.0F);
		return true;
	}

	/** How far a span's middle sags below the straight line between its anchors (blocks), by how far apart they are across. */
	public static float spanSag(double horizontal) {
		return Math.min(WorldTweaksTuning.ROPE_SPAN_MAX_SAG, (float) (WorldTweaksTuning.ROPE_SPAN_BASE_SAG + horizontal * WorldTweaksTuning.ROPE_SPAN_SAG_PER_BLOCK));
	}

	/** How far a vine span's leaf curtain hangs under the vine at {@code t} (0 to 1 along it), before each strip's variation (blocks). */
	public static float vineCurtainDepth(float t) {
		return WorldTweaksTuning.VINE_CURTAIN_END_DEPTH + WorldTweaksTuning.VINE_CURTAIN_MIDDLE_EXTRA * Mth.sin(t * Mth.PI);
	}

	/** Configures directly as a sagging span between two anchors (used by worldgen). */
	public void configureSpan(BlockPos a, BlockPos b, boolean vine, int breakChance, boolean natural) {
		int dist = Math.max(WorldTweaksTuning.ROPE_SEGMENT_LENGTH, (int) Math.ceil(Math.sqrt(a.distSqr(b))) + 1);
		this.configure(a, vine, dist, breakChance, natural);
		this.entityData.set(DATA_FAR_ANCHOR, b.immutable());
		this.entityData.set(DATA_MODE, MODE_SPANNED);
	}

	/** Gathers the rope/vine back into the player's inventory (or drops at anchor if player is null). */
	public void gather(@Nullable Player player) {
		if (this.level().isClientSide()) {
			return;
		}
		if (this.mode() == MODE_SWINGING) {
			Entity holder = this.level().getEntity(this.holderId());
			if (holder instanceof Player p) {
				RopeSwingPhysics.unregisterSwing(p);
			}
		} else if (this.mode() == MODE_HANGING) {
			this.clearHanging();
		} else if (this.mode() == MODE_SPANNED) {
			this.setHookState(this.farAnchorPos(), false);
		}
		this.setHookState(this.anchorPos(), false);
		int count = this.gatherCount();
		ItemStack stack = new ItemStack(this.isVine() ? Ropes.SWINGING_VINE : Ropes.ROPE, count);
		if (player != null) {
			if (!player.getAbilities().instabuild && !player.addItem(stack)) {
				Block.popResource(this.level(), player.blockPosition(), stack);
			}
			this.level().playSound(null, player.blockPosition(), this.isVine() ? SoundEvents.VINE.breakSound().orElseThrow().value() : SoundEvents.WOOL.breakSound().orElseThrow().value(), SoundSource.PLAYERS, 0.8F, 1.1F);
		} else {
			BlockPos pos = this.anchorPos();
			Block.popResource(this.level(), pos, stack);
		}
		this.discard();
	}

	/** Items given back when gathered: one per 8 blocks paid for; a natural vine gives itself plus what was added to it. */
	public int gatherCount() {
		int seg = WorldTweaksTuning.ROPE_SEGMENT_LENGTH;
		if (this.natural) {
			return 1 + (this.paidOnNatural + seg - 1) / seg;
		}
		return Math.max(1, (Math.max(this.paidLength, this.ropeLength()) + seg - 1) / seg);
	}

	/** Snaps a fragile natural Swinging Vine mid-swing, dropping nothing. */
	private void snapVine(ServerLevel server, Player holder) {
		RopeSwingPhysics.unregisterSwing(holder);
		this.entityData.set(DATA_HOLDER_ID, -1);
		this.holderUuid = null;
		this.setHookState(this.anchorPos(), false);
		Vec3 a = this.anchorPoint();
		Vec3 b = holder.position().add(0.0, holder.getBbHeight() * 0.7, 0.0);
		BlockParticleOption particle = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.VINE.defaultBlockState());
		for (int i = 0; i <= 8; i++) {
			Vec3 pt = a.lerp(b, i / 8.0);
			server.sendParticles(particle, pt.x, pt.y, pt.z, 3, 0.12, 0.12, 0.12, 0.04);
		}
		server.playSound(null, holder.blockPosition(), SoundEvents.VINE.breakSound().orElseThrow().value(), SoundSource.BLOCKS, 1.0F, 0.8F);
		server.playSound(null, holder.blockPosition(), SoundEvents.LEAD_BREAK, SoundSource.BLOCKS, 0.8F, 1.2F);
		this.discard();
	}

	@Override
	public void tick() {
		super.tick();
		if (this.level().isClientSide()) {
			this.settleTicks = this.mode() == MODE_SETTLING ? this.settleTicks + 1 : 0;
			if (this.hangOverlap > 0) {
				this.hangOverlap--;
			}
			Vec3 hands = null;
			if (this.mode() == MODE_SWINGING) {
				Entity holder = this.level().getEntity(this.holderId());
				if (holder instanceof Player p) {
					RopeSwingPhysics.registerSwing(p, this);
					hands = p.position().add(0.0, p.getBbHeight() * 0.75, 0.0);
				}
			} else if (this.mode() == MODE_SETTLING) {
				hands = this.settlingEnd(0.0F);
			}
			this.swingTail(hands);
			return;
		}
		ServerLevel server = (ServerLevel) this.level();
		BlockPos anchor = this.anchorPos();
		if (!server.isLoaded(anchor)) {
			// Saved mid-sway at its loose end, its anchor's chunk may not be loaded: it waits for it rather than loading it
			return;
		}
		if (!Ropes.isValidAnchorBlock(server.getBlockState(anchor), this.isVine())) {
			this.gather(null);
			return;
		}
		if (this.redeployOnLoad) {
			this.redeployOnLoad = false;
			this.deployHanging();
		}
		byte m = this.mode();
		if (m == MODE_HANGING && this.deployedCount < this.ropeLength()
				&& this.tickCount % WorldTweaksTuning.ROPE_DROP_CHECK_TICKS == 0 && this.roomBelowEnd()) {
			this.deployHanging();
		}
		if (m == MODE_SPANNED) {
			BlockPos far = this.farAnchorPos();
			if (server.isLoaded(far) && !Ropes.isValidAnchorBlock(server.getBlockState(far), this.isVine())) {
				this.setHookState(far, false);
				this.entityData.set(DATA_FAR_ANCHOR, anchor);
				this.entityData.set(DATA_MODE, MODE_HANGING);
				this.deployHanging();
			} else {
				this.setHookState(anchor, true);
				this.setHookState(far, true);
			}
			return;
		}
		if (m == MODE_SETTLING) {
			if (++this.settleTicks >= this.settleTime()) {
				this.entityData.set(DATA_MODE, MODE_HANGING);
				this.deployHanging();
			} else {
				Vec3 end = this.settlingEnd(0.0F);
				this.setPos(end.x, end.y - SETTLING_GRAB.height() * 0.5, end.z);
			}
			return;
		}
		if (m == MODE_SWINGING) {
			Entity holder = this.level().getEntity(this.holderId());
			if (!(holder instanceof Player player) || !player.isAlive() || player.isSpectator() || player.isPassenger() || player.isSleeping()) {
				this.stopSwing();
				return;
			}
			RopeSwingPhysics.registerSwing(player, this);
			this.setHookState(anchor, true);
			if (this.breakChance > 0 && !this.breakRolled && RopeSwingPhysics.isHanging(player) && this.bearingWeight()) {
				this.swingTicks++;
				if (this.swingTicks >= WorldTweaksTuning.VINE_BREAK_DELAY_TICKS) {
					this.breakRolled = true;
					if (this.random.nextInt(100) < this.breakChance) {
						this.snapVine(server, player);
						return;
					}
				}
			}
			return;
		}
		this.setHookState(anchor, true);
	}

	/** A hook carrying a rope end is pulled down (powered); it never shows vanilla's string stub. */
	private void setHookState(BlockPos pos, boolean powered) {
		if (!this.level().isLoaded(pos)) {
			return;
		}
		BlockState state = this.level().getBlockState(pos);
		if (!state.is(Blocks.TRIPWIRE_HOOK)) {
			return;
		}
		boolean curAttached = state.getValue(TripWireHookBlock.ATTACHED);
		boolean curPowered = state.getValue(TripWireHookBlock.POWERED);
		if (curAttached || curPowered != powered) {
			BlockState updated = state.setValue(TripWireHookBlock.ATTACHED, false).setValue(TripWireHookBlock.POWERED, powered);
			this.level().setBlock(pos, updated, Block.UPDATE_ALL);
			Direction facing = state.getValue(TripWireHookBlock.FACING);
			this.level().updateNeighborsAt(pos, Blocks.TRIPWIRE_HOOK);
			this.level().updateNeighborsAt(pos.relative(facing.getOpposite()), Blocks.TRIPWIRE_HOOK);
		}
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		return false;
	}

	@Override
	public ItemStack getPickResult() {
		return new ItemStack(this.isVine() ? Ropes.SWINGING_VINE : Ropes.ROPE);
	}

	@Override
	public boolean shouldBeSaved() {
		return true;
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		output.putBoolean("Vine", this.isVine());
		boolean transientMode = this.mode() == MODE_SWINGING || this.mode() == MODE_SETTLING;
		output.putByte("Mode", transientMode ? MODE_HANGING : this.mode());
		output.putBoolean("Redeploy", transientMode || this.redeployOnLoad);
		output.putInt("Length", this.ropeLength());
		output.store("Anchor", BlockPos.CODEC, this.anchorPos());
		output.store("FarAnchor", BlockPos.CODEC, this.farAnchorPos());
		output.putInt("BreakChance", this.breakChance);
		output.putBoolean("Natural", this.natural);
		output.putInt("DeployedCount", this.deployedCount);
		output.putInt("PaidLength", this.paidLength);
		output.putInt("PaidOnNatural", this.paidOnNatural);
		if (this.holderUuid != null) {
			output.store("Holder", UUIDUtil.CODEC, this.holderUuid);
		}
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		this.entityData.set(DATA_VINE, input.getBooleanOr("Vine", false));
		byte mode = input.getByteOr("Mode", MODE_HANGING);
		this.entityData.set(DATA_MODE, mode == MODE_SWINGING || mode == MODE_SETTLING ? MODE_HANGING : mode);
		this.redeployOnLoad = input.getBooleanOr("Redeploy", mode == MODE_SWINGING || mode == MODE_SETTLING);
		this.entityData.set(DATA_LENGTH, input.getIntOr("Length", WorldTweaksTuning.ROPE_SEGMENT_LENGTH));
		input.read("Anchor", BlockPos.CODEC).ifPresent(pos -> this.entityData.set(DATA_ANCHOR, pos));
		input.read("FarAnchor", BlockPos.CODEC).ifPresent(pos -> this.entityData.set(DATA_FAR_ANCHOR, pos));
		this.breakChance = input.getIntOr("BreakChance", 0);
		this.natural = input.getBooleanOr("Natural", false);
		this.deployedCount = input.getIntOr("DeployedCount", 0);
		this.paidLength = input.getIntOr("PaidLength", 0);
		this.paidOnNatural = input.getIntOr("PaidOnNatural", 0);
		this.entityData.set(DATA_HOLDER_ID, -1);
		this.holderUuid = null;
	}
}
