package io.github.bubba8587.bubbas_field_guide;

import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Bubba's Field Guide: the field guide as an in-game book whose pages unlock with play (specs/field-guide-mod.md). */
public class BubbasFieldGuide implements ModInitializer {
	public static final String MOD_ID = "bubbas_field_guide";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
	}
}
