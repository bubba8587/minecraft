// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.spider;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

import io.github.bubba8587.bubbas_reworked_mobs.shared.ai.Phases;
import io.github.bubba8587.bubbas_reworked_mobs.shared.ai.Travel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.spider.Spider;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** A spider's rest up in a web (specs/spiders/territories.md). */
public class WebSettleGoal extends Goal implements io.github.bubba8587.bubbas_reworked_mobs.undead.FireWard.MindAtWork {
	/** A spider whose home is a territory web. */
	public static final String SETTLER_TAG = "bubbas_reworked_mobs.web_settler";
	/** A spider resting up in its web (no gravity; Stormie's movement steps aside). */
	public static final String RESTING_TAG = "bubbas_reworked_mobs.web_resting";

	public enum State {
		IDLE, WALK, CLIMB, REST, DOWN
	}

	private final Spider spider;
	private final @Nullable GiantSpider giant;
	private final Phases<State> phases;
	private final Travel<UUID> travel = new Travel<>(SpiderTuning.SETTLE_PATH_TRIES, SpiderTuning.SETTLE_SKIP_TICKS, SpiderTuning.SETTLE_PATH_PAUSE_TICKS);
	private @Nullable UUID web;
	private @Nullable Vec3 ground;
	private @Nullable Vec3 perch;
	private int nextCheck;
	private boolean wantRest;

	public WebSettleGoal(Spider spider) {
		this.spider = spider;
		this.giant = spider instanceof GiantSpider g ? g : null;
		setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.JUMP));
		Phases.Builder<State> b = Phases.of(giant != null ? "giant web rest" : "web settle", State.class)
				.random(new java.util.SplittableRandom(spider.getRandom().nextLong()))
				.openEnded(State.IDLE, giant != null ? "not resting: roaming, by night or with something to do" : "not at its web: its vanilla goals run")
				.limit(State.WALK, SpiderTuning.SETTLE_WALK_TICKS, State.IDLE)
				.limit(State.CLIMB, SpiderTuning.REST_CLIMB_TICKS, State.DOWN)
				.limit(State.DOWN, SpiderTuning.REST_CLIMB_TICKS, State.IDLE)
				.onEnter(State.CLIMB, r -> {
					spider.addTag(RESTING_TAG);
					spider.setNoGravity(true);
				})
				.onEnter(State.IDLE, r -> {
					unrest();
					spider.getNavigation().stop();
				});
		this.phases = (giant != null ? b.limit(State.REST, SpiderTuning.GIANT_REST_TICKS, State.DOWN)
				: b.then(State.REST, SpiderTuning.REST_TICKS_MIN, SpiderTuning.REST_TICKS_MAX, State.DOWN)).start(State.IDLE);
		if (!spider.level().isClientSide()) {
			phases.track(spider);
		}
	}

	/** Whether {@code spider} is resting up in a web (held still there). */
	public static boolean resting(Spider spider) {
		return spider.entityTags().contains(RESTING_TAG);
	}

	/** The web it has settled at, if any (tests). */
	public @Nullable UUID web() {
		return web;
	}

	public State state() {
		return phases.state();
	}

	@Override
	public boolean atWork() {
		return !phases.is(State.IDLE);
	}

	/** Test helper: places {@code spider} directly into REST in {@code web} above {@code ground}. */
	public static boolean restInWeb(Spider spider, SpunWeb web, Vec3 ground) {
		for (var wrapped : ((io.github.bubba8587.bubbas_reworked_mobs.mixin.MobGoalsAccessor) spider).brm$goalSelector().getAvailableGoals()) {
			if (wrapped.getGoal() instanceof WebSettleGoal goal) {
				goal.web = web.getUUID();
				goal.ground = ground;
				goal.perch = new Vec3(ground.x, web.getY() - spider.getBbHeight() * 0.5, ground.z);
				goal.wantRest = true;
				spider.addTag(RESTING_TAG);
				spider.setNoGravity(true);
				spider.snapTo(goal.perch.x, goal.perch.y, goal.perch.z, spider.getYRot(), spider.getXRot());
				goal.phases.go(State.REST, "resting (test)");
				return true;
			}
		}
		return false;
	}

	@Override
	public boolean canUse() {
		if (spider instanceof NestSpider || !(spider.level() instanceof ServerLevel level)) {
			return false;
		}
		if (!phases.is(State.IDLE)) {
			return true;
		}
		if (resting(spider)) {
			unrest(); // saved while resting
		}
		if (spider.tickCount < nextCheck) {
			return false;
		}
		nextCheck = spider.tickCount + SpiderTuning.SETTLE_CHECK_TICKS;
		if (spider.getTarget() != null || spider.isPassenger() || spider.isVehicle() || warded(level)) {
			return false;
		}
		return giant != null ? planGiantRest(level) : planSettle(level);
	}

	private boolean warded(ServerLevel level) {
		return io.github.bubba8587.bubbas_reworked_mobs.sense.Warded.from(spider) != null
				|| io.github.bubba8587.bubbas_reworked_mobs.sense.Warded.inWard(level, spider.blockPosition());
	}

	/** A small spider: settles at a subsidiary web of the territory it's in, and walks under it, maybe to climb up. */
	private boolean planSettle(ServerLevel level) {
		SpunWeb at = currentWeb(level);
		if (at == null) {
			unsettle();
			at = pick(level);
			if (at == null) {
				return false;
			}
			web = at.getUUID();
			spider.addTag(SETTLER_TAG);
			spider.setHomeTo(BlockPos.containing(at.position()), SpiderTuning.SETTLE_HOME_RADIUS);
		}
		ground = groundUnder(level, at.position());
		if (ground == null) {
			return false;
		}
		wantRest = spider.getRandom().nextFloat() < SpiderTuning.REST_CHANCE;
		if (!wantRest && horizontal(spider.position(), ground) < SpiderTuning.SETTLE_HOME_RADIUS * 0.5) {
			return false;
		}
		perch = new Vec3(ground.x, at.getY() - spider.getBbHeight() * 0.5, ground.z);
		phases.go(State.WALK, "off to its web");
		return true;
	}

	/** A giant by day, roaming with nothing to do: off to rest in its own web. */
	private boolean planGiantRest(ServerLevel level) {
		if (giant.task() != GiantSpider.Task.ROAM || !level.isBrightOutside()) {
			return false;
		}
		SpunWeb at = giant.restWeb();
		if (at == null || travel.skipped(at.getUUID(), level.getGameTime())) {
			return false;
		}
		ground = groundUnder(level, at.position());
		if (ground == null) {
			return false;
		}
		perch = new Vec3(ground.x, at.getY() - spider.getBbHeight() * 0.5, ground.z);
		if (!roomAt(perch)) {
			return false;
		}
		web = at.getUUID();
		wantRest = true;
		phases.go(State.WALK, "daylight: off to rest in its web");
		return true;
	}

	/** The ground under a web's hub: its own column, else the nearest one within 2 that has some. */
	private static @Nullable Vec3 groundUnder(Level level, Vec3 hub) {
		BlockPos top = BlockPos.containing(hub);
		for (BlockPos column : BlockPos.spiralAround(top, 2, Direction.EAST, Direction.SOUTH)) {
			BlockPos.MutableBlockPos pos = column.mutable();
			for (int down = 0; down < SpiderTuning.SETTLE_GROUND_DEPTH; down++, pos.move(Direction.DOWN)) {
				if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) {
					break;
				}
				BlockPos below = pos.below();
				if (level.getFluidState(pos).isEmpty() && level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)) {
					return Vec3.atBottomCenterOf(pos);
				}
			}
		}
		return null;
	}

	private static double horizontal(Vec3 a, Vec3 b) {
		return Math.hypot(a.x - b.x, a.z - b.z);
	}

	/** Its web if it still stands; a settler's only inside a territory that's still claimed. */
	private @Nullable SpunWeb currentWeb(ServerLevel level) {
		if (web == null || !(level.getEntity(web) instanceof SpunWeb w) || w.isRemoved()) {
			return null;
		}
		if (giant != null) {
			return w;
		}
		SpiderTerritories.Territory t = SpiderTerritories.at(level, BlockPos.containing(w.position()));
		return t != null && t.webs().stream().anyMatch(s -> s.id().equals(web)) ? w : null;
	}

	/** The nearest subsidiary web of the territory it stands in with room for another settler, not one it couldn't reach lately. */
	private @Nullable SpunWeb pick(ServerLevel level) {
		SpiderTerritories.Territory t = SpiderTerritories.at(level, spider.blockPosition());
		if (t == null) {
			return null;
		}
		long now = level.getGameTime();
		List<SpunWeb> subs = SpiderTerritories.subsidiaryWebs(level, t);
		return subs.stream().filter(w -> !travel.skipped(w.getUUID(), now) && settlers(level, w) < SpiderTuning.SETTLERS_PER_WEB)
				.min(Comparator.comparingDouble(w -> w.distanceToSqr(spider))).orElse(null);
	}

	private int settlers(ServerLevel level, SpunWeb w) {
		BlockPos hub = BlockPos.containing(w.position());
		return level.getEntitiesOfClass(Spider.class, w.span().inflate(SpiderTuning.SETTLE_HOME_RADIUS),
				s -> s != spider && s.entityTags().contains(SETTLER_TAG) && s.getHomePosition().equals(hub)).size();
	}

	private void unsettle() {
		if (web != null || spider.entityTags().contains(SETTLER_TAG)) {
			spider.removeTag(SETTLER_TAG);
			spider.clearHome();
		}
		web = null;
	}

	private void unrest() {
		spider.removeTag(RESTING_TAG);
		spider.setNoGravity(false);
		spider.resetFallDistance();
	}

	@Override
	public void start() {
		travel.startNew();
	}

	@Override
	public boolean canContinueToUse() {
		return !phases.is(State.IDLE) && spider.getTarget() == null && spider.isAlive() && !spider.isPassenger()
				&& (giant == null || giant.task() == GiantSpider.Task.ROAM);
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		phases.tick();
		ServerLevel level = (ServerLevel) spider.level();
		boolean scared = warded(level);
		switch (phases.state()) {
			case IDLE -> {
			}
			case WALK -> {
				if (scared) {
					phases.go(State.IDLE, "warded off");
				} else {
					walk(level);
				}
			}
			case CLIMB -> {
				if (scared) {
					phases.go(State.DOWN, "warded off");
				} else if (step(perch, SpiderTuning.REST_CLIMB_SPEED)) {
					phases.go(State.REST, "up in its web");
				}
			}
			case REST -> {
				spider.setDeltaMovement(Vec3.ZERO);
				spider.setPos(perch);
				if (currentWeb(level) == null) {
					phases.go(State.DOWN, "its web is gone");
				} else if (scared) {
					phases.go(State.DOWN, "warded off");
				} else if (giant != null && !level.isBrightOutside()) {
					phases.go(State.DOWN, "dusk");
				}
			}
			case DOWN -> {
				double speed = scared ? SpiderTuning.REST_CLIMB_SPEED * 2.0 : SpiderTuning.REST_CLIMB_SPEED;
				if (step(ground, speed)) {
					phases.go(State.IDLE, "down from its web");
				}
			}
		}
	}

	private void walk(ServerLevel level) {
		if (horizontal(spider.position(), ground) < 0.8 || spider.getNavigation().isDone() && horizontal(spider.position(), ground) < 2.0) {
			spider.getNavigation().stop();
			travel.arrived();
			if (wantRest && roomAt(perch)) {
				phases.go(State.CLIMB, "under its web");
			} else {
				phases.go(State.IDLE, "by its web");
			}
		} else if (travel.tick(spider, web, ground, 0.8, level.getGameTime()) == Travel.Step.GAVE_UP) {
			phases.go(State.IDLE, "can't reach its web");
		}
	}

	/** A straight move toward {@code to}, up or down its thread; true once there. */
	private boolean step(Vec3 to, double speed) {
		spider.setDeltaMovement(Vec3.ZERO);
		spider.resetFallDistance();
		Vec3 d = to.subtract(spider.position());
		double len = d.length();
		if (len <= speed) {
			spider.setPos(to);
			return true;
		}
		spider.setPos(spider.position().add(d.scale(speed / len)));
		return false;
	}

	private boolean roomAt(Vec3 at) {
		AABB box = spider.getBoundingBox().move(at.subtract(spider.position()));
		return spider.level().noCollision(spider, box) && spider.level().getEntitiesOfClass(Spider.class, box, s -> s != spider).isEmpty();
	}

	@Override
	public void stop() {
		if (!phases.go(State.IDLE, spider.getTarget() != null ? "a target: " + spider.getTarget().getName().getString() : "stopped") && resting(spider)) {
			unrest();
		}
	}
}
