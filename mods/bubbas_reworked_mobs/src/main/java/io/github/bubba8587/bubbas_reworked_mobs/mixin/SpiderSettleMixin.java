// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.mixin;

import io.github.bubba8587.bubbas_reworked_mobs.sense.Warded;
import io.github.bubba8587.bubbas_reworked_mobs.spider.GiantSpider;
import io.github.bubba8587.bubbas_reworked_mobs.spider.NestSpider;
import io.github.bubba8587.bubbas_reworked_mobs.spider.WebSettleGoal;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.spider.Spider;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds web settling and Warded memory tracking to spiders (specs/spiders/territories.md). */
@Mixin(Spider.class)
abstract class SpiderSettleMixin extends Monster {
	protected SpiderSettleMixin(EntityType<? extends Monster> type, Level level) {
		super(type, level);
	}

	@Override
	protected Brain<Spider> makeBrain(Brain.Packed packedBrain) {
		return Warded.<Spider>memoryStore().makeBrain((Spider) (Object) this, packedBrain);
	}

	@Inject(method = "registerGoals", at = @At("TAIL"))
	private void brm$settleGoal(CallbackInfo ci) {
		if (!((Object) this instanceof NestSpider) && !((Object) this instanceof GiantSpider)) {
			goalSelector.addGoal(5, new WebSettleGoal((Spider) (Object) this));
		}
	}

	@Inject(method = "tick", at = @At("HEAD"))
	private void brm$tickWardedMemories(CallbackInfo ci) {
		if (level() instanceof ServerLevel level && !((Object) this instanceof GiantSpider)) {
			Warded.tickMemories(level, (Spider) (Object) this);
		}
	}
}
