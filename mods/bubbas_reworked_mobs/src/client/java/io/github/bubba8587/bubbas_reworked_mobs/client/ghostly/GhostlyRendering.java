// dte:C1,C6
package io.github.bubba8587.bubbas_reworked_mobs.client.ghostly;

import io.github.bubba8587.bubbas_reworked_mobs.api.Ghostly;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.ARGB;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;

/** The ghostly white look on the client (specs/ghostly.md): the render-state flag, the tint, and the motes. */
public final class GhostlyRendering {
	/** Set on a living entity's render state while it is ghostly (GhostlyRenderMixin). */
	public static final RenderStateDataKey<Boolean> GHOSTLY = RenderStateDataKey.create(() -> "bubbas_reworked_mobs:ghostly");
	/** The tint before whitening, body and gear alike: pale blue-white, under half opaque. */
	public static final int TINT = ARGB.color(135, 190, 215, 255);
	/** The white overlay's column (vanilla's OverlayTexture: 0 = none, 15 = 75% white): how far body and gear are whitened. */
	public static final int WHITE_U = 10;
	/** One mote every this many ticks on average, per ghostly entity. */
	private static final int MOTE_EVERY = 3;

	/** True while a ghostly entity's layers submit (GhostlyRenderMixin), so held items draw ghostly (GhostlyItemMixin). */
	private static boolean layersGhostly;

	private GhostlyRendering() {
	}

	public static boolean isGhostly(Object renderState) {
		return renderState instanceof LivingEntityRenderState living && living.getData(GHOSTLY) != null;
	}

	/** The overlay with the ghostly whitening (keeps the hurt row and any stronger flash). */
	public static int whiten(int overlay) {
		return OverlayTexture.pack(Math.max(overlay & 0xFFFF, WHITE_U), overlay >>> 16);
	}

	/** A colour with the ghostly tint and alpha. */
	public static int tint(int color) {
		return ARGB.multiply(color, TINT);
	}

	public static boolean layersGhostly() {
		return layersGhostly;
	}

	public static void setLayersGhostly(boolean ghostly) {
		layersGhostly = ghostly;
	}

	public static void initialize() {
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (client.level != null) {
				motes(client.level);
			}
		});
	}

	private static void motes(ClientLevel level) {
		if (Minecraft.getInstance().isPaused()) {
			return;
		}
		RandomSource random = level.getRandom();
		for (Entity entity : level.entitiesForRendering()) {
			if (!(entity instanceof LivingEntity living) || !living.isAlive() || living.isInvisible() || !Ghostly.isGhostly(living)
					|| random.nextInt(MOTE_EVERY) != 0) {
				continue;
			}
			double x = living.getRandomX(0.6);
			double y = living.getRandomY();
			double z = living.getRandomZ(0.6);
			if (random.nextInt(4) == 0) {
				level.addParticle(ParticleTypes.END_ROD, x, y, z, 0.0, 0.015, 0.0);
			} else {
				level.addParticle(ParticleTypes.WHITE_ASH, x, y, z, 0.0, 0.02, 0.0);
			}
		}
	}
}
