// dte:B15
package io.github.bubba8587.bubbas_wanderings.registry;

import java.util.List;

import io.github.bubba8587.bubbas_wanderings.BubbasWanderings;
import io.github.bubba8587.bubbas_wanderings.site.Site;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;

/** Data attachments, registered first thing so saved worlds keep them. */
public final class ModAttachments {
	/** On a chunk: the puzzle sites whose block is in it (site/Sites). */
	public static final AttachmentType<List<Site>> SITES = AttachmentRegistry.createPersistent(BubbasWanderings.id("sites"), Site.CODEC.listOf());

	private ModAttachments() {
	}

	public static void initialize() {
	}
}
