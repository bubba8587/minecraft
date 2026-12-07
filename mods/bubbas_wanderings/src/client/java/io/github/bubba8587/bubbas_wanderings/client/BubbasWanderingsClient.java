package io.github.bubba8587.bubbas_wanderings.client;

import io.github.bubba8587.bubbas_wanderings.client.wanderer.WandererRenderer;
import net.fabricmc.api.ClientModInitializer;

public class BubbasWanderingsClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		WandererRenderer.initialize();
	}
}
