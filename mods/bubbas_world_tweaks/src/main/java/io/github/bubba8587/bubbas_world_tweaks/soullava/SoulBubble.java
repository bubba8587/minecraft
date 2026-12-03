// dte:C8,B15,B17
package io.github.bubba8587.bubbas_world_tweaks.soullava;

import java.util.List;

import io.github.bubba8587.bubbas_world_tweaks.WorldTweaksTuning;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Rising solid-top cyan Soulfire bubble: floats up, lights its column, carries Soulguard riders, and pops at peak. */
public class SoulBubble extends Entity {
	private double startY;
	private boolean initializedStart;
	private @Nullable BlockPos lightPos;

	public SoulBubble(EntityType<? extends SoulBubble> type, Level level) {
		super(type, level);
		setNoGravity(true);
		noPhysics = true;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
	}

	@Override
	public boolean canBeCollidedWith(@Nullable Entity other) {
		return true;
	}

	@Override
	public void tick() {
		super.tick();
		double dy = WorldTweaksTuning.SOUL_BUBBLE_RISE_SPEED;
		if (!initializedStart) {
			startY = getY();
			initializedStart = true;
		}
		if (level().isClientSide()) {
			setPos(getX(), getY() + dy, getZ());
			if (random.nextInt(4) == 0) {
				level().addParticle(ParticleTypes.SOUL_FIRE_FLAME, getX() + (random.nextDouble() - 0.5) * 0.9,
						getY() + 0.1, getZ() + (random.nextDouble() - 0.5) * 0.9, 0.0, -0.02, 0.0);
			}
			return;
		}
		ServerLevel server = (ServerLevel) level();
		double risen = getY() - startY;
		BlockPos ceiling = BlockPos.containing(getX(), getBoundingBox().maxY + dy + 0.05, getZ());
		if (risen >= WorldTweaksTuning.SOUL_BUBBLE_MAX_RISE
				|| !server.getBlockState(ceiling).getCollisionShape(server, ceiling).isEmpty()) {
			pop(server);
			return;
		}
		carryRiders(server, dy);
		setPos(getX(), getY() + dy, getZ());
		setDeltaMovement(0.0, dy, 0.0);
		updateLight(server);
		if (tickCount % WorldTweaksTuning.SOUL_BUBBLE_BURN_TICKS == 0) {
			scorchRiders(server);
		}
	}

	private void carryRiders(ServerLevel level, double dy) {
		AABB top = getBoundingBox().inflate(0.1, 0.25, 0.1);
		List<Entity> riders = level.getEntities(this, top, e -> !(e instanceof SoulBubble) && e.getY() >= getBoundingBox().maxY - 0.35);
		for (Entity rider : riders) {
			rider.setPos(rider.getX(), rider.getY() + dy, rider.getZ());
			Vec3 vel = rider.getDeltaMovement();
			if (vel.y < dy) {
				rider.setDeltaMovement(vel.x, dy, vel.z);
			}
			rider.resetFallDistance();
		}
	}

	private void scorchRiders(ServerLevel level) {
		AABB box = getBoundingBox().inflate(0.1, 0.2, 0.1);
		for (LivingEntity living : level.getEntitiesOfClass(LivingEntity.class, box)) {
			SoulfireHook.hurtByBubble(level, living);
		}
	}

	private void updateLight(ServerLevel level) {
		BlockPos center = BlockPos.containing(getX(), getY() + 0.5, getZ());
		if (center.equals(lightPos)) {
			return;
		}
		clearLight(level);
		if (level.getBlockState(center).isAir()) {
			BlockState light = Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 10);
			if (level.setBlock(center, light, Block.UPDATE_ALL)) {
				lightPos = center;
			}
		}
	}

	private void clearLight(Level level) {
		if (lightPos != null && level.getBlockState(lightPos).is(Blocks.LIGHT)) {
			level.setBlock(lightPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		}
		lightPos = null;
	}

	private void pop(ServerLevel level) {
		clearLight(level);
		level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, getX(), getY() + 0.5, getZ(), 14, 0.45, 0.35, 0.45, 0.04);
		level.sendParticles(ParticleTypes.SOUL, getX(), getY() + 0.5, getZ(), 6, 0.35, 0.3, 0.35, 0.03);
		level.playSound(null, getX(), getY(), getZ(), SoundEvents.LAVA_POP, SoundSource.BLOCKS, 0.7F, 0.55F);
		discard();
	}

	@Override
	public void remove(RemovalReason reason) {
		if (!level().isClientSide()) {
			clearLight(level());
		}
		super.remove(reason);
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		return false;
	}

	@Override
	public boolean isPickable() {
		return false;
	}

	@Override
	public boolean shouldBeSaved() {
		return false;
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
	}
}
