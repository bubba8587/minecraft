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

/** The rune picker's choice: client to server, the rune a held Chisel carves (or -1: cycle) (specs/totems-artifacts/chisel.md). */
public final class ChiselPick {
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

	/** Sets the rune a Chisel carves; -1 (or anything out of range) sets it back to cycling. */
	public static void choose(ItemStack stack, int rune) {
		if (rune >= 0 && rune < ChiselTuning.RUNES) {
			stack.set(ModComponents.CHISEL_RUNE, rune);
		} else {
			stack.remove(ModComponents.CHISEL_RUNE);
		}
	}

	/** The rune a Chisel carves, or -1 when it cycles. */
	public static int chosen(ItemStack stack) {
		Integer rune = stack.get(ModComponents.CHISEL_RUNE);
		return rune != null && rune >= 0 && rune < ChiselTuning.RUNES ? rune : -1;
	}

	/** Client to server: the hand holding the Chisel and the rune picked (-1: cycle). */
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
