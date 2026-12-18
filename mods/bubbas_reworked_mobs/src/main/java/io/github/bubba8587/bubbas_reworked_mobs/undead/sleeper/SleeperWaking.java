// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.undead.sleeper;

import io.github.bubba8587.bubbas_reworked_mobs.loot.LootGrabbing;
import io.github.bubba8587.bubbas_reworked_mobs.registry.ModEntities;
import io.github.bubba8587.bubbas_reworked_mobs.registry.ModGameEvents;
import io.github.bubba8587.bubbas_reworked_mobs.undead.UndeadTuning;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Turning a sleeper into a mob, chain waking, and robbing. */
public final class SleeperWaking {
	private SleeperWaking() {
	}

	/** Replaces the sleeper with its woken mob; null and the block kept if the spawn is refused. */
	public static @Nullable Monster wake(ServerLevel level, BlockPos pos, BlockState state, SleeperBlockEntity sleeper) {
		if (SleeperBlock.isResting(state)) {
			return null; // the resting dead never wake, however they're asked
		}
		if (!(state.getBlock() instanceof SleeperBlock block)) {
			return null;
		}
		Monster mob = ModEntities.woken(block.variant()).create(level, EntitySpawnReason.TRIGGERED);
		if (mob == null) {
			sleeper.cancelWake();
			return null;
		}
		float yRot = state.getValue(SleeperBlock.FACING).toYRot();
		Vec3 source = sleeper.getWakeSource();
		if (source != null && source.distanceToSqr(Vec3.atCenterOf(pos)) > 0.01) {
			yRot = (float) (Mth.atan2(source.z - (pos.getZ() + 0.5), source.x - (pos.getX() + 0.5)) * Mth.RAD_TO_DEG) - 90.0F;
		}
		mob.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, yRot, 0.0F);
		mob.yHeadRot = yRot;
		mob.yBodyRot = yRot;
		mob.setPersistenceRequired();
		mob.setCustomName(sleeper.components().get(DataComponents.CUSTOM_NAME));
		for (EquipmentSlot slot : SleeperBlockEntity.SLOTS) {
			ItemStack stack = sleeper.getGear(slot);
			if (!stack.isEmpty()) {
				mob.setItemSlot(slot, stack.copy());
				mob.setGuaranteedDrop(slot);
			}
		}
		if (!level.addFreshEntity(mob)) {
			sleeper.cancelWake(); // refused: it stays asleep and listening
			return null;
		}
		SleeperBreakout.breakOut(level, pos, block.variant());
		io.github.bubba8587.bubbas_reworked_mobs.advancement.EventTrigger.awardNear(level, Vec3.atCenterOf(pos), UndeadTuning.STIR_WITNESS_RADIUS,
				"sleeper_woken");
		LootGrabbing.grabOnWake(level, mob); // empty-handed: a weapon within reach, else anything (loot/LootGrabbing)
		NonNullList<ItemStack> unused = sleeper.takeAllGear(); // the mob has it now; keep it from dropping as the block goes
		unused.clear();
		level.setBlock(pos, state.getValue(SleeperBlock.WATERLOGGED) ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState(),
				Block.UPDATE_ALL);
		stepOutIfStuck(level, mob, pos);
		// Only a survival or adventure player waker becomes its target (specs/undead/hearing-and-waking.md "No wake-up
		// violence").
		if (sleeper.getWaker() != null && level.getEntity(sleeper.getWaker()) instanceof Player player
				&& !player.isCreative() && !player.isSpectator() && mob.canAttack(player)) {
			mob.setTarget(player);
		}
		mob.playAmbientSound();
		emitAwaken(level, mob);
		return mob;
	}

	/** Steps a woken mob out of a too-low spot to the nearest free one (specs/undead/hearing-and-waking.md). */
	static void stepOutIfStuck(ServerLevel level, Monster mob, BlockPos pos) {
		if (level.noBlockCollision(mob, mob.getBoundingBox())) {
			return;
		}
		// whole body clear of blocks (other mobs don't count), nearest first, standing on something
		for (BlockPos at : BlockPos.withinManhattan(pos, 2)) {
			if (at.equals(pos)) {
				continue;
			}
			double x = at.getX() + 0.5;
			double z = at.getZ() + 0.5;
			if (level.noBlockCollision(mob, mob.getDimensions(mob.getPose()).makeBoundingBox(x, at.getY(), z))
					&& !level.getBlockState(at.below()).getCollisionShape(level, at.below()).isEmpty()) {
				mob.snapTo(x, at.getY(), z, mob.getYRot(), mob.getXRot());
				return;
			}
		}
	}

	/** Chain waking: neighbours hear this through the normal listener path; at most {@link UndeadTuning#AWAKEN_CAP} wake per event. */
	public static void emitAwaken(ServerLevel level, Entity source) {
		int saved = SleeperListener.awakenBudget;
		SleeperListener.awakenBudget = UndeadTuning.AWAKEN_CAP;
		try {
			level.gameEvent(ModGameEvents.AWAKEN, source.position(), GameEvent.Context.of(source));
		} finally {
			SleeperListener.awakenBudget = saved;
		}
	}

	/** Empty-hand use: take one item (weapon first, then armor top-down) and roll the wake chance (armor always riskier). */
	public static void rob(ServerLevel level, BlockPos pos, SleeperBlockEntity sleeper, Player player) {
		for (EquipmentSlot slot : SleeperBlockEntity.SLOTS) {
			ItemStack stack = sleeper.getGear(slot);
			if (stack.isEmpty()) {
				continue;
			}
			sleeper.setGear(slot, ItemStack.EMPTY);
			player.getInventory().placeItemBackInInventory(stack, Prediction.SERVER_ONLY);
			level.playSound(null, pos, SoundEvents.ARMOR_EQUIP_GENERIC.value(), SoundSource.PLAYERS, 0.6F, 0.8F);
			float chance = (slot.getType() == EquipmentSlot.Type.HAND ? UndeadTuning.ROB_WEAPON_WAKE_CHANCE : UndeadTuning.ROB_ARMOR_WAKE_CHANCE)
					* sleeper.effectiveSensitivity(level);
			if (!sleeper.isWakePending() && level.getRandom().nextFloat() < chance) {
				sleeper.scheduleWake(level, player.position(), player.getUUID(), 2);
			}
			if (!sleeper.isWakePending() && !SleeperBlock.isResting(sleeper.getBlockState())
					&& player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
				io.github.bubba8587.bubbas_reworked_mobs.advancement.EventTrigger.award(serverPlayer, "rob_sleeper");
				if (sleeper.robbedQuietly(slot)) {
					io.github.bubba8587.bubbas_reworked_mobs.advancement.EventTrigger.award(serverPlayer, "rob_sleeper_all");
				}
			}
			return;
		}
	}
}
