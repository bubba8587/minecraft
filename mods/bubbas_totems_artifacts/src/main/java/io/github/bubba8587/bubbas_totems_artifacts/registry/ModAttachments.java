// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.registry;

import java.util.List;

import io.github.bubba8587.bubbas_totems_artifacts.BubbasTotemsArtifacts;
import io.github.bubba8587.bubbas_totems_artifacts.chisel.Runes;
import io.github.bubba8587.bubbas_totems_artifacts.gathering.GatherMotion;
import io.github.bubba8587.bubbas_totems_artifacts.relic.RunePanel;
import net.minecraft.network.codec.ByteBufCodecs;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;

/** Data attachments, registered first thing so saved worlds keep them. */
public final class ModAttachments {
	/** On a chunk: its chiselled runes (chisel/Runes), saved and sent to every player who has the chunk. */
	public static final AttachmentType<List<Runes.Carving>> RUNES = AttachmentRegistry.create(BubbasTotemsArtifacts.id("runes"),
			builder -> builder.persistent(Runes.Carving.CODEC.listOf())
					.syncWith(Runes.Carving.STREAM_CODEC.apply(ByteBufCodecs.list()), AttachmentSyncPredicate.all()));
	/** On a chunk: the relic vault rune panels with a cell in it (relic/RunePanel). */
	public static final AttachmentType<List<RunePanel>> RUNE_PANELS = AttachmentRegistry.createPersistent(BubbasTotemsArtifacts.id("rune_panels"),
			RunePanel.CODEC.listOf());
	/** On a chunk: the totems its statues were set down from, when they carry data (statue/StatueStacks). */
	public static final AttachmentType<List<io.github.bubba8587.bubbas_totems_artifacts.statue.StatueStacks.Kept>> STATUE_STACKS = AttachmentRegistry.createPersistent(
			BubbasTotemsArtifacts.id("statue_stacks"), io.github.bubba8587.bubbas_totems_artifacts.statue.StatueStacks.Kept.CODEC.listOf());
	/** On a dropped item: the entity id of the Totem of Gathering holder pulling it (gathering/GatherMotion). */
	public static final AttachmentType<Integer> PULLED_BY = AttachmentRegistry.create(BubbasTotemsArtifacts.id("pulled_by"),
			builder -> builder.syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.all()));
	/** On a gathering ring member: its slot (gathering/GatherMotion). */
	public static final AttachmentType<GatherMotion.RingSlot> RING_SLOT = AttachmentRegistry.create(BubbasTotemsArtifacts.id("ring_slot"),
			builder -> builder.syncWith(GatherMotion.RingSlot.STREAM_CODEC, AttachmentSyncPredicate.all()));
	/** On a player: the overworld game tick when their Totem of Unending can save them again (survives relogs and death). */
	public static final AttachmentType<Long> UNENDING_READY_AT = AttachmentRegistry.create(BubbasTotemsArtifacts.id("unending_ready_at"),
			builder -> builder.persistent(com.mojang.serialization.Codec.LONG).copyOnDeath());

	/** On the Overworld: the Finality Echo has been defeated (once per world). */
	public static final AttachmentType<Boolean> FINALITY_ECHO_MET = AttachmentRegistry.createPersistent(BubbasTotemsArtifacts.id("finality_echo_met"),
			com.mojang.serialization.Codec.BOOL);

	private ModAttachments() {
	}

	public static void initialize() {
	}
}
