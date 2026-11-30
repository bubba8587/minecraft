// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.bosspiglin;

import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.LivingEntity;

/** The boss bars of the Boss Piglin and the zombified boss (specs/boss-piglin.md "Boss bar"): vanilla's boss event, made as the Wither makes his. */
public final class BossBars {
	private BossBars() {
	}

	/** A progress bar in {@code color} named after {@code boss}. */
	public static ServerBossEvent make(LivingEntity boss, BossEvent.BossBarColor color) {
		return new ServerBossEvent(Mth.createInsecureUUID(boss.getRandom()), boss.getDisplayName(), color, BossEvent.BossBarOverlay.PROGRESS);
	}
}
