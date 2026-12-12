// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.client.inventory;

import io.github.bubba8587.bubbas_world_tweaks.inventory.ExtraRows;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import org.jspecify.annotations.Nullable;

/** Extra inventory rows: draws a container background split around the extra rows, from its own texture. */
public final class ExtraRowsDraw {
	private ExtraRowsDraw() {
	}

	private record Split(int left, int right, int top, int rowsTop, int bottom) {
	}

	private static @Nullable Split active;
	private static boolean drawing;

	/** Top of the slot holding inventory index 9 (first main row), or -1 when the menu has no player inventory. */
	public static int firstRowY(AbstractContainerMenu menu) {
		for (Slot slot : menu.slots) {
			if (slot.container instanceof Inventory && slot.getContainerSlot() == 9) {
				return slot.y;
			}
		}
		return -1;
	}

	public static void begin(Screen screen) {
		active = null;
		if (screen instanceof ExtraRowsScreen s && s.bubbas_world_tweaks$rowsTop() >= 0) {
			int top = s.bubbas_world_tweaks$top();
			active = new Split(s.bubbas_world_tweaks$left(), s.bubbas_world_tweaks$left() + s.bubbas_world_tweaks$width(), top,
					top + s.bubbas_world_tweaks$rowsTop(), top + s.bubbas_world_tweaks$vanillaHeight());
		}
	}

	public static void end() {
		active = null;
	}

	/** Draws a background blit split around the extra rows; false when it is not one to split. */
	public static boolean blit(GuiGraphicsExtractor g, GuiPipeline pipeline, Identifier texture, int x, int y, float u, float v,
			int w, int h, int srcW, int srcH, int texW, int texH, int color) {
		Split s = active;
		if (s == null || drawing || srcW != w || srcH != h || x < s.left || x + w > s.right || y < s.top || y >= s.bottom) {
			return false;
		}
		int end = Math.min(y + h, s.bottom);
		int split = s.rowsTop + 54;
		drawing = true;
		try {
			if (end <= split) {
				part(g, pipeline, texture, x, y, u, v, w, end - y, texW, texH, color);
			} else if (y >= split) {
				part(g, pipeline, texture, x, y + ExtraRows.PIXELS, u, v, w, end - y, texW, texH, color);
			} else {
				part(g, pipeline, texture, x, y, u, v, w, split - y, texW, texH, color);
				if (s.rowsTop >= y) {
					for (int done = 0; done < ExtraRows.PIXELS; done += 54) {
						part(g, pipeline, texture, x, split + done, u, v + (s.rowsTop - y), w, Math.min(54, ExtraRows.PIXELS - done), texW, texH, color);
					}
				}
				part(g, pipeline, texture, x, split + ExtraRows.PIXELS, u, v + (split - y), w, end - split, texW, texH, color);
			}
		} finally {
			drawing = false;
		}
		return true;
	}

	private static void part(GuiGraphicsExtractor g, GuiPipeline pipeline, Identifier texture, int x, int y, float u, float v,
			int w, int h, int texW, int texH, int color) {
		g.blit(pipeline, texture, x, y, u, v, w, h, w, h, texW, texH, color);
	}
}
