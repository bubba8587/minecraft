// dte:C1,B15,B16,B17
package io.github.bubba8587.bubbas_reworked_mobs.bosspiglin;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.monster.zombie.ZombifiedPiglin;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.trim.ArmorTrim;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/**
 * The zombified Boss Piglin (specs/boss-piglin.md): what the Boss Piglin becomes outside the Nether. A vanilla
 * zombified piglin (its goals, anger and sounds) at the boss's size, health and gear, never a baby.
 */
public class ZombifiedBossPiglin extends ZombifiedPiglin {
	public ZombifiedBossPiglin(EntityType<? extends ZombifiedBossPiglin> type, Level level) {
		super(type, level);
		this.xpReward = BossPiglinTuning.XP;
	}

	public static AttributeSupplier.Builder createAttributes() {
		return ZombifiedPiglin.createAttributes()
				.add(Attributes.MAX_HEALTH, BossPiglinTuning.HEALTH)
				.add(Attributes.ATTACK_DAMAGE, BossPiglinTuning.ZOMBIFIED_ATTACK_DAMAGE)
				.add(Attributes.ATTACK_KNOCKBACK, BossPiglinTuning.ATTACK_KNOCKBACK)
				.add(Attributes.KNOCKBACK_RESISTANCE, BossPiglinTuning.KNOCKBACK_RESISTANCE);
	}

	// --- vanilla goals; hit, it rouses every zombified piglin round it -----------------------------------

	@Override
	protected void addBehaviourGoals() {
		super.addBehaviourGoals();
		this.targetSelector.removeAllGoals(goal -> goal instanceof HurtByTargetGoal);
		this.targetSelector.addGoal(1, new AlertZombifiedPiglins(this).setAlertOthers());
	}

	/** Vanilla's hurt-by target goal, alerting all zombified piglins (vanilla's own and these) rather than only its own type. */
	private static class AlertZombifiedPiglins extends HurtByTargetGoal {
		AlertZombifiedPiglins(ZombifiedBossPiglin mob) {
			super(mob);
		}

		@Override
		protected void alertOthers() {
			LivingEntity attacker = this.mob.getLastHurtByMob();
			if (attacker == null) {
				return;
			}
			double within = this.getFollowDistance();
			AABB box = AABB.unitCubeFromLowerCorner(this.mob.position()).inflate(within, 10.0, within);
			for (ZombifiedPiglin other : this.mob.level().getEntitiesOfClass(ZombifiedPiglin.class, box, EntitySelector.NO_SPECTATORS)) {
				if (other != this.mob && other.getTarget() == null && !other.isAlliedTo(attacker)) {
					this.alertOther(other, attacker);
				}
			}
		}
	}

	// --- the boss's body: full size, his gear, no zombie extras -----------------------------------------

	@Override
	public void setBaby(boolean baby) {
		super.setBaby(false);
	}

	@Override
	protected void handleAttributes(float difficultyModifier, EntitySpawnReason spawnReason) {
		this.randomizeReinforcementsChance();
	}

	@Override
	public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason spawnReason,
			@Nullable SpawnGroupData groupData) {
		SpawnGroupData data = super.finalizeSpawn(level, difficulty, spawnReason, groupData);
		this.setCanPickUpLoot(false);
		return data;
	}

	@Override
	public void populateDefaultEquipmentSlots(RandomSource random, DifficultyInstance difficulty) {
		var materials = this.registryAccess().lookupOrThrow(Registries.TRIM_MATERIAL);
		var patterns = this.registryAccess().lookupOrThrow(Registries.TRIM_PATTERN);
		for (BossPiglin.Gear gear : BossPiglin.Gear.values()) {
			ItemStack stack = new ItemStack(gear.item);
			stack.set(DataComponents.TRIM, new ArmorTrim(materials.getOrThrow(gear.material), patterns.getOrThrow(gear.pattern)));
			this.setItemSlot(gear.slot, stack);
			this.setDropChance(gear.slot, 0.0F);
		}
		this.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
	}

	@Override
	protected void populateDefaultEquipmentEnchantments(ServerLevelAccessor level, RandomSource random, DifficultyInstance difficulty) {
	}

	@Override
	public boolean removeWhenFarAway(double distSqr) {
		return false;
	}

	@Override
	public float getVoicePitch() {
		return super.getVoicePitch() * BossPiglinTuning.VOICE_PITCH;
	}

	// --- boss bar ------------------------------------------------------------------------------------

	private final net.minecraft.server.level.ServerBossEvent bossEvent = BossBars.make(this, net.minecraft.world.BossEvent.BossBarColor.GREEN);

	/** His boss bar (vanilla's boss event, as the Wither's), green. */
	public net.minecraft.server.level.ServerBossEvent bossEvent() {
		return this.bossEvent;
	}

	@Override
	protected void customServerAiStep(net.minecraft.server.level.ServerLevel level) {
		super.customServerAiStep(level);
		this.bossEvent.setProgress(this.getHealth() / this.getMaxHealth());
	}

	@Override
	public void startSeenByPlayer(net.minecraft.server.level.ServerPlayer player) {
		super.startSeenByPlayer(player);
		this.bossEvent.addPlayer(player);
	}

	@Override
	public void stopSeenByPlayer(net.minecraft.server.level.ServerPlayer player) {
		super.stopSeenByPlayer(player);
		this.bossEvent.removePlayer(player);
	}

	@Override
	public void setCustomName(net.minecraft.network.chat.@Nullable Component name) {
		super.setCustomName(name);
		this.bossEvent.setName(this.getDisplayName());
	}

	@Override
	protected void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput input) {
		super.readAdditionalSaveData(input);
		this.bossEvent.setName(this.getDisplayName());
	}

	// --- conversion from the Boss Piglin ----------------------------------------------------------------

	/** Becomes this on zombifying: vanilla's conversion (gear, name, persistence, nausea) plus the boss's health ratio. */
	static void convert(BossPiglin boss, net.minecraft.server.level.ServerLevel level) {
		float ratio = boss.getHealth() / boss.getMaxHealth();
		io.github.bubba8587.bubbas_reworked_mobs.advancement.EventTrigger.awardNear(level, boss.position(),
				BossPiglinTuning.ZOMBIFY_WITNESS_RADIUS, "boss_piglin_zombified");
		boss.convertTo(BossPiglins.ZOMBIFIED_BOSS_PIGLIN, net.minecraft.world.entity.ConversionParams.single(boss, true, true), zombified -> {
			zombified.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.NAUSEA,
					BossPiglinTuning.CONVERTED_NAUSEA_TICKS, 0));
			zombified.setHealth(zombified.getMaxHealth() * ratio);
			zombified.setNoGravity(false);
		});
	}
}
