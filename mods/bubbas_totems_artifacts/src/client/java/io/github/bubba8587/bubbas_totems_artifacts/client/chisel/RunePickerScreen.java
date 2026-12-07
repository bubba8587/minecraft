// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.client.chisel;

import io.github.bubba8587.bubbas_totems_artifacts.chisel.ChiselPick;
import io.github.bubba8587.bubbas_totems_artifacts.chisel.ChiselTuning;
import io.github.bubba8587.bubbas_totems_artifacts.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.event.player.UseItemCallback;

/** The Chisel's rune picker: the 26 runes, Cycle and None; a pick is sent to the server and the screen closes (specs/totems-artifacts/chisel.md). */
public class RunePickerScreen extends Screen {
	private static final FontDescription ALT = new FontDescription.Resource(Identifier.withDefaultNamespace("alt"));
	private static final int COLUMNS = 13;
	private static final int CELL = 20;
	private static final int GAP = 2;
	private static final int OPTION_WIDTH = 60;
	private static final int HIGHLIGHT = 0xFFFFFFFF;

	private final InteractionHand hand;
	private final int picked;

	public RunePickerScreen(InteractionHand hand, int picked) {
		super(Component.translatable("screen.bubbas_totems_artifacts.rune_picker"));
		this.hand = hand;
		this.picked = picked;
	}

	/** Sneak-use with a Chisel, not on a block: open the picker on the client. */
	public static void initialize() {
		UseItemCallback.EVENT.register((player, level, hand) -> {
			ItemStack stack = player.getItemInHand(hand);
			if (level.isClientSide() && player.isSecondaryUseActive() && stack.is(ModItems.CHISEL)) {
				Minecraft mc = Minecraft.getInstance();
				mc.gui.setScreen(new RunePickerScreen(hand, ChiselPick.chosen(stack)));
			}
			return InteractionResult.PASS;
		});
	}

	@Override
	protected void init() {
		int gridWidth = COLUMNS * CELL + (COLUMNS - 1) * GAP;
		int left = (this.width - gridWidth) / 2;
		int top = this.height / 2 - CELL - GAP;
		for (int rune = 0; rune < ChiselTuning.RUNES; rune++) {
			int r = rune;
			Component glyph = Component.literal(String.valueOf((char) ('a' + rune))).withStyle(s -> s.withFont(ALT));
			this.addRenderableWidget(Button.builder(glyph, b -> pick(r))
					.bounds(left + (rune % COLUMNS) * (CELL + GAP), top + (rune / COLUMNS) * (CELL + GAP), CELL, CELL).build());
		}
		this.addRenderableWidget(Button.builder(Component.translatable("screen.bubbas_totems_artifacts.rune_picker.cycle"), b -> pick(ChiselPick.CYCLE))
				.bounds(cycleX(), optionsY(top), OPTION_WIDTH, CELL).build());
		this.addRenderableWidget(Button.builder(Component.translatable("screen.bubbas_totems_artifacts.rune_picker.none"), b -> pick(ChiselPick.NONE))
				.bounds(noneX(), optionsY(top), OPTION_WIDTH, CELL).build());
	}

	private int cycleX() {
		return this.width / 2 - OPTION_WIDTH - GAP * 2;
	}

	private int noneX() {
		return this.width / 2 + GAP * 2;
	}

	private static int optionsY(int top) {
		return top + 2 * (CELL + GAP) + 6;
	}

	private void pick(int rune) {
		ClientPlayNetworking.send(new ChiselPick.Payload(this.hand, rune));
		this.onClose();
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
		super.extractRenderState(graphics, mouseX, mouseY, a);
		int gridWidth = COLUMNS * CELL + (COLUMNS - 1) * GAP;
		int left = (this.width - gridWidth) / 2;
		int top = this.height / 2 - CELL - GAP;
		graphics.centeredText(this.font, this.title, this.width / 2, top - 16, -1);
		// The current pick: a white frame around its button.
		if (this.picked >= 0) {
			graphics.outline(left + (this.picked % COLUMNS) * (CELL + GAP) - 1, top + (this.picked / COLUMNS) * (CELL + GAP) - 1, CELL + 2, CELL + 2, HIGHLIGHT);
		} else {
			int x = this.picked == ChiselPick.NONE ? noneX() : cycleX();
			graphics.outline(x - 1, optionsY(top) - 1, OPTION_WIDTH + 2, CELL + 2, HIGHLIGHT);
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
