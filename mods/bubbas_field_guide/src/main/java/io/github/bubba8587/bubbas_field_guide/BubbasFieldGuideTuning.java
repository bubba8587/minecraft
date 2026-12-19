package io.github.bubba8587.bubbas_field_guide;

/** Every number the owner tunes by playing or looking. */
public final class BubbasFieldGuideTuning {
	private BubbasFieldGuideTuning() {
	}

	// --- pause button ---

	/** Gap (GUI pixels) between the book button and the Advancements button to its right: vanilla's pause-menu spacing. */
	public static final int BUTTON_GAP = 4;
	/** The new-page pip (GUI pixels): its size, and how far it hangs past the button's top-right corner. */
	public static final int PIP_SIZE = 7;
	public static final int PIP_OVERHANG = 2;

	// --- new-page sound ---

	/** The page-turn played the first time a page opens: quieter than turning a page in the book (1.0). */
	public static final float NEW_PAGE_VOLUME = 0.5F;
	public static final float NEW_PAGE_PITCH = 1.0F;

	// --- the book screen ---

	/** Room (GUI pixels) kept free under the spread for the page arrows and numbers. */
	public static final int FOOTER = 26;
	/** Room (GUI pixels) kept free above the spread. */
	public static final int HEADER = 8;
	/** The least room (GUI pixels) under the spread that still holds the page arrows (17 tall): used to land a page on a whole multiple. */
	public static final int TIGHT_FOOTER = 20;
	/** A whole-multiple size is drawn when it is at least this share of the size that fits with full room; else the spread fits smoothly. */
	public static final float CRISP_SHARE = 0.8F;
	/** Room (GUI pixels) kept free at each side. */
	public static final int SIDE_MARGIN = 8;
	/** Smallest share of a page's art size drawn before the art is shrunk anyway to fit (the window is very small). */
	public static final float MIN_SCALE = 0.25F;
	/** A locked page's number: its height as a share of the page's, and how far up from the bottom edge its center sits. */
	public static final float LOCKED_NUMBER_HEIGHT = 1.0F / 30.0F;
	public static final float LOCKED_NUMBER_FROM_BOTTOM = 60.0F / 2344.0F;
	/** Room (GUI pixels) kept free at each side for the chapter bookmarks, beside SIDE_MARGIN: a tab and a selected tab's step out. */
	public static final int BOOKMARK_ROOM = 24;
	/** Mip levels made for the page art, for drawing it smaller than its size without shimmer (704 x 896 allows 6). */
	public static final int PAGE_MIP_LEVELS = 3;

	// --- navigation ---

	/** A chapter bookmark (GUI pixels): its sprite, how much of it tucks under the page, and how far the chapter you're in steps out. */
	public static final int BOOKMARK_W = 24;
	public static final int BOOKMARK_H = 16;
	public static final int BOOKMARK_TUCK = 3;
	public static final int BOOKMARK_SELECTED_OUT = 2;
	/** Bookmark spacing (GUI pixels, top to top) when the page is tall enough, and the gap above the first and below the last. */
	public static final int BOOKMARK_PITCH = 20;
	public static final int BOOKMARK_INSET = 6;
	/** The back button (GUI pixels): its size and its gap left of the previous-page arrow. */
	public static final int RETURN_SIZE = 14;
	public static final int RETURN_GAP = 6;
	/** Jumps remembered for the back button while the book is open. */
	public static final int HISTORY_LIMIT = 32;
	/** A page tab's click box grows this many art pixels on every side, so small tabs are easy to hit at small sizes. */
	public static final float HOTSPOT_PAD = 6.0F;
	/** A hovered tab's tint (ARGB) and outline. */
	public static final int HOTSPOT_TINT = 0x40FFD860;
	public static final int HOTSPOT_OUTLINE = 0xC0E0A020;
}
