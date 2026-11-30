// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.camp;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.jspecify.annotations.Nullable;

/**
 * Camp members' posts (specs/monster-camps/dungeons.md "Camps become mini dungeons"): a member is posted to the surface or to
 * one floor. Its walk area is its room, everything below and the tunnels between (surface members: the clearing and
 * every floor). A floor guard's or leader's sight area is everything within the chase leash of its walk area. The mob's
 * vanilla home answers with these areas (mixin/CampMemberMixin).
 */
public final class CampPosts {
	private CampPosts() {
	}

	/** Mobs carry their area (mixin/CampMemberMixin). */
	public interface Holder {
		@Nullable Area brm$area();

		void brm$setArea(@Nullable Area area);
	}

	/** Where a posted member may walk and whom it may target. */
	public static final class Area {
		public final int floor;
		/** Floors and shelters: chases end at the chase leash and it walks back to its walk area. */
		public final boolean leashed;
		final List<BoundingBox> walk;
		final List<BoundingBox> sight;
		final @Nullable BlockPos sphere;
		final int sphereRadius;
		public final BlockPos spot;
		/** The vanilla home that keeps strolls filtered: the walk area's middle, out to its far corner. */
		public final BlockPos home;
		public final int homeRadius;

		Area(int floor, boolean leashed, List<BoundingBox> walk, List<BoundingBox> sight, @Nullable BlockPos sphere, int sphereRadius, BlockPos spot) {
			this.floor = floor;
			this.leashed = leashed;
			this.walk = List.copyOf(walk);
			this.sight = List.copyOf(sight);
			this.sphere = sphere;
			this.sphereRadius = sphereRadius;
			this.spot = spot;
			BoundingBox all = null;
			for (BoundingBox box : walk) {
				all = all == null ? new BoundingBox(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ()) : all.encapsulate(box);
			}
			if (sphere != null) {
				BoundingBox s = new BoundingBox(sphere).inflatedBy(sphereRadius);
				all = all == null ? s : all.encapsulate(s);
			}
			this.home = all == null ? spot : all.getCenter();
			this.homeRadius = all == null ? 1 : (int) Math.ceil(Math.sqrt(sq(all.getXSpan()) + sq(all.getYSpan()) + sq(all.getZSpan())) / 2.0) + 1;
		}

		private static double sq(int v) {
			return (double) v * v;
		}

		private boolean inSphere(BlockPos pos) {
			return sphere != null && sphere.distSqr(pos) < (double) sphereRadius * sphereRadius;
		}

		/** Inside the walk area. */
		public boolean walks(BlockPos pos) {
			return inSphere(pos) || in(walk, pos);
		}

		/** Inside the sight area: the surface members' sphere, or within the chase leash of a floor's walk area. */
		public boolean sees(BlockPos pos) {
			if (inSphere(pos) || in(sight, pos)) {
				return true;
			}
			return leashed && pastWalk(pos) <= CampTuning.CHASE_LEASH;
		}

		/** Straight-line blocks from the walk area (0 inside it). */
		public double pastWalk(BlockPos pos) {
			double best = Double.MAX_VALUE;
			for (int i = 0; i < walk.size(); i++) {
				BoundingBox b = walk.get(i);
				double dx = Math.max(0, Math.max(b.minX() - pos.getX(), pos.getX() - b.maxX()));
				double dy = Math.max(0, Math.max(b.minY() - pos.getY(), pos.getY() - b.maxY()));
				double dz = Math.max(0, Math.max(b.minZ() - pos.getZ(), pos.getZ() - b.maxZ()));
				best = Math.min(best, Math.sqrt(dx * dx + dy * dy + dz * dz));
			}
			return best;
		}

		private static boolean in(List<BoundingBox> boxes, BlockPos pos) {
			for (int i = 0; i < boxes.size(); i++) {
				if (boxes.get(i).isInside(pos)) {
					return true;
				}
			}
			return false;
		}
	}

	private static final Map<CampSite, Area[]> AREAS = new WeakHashMap<>();

	/** The area of a post at the camp (0 the surface, n a floor), or null when the camp has no such floor. */
	public static @Nullable Area area(CampSite site, int floor) {
		if (site.floors.isEmpty() || floor < 0 || floor > site.floors.size()) {
			return null;
		}
		Area[] areas = AREAS.computeIfAbsent(site, s -> new Area[s.floors.size() + 1]);
		if (areas[floor] == null) {
			areas[floor] = build(site, floor);
		}
		return areas[floor];
	}

	private static Area build(CampSite site, int floor) {
		List<CampSite.Floor> floors = site.floors;
		List<BoundingBox> walk = new ArrayList<>();
		for (int k = Math.max(1, floor); k <= floors.size(); k++) {
			walk.add(floors.get(k - 1).room());
			if (k > Math.max(1, floor) || floor == 0) {
				walk.addAll(floors.get(k - 1).tunnel());
			}
		}
		List<BoundingBox> sight = new ArrayList<>(walk);
		BlockPos spot = floor >= 1 ? floors.get(floor - 1).spot() : site.centre.above();
		int radius = site.size == null ? 8 : site.size.radius + 2;
		return new Area(floor, floor >= 1, walk, sight, floor == 0 ? site.centre : null, radius, spot);
	}

	private static final Map<CampSite, Area[]> SHELTERS = new WeakHashMap<>();

	/** The area of the camp's i-th shelter (a tower or the skull rock): its cells with headroom, a block round; null when it has none. */
	public static @Nullable Area shelter(CampSite site, int i) {
		if (i < 0 || i >= site.shelters.size() || site.shelters.get(i).isEmpty()) {
			return null;
		}
		Area[] areas = SHELTERS.computeIfAbsent(site, s -> new Area[s.shelters.size()]);
		if (areas[i] == null) {
			List<BlockPos> cells = site.shelters.get(i);
			BoundingBox box = BoundingBox.encapsulatingPositions(cells).orElseThrow();
			box = new BoundingBox(box.minX() - 1, box.minY(), box.minZ() - 1, box.maxX() + 1, box.maxY() + 2, box.maxZ() + 1);
			areas[i] = new Area(0, true, List.of(box), List.of(box), null, 0, cells.getFirst());
		}
		return areas[i];
	}

	/** A member's shelter from its tags, or -1. */
	public static int shelterOf(Mob mob) {
		for (String tag : mob.entityTags()) {
			if (tag.startsWith(CampTuning.SHELTER_TAG + ":")) {
				try {
					return Integer.parseInt(tag.substring(CampTuning.SHELTER_TAG.length() + 1));
				} catch (NumberFormatException ignored) {
					return -1;
				}
			}
		}
		return -1;
	}

	/** Posts a new surface member to one of the camp's shelters by day. */
	static void postShelter(Mob mob, CampSite site, int i) {
		mob.addTag(CampTuning.FLOOR_TAG + ":0");
		mob.addTag(CampTuning.SHELTER_TAG + ":" + i);
		Area area = shelter(site, i);
		if (area != null) {
			((Holder) mob).brm$setArea(area);
			mob.setHomeTo(area.home, area.homeRadius);
		}
	}

	/** A member's post from its tags: 0 the surface, n a floor; -1 when it has none (lookouts, older camps). */
	public static int postOf(Mob mob) {
		if (mob.entityTags().contains(CampTuning.LOOKOUT_TAG)) {
			return -1;
		}
		for (String tag : mob.entityTags()) {
			if (tag.startsWith(CampTuning.FLOOR_TAG + ":")) {
				try {
					return Integer.parseInt(tag.substring(CampTuning.FLOOR_TAG.length() + 1));
				} catch (NumberFormatException ignored) {
					return -1;
				}
			}
		}
		return -1;
	}

	/** Looks up a member's area from its tags (once per mob). */
	public static @Nullable Area resolve(ServerLevel level, Mob mob) {
		int post = postOf(mob);
		if (post < 0) {
			return null;
		}
		CampSite site = CampSites.siteOf(level, mob);
		if (site == null) {
			return null;
		}
		int shelter = shelterOf(mob);
		return shelter >= 0 ? shelter(site, shelter) : area(site, post);
	}

	/** Posts a new member: its tag, its area and the home that goes with it. */
	static void post(Mob mob, CampSite site, int floor) {
		mob.addTag(CampTuning.FLOOR_TAG + ":" + floor);
		Area area = area(site, floor);
		if (area != null) {
			((Holder) mob).brm$setArea(area);
			if (floor >= 1) {
				mob.setHomeTo(area.home, area.homeRadius);
			}
		}
	}
}
