// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.chisel;

/**
 * A rune's colours from its block's texture (sRGB, 0..1): the carving's multiply of its own texture, and the lit rune's added
 * light, set to a perceived lightness (CIELAB L*) above the block (specs/totems-artifacts/chisel.md).
 */
public final class RuneShade {
	private RuneShade() {
	}

	/**
	 * The carving's multiplier for a texel of the block's texture (the owner's Krita layer stack): the texture at TEXTURE_OPACITY
	 * over a black rune, its HSL lightness scaled by 1 + LIGHTNESS_FILTER, that group multiplied over the block at GROUP_OPACITY.
	 */
	public static float[] multiplier(float[] texel) {
		float[] layer = new float[3];
		for (int i = 0; i < 3; i++) {
			layer[i] = (float) (ChiselTuning.TEXTURE_OPACITY * texel[i]);
		}
		layer = hslLightness(layer, 1.0 + ChiselTuning.LIGHTNESS_FILTER);
		float[] out = new float[3];
		for (int i = 0; i < 3; i++) {
			out[i] = (float) (1.0 - ChiselTuning.GROUP_OPACITY + ChiselTuning.GROUP_OPACITY * layer[i]);
		}
		return out;
	}

	/** A colour with its HSL lightness scaled, hue and HSL saturation kept (Krita's HSL lightness filter at a negative value). */
	public static float[] hslLightness(float[] c, double scale) {
		double max = Math.max(c[0], Math.max(c[1], c[2]));
		double min = Math.min(c[0], Math.min(c[1], c[2]));
		double l = (max + min) / 2;
		double chroma = max - min;
		double s = chroma == 0 ? 0 : chroma / (1 - Math.abs(2 * l - 1));
		double l2 = Math.max(0, Math.min(1, l * scale));
		double chroma2 = s * (1 - Math.abs(2 * l2 - 1));
		float[] out = new float[3];
		for (int i = 0; i < 3; i++) {
			// Each channel keeps its place between min and max (the hue); the band is re-centred on the new lightness.
			double t = chroma == 0 ? 0.5 : (c[i] - min) / chroma;
			out[i] = (float) Math.max(0, Math.min(1, l2 - chroma2 / 2 + t * chroma2));
		}
		return out;
	}


	/** The lit rune's added light per channel: the block's hue at full value, scaled so the result is LIT_LIGHTNESS brighter in L*. */
	public static float[] lit(float[] average) {
		float[] block = shaded(average);
		double[] hue = hue(block, 1.0);
		double target = lightness(block) + ChiselTuning.LIT_LIGHTNESS;
		double lo = 0.0;
		double hi = 1.0;
		for (int i = 0; i < 30; i++) {
			double mid = (lo + hi) / 2;
			if (lightness(plus(block, hue, mid)) < target) {
				lo = mid;
			} else {
				hi = mid;
			}
		}
		double scale = (lo + hi) / 2;
		return new float[] { (float) (hue[0] * scale), (float) (hue[1] * scale), (float) (hue[2] * scale) };
	}

	/** The block's colour as it shows on a REFERENCE_SHADE face. */
	public static float[] shaded(float[] c) {
		float k = ChiselTuning.REFERENCE_SHADE;
		return new float[] { c[0] * k, c[1] * k, c[2] * k };
	}

	/** The colour normalised so its brightest channel is 1, each channel raised to a power (1: as multiplying by itself does). */
	private static double[] hue(float[] c, double power) {
		double max = Math.max(1.0e-4, Math.max(c[0], Math.max(c[1], c[2])));
		return new double[] { Math.pow(c[0] / max, power), Math.pow(c[1] / max, power), Math.pow(c[2] / max, power) };
	}

	private static float[] times(float[] c, double[] m, double scale) {
		return new float[] { (float) (c[0] * m[0] * scale), (float) (c[1] * m[1] * scale), (float) (c[2] * m[2] * scale) };
	}

	private static float[] plus(float[] c, double[] g, double scale) {
		return new float[] { (float) Math.min(1, c[0] + g[0] * scale), (float) Math.min(1, c[1] + g[1] * scale),
				(float) Math.min(1, c[2] + g[2] * scale) };
	}

	/** CIELAB L* (0..100) of an sRGB colour. */
	public static double lightness(float[] c) {
		double y = 0.2126 * linear(c[0]) + 0.7152 * linear(c[1]) + 0.0722 * linear(c[2]);
		double f = y > 0.008856 ? Math.cbrt(y) : 7.787 * y + 16.0 / 116.0;
		return 116.0 * f - 16.0;
	}

	/** sRGB to linear light. */
	public static double linear(double v) {
		return v <= 0.04045 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4);
	}

	/** Linear light to sRGB. */
	public static double encode(double v) {
		v = Math.max(0, Math.min(1, v));
		return v <= 0.0031308 ? 12.92 * v : 1.055 * Math.pow(v, 1 / 2.4) - 0.055;
	}
}
