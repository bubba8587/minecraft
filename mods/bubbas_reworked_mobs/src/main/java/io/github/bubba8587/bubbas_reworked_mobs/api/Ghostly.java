// dte:C1,C6
package io.github.bubba8587.bubbas_reworked_mobs.api;

import com.mojang.serialization.Codec;
import io.github.bubba8587.bubbas_reworked_mobs.BubbasReworkedMobs;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;

/** The ghostly white look for any living entity (specs/ghostly.md). Stable: add, don't change. */
public final class Ghostly {
	/** Set on a ghostly entity (saved; synced to everyone tracking it). */
	public static final AttachmentType<Boolean> GHOSTLY = AttachmentRegistry.create(BubbasReworkedMobs.id("ghostly"),
			b -> b.persistent(Codec.BOOL).syncWith(ByteBufCodecs.BOOL, AttachmentSyncPredicate.all()));

	private Ghostly() {
	}

	/** Marks an entity ghostly (server side). */
	public static void mark(Entity entity) {
		if (!isGhostly(entity)) {
			entity.setAttached(GHOSTLY, true);
		}
	}

	/** Takes the ghostly look off again. */
	public static void clear(Entity entity) {
		if (entity.hasAttached(GHOSTLY)) {
			entity.removeAttached(GHOSTLY);
		}
	}

	/** Whether an entity is ghostly (client or server). */
	public static boolean isGhostly(Entity entity) {
		return Boolean.TRUE.equals(entity.getAttached(GHOSTLY));
	}

	/** The death burst: white wisps and souls rising, a soft soul sound. Played for every ghostly entity that dies. */
	public static void burst(ServerLevel level, Entity entity) {
		double y = entity.getY() + entity.getBbHeight() * 0.55;
		level.sendParticles(ParticleTypes.END_ROD, entity.getX(), y, entity.getZ(), 30, 0.4, 0.6, 0.4, 0.06);
		level.sendParticles(ParticleTypes.WHITE_ASH, entity.getX(), y, entity.getZ(), 40, 0.5, 0.7, 0.5, 0.02);
		level.sendParticles(ParticleTypes.SOUL, entity.getX(), y, entity.getZ(), 16, 0.35, 0.6, 0.35, 0.04);
		level.playSound(null, entity.blockPosition(), SoundEvents.SOUL_ESCAPE, SoundSource.HOSTILE, 0.9F, 1.3F);
	}

	public static void initialize() {
		ServerLivingEntityEvents.AFTER_DEATH.register((LivingEntity entity, net.minecraft.world.damagesource.DamageSource source) -> {
			if (isGhostly(entity) && entity.level() instanceof ServerLevel level) {
				burst(level, entity);
			}
		});
	}
}
