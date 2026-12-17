// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.slime;

/** Accessor implemented by SlimeMixin to expose a Slime's mind and move control to internal hooks and tests. */
public interface SlimeAccess {
	SlimeMind brm$slimeMind();

	void brm$steerSlime(float yaw, double speed);
}
