// dte:C6,B17,B22
package io.github.bubba8587.bubbas_totems_artifacts.thebeginning;

import java.util.ArrayList;
import java.util.List;

import io.github.bubba8587.bubbas_totems_artifacts.BubbasTotemsArtifacts;
import io.github.bubba8587.bubbas_totems_artifacts.mixin.LivingEntityAccessor;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

/**
 * The Echo Sword's echo strike (specs/totems-artifacts/echoes.md, "The Echo Sword"): a hit lands again a beat
 * later, a third as hard, through armor, pulling the target toward them.
 */
public final class EchoStrike {
	/** The echo's damage type: tagged like vanilla's sonic boom (through armor and enchantments), plus no hurt cooldown and no push. */
	public static final ResourceKey<DamageType> ECHO_STRIKE = ResourceKey.create(Registries.DAMAGE_TYPE, BubbasTotemsArtifacts.id("echo_strike"));
	/** Damage an Echo takes a third of. */
	public static final TagKey<DamageType> ECHO_RESISTANT_TO = TagKey.create(Registries.DAMAGE_TYPE, BubbasTotemsArtifacts.id("echo_resistant_to"));
	/** Damage an Echo takes triple of. */
	public static final TagKey<DamageType> ECHO_WEAK_TO = TagKey.create(Registries.DAMAGE_TYPE, BubbasTotemsArtifacts.id("echo_weak_to"));

	/** When each attacker last echoed (game time). */
	private static final java.util.Map<LivingEntity, Long> LAST_ECHO = new java.util.WeakHashMap<>();
	/** Echoes waiting to land. */
	private static final List<Pending> PENDING = new ArrayList<>();

	private record Pending(ServerLevel level, LivingEntity attacker, LivingEntity target, float damage, long due) {
	}

	private EchoStrike() {
	}

	public static void initialize() {
		ServerTickEvents.END_LEVEL_TICK.register(EchoStrike::tick);
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
			PENDING.clear();
			LAST_ECHO.clear();
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> PENDING.clear());
	}

	/** An Echo Sword hit on {@code target} has landed (a player's, or the Finality Echo's): its echo follows (the hit's damage is the hurt cooldown's last damage). */
	public static void follow(LivingEntity attacker, LivingEntity target) {
		if (!(target.level() instanceof ServerLevel level) || !target.isAlive()) {
			return;
		}
		// One echo per cooldown: a player's sword shows it as vanilla's item cooldown sweep
		long now = level.getGameTime();
		Long last = LAST_ECHO.get(attacker);
		if (last != null && now - last < EchoTuning.STRIKE_COOLDOWN_TICKS) {
			return;
		}
		float damage = EchoDamage.strike(((LivingEntityAccessor) target).bta$lastHurt());
		if (damage > 0.0F) {
			LAST_ECHO.put(attacker, now);
			if (attacker instanceof Player player) {
				player.getCooldowns().addCooldown(player.getMainHandItem(), EchoTuning.STRIKE_COOLDOWN_TICKS);
			}
			PENDING.add(new Pending(level, attacker, target, damage, now + EchoTuning.STRIKE_DELAY_TICKS));
		}
	}

	private static void tick(ServerLevel level) {
		if (PENDING.isEmpty()) {
			return;
		}
		long now = level.getGameTime();
		List<Pending> due = new ArrayList<>();
		PENDING.removeIf(p -> {
			if (p.level() == level && now >= p.due()) {
				due.add(p);
				return true;
			}
			return false;
		});
		for (Pending p : due) {
			land(level, p);
		}
	}

	/** The echo lands: through armor, outside the hurt cooldown (the player's next swing still lands in full), and pulls. */
	private static void land(ServerLevel level, Pending p) {
		LivingEntity target = p.target();
		LivingEntity attacker = p.attacker();
		if (!target.isAlive() || target.isRemoved() || target.level() != level || attacker.isRemoved() || attacker.level() != level) {
			return;
		}
		DamageSource source = level.damageSources().source(ECHO_STRIKE, attacker);
		LivingEntityAccessor cooldown = (LivingEntityAccessor) target;
		int cooldownTime = target.damageCooldownTime;
		float lastHurt = cooldown.bta$lastHurt();
		boolean hurt = target.hurtServer(level, source, p.damage());
		target.damageCooldownTime = cooldownTime;
		cooldown.bta$setLastHurt(lastHurt);
		if (!hurt) {
			return;
		}
		if (target.isAlive()) {
			double dx = target.getX() - attacker.getX();
			double dz = target.getZ() - attacker.getZ();
			if (dx * dx + dz * dz > 1.0E-4) {
				target.knockback(EchoTuning.STRIKE_PULL, dx, dz, source, p.damage());
			}
		}
		double y = target.getY(0.5);
		boom(level, target.getEyePosition(), attacker.position().add(0.0, attacker.getBbHeight() * 0.6, 0.0));
		level.sendParticles(ParticleTypes.SCULK_CHARGE_POP, target.getX(), y, target.getZ(), 12, 0.3, 0.5, 0.3, 0.02);
		level.playSound(null, target.getX(), y, target.getZ(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS,
				EchoTuning.BOOM_VOLUME, EchoTuning.BOOM_PITCH);
		level.playSound(null, target.getX(), y, target.getZ(), SoundEvents.SCULK_BLOCK_CHARGE, SoundSource.PLAYERS, 1.0F, 1.3F);
	}

	/** The Warden's sonic boom line (SonicBoom.tick): a ring every block from {@code from} to {@code to}. */
	public static void boom(ServerLevel level, Vec3 from, Vec3 to) {
		Vec3 delta = to.subtract(from);
		Vec3 step = delta.normalize();
		int rings = net.minecraft.util.Mth.floor(delta.length());
		for (int i = 0; i <= rings; i++) {
			Vec3 at = from.add(step.scale(i));
			level.sendParticles(ParticleTypes.SONIC_BOOM, at.x, at.y, at.z, 1, 0.0, 0.0, 0.0, 0.0);
		}
	}
}
