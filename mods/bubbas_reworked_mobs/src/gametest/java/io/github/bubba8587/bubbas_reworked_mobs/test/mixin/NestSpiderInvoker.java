// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.test.mixin;

import io.github.bubba8587.bubbas_reworked_mobs.spider.NestSpider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** A nest spider letting go, for the release push test. */
@Mixin(NestSpider.class)
public interface NestSpiderInvoker {
	@Invoker("release")
	void brmTest$release(boolean push);
}
