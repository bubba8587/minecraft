// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.chisel;

/**
 * A rune's colours from its block's texture (sRGB, 0..1): the carving's darkening of its own texture and the lit rune's added light,
 * so every block's runes differ from it by the same perceived lightness (CIELAB L*) (specs/totems-artifacts/chisel.md).
 */
public final class RuneShade {
	private RuneShade() {
	}

	/**
	 * How much the carving darkens the block's texture before multiplying it over the block at CARVE_OPACITY: chosen so the result
	 * (on the block's average colour) is CARVE_LIGHTNESS darker in L*. A pixel's multiplier is {@link #multiplier}.
	 */
	public static float carve(float[] average) {
		float[] block = shaded(average);
		double target = lightness(block) - ChiselTuning.CARVE_LIGHTNESS;
		double lo = 0.0;
		double hi = 4.0;
		for (int i = 0; i < 40; i++) {
			double mid = (lo + hi) / 2;
			float k = (float) mid;
			float[] out = { block[0] * multiplier(average[0], k), block[1] * multiplier(average[1], k), block[2] * multiplier(average[2], k) };
			if (lightness(out) > target) {
				hi = mid;
			} else {
				lo = mid;
			}
		}
		return (float) ((lo + hi) / 2);
	}

	/** One channel's multiplier for a texel of the block's texture: the texel times the darkening, laid over at CARVE_OPACITY. */
	public static float multiplier(float texel, float darkening) {
		double o = ChiselTuning.CARVE_OPACITY;
		return (float) Math.min(1.0, 1.0 - o + o * texel * darkening);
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
