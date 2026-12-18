// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SimpleAnimatedParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;

/** The Unending glint: vanilla's glitter sprites in the charge bar's pale cyan, rising slowly and fading to white. */
public class UnendingParticle extends SimpleAnimatedParticle {
	private static final int COLOR = io.github.bubba8587.bubbas_totems_artifacts.thebeginning.EchoTuning.CHARGE_BAR_COLOR;

	private UnendingParticle(ClientLevel level, double x, double y, double z, double xa, double ya, double za, SpriteSet sprites, RandomSource random) {
		super(level, x, y, z, sprites, -0.06F);
		this.xd = xa;
		this.yd = ya;
		this.zd = za;
		this.quadSize *= 0.6F + random.nextFloat() * 0.3F;
		this.lifetime = 26 + random.nextInt(14);
		this.setColor(COLOR);
		this.setFadeColor(0xFFFFFF);
		this.setSpriteFromAge(sprites);
	}

	@Override
	public void move(double xa, double ya, double za) {
		this.setBoundingBox(this.getBoundingBox().move(xa, ya, za));
		this.setLocationFromBoundingbox();
	}

	public static class Provider implements ParticleProvider<SimpleParticleType> {
		private final SpriteSet sprites;

		public Provider(SpriteSet sprites) {
			this.sprites = sprites;
		}

		@Override
		public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z, double xa, double ya, double za,
				RandomSource random) {
			return new UnendingParticle(level, x, y, z, xa, ya, za, sprites, random);
		}
	}
}
