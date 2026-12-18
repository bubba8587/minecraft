package io.github.bubba8587.bubbas_field_guide.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.bubba8587.bubbas_field_guide.BubbasFieldGuide;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;

/** The key that opens the book in game, as L opens Advancements (specs/field-guide-mod.md "Key"). */
public final class OpenKey {
	public static final String NAME = "key.bubbas_field_guide.open";
	public static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(BubbasFieldGuide.id("field_guide"));
	public static final KeyMapping KEY = KeyMappingHelper.registerKeyMapping(
			new KeyMapping(NAME, InputConstants.Type.KEYBOARD, InputConstants.KEY_B, CATEGORY));

	private OpenKey() {
	}

	static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(OpenKey::tick);
	}

	private static void tick(Minecraft mc) {
		while (KEY.consumeClick()) {
			if (mc.player != null && mc.gui.screen() == null) {
				mc.gui.setScreen(new FieldGuideScreen(null));
			}
		}
	}
}
