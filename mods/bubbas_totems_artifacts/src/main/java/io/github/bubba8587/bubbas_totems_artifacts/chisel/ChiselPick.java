// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.chisel;

import io.github.bubba8587.bubbas_totems_artifacts.BubbasTotemsArtifacts;
import io.github.bubba8587.bubbas_totems_artifacts.registry.ModComponents;
import io.github.bubba8587.bubbas_totems_artifacts.registry.ModItems;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

/** The rune picker's choice: client to server, the rune a held Chisel carves, None (clears) or Cycle (specs/totems-artifacts/chisel.md). */
public final class ChiselPick {
	/** No pick: each use carves the next rune. Never stored: the component is absent. */
	public static final int CYCLE = -2;
	/** None: each use clears the face's rune. */
	public static final int NONE = Runes.BLANK;
	private ChiselPick() {
	}

	public static void initialize() {
		PayloadTypeRegistry.serverboundPlay().register(Payload.TYPE, Payload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Payload.TYPE, (payload, context) -> {
			ItemStack stack = context.player().getItemInHand(payload.hand());
			if (stack.is(ModItems.CHISEL)) {
				choose(stack, payload.rune());
			}
		});
	}

	/** Sets the rune a Chisel carves, or {@link #NONE}; {@link #CYCLE} (or anything out of range) sets it back to cycling. */
	public static void choose(ItemStack stack, int rune) {
		if (rune >= NONE && rune < ChiselTuning.RUNES) {
			stack.set(ModComponents.CHISEL_RUNE, rune);
		} else {
			stack.remove(ModComponents.CHISEL_RUNE);
		}
	}

	/** The rune a Chisel carves, {@link #NONE}, or {@link #CYCLE}. */
	public static int chosen(ItemStack stack) {
		Integer rune = stack.get(ModComponents.CHISEL_RUNE);
		return rune != null && rune >= NONE && rune < ChiselTuning.RUNES ? rune : CYCLE;
	}

	/** Client to server: the hand holding the Chisel and the rune picked ({@link #NONE}, {@link #CYCLE}). */
	public record Payload(InteractionHand hand, int rune) implements CustomPacketPayload {
		public static final Type<Payload> TYPE = new Type<>(BubbasTotemsArtifacts.id("chisel_pick"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Payload> CODEC = StreamCodec.composite(
				ByteBufCodecs.idMapper(i -> i == 1 ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND, InteractionHand::ordinal), Payload::hand,
				ByteBufCodecs.VAR_INT, Payload::rune,
				Payload::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}
}
