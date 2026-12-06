// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.client.chisel;

import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.bubba8587.bubbas_totems_artifacts.relic.RelicRunes;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.resources.Identifier;

/** Draws a relic map's rune code as a grid in vanilla's enchanting letters, on a paper tab in the map's top-left corner (map units: 0 to 128, y down). */
public final class RelicMapRunes {
	private static final FontDescription ALT = new FontDescription.Resource(Identifier.withDefaultNamespace("alt"));
	private static final Identifier PAPER = Identifier.withDefaultNamespace("textures/map/map_background.png");
	/** One grid cell, in map units. */
	private static final float CELL = 14.0F;
	private static final float SCALE = 1.4F;
	private static final float MARGIN = 6.0F;
	private static final int INK = 0xFF3A2A1C;
	/** From the map's top-left corner to the tab. */
	private static final float INSET = 4.0F;

	private RelicMapRunes() {
	}

	public static void submit(List<Integer> runes, PoseStack poseStack, SubmitNodeCollector collector, int lightCoords) {
		int side = RelicRunes.side(runes.size());
		float w = side * CELL + MARGIN * 2.0F;
		float x0 = INSET;
		float y0 = INSET;
		float y1 = y0 + w;
		collector.submitCustomGeometry(poseStack, RenderTypes.text(PAPER), (pose, buffer) -> {
			buffer.addVertex(pose, x0, y1, -0.015F).setColor(-1).setUv(0.0F, 1.0F).setLight(lightCoords);
			buffer.addVertex(pose, x0 + w, y1, -0.015F).setColor(-1).setUv(1.0F, 1.0F).setLight(lightCoords);
			buffer.addVertex(pose, x0 + w, y0, -0.015F).setColor(-1).setUv(1.0F, 0.0F).setLight(lightCoords);
			buffer.addVertex(pose, x0, y0, -0.015F).setColor(-1).setUv(0.0F, 0.0F).setLight(lightCoords);
		});
		for (int i = 0; i < runes.size(); i++) {
			int r = i / side;
			int c = i % side;
			Component letter = Component.literal(String.valueOf((char) ('a' + runes.get(i)))).withStyle(s -> s.withFont(ALT));
			float cx = x0 + MARGIN + c * CELL + CELL / 2.0F;
			float cy = y0 + MARGIN + r * CELL + CELL / 2.0F;
			poseStack.pushPose();
			poseStack.translate(cx - 3.0F * SCALE, cy - 3.5F * SCALE, -0.03F);
			poseStack.scale(SCALE, SCALE, -1.0F);
			poseStack.translate(0.0F, 0.0F, 0.1F);
			collector.order(1).submitText(poseStack, 0.0F, 0.0F, letter.getVisualOrderText(), false, Font.DisplayMode.NORMAL, lightCoords, INK, 0, 0);
			poseStack.popPose();
		}
	}
}
