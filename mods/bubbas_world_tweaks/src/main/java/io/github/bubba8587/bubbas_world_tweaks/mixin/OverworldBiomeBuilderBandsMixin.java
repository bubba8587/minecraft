// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.mixin;

import java.util.function.Consumer;

import com.mojang.datafixers.util.Pair;

import io.github.bubba8587.bubbas_world_tweaks.biome.BiomeBands;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.OverworldBiomeBuilder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Biome bands: every surface biome vanilla adds, with its temperature (and warm-band humidity) range moved to our edges; windswept savanna only in savanna climate. */
@Mixin(OverworldBiomeBuilder.class)
abstract class OverworldBiomeBuilderBandsMixin {
	@Inject(method = "addSurfaceBiome", at = @At("HEAD"), cancellable = true)
	private void bwt$bands(Consumer<Pair<Climate.ParameterPoint, ResourceKey<Biome>>> biomes, Climate.Parameter temperature, Climate.Parameter humidity,
			Climate.Parameter continentalness, Climate.Parameter erosion, Climate.Parameter weirdness, float offset, ResourceKey<Biome> biome, CallbackInfo ci) {
		BiomeBands.Edges edges = BiomeBands.current();
		if (edges == BiomeBands.VANILLA) {
			return;
		}
		Climate.Parameter t = BiomeBands.remap(temperature, BiomeBands.VANILLA.temperature(), edges.temperature());
		Climate.Parameter h = BiomeBands.warm(temperature) ? BiomeBands.remap(humidity, BiomeBands.VANILLA.warmHumidity(), edges.warmHumidity()) : humidity;
		// vanilla's addSurfaceBiome: the biome at the surface and one block of depth down
		biomes.accept(Pair.of(Climate.parameters(t, h, continentalness, erosion, Climate.Parameter.point(0.0F), weirdness, offset), biome));
		biomes.accept(Pair.of(Climate.parameters(t, h, continentalness, erosion, Climate.Parameter.point(1.0F), weirdness, offset), biome));
		ci.cancel();
	}

	@Inject(method = "maybePickWindsweptSavannaBiome", at = @At("HEAD"), cancellable = true)
	private void bwt$windsweptSavannaWhereSavannaIs(int temperatureIndex, int humidityIndex, Climate.Parameter weirdness, ResourceKey<Biome> underlyingBiome,
			CallbackInfoReturnable<ResourceKey<Biome>> cir) {
		if (BiomeBands.current() != BiomeBands.VANILLA && !BiomeBands.savannaClimate(temperatureIndex, humidityIndex)) {
			cir.setReturnValue(underlyingBiome);
		}
	}
}
