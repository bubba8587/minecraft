// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.registry;

import java.util.List;

import io.github.bubba8587.bubbas_totems_artifacts.BubbasTotemsArtifacts;
import io.github.bubba8587.bubbas_totems_artifacts.chisel.Runes;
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

	private ModAttachments() {
	}

	public static void initialize() {
	}
}
