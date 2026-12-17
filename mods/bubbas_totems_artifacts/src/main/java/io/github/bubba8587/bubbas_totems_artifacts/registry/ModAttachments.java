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
	/** On a dropped item: the entity id of the Totem of Gathering holder pulling it (gathering/GatherMotion). */
	public static final AttachmentType<Integer> PULLED_BY = AttachmentRegistry.create(BubbasTotemsArtifacts.id("pulled_by"),
			builder -> builder.syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.all()));
	/** On a gathering ring member: its slot (gathering/GatherMotion). */
	public static final AttachmentType<GatherMotion.RingSlot> RING_SLOT = AttachmentRegistry.create(BubbasTotemsArtifacts.id("ring_slot"),
			builder -> builder.syncWith(GatherMotion.RingSlot.STREAM_CODEC, AttachmentSyncPredicate.all()));
	/** On the Overworld: The Beginning dimension progression and gate links (nexus/BeginningState). */
	public static final AttachmentType<io.github.bubba8587.bubbas_totems_artifacts.nexus.BeginningState.Saved> BEGINNING_STATE =
			AttachmentRegistry.createPersistent(BubbasTotemsArtifacts.id("beginning_state"),
					io.github.bubba8587.bubbas_totems_artifacts.nexus.BeginningState.Saved.CODEC);

	private ModAttachments() {
	}

	public static void initialize() {
	}
}
