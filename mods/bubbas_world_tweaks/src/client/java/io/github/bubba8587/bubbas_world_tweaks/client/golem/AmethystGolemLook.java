// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.client.golem;

import io.github.bubba8587.bubbas_world_tweaks.BubbasWorldTweaks;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;

/** Amethyst Golem looks: a model layer and texture each, picked by name tag like vanilla's "Toast" rabbit. */
public enum AmethystGolemLook {
	CROWNED("Crowned", "main", "amethyst_golem", AmethystGolemModel::createBodyLayer),
	FORK("Fork", "fork", "fork", AmethystGolemModel::createForkLayer),
	SHARDBACK("Shardback", "shardback", "shardback", AmethystGolemModel::createShardbackLayer),
	CHOIR("Choir", "choir", "choir", AmethystGolemModel::createChoirLayer);

	/** The name tag that shows this look. */
	public final String magicName;
	public final ModelLayerLocation layer;
	public final Identifier texture;
	public final Identifier highlight;
	final ModelLayerRegistry.TexturedLayerDefinitionProvider geometry;

	AmethystGolemLook(String magicName, String layer, String texture, ModelLayerRegistry.TexturedLayerDefinitionProvider geometry) {
		this.magicName = magicName;
		this.layer = new ModelLayerLocation(BubbasWorldTweaks.id("amethyst_golem"), layer);
		this.texture = BubbasWorldTweaks.id("textures/entity/amethyst_golem/" + texture + ".png");
		this.highlight = BubbasWorldTweaks.id("textures/entity/amethyst_golem/" + texture + "_highlight.png");
		this.geometry = geometry;
	}

	private static final AmethystGolemLook[] VALUES = values();

	/** The look a golem with this custom name wears (any letter case); Crowned without a matching name. */
	public static AmethystGolemLook of(@Nullable Component name) {
		if (name != null) {
			String s = name.getString();
			for (AmethystGolemLook look : VALUES) {
				if (look.magicName.equalsIgnoreCase(s)) {
					return look;
				}
			}
		}
		return CROWNED;
	}
}
