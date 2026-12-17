// dte:C1,B17,B18
package io.github.bubba8587.bubbas_reworked_mobs.mixin;

import io.github.bubba8587.bubbas_reworked_mobs.slime.SlimeAccess;
import io.github.bubba8587.bubbas_reworked_mobs.slime.SlimeCombat;
import io.github.bubba8587.bubbas_reworked_mobs.slime.SlimeMind;
import io.github.bubba8587.bubbas_reworked_mobs.slime.SlimeTuning;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.cubemob.AbstractCubeMob;
import net.minecraft.world.entity.monster.cubemob.Slime;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Slime rework (specs/slimes.md): damage immunities, water dissolution, merging up to size 8, and Largest Slime mob absorption. */
@Mixin(Slime.class)
abstract class SlimeMixin extends AbstractCubeMob implements SlimeAccess {
	@Unique
	private @Nullable SlimeMind brm$mind;
	@Unique
	private int brm$lastBounce = Integer.MIN_VALUE / 2;

	protected SlimeMixin(EntityType<? extends AbstractCubeMob> type, Level level) {
		super(type, level);
	}

	@Override
	public SlimeMind brm$slimeMind() {
		if (this.brm$mind == null) {
			this.brm$mind = new SlimeMind((Slime) (Object) this);
		}
		return this.brm$mind;
	}

	@Override
	public void brm$steerSlime(float yaw, double speed) {
		if (this.moveControl instanceof CubeMobMoveControl<?> ctrl) {
			ctrl.setDirection(yaw, true);
			ctrl.setWantedMovement(speed);
		}
	}

	@Inject(method = "addBehaviourGoals", at = @At("TAIL"))
	private void brm$addSlimeGoal(CallbackInfo ci) {
		this.goalSelector.addGoal(1, new SlimeMind.SlimeGoal((Slime) (Object) this, this.brm$slimeMind()));
	}

	@Override
	public void tick() {
		super.tick();
		if (this.level() instanceof ServerLevel serverLevel) {
			Slime self = (Slime) (Object) this;
			SlimeCombat.tickWater(serverLevel, self);
			this.brm$slimeMind().tick(serverLevel, self);
		}
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		Slime self = (Slime) (Object) this;
		if (!SlimeCombat.isVulnerableTo(source)) {
			if (this.tickCount - this.brm$lastBounce >= SlimeTuning.BOUNCE_COOLDOWN_TICKS || this.tickCount < this.brm$lastBounce) {
				this.brm$lastBounce = this.tickCount;
				SlimeCombat.playBounce(level, self, source);
			}
			return false;
		}
		boolean hurt = super.hurtServer(level, source, amount);
		if (hurt) {
			this.brm$slimeMind().onHurt();
		}
		return hurt;
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		int absorbed = this.brm$mind != null ? this.brm$mind.absorbedCount() : 0;
		if (absorbed > 0) {
			output.putInt("brm_slime_absorbed", absorbed);
		}
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		int absorbed = input.getIntOr("brm_slime_absorbed", 0);
		if (absorbed > 0) {
			this.brm$slimeMind().setAbsorbedCount((Slime) (Object) this, absorbed);
		}
	}
}
