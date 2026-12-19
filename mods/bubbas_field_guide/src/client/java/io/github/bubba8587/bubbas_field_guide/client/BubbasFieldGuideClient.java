package io.github.bubba8587.bubbas_field_guide.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.gui.screens.PauseScreen;

public class BubbasFieldGuideClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		OpenKey.register();
		NewPages.register();
		ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
			if (screen instanceof PauseScreen pause && pause.showsPauseMenu()) {
				PauseButton.add(pause);
			}
		});
	}
}
