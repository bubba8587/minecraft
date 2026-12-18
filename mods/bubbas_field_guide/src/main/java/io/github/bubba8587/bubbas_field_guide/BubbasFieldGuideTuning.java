package io.github.bubba8587.bubbas_field_guide;

/** Every number the owner tunes by playing or looking. */
public final class BubbasFieldGuideTuning {
	private BubbasFieldGuideTuning() {
	}

	// --- pause button ---

	/** Gap (GUI pixels) between the book button and the Advancements button to its right: vanilla's pause-menu spacing. */
	public static final int BUTTON_GAP = 4;

	// --- the book screen ---

	/** Room (GUI pixels) kept free under the spread for the page arrows and numbers. */
	public static final int FOOTER = 26;
	/** Room (GUI pixels) kept free above the spread. */
	public static final int HEADER = 8;
	/** Room (GUI pixels) kept free at each side. */
	public static final int SIDE_MARGIN = 8;
	/** Smallest share of a page's art size drawn before the art is shrunk anyway to fit (the window is very small). */
	public static final float MIN_SCALE = 0.25F;
	/** A locked page's number: its height as a share of the page's, and how far up from the bottom edge its centre sits. */
	public static final float LOCKED_NUMBER_HEIGHT = 1.0F / 30.0F;
	public static final float LOCKED_NUMBER_FROM_BOTTOM = 60.0F / 2344.0F;
	/** Mip levels made for the page art, for drawing it smaller than its size without shimmer (704 x 896 allows 6). */
	public static final int PAGE_MIP_LEVELS = 3;
}
