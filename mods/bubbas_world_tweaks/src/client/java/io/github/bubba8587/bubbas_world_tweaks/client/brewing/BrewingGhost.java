// dte:C8,B17
package io.github.bubba8587.bubbas_world_tweaks.client.brewing;

import io.github.bubba8587.bubbas_world_tweaks.brewing.BrewingBook;
import net.minecraft.client.gui.screens.recipebook.GhostSlots;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.inventory.BrewingStandMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.display.SlotDisplay;

/** Vanilla's ghost recipe slots, filled with a brewing entry's reagent and bottle in the stand's empty slots. */
final class BrewingGhost extends GhostSlots {
	private boolean shown;

	BrewingGhost() {
		super(() -> 0);
	}

	void show(BrewingBook.Entry entry, BrewingStandMenu menu, ContextMap context) {
		this.clear();
		Slot reagent = menu.getSlot(BrewingBook.REAGENT_SLOT);
		if (!reagent.hasItem()) {
			this.setInput(reagent, context, new SlotDisplay.ItemStackSlotDisplay(ItemStackTemplate.fromNonEmptyStack(entry.reagent())));
		}
		for (int b = 0; b < BrewingBook.BOTTLE_SLOTS; b++) {
			Slot bottle = menu.getSlot(b);
			if (!bottle.hasItem()) {
				this.setInput(bottle, context, new SlotDisplay.ItemStackSlotDisplay(ItemStackTemplate.fromNonEmptyStack(entry.input())));
			}
		}
		this.shown = true;
	}

	@Override
	public void clear() {
		super.clear();
		this.shown = false;
	}

	boolean isShown() {
		return this.shown;
	}
}
