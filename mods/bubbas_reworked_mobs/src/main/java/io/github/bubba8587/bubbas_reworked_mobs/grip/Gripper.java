// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.grip;

/**
 * A mob that holds its victim as a passenger, so the shared grip mixins apply (specs/spiders/nests.md,
 * specs/drowned/README.md).
 */
public interface Gripper {
	/** Lang key of the action-bar hint a held player sees. */
	String grabbedHintKey();
}
