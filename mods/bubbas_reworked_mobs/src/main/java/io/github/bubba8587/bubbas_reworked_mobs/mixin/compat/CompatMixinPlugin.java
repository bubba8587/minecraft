// dte:C1,B20
package io.github.bubba8587.bubbas_reworked_mobs.mixin.compat;

import java.util.List;
import java.util.Map;
import java.util.Set;

import net.fabricmc.loader.api.FabricLoader;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/**
 * Compat mixins: each applies only when the mod it adjusts is loaded (so a missing mod's classes are never looked up).
 * Used by the compat config and the client config.
 */
public final class CompatMixinPlugin implements IMixinConfigPlugin {
	/** Mixin simple name to the mod id it needs. */
	private static final Map<String, String> NEEDS = Map.of(
			"LithostitchedBandsMixin", "lithostitched",
			"IrisPhasingBlindnessMixin", "iris");

	@Override
	public void onLoad(String mixinPackage) {
	}

	@Override
	public String getRefMapperConfig() {
		return null;
	}

	@Override
	public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
		String mod = NEEDS.get(mixinClassName.substring(mixinClassName.lastIndexOf('.') + 1));
		return mod == null || FabricLoader.getInstance().isModLoaded(mod);
	}

	@Override
	public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
	}

	@Override
	public List<String> getMixins() {
		return null;
	}

	@Override
	public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
	}

	@Override
	public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
	}
}
