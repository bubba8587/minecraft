// dte:B15
package io.github.bubba8587.bubbas_wanderings.registry;

import java.util.List;

import com.mojang.serialization.Codec;

import io.github.bubba8587.bubbas_wanderings.BubbasWanderings;
import io.github.bubba8587.bubbas_wanderings.site.Site;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;

/** Data attachments, registered first thing so saved worlds keep them. */
public final class ModAttachments {
	/** On a chunk: the puzzle sites whose block is in it (site/Sites). */
	public static final AttachmentType<List<Site>> SITES = AttachmentRegistry.createPersistent(BubbasWanderings.id("sites"), Site.CODEC.listOf());
	/** On a level: who has flown each aerial glide course, by its first ring's position (structure/GlideRings). */
	public static final AttachmentType<List<io.github.bubba8587.bubbas_wanderings.structure.GlideRings.Run>> COURSE_RUNS = AttachmentRegistry.createPersistent(
			BubbasWanderings.id("course_runs"), io.github.bubba8587.bubbas_wanderings.structure.GlideRings.Run.CODEC.listOf());

	/** On a wanderer's companion animal: its ticks left before it leaves (wanderer/WandererCompanions). */
	public static final AttachmentType<Integer> COMPANION_STAY = AttachmentRegistry.createPersistent(BubbasWanderings.id("companion_stay"), Codec.INT);

	private ModAttachments() {
	}

	public static void initialize() {
	}
}
