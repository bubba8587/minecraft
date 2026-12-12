// dte:C8
package io.github.bubba8587.bubbas_world_tweaks.client.inventory;

/** Extra inventory rows: what a container screen knows about its stretched background (implemented by a mixin). */
public interface ExtraRowsScreen {
	/** Top of the first main-inventory slot frame, from the image top; -1 when the screen shows no player inventory. */
	int bubbas_world_tweaks$rowsTop();

	/** The image height before the extra rows. */
	int bubbas_world_tweaks$vanillaHeight();

	int bubbas_world_tweaks$left();

	int bubbas_world_tweaks$top();

	int bubbas_world_tweaks$width();

	/** Creative: switches the extra rows on (inventory tab) or off, resizing the image. */
	void bubbas_world_tweaks$setExtraRows(int rowsTop, int vanillaHeight);
}
