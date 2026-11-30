// dte:C1,B17,B18,B19
package io.github.bubba8587.bubbas_reworked_mobs.spider;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.function.ToDoubleFunction;

import io.github.bubba8587.bubbas_reworked_mobs.drowned.DrownedMind;
import io.github.bubba8587.bubbas_reworked_mobs.grip.Gripper;
import io.github.bubba8587.bubbas_reworked_mobs.meter.Meters;
import io.github.bubba8587.bubbas_reworked_mobs.sense.Warded;
import io.github.bubba8587.bubbas_reworked_mobs.shared.ai.Attempts;
import io.github.bubba8587.bubbas_reworked_mobs.shared.ai.Phases;
import io.github.bubba8587.bubbas_reworked_mobs.shared.ai.Travel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.spider.Spider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * A giant spider of the old-growth taiga (specs/spiders/giants.md). Vanilla's spider model and texture at vanilla's
 * {@code scale} attribute ({@link SpiderTuning#GIANT_SCALE}). Its mind ({@link Task}, a {@link Phases}): roaming its
 * forest; snatching an animal, hauling it to a perch, climbing up and cocooning it; waiting, coming down, prowling and
 * fighting near the cocoon; walking back, climbing up again and feeding. The player-action table is in the spec.
 */
public class GiantSpider extends Spider implements Gripper {
	public enum Task {
		/** Roaming its forest: vanilla targets, melee and stroll; spins webs; by day it rests in its web (WebSettleGoal). */
		ROAM,
		/** Walking its catch to the foot of its perch. */
		HAUL,
		/** Climbing to its perch with the catch. */
		CLIMB,
		/** Its catch is cocooned; it has backed off on its perch and waits. */
		WAIT,
		/** Coming down off its perch on silk to the ground beside it. */
		DESCEND,
		/** Down off its perch, strolling near its cocoon until it's hungry. */
		PROWL,
		/** Fighting near its cocoon. */
		FIGHT,
		/** Walking back to the foot of its perch to climb up and feed. */
		RETURN,
		/** Climbing back up to its cocoon. */
		REMOUNT,
		/** Back at the cocoon, biting. */
		FEED,
		/** Warded off: it drops its catch, comes off its perch or web and leaves its legs to the ward's goal. */
		WARDED
	}

	/** Marks the little spiders it calls, to count them. */
	public static final String SPIDERLING_TAG = "bubbas_reworked_mobs.spiderling";

	/** Its task and larder, synced so the client can pose a haul and draw its thread. */
	private static final net.minecraft.network.syncher.EntityDataAccessor<Byte> DATA_TASK =
			net.minecraft.network.syncher.SynchedEntityData.defineId(GiantSpider.class, net.minecraft.network.syncher.EntityDataSerializers.BYTE);
	private static final net.minecraft.network.syncher.EntityDataAccessor<java.util.Optional<BlockPos>> DATA_LARDER =
			net.minecraft.network.syncher.SynchedEntityData.defineId(GiantSpider.class, net.minecraft.network.syncher.EntityDataSerializers.OPTIONAL_BLOCK_POS);
	private static final net.minecraft.network.syncher.EntityDataAccessor<Boolean> DATA_UNDER =
			net.minecraft.network.syncher.SynchedEntityData.defineId(GiantSpider.class, net.minecraft.network.syncher.EntityDataSerializers.BOOLEAN);

	private static final com.mojang.serialization.Codec<List<EntityReference<SpunWeb>>> OWN_WEBS_CODEC =
			EntityReference.<SpunWeb>codec().listOf();

	/** Vanilla's hurt-by test: no creative or spectator players, no allies, not in peaceful. */
	private static final TargetingConditions FOE = TargetingConditions.forCombat().ignoreLineOfSight().ignoreInvisibilityTesting();

	private final Phases<Task> phases;
	/** Walking to its perch's foot, hauling or coming back: can't-get-there memory per perch. */
	private final Travel<BlockPos> perchTravel = new Travel<>(SpiderTuning.PERCH_TRIES, SpiderTuning.PERCH_SKIP_TICKS, SpiderTuning.PERCH_PAUSE_TICKS);
	/** Times in a row it couldn't get back up to its cocoon; out of tries, it gives the cocoon up. */
	private final Attempts<BlockPos> perchGiveUps = new Attempts<>(SpiderTuning.RETURN_GIVE_UPS, SpiderTuning.PERCH_SKIP_TICKS);
	private @Nullable LivingEntity catchHeld;
	private @Nullable BlockPos larder;
	private @Nullable Vec3 perchFoot;
	/** The perch is under something (a branch, the canopy): it hangs upside down there. Else sideways on the trunk. */
	private boolean perchUnder;
	/** From the perch toward the trunk it clings to. */
	private Direction trunkSide = Direction.NORTH;
	private @Nullable SilkCocoon cocoon;
	private Vec3 backOff = Vec3.ZERO;
	private @Nullable Vec3 waitAnchor;
	private @Nullable Vec3 landing;
	/** Made in registerGoals (the Mob constructor runs that before field initialisers). */
	private WanderGoal wander;
	private float grip;
	private int sentGrip = -1;
	private int spinCooldown;
	private int spiderlingCooldown;
	private int hurtSeen;
	private int unseen;
	/** The state it last left (the hooks run between leaving one state and entering the next). */
	private @Nullable Task exited;
	/** Its cocoon hangs in the middle of one of its own webs. */
	private boolean webLarder;
	/** Warded off up its tree or in its web: it lets go of the bark and drops until it lands. */
	private boolean droppingOff;
	/** The webs it spun, newest last. */
	private final List<EntityReference<SpunWeb>> ownWebs = new ArrayList<>();

	public GiantSpider(EntityType<? extends GiantSpider> type, Level level) {
		super(type, level);
		spinCooldown = SpiderTuning.SPIN_INTERVAL_MIN;
		hurtSeen = getLastHurtByMobTimestamp();
		phases = buildMind();
		if (!level.isClientSide()) {
			phases.track(this);
		}
	}

	@Override
	protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_TASK, (byte) Task.ROAM.ordinal());
		builder.define(DATA_LARDER, java.util.Optional.empty());
		builder.define(DATA_UNDER, false);
	}

	/** The live webs it spun and remembers, newest last. */
	public List<SpunWeb> ownWebs() {
		List<SpunWeb> out = new ArrayList<>();
		for (EntityReference<SpunWeb> ref : ownWebs) {
			SpunWeb web = ref.getEntity(level(), SpunWeb.class);
			if (web != null && !web.isRemoved()) {
				out.add(web);
			}
		}
		return out;
	}

	/** Remembers {@code web} as its own (oldest forgotten past OWN_WEBS_MAX). Public for tests. */
	public void rememberWeb(SpunWeb web) {
		ownWebs.add(EntityReference.of(web));
		java.util.UUID home = null;
		if (level() instanceof ServerLevel level) {
			SpiderTerritories.Territory t = SpiderTerritories.of(level, getUUID());
			if (t != null && !t.webs().isEmpty()) {
				home = t.webs().getFirst().id();
			}
		}
		for (int i = 0; ownWebs.size() > SpiderTuning.OWN_WEBS_MAX && i < ownWebs.size(); ) {
			if (ownWebs.get(i).getUUID().equals(home)) {
				i++;
			} else {
				ownWebs.remove(i);
			}
		}
	}

	/** The web it rests in by day: its territory's home web, else its newest own web; null if none stands. */
	public @Nullable SpunWeb restWeb() {
		if (level() instanceof ServerLevel level) {
			SpiderTerritories.Territory t = SpiderTerritories.of(level, getUUID());
			SpunWeb home = t == null ? null : SpiderTerritories.home(level, t);
			if (home != null) {
				return home;
			}
		}
		List<SpunWeb> webs = ownWebs();
		return webs.isEmpty() ? null : webs.getLast();
	}

	/** Its territory (a 2x2 chunk square), or null if it has none. */
	public SpiderTerritories.@Nullable Territory territory() {
		return level() instanceof ServerLevel level ? SpiderTerritories.of(level, getUUID()) : null;
	}

	/** Whether its cocoon hangs in one of its own webs. */
	public boolean webLarder() {
		return webLarder;
	}

	public @Nullable BlockPos larder() {
		return larder;
	}

	/** The task as both sides see it. */
	public Task syncedTask() {
		return Task.values()[entityData.get(DATA_TASK)];
	}

	/** Climbing to its perch: posed rear first, facing down, thread from its abdomen to the web. */
	public boolean haulingUp() {
		Task t = syncedTask();
		return t == Task.CLIMB || t == Task.REMOUNT;
	}

	/** Up its tree with a catch (climbing, waiting by the cocoon, feeding): posed by us, not by Stormie's Spiders. */
	public boolean onPerch() {
		Task t = syncedTask();
		return t == Task.CLIMB || t == Task.REMOUNT || t == Task.WAIT || t == Task.FEED;
	}

	/** Its perch is an underside (it hangs upside down there), as both sides see it. */
	public boolean perchedUnder() {
		return entityData.get(DATA_UNDER);
	}

	public @Nullable SilkCocoon cocoon() {
		return cocoon;
	}

	/** For tests: skip the rest of the wait (on the perch, then off it). */
	public void endWait() {
		if (phases.is(Task.WAIT)) {
			go(Task.DESCEND, "test: wait over");
		} else if (phases.is(Task.PROWL)) {
			go(Task.RETURN, "test: hungry");
		}
	}

	public java.util.Optional<BlockPos> syncedLarder() {
		return entityData.get(DATA_LARDER);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Monster.createMonsterAttributes()
				.add(Attributes.MAX_HEALTH, SpiderTuning.GIANT_HEALTH)
				.add(Attributes.ATTACK_DAMAGE, SpiderTuning.GIANT_ATTACK)
				.add(Attributes.MOVEMENT_SPEED, SpiderTuning.GIANT_SPEED)
				.add(Attributes.SCALE, SpiderTuning.GIANT_SCALE)
				.add(Attributes.STEP_HEIGHT, 1.0)
				.add(Attributes.FOLLOW_RANGE, SpiderTuning.GIANT_FOLLOW_RANGE);
	}

	/** Its brain: a memory store for the avoid target (sense/Warded). */
	@Override
	protected net.minecraft.world.entity.ai.Brain<GiantSpider> makeBrain(net.minecraft.world.entity.ai.Brain.Packed packedBrain) {
		return Warded.<GiantSpider>memoryStore().makeBrain(this, packedBrain);
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new BusyGoal());
		goalSelector.addGoal(1, new FloatGoal(this));
		goalSelector.addGoal(2, new WebSettleGoal(this));
		goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.0, true));
		wander = new WanderGoal();
		goalSelector.addGoal(4, wander);
		goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
		goalSelector.addGoal(6, new RandomLookAroundGoal(this));
		targetSelector.addGoal(1, new HurtByTargetGoal(this));
		// livestock first, then players in the dark like a vanilla spider
		targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Animal.class, true, (t, l) -> phases.is(Task.ROAM) && snatchable(t)));
		targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Player.class, true,
				(t, l) -> getLightLevelDependentMagicValue() < 0.5F));
	}

	// --- wandering -------------------------------------------------------------------------------------

	/** Where it wanders: round its cocoon, its home web, or the whole of its territory; null round itself. */
	private record WanderArea(Vec3 centre, double radius, SpiderTerritories.@Nullable Territory territory) {
		boolean contains(BlockPos pos) {
			return territory != null ? territory.contains(pos) : Mth.square(pos.getX() + 0.5 - centre.x) + Mth.square(pos.getZ() + 0.5 - centre.z) <= radius * radius;
		}
	}

	private @Nullable WanderArea wanderArea() {
		if (phases.is(Task.PROWL) && larder != null) {
			return new WanderArea(Vec3.atBottomCenterOf(larder), SpiderTuning.PROWL_RADIUS, null);
		}
		ServerLevel level = (ServerLevel) level();
		SpiderTerritories.Territory t = SpiderTerritories.of(level, getUUID());
		if (t == null) {
			return null;
		}
		SpunWeb home = SpiderTerritories.home(level, t);
		if (home == null || t.webs().size() < SpiderTuning.TERRITORY_WEBS) {
			return new WanderArea(t.box(getY(), getY()).getCenter(), 0.0, t);
		}
		AABB span = home.span();
		return new WanderArea(home.position(), Math.max(span.getXsize(), span.getZsize()) * 0.5 + SpiderTuning.WEB_HOME_MARGIN, null);
	}

	/** Up a tree or on the canopy: the ground is more than a few blocks below. */
	private boolean upInATree() {
		return getY() - groundBelow(blockPosition().above()) > SpiderTuning.WANDER_RISE;
	}

	/** Its stroll to vanilla land spots ({@link LandRandomPos}) in its wander area, each walked to with {@link Travel}. */
	private final class WanderGoal extends RandomStrollGoal {
		private final Travel<BlockPos> travel = new Travel<>(1, SpiderTuning.WANDER_SKIP_TICKS, 0);
		private @Nullable BlockPos spot;

		WanderGoal() {
			super(GiantSpider.this, 0.8, SpiderTuning.STROLL_INTERVAL, false);
		}

		@Override
		public boolean canUse() {
			return (phases.is(Task.ROAM) || phases.is(Task.PROWL)) && super.canUse();
		}

		@Override
		public boolean canContinueToUse() {
			return (phases.is(Task.ROAM) || phases.is(Task.PROWL)) && spot != null && !isVehicle();
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		protected @Nullable Vec3 getPosition() {
			long now = level().getGameTime();
			WanderArea area = wanderArea();
			int vertical = upInATree() ? SpiderTuning.WANDER_DEPTH : SpiderTuning.WANDER_VERTICAL;
			Vec3 pos;
			if (area != null && !area.contains(blockPosition())) {
				pos = LandRandomPos.getPosTowards(GiantSpider.this, SpiderTuning.ROAM_RANGE, vertical, area.centre());
			} else {
				ToDoubleFunction<BlockPos> weight = p -> travel.skipped(p, now) || area != null && !area.contains(p) ? Double.NEGATIVE_INFINITY
						: p.getY() > getY() + SpiderTuning.WANDER_RISE ? -1.0 : 0.0;
				pos = LandRandomPos.getPos(GiantSpider.this, SpiderTuning.ROAM_RANGE, vertical, weight);
			}
			return pos == null || travel.skipped(BlockPos.containing(pos), now) ? null : pos;
		}

		@Override
		public void start() {
			spot = BlockPos.containing(wantedX, wantedY, wantedZ);
			travel.startNew();
		}

		@Override
		public void tick() {
			if (spot == null) {
				return;
			}
			Vec3 to = new Vec3(wantedX, wantedY, wantedZ);
			if (Mth.square(to.x - getX()) + Mth.square(to.z - getZ()) <= Mth.square(SpiderTuning.WANDER_ARRIVE) && Math.abs(to.y - getY()) <= 2.0) {
				travel.arrived();
				spot = null;
			} else if (travel.tick(GiantSpider.this, spot, to, speedModifier, level().getGameTime()) == Travel.Step.GAVE_UP) {
				spot = null;
			}
		}

		@Override
		public void stop() {
			super.stop();
			spot = null;
		}
	}

	/** For finding trunk bases and the ground: the top of the ground under {@code from} (past air, leaves and trunks). */
	private double groundBelow(BlockPos from) {
		return groundTop(level(), from);
	}

	/**
	 * The top of the first solid block under {@code from} (past air, leaves and trunks): its collision shape's top, so a slab
	 * reads half a block lower than a full block. {@code from}'s own y if there's none within {@link SpiderTuning#GROUND_SEARCH_DEPTH}.
	 */
	public static double groundTop(Level level, BlockPos from) {
		BlockPos.MutableBlockPos pos = from.mutable();
		int lowest = Math.max(level.getMinY(), from.getY() - SpiderTuning.GROUND_SEARCH_DEPTH);
		while (pos.getY() > lowest) {
			pos.move(Direction.DOWN);
			BlockState state = level.getBlockState(pos);
			VoxelShape shape = state.getCollisionShape(level, pos);
			if (!shape.isEmpty() && !state.is(BlockTags.LEAVES) && !state.is(BlockTags.LOGS)) {
				return pos.getY() + shape.max(Direction.Axis.Y);
			}
		}
		return from.getY();
	}

	/** Holds the body (no stroll, no melee steering) while it hauls, climbs, waits, walks back, feeds or is warded off. */
	private class BusyGoal extends Goal {
		BusyGoal() {
			setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
		}

		@Override
		public boolean canUse() {
			return !phases.is(Task.ROAM) && !phases.is(Task.PROWL) && !phases.is(Task.FIGHT);
		}
	}

	@Override
	public String grabbedHintKey() {
		return "bubbas_reworked_mobs.spider.grabbed";
	}

	/** Its mind's state (server). */
	public Task task() {
		return phases.state();
	}

	/** Its mind, for tests and traces. */
	public Phases<Task> mind() {
		return phases;
	}

	/** What it snatches: passive animals on the ground, not tamed, not riding or ridden. */
	public static boolean snatchable(LivingEntity e) {
		if (!(e instanceof Animal animal) || !e.isAlive() || e.isPassenger() || e.isVehicle() || e.isInvisible()) {
			return false;
		}
		return !(animal instanceof net.minecraft.world.entity.TamableAnimal tame && tame.isTame());
	}

	// --- turning: vanilla's move control, capped ---------------------------------------------------------

	/** Its heading when vanilla's move control starts this tick; NaN outside the AI step. */
	private float turnFrom = Float.NaN;

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		turnFrom = getYRot();
	}

	@Override
	public void aiStep() {
		super.aiStep();
		turnFrom = Float.NaN;
	}

	/** In the AI step its move control turns it at most GIANT_TURN_SPEED a tick (vanilla's: 90). */
	@Override
	public void setYRot(float yRot) {
		super.setYRot(Float.isNaN(turnFrom) ? yRot : Mth.approachDegrees(turnFrom, yRot, SpiderTuning.GIANT_TURN_SPEED));
	}

	// --- tick -------------------------------------------------------------------------------------------

	@Override
	public void tick() {
		super.tick();
		if (!(level() instanceof ServerLevel level)) {
			return;
		}
		if (spiderlingCooldown > 0) {
			spiderlingCooldown--;
		}
		Warded.tickMemories(level, this);
		phases.tick();
		LivingEntity hit = newAttacker(level);
		if (!phases.is(Task.WARDED)) {
			String warded = Warded.why(this, 0);
			if (warded == null && isNoGravity() && Warded.inWard(level, blockPosition())) {
				warded = "a ward over its perch";
			}
			if (warded != null) {
				go(Task.WARDED, warded);
			}
		}
		switch (phases.state()) {
			case ROAM -> tickRoam(level);
			case HAUL -> tickHaul(level);
			case CLIMB -> tickClimb(level);
			case WAIT, FEED -> tickPerch(level, hit);
			case DESCEND -> tickDescend();
			case PROWL -> tickProwl(level);
			case FIGHT -> tickFight(level);
			case RETURN -> tickReturn(level, hit);
			case REMOUNT -> tickRemount(level, hit);
			case WARDED -> tickWarded();
		}
		sentGrip = Meters.sync(this, Meters.GRIP, catchHeld != null ? grip : 0.0F, sentGrip, SpiderTuning.GRIP_FULL);
	}

	private void tickRoam(ServerLevel level) {
		if (catchHeld == null && isVehicle()) {
			ejectPassengers(); // a catch left riding it by a reload
		}
		if ((tickCount + getId()) % 20 == 0 && getTarget() instanceof Player player) {
			lure(level, player);
		}
		if ((tickCount + getId()) % 20 == 0) {
			if (getTarget() == null && ownWebs().isEmpty()) {
				spin(level); // no web of its own: it makes one first
			}
		}
		if ((tickCount + getId()) % SpiderTuning.TERRITORY_CLAIM_RETRY_TICKS == 0 && SpiderTerritories.of(level, getUUID()) == null) {
			List<SpunWeb> webs = ownWebs();
			if (!webs.isEmpty()) {
				SpiderTerritories.claim(level, getUUID(), webs.getLast());
			}
		}
		if (getTarget() == null && --spinCooldown <= 0) {
			SpiderTerritories.Territory t = SpiderTerritories.of(level, getUUID());
			spinCooldown = t != null && t.webs().size() < SpiderTuning.TERRITORY_WEBS
					? SpiderTuning.TERRITORY_SPIN_INTERVAL_MIN + random.nextInt(SpiderTuning.TERRITORY_SPIN_INTERVAL_MAX - SpiderTuning.TERRITORY_SPIN_INTERVAL_MIN + 1)
					: SpiderTuning.SPIN_INTERVAL_MIN + random.nextInt(SpiderTuning.SPIN_INTERVAL_MAX - SpiderTuning.SPIN_INTERVAL_MIN + 1);
			spin(level);
		}
	}

	/** Livestock is a distraction: an animal near it beats the player it's after (unless that player just hurt it). */
	private void lure(ServerLevel level, Player player) {
		if (getLastHurtByMob() == player && tickCount - getLastHurtByMobTimestamp() < SpiderTuning.LURE_IGNORED_AFTER_HURT_TICKS) {
			return;
		}
		double playerDist = distanceToSqr(player);
		Animal best = null;
		double bestDist = SpiderTuning.LURE_RADIUS * SpiderTuning.LURE_RADIUS;
		for (Animal animal : level.getEntitiesOfClass(Animal.class, getBoundingBox().inflate(SpiderTuning.LURE_RADIUS), GiantSpider::snatchable)) {
			double d = distanceToSqr(animal);
			if (d < bestDist && d < playerDist) {
				bestDist = d;
				best = animal;
			}
		}
		if (best != null) {
			setTarget(best);
		}
	}

	// --- the snatch ---------------------------------------------------------------------------------------

	/** Reaching an animal it's after, it grabs instead of biting. */
	@Override
	public boolean doHurtTarget(ServerLevel level, Entity target) {
		if (phases.is(Task.ROAM) && target instanceof LivingEntity living && snatchable(living)) {
			snatch(level, living);
			return true;
		}
		return super.doHurtTarget(level, target);
	}

	/** Grabs {@code prey} and sets off for a larder web. Public for tests. */
	public boolean snatch(ServerLevel level, LivingEntity prey) {
		BlockPos site = findLarder(level);
		if (site == null || !prey.startRiding(this, true, true)) {
			return false;
		}
		catchHeld = prey;
		larder = site;
		perchFoot = footOf(site);
		grip = SpiderTuning.GRIP_START;
		setTarget(null);
		swingForAttack(InteractionHand.MAIN_HAND);
		playSound(SoundEvents.SPIDER_AMBIENT, 1.2F, 0.6F);
		go(Task.HAUL, "snatched " + prey.getName().getString());
		return true;
	}

	/** The ground straight under its perch, where it starts to climb (its own height if there's none near). */
	private Vec3 footOf(BlockPos site) {
		double y = groundBelow(site);
		return new Vec3(site.getX() + 0.5, y == site.getY() ? getY() : y, site.getZ() + 0.5);
	}

	private void tickHaul(ServerLevel level) {
		String lost = lostCatch();
		if (lost != null) {
			go(Task.ROAM, lost);
			return;
		}
		walkToPerch(level, Task.CLIMB, Task.ROAM);
	}

	/** Walks to the foot of its perch, then {@code arrived}; out of tries, {@code gaveUp}. */
	private void walkToPerch(ServerLevel level, Task arrived, Task gaveUp) {
		if (isPassenger()) {
			perchTravel.giveUp(larder, level.getGameTime());
			go(gaveUp, "riding");
			return;
		}
		if (phases.settling()) {
			getNavigation().stop();
			getMoveControl().setWait();
			turnToward(yawTo(perchFoot));
			return;
		}
		if (Mth.square(perchFoot.x - getX()) + Mth.square(perchFoot.z - getZ()) < Mth.square(getBbWidth() * 0.5 + 1.2)) {
			getNavigation().stop();
			perchTravel.arrived();
			go(arrived, "at the foot of its perch");
			return;
		}
		if (perchTravel.tick(this, larder, perchFoot, 1.0, level.getGameTime()) == Travel.Step.GAVE_UP) {
			go(gaveUp, "can't reach its perch");
		}
	}

	/** Why its catch is lost (gone, dead, off its back), or null while it still holds it. */
	private @Nullable String lostCatch() {
		LivingEntity prey = catchHeld;
		if (prey == null || !prey.isAlive()) {
			return "its catch is gone";
		}
		if (prey.getVehicle() != this) {
			return "its catch got off";
		}
		return larder == null ? "no perch" : null;
	}

	/** Where its body ends up on the perch: under the overhang, top against it; on the trunk, a little below the spot. */
	private Vec3 perchPos() {
		Vec3 site = Vec3.atBottomCenterOf(larder);
		if (webLarder) {
			return new Vec3(site.x, site.y + 0.5 - getBbHeight() * 0.5, site.z);
		}
		Vec3 toTrunk = new Vec3(trunkSide.getStepX(), 0.0, trunkSide.getStepZ());
		Vec3 hug = site.add(toTrunk.scale(Math.max(0.0, 0.5 - getBbWidth() * 0.5 + 0.05)));
		return perchUnder ? new Vec3(hug.x, site.y + 1.0 - getBbHeight(), hug.z) : new Vec3(hug.x, site.y - 0.4, hug.z);
	}

	/** Turns toward the trunk it clings to (its belly to the bark), a little each tick; on a web it keeps its heading. */
	private void faceTrunk() {
		if (!webLarder) {
			turnToward(trunkSide.toYRot());
		}
	}

	/** Turns its body toward {@code yaw} at most PERCH_TURN_SPEED a tick (its head follows through the look control). */
	private void turnToward(float yaw) {
		float next = Mth.approachDegrees(getYRot(), yaw, SpiderTuning.PERCH_TURN_SPEED);
		setYRot(next);
		setYBodyRot(next);
	}

	private float yawTo(@Nullable Vec3 at) {
		if (at == null) {
			return getYRot();
		}
		return (float) (Mth.atan2(at.z - getZ(), at.x - getX()) * Mth.RAD_TO_DEG) - 90.0F;
	}

	/** One step up or down its trunk or thread toward {@code to} (sideways at most 0.08, up or down at most {@code speed}); true once there. */
	private boolean climbToward(Vec3 to, double speed) {
		setDeltaMovement(Vec3.ZERO);
		resetFallDistance();
		Vec3 d = to.subtract(position());
		if (d.lengthSqr() < 1.0E-4) {
			setPos(to);
			return true;
		}
		setPos(getX() + Mth.clamp(d.x, -0.08, 0.08), getY() + Mth.clamp(d.y, -speed, speed), getZ() + Mth.clamp(d.z, -0.08, 0.08));
		return false;
	}

	/** Why its perch is no use now (filled in, its web gone), or null while it is. */
	private @Nullable String perchBlocked(ServerLevel level) {
		if (larder == null) {
			return "no perch";
		}
		if (!level.getBlockState(larder).getCollisionShape(level, larder).isEmpty()) {
			return "its perch is blocked";
		}
		return null;
	}

	private void tickClimb(ServerLevel level) {
		String lost = lostCatch();
		if (lost == null) {
			lost = perchBlocked(level);
		}
		if (lost != null) {
			go(Task.ROAM, lost);
			return;
		}
		faceTrunk();
		setClimbing(true);
		Vec3 target = perchPos();
		if (!climbToward(target, SpiderTuning.CLIMB_SPEED)) {
			return;
		}
		// up: it wraps its catch in silk where it hangs below it, then backs off
		LivingEntity prey = catchHeld;
		catchHeld = null;
		prey.stopRiding();
		double below = prey.getBbHeight() + SpiderTuning.COCOON_DROP_BELOW;
		prey.teleportTo(target.x, target.y - below, target.z);
		cocoon = SilkCocoon.wrap(level, prey, target);
		if (cocoon == null) {
			go(Task.ROAM, "couldn't wrap its catch");
			return;
		}
		backOff = backOffSpot(level, target);
		waitAnchor = backOff;
		playSound(SoundEvents.SPIDER_AMBIENT, 1.2F, 0.5F);
		go(Task.WAIT, "cocooned its catch");
	}

	/** Where it waits: along the overhang away from the trunk, or up the trunk; where it is if there's no room. */
	private Vec3 backOffSpot(ServerLevel level, Vec3 at) {
		if (webLarder) {
			return at.add(0.0, 1.0, 0.0);
		}
		if (perchUnder) {
			BlockPos out = larder.relative(trunkSide.getOpposite());
			if (level.getBlockState(out).isAir() && !level.getBlockState(out.above()).isAir()) {
				return at.add(-trunkSide.getStepX() * 1.0, 0.0, -trunkSide.getStepZ() * 1.0);
			}
			return at;
		}
		BlockPos up = larder.above();
		if (level.getBlockState(up).isAir() && level.getBlockState(up.above()).isAir()) {
			return at.add(0.0, 1.5, 0.0);
		}
		return at;
	}

	/** While it waits: a new spot near where it backed off to, along the overhang or the trunk, if it fits there. */
	private void pace(ServerLevel level) {
		if (waitAnchor == null) {
			waitAnchor = backOff;
		}
		double r = SpiderTuning.WAIT_PACE_RADIUS;
		double dx = (getRandom().nextDouble() * 2.0 - 1.0) * r;
		double dz = (getRandom().nextDouble() * 2.0 - 1.0) * r;
		Vec3 to = perchUnder && !webLarder ? waitAnchor.add(dx, 0.0, dz) : waitAnchor.add(0.0, Math.abs(dx), 0.0);
		if (level.noCollision(this, getBoundingBox().move(to.subtract(position())))) {
			backOff = to;
		}
	}

	/** On its perch by the cocoon: backed off while it waits, back at the cocoon to feed. A hit brings it down. */
	private void tickPerch(ServerLevel level, @Nullable LivingEntity hit) {
		setClimbing(true);
		faceTrunk();
		if (cocoonGone()) {
			go(Task.ROAM, "its cocoon is gone");
			return;
		}
		if (hit != null) {
			go(Task.DESCEND, "hit by " + hit.getName().getString() + " on its perch");
			return;
		}
		Vec3 goal = phases.is(Task.WAIT) ? backOff : perchPos();
		boolean there = climbToward(goal, 0.08);
		if (phases.is(Task.WAIT)) {
			if (phases.ticksIn() % SpiderTuning.WAIT_PACE_TICKS == 0) {
				pace(level);
			}
			return;
		}
		LivingEntity wrapped = cocoon.victim();
		if (there && phases.ticksIn() % SpiderTuning.COCOON_FEED_BITE_TICKS == 0
				&& wrapped.hurtServer(level, damageSources().mobAttack(this), SpiderTuning.COCOON_FEED_BITE_DAMAGE)) {
			swingForAttack(InteractionHand.MAIN_HAND);
			playSound(SoundEvents.SPIDER_HURT, 0.8F, 0.5F);
		}
	}

	/** Where it lands coming down off its perch: beside it, away from the trunk, clear of the cocoon. */
	private Vec3 landingSpot(ServerLevel level) {
		Direction away = webLarder ? Direction.Plane.HORIZONTAL.stream().filter(d -> level.getBlockState(larder.relative(d)).isAir())
				.findFirst().orElse(Direction.NORTH) : trunkSide.getOpposite();
		BlockPos col = larder.relative(away);
		return new Vec3(col.getX() + 0.5, groundBelow(col), col.getZ() + 0.5);
	}

	private void tickDescend() {
		if (cocoonGone()) {
			go(Task.ROAM, "its cocoon is gone");
			return;
		}
		if (phases.settling() || landing == null) {
			setDeltaMovement(Vec3.ZERO);
			return;
		}
		if (climbToward(landing, SpiderTuning.CLIMB_SPEED)) {
			go(Task.PROWL, "down by its perch");
		}
	}

	private boolean cocoonGone() {
		SilkCocoon c = cocoon;
		return c == null || c.isRemoved() || c.victim() == null || larder == null;
	}

	private void tickProwl(ServerLevel level) {
		if (cocoonGone()) {
			go(Task.ROAM, "its cocoon is gone");
			return;
		}
		LivingEntity target = getTarget();
		if (target != null && FOE.test(level, this, target)) {
			go(Task.FIGHT, "a foe: " + target.getName().getString());
		}
	}

	private void tickFight(ServerLevel level) {
		LivingEntity foe = getTarget() != null ? getTarget() : getLastHurtByMob();
		String lost = lostFoe(level, foe);
		if (lost != null) {
			go(cocoonGone() ? Task.ROAM : Task.RETURN, lost);
			return;
		}
		if (phases.settling()) {
			getNavigation().stop();
			getMoveControl().setWait();
			getLookControl().setLookAt(foe, 30.0F, 30.0F);
			turnToward(yawTo(foe.position()));
		} else if (getTarget() == null) {
			setTarget(foe);
		}
	}

	/** Why a fight near its cocoon is over, or null while the foe is still one to fight. */
	private @Nullable String lostFoe(ServerLevel level, @Nullable LivingEntity foe) {
		if (foe == null || !foe.isAlive() || foe.level() != level) {
			return "its foe is gone";
		}
		if (!FOE.test(level, this, foe)) {
			return "its foe is no foe now";
		}
		double range = getAttributeValue(Attributes.FOLLOW_RANGE);
		if (distanceToSqr(foe) > range * range) {
			return "its foe got away";
		}
		unseen = getSensing().hasLineOfSight(foe) ? 0 : unseen + 1;
		return unseen >= SpiderTuning.GIANT_FIGHT_UNSEEN ? "lost sight of its foe" : null;
	}

	private void tickReturn(ServerLevel level, @Nullable LivingEntity hit) {
		if (cocoonGone()) {
			go(Task.ROAM, "its cocoon is gone");
			return;
		}
		if (hit != null) {
			go(Task.FIGHT, "hit by " + hit.getName().getString() + " on its way back");
			return;
		}
		setTarget(null);
		walkToPerch(level, Task.REMOUNT, Task.PROWL);
	}

	private void tickRemount(ServerLevel level, @Nullable LivingEntity hit) {
		if (cocoonGone()) {
			go(Task.ROAM, "its cocoon is gone");
			return;
		}
		String blocked = perchBlocked(level);
		if (blocked != null) {
			go(Task.PROWL, blocked);
			return;
		}
		if (hit != null) {
			go(Task.FIGHT, "hit by " + hit.getName().getString() + " climbing back");
			return;
		}
		faceTrunk();
		setClimbing(true);
		if (climbToward(perchPos(), SpiderTuning.CLIMB_SPEED)) {
			playSound(SoundEvents.SPIDER_AMBIENT, 1.2F, 0.7F);
			perchGiveUps.succeed();
			go(Task.FEED, "back at its cocoon");
		}
	}

	/** Warded off: no targets; its tell, then it waits for the ward to let it go, and goes back to its cocoon or roams. */
	private void tickWarded() {
		setTarget(null);
		if (droppingOff) {
			droppingOff = !onGround() && !isInWater();
			if (droppingOff) {
				setClimbing(false);
				if (landing != null) {
					Vec3 v = getDeltaMovement();
					setDeltaMovement(Mth.clamp(landing.x - getX(), -SpiderTuning.WARDED_DROP_SIDEWAYS, SpiderTuning.WARDED_DROP_SIDEWAYS), v.y,
							Mth.clamp(landing.z - getZ(), -SpiderTuning.WARDED_DROP_SIDEWAYS, SpiderTuning.WARDED_DROP_SIDEWAYS));
				}
			}
		}
		LivingEntity from = Warded.from(this);
		if (phases.settling()) {
			if (from != null) {
				getLookControl().setLookAt(from, 30.0F, 30.0F);
			}
			return;
		}
		if (!droppingOff && from == null && Warded.mover(this, 0) == null) {
			boolean lost = cocoonGone() || Warded.inWard(level(), larder);
			go(lost ? Task.ROAM : Task.RETURN, "the ward let it go");
		}
	}

	/** Stops its own walking, unless a ward's goal already has its legs. */
	private void stopWalking() {
		if (Warded.mover(this, 0) == null) {
			getNavigation().stop();
		}
	}

	/** A fair foe who hurt it since the last tick, or null. */
	private @Nullable LivingEntity newAttacker(ServerLevel level) {
		int stamp = getLastHurtByMobTimestamp();
		if (stamp == hurtSeen) {
			return null;
		}
		hurtSeen = stamp;
		LivingEntity by = getLastHurtByMob();
		return by != null && FOE.test(level, this, by) ? by : null;
	}

	// --- transitions ------------------------------------------------------------------------------------------

	private void go(Task next, String reason) {
		phases.go(next, reason);
	}

	/** Its mind: every state, its limit and fallback, its beat, and what entering and leaving it does. */
	private Phases<Task> buildMind() {
		Phases.Builder<Task> b = Phases.of("giant spider", Task.class).random(new java.util.SplittableRandom(random.nextLong()));
		for (Task t : Task.values()) {
			b.onExit(t, r -> exited = t).onEnter(t, r -> syncTask(t));
		}
		return b.openEnded(Task.ROAM, "roaming its forest: vanilla targets, melee and stroll; by day it rests in its web")
				.limit(Task.HAUL, SpiderTuning.HAUL_GIVE_UP_TICKS, Task.ROAM)
				.beat(Task.HAUL, SpiderTuning.GIANT_BEAT)
				.limit(Task.CLIMB, SpiderTuning.CLIMB_TICKS, Task.ROAM)
				.then(Task.WAIT, SpiderTuning.WAIT_PERCH_TICKS, Task.DESCEND)
				.limit(Task.DESCEND, SpiderTuning.CLIMB_TICKS, Task.PROWL)
				.beat(Task.DESCEND, SpiderTuning.GIANT_BEAT)
				.then(Task.PROWL, SpiderTuning.COCOON_WAIT_TICKS - SpiderTuning.WAIT_PERCH_TICKS, Task.RETURN)
				.limit(Task.FIGHT, SpiderTuning.GIANT_FIGHT_TICKS, Task.RETURN)
				.beat(Task.FIGHT, SpiderTuning.GIANT_BEAT)
				.limit(Task.RETURN, SpiderTuning.HAUL_GIVE_UP_TICKS, Task.PROWL)
				.beat(Task.RETURN, SpiderTuning.GIANT_BEAT)
				.limit(Task.REMOUNT, SpiderTuning.CLIMB_TICKS, Task.PROWL)
				.limit(Task.FEED, SpiderTuning.GIANT_FEED_TICKS, Task.ROAM)
				.limit(Task.WARDED, SpiderTuning.GIANT_WARDED_TICKS, Task.RETURN)
				.beat(Task.WARDED, SpiderTuning.GIANT_BEAT)
				.onEnter(Task.ROAM, r -> endTask())
				.onEnter(Task.HAUL, r -> perchTravel.startNew())
				.onEnter(Task.RETURN, r -> perchTravel.startNew())
				.onExit(Task.HAUL, r -> stopWalking())
				.onExit(Task.RETURN, r -> stopWalking())
				.onEnter(Task.CLIMB, r -> setNoGravity(true))
				.onEnter(Task.REMOUNT, r -> setNoGravity(true))
				.onEnter(Task.WAIT, r -> setNoGravity(true))
				.onEnter(Task.FEED, r -> setNoGravity(true))
				.onEnter(Task.DESCEND, r -> {
					landing = landingSpot((ServerLevel) level());
					setNoGravity(true);
					playSound(SoundEvents.SPIDER_AMBIENT, 1.0F, 0.6F);
				})
				.onEnter(Task.PROWL, r -> {
					setNoGravity(false);
					setClimbing(false);
					if ((exited == Task.RETURN || exited == Task.REMOUNT) && larder != null && perchGiveUps.fail(larder, level().getGameTime())) {
						go(Task.ROAM, "gave its cocoon up: it can't get back to it");
					} else {
						wander.trigger();
					}
				})
				.onEnter(Task.WARDED, r -> {
					LivingEntity prey = catchHeld;
					catchHeld = null;
					grip = 0.0F;
					if (prey != null && prey.getVehicle() == this) {
						prey.stopRiding();
					}
					droppingOff = isNoGravity() || !onGround();
					landing = droppingOff && larder != null ? landingSpot((ServerLevel) level()) : null;
					setNoGravity(false);
					resetFallDistance();
					setTarget(null);
					stopWalking();
					playSound(SoundEvents.SPIDER_AMBIENT, 1.2F, 0.6F);
				})
				.onEnter(Task.FIGHT, r -> {
					setNoGravity(false);
					setClimbing(false);
					unseen = 0;
					getNavigation().stop();
					playSound(SoundEvents.SPIDER_AMBIENT, 1.4F, 0.6F);
				})
				.start(Task.ROAM);
	}

	/** The task, larder and perch pose the client draws. */
	private void syncTask(Task to) {
		entityData.set(DATA_TASK, (byte) to.ordinal());
		entityData.set(DATA_LARDER, to == Task.ROAM ? java.util.Optional.empty() : java.util.Optional.ofNullable(larder));
		entityData.set(DATA_UNDER, (to == Task.CLIMB || to == Task.REMOUNT || to == Task.WAIT || to == Task.FEED) && perchUnder);
	}

	/** Drops whatever it carries; with {@code recoil}, the catch is pushed off. Back to roaming. */
	public void letGo(boolean recoil) {
		LivingEntity prey = catchHeld;
		catchHeld = null;
		if (prey != null && prey.getVehicle() == this) {
			prey.stopRiding();
			if (recoil) {
				prey.setDeltaMovement(prey.getDeltaMovement().add(0.0, 0.3, 0.0));
				prey.syncVelocity = true;
			}
		}
		go(Task.ROAM, "let go of its catch");
	}

	private void endTask() {
		LivingEntity prey = catchHeld;
		catchHeld = null;
		if (prey != null && prey.getVehicle() == this) {
			prey.stopRiding();
		}
		cocoon = null;
		perchUnder = false;
		webLarder = false;
		larder = null;
		perchFoot = null;
		landing = null;
		grip = 0.0F;
		setNoGravity(false);
		setClimbing(false);
		getNavigation().stop();
	}

	// --- larders and spinning ------------------------------------------------------------------------------

	/**
	 * Where it takes a catch: the centre of its own nearest web, else a perch beside the nearest trunk, an underside
	 * first, else a spot on the trunk 4-7 up; not one it couldn't reach lately. Sets {@link #perchUnder} and {@link #trunkSide}.
	 */
	private @Nullable BlockPos findLarder(ServerLevel level) {
		long now = level.getGameTime();
		BlockPos hub = ownWebHub(level);
		if (hub != null) {
			webLarder = true;
			perchUnder = true;
			return hub;
		}
		webLarder = false;
		BlockPos trunk = nearestTrunk(level, (int) SpiderTuning.LARDER_SEARCH);
		if (trunk == null) {
			return null;
		}
		int height = 1;
		while (height < 40 && level.getBlockState(trunk.above(height)).is(BlockTags.LOGS)) {
			height++;
		}
		// undersides, highest first, with room below for the cocoon
		for (int h = height - 1; h >= SpiderTuning.LARDER_HEIGHT_MIN; h--) {
			for (Direction d : Direction.Plane.HORIZONTAL) {
				BlockPos spot = trunk.above(h).relative(d);
				if (level.getBlockState(spot).isAir() && !level.getBlockState(spot.above()).isAir()
						&& level.getBlockState(spot.below()).isAir() && level.getBlockState(spot.below(2)).isAir() && !perchTravel.skipped(spot, now)) {
					perchUnder = true;
					trunkSide = d.getOpposite();
					return spot;
				}
			}
		}
		int pick = SpiderTuning.LARDER_HEIGHT_MIN + random.nextInt(SpiderTuning.LARDER_HEIGHT_MAX - SpiderTuning.LARDER_HEIGHT_MIN + 1);
		for (int h = Math.min(pick, height - 1); h >= SpiderTuning.LARDER_HEIGHT_MIN - 1; h--) {
			for (Direction d : Direction.Plane.HORIZONTAL) {
				BlockPos spot = trunk.above(h).relative(d);
				if (level.getBlockState(spot).isAir() && !perchTravel.skipped(spot, now)) {
					perchUnder = false;
					trunkSide = d.getOpposite();
					return spot;
				}
			}
		}
		return null;
	}

	/** The centre of its nearest own web in reach with room below for the cocoon, or null. */
	private @Nullable BlockPos ownWebHub(ServerLevel level) {
		long now = level.getGameTime();
		BlockPos best = null;
		double bestDist = SpiderTuning.OWN_WEB_SEARCH * SpiderTuning.OWN_WEB_SEARCH;
		for (SpunWeb web : ownWebs()) {
			BlockPos hub = BlockPos.containing(web.position());
			double d = distanceToSqr(web.position());
			if (d < bestDist && level.getBlockState(hub.below()).isAir() && level.getBlockState(hub.below(2)).isAir() && !perchTravel.skipped(hub, now)) {
				bestDist = d;
				best = hub;
			}
		}
		return best;
	}

	/** The base of the nearest tree trunk at least LARDER_HEIGHT_MIN tall within {@code range}. */
	private @Nullable BlockPos nearestTrunk(ServerLevel level, int range) {
		return level.findBlocksInBoxByManhattanDistance(blockPosition(), range, 3).filterState(state -> state.is(BlockTags.LOGS))
				.findFirst((pos, state) -> trunkBase(level, pos, SpiderTuning.LARDER_HEIGHT_MIN)).orElse(null);
	}

	/** Whether {@code pos} is the bottom log of a log column at least {@code minHeight} tall. */
	private static boolean trunkBase(ServerLevel level, BlockPos pos, int minHeight) {
		if (level.getBlockState(pos.below()).is(BlockTags.LOGS)) {
			return false;
		}
		int h = 1;
		while (h < minHeight && level.getBlockState(pos.above(h)).is(BlockTags.LOGS)) {
			h++;
		}
		return h >= minHeight;
	}

	/**
	 * Spins a web between two nearby trunks at canopy height. With a territory, only inside it, up to TERRITORY_WEBS,
	 * spaced apart; without one, only on unclaimed land (the area cap), and its first free web claims one. Returns its
	 * strand count, 0 if none (tests).
	 */
	public int spin(ServerLevel level) {
		SpiderTerritories.Territory mine = SpiderTerritories.of(level, getUUID());
		if (mine != null) {
			SpiderTerritories.liveWebs(level, mine);
			if (mine.webs().size() >= SpiderTuning.TERRITORY_WEBS) {
				return 0;
			}
		} else if (websAround(level) >= SpiderTuning.AREA_WEB_CAP) {
			return 0;
		}
		List<BlockPos> trunks = trunks(level);
		for (int i = 0; i < trunks.size(); i++) {
			for (int j = i + 1; j < trunks.size(); j++) {
				BlockPos a = trunks.get(i);
				BlockPos b = trunks.get(j);
				double dist = Math.sqrt(a.distSqr(new BlockPos(b.getX(), a.getY(), b.getZ())));
				if (dist < SpiderTuning.SPAN_MIN || dist > SpiderTuning.SPAN_MAX) {
					continue;
				}
				int h = SpiderTuning.LARDER_HEIGHT_MIN + random.nextInt(SpiderTuning.LARDER_HEIGHT_MAX - SpiderTuning.LARDER_HEIGHT_MIN + 1);
				int y = Math.max(a.getY(), b.getY()) + h;
				if (!level.getBlockState(new BlockPos(a.getX(), y, a.getZ())).is(BlockTags.LOGS)
						|| !level.getBlockState(new BlockPos(b.getX(), y, b.getZ())).is(BlockTags.LOGS)) {
					continue;
				}
				// a tangle between the two trunks, seeded from the site
				Vec3 ca = new Vec3(a.getX() + 0.5, y + 0.5, a.getZ() + 0.5);
				Vec3 cb = new Vec3(b.getX() + 0.5, y + 0.5, b.getZ() + 0.5);
				Vec3 along = cb.subtract(ca).normalize();
				Vec3 hub = ca.lerp(cb, 0.5);
				if (!SpiderTerritories.mayWeb(level, getUUID(), hub) || mine != null && crowded(mine, hub)) {
					continue;
				}
				List<Vec3> extra = new ArrayList<>();
				for (int k = -2; k <= 3; k++) {
					extra.add(ca.add(along.scale(0.5)).add(0, k * 1.1 + random.nextDouble() * 0.4, 0));
					extra.add(cb.subtract(along.scale(0.5)).add(0, k * 1.1 + random.nextDouble() * 0.4, 0));
				}
				SpunWeb web = SpunWeb.spin(level, hub, BlockPos.containing(hub).asLong(), SpiderTuning.TREE_WEB_RAYS, 0.2,
						SpiderTuning.TREE_WEB_REACH, extra, SpiderTuning.TREE_WEB_STRANDS, 0.0F, SpiderTuning.TREE_WEB_TIE_OFFS);
				if (web != null) {
					if (mine != null) {
						SpiderTerritories.addWeb(level, mine, web);
					}
					rememberWeb(web);
					if (mine == null) {
						SpiderTerritories.claim(level, getUUID(), web);
					}
					playSound(SoundEvents.SPIDER_STEP, 0.6F, 0.5F);
					return web.strands().size();
				}
			}
		}
		return 0;
	}

	/** Whether {@code hub} is within TERRITORY_WEB_SPACING (sideways) of one of the territory's webs. */
	private static boolean crowded(SpiderTerritories.Territory t, Vec3 hub) {
		for (SpiderTerritories.WebSpot spot : t.webs()) {
			double dx = spot.hub().getX() + 0.5 - hub.x;
			double dz = spot.hub().getZ() + 0.5 - hub.z;
			if (dx * dx + dz * dz < SpiderTuning.TERRITORY_WEB_SPACING * SpiderTuning.TERRITORY_WEB_SPACING) {
				return true;
			}
		}
		return false;
	}

	/** Bases of tree trunks tall enough to string a web between, nearest first. */
	private List<BlockPos> trunks(ServerLevel level) {
		List<BlockPos> out = new ArrayList<>();
		BlockPos here = blockPosition();
		level.findBlocksInBoxByManhattanDistance(new BlockPos(here.getX(), Mth.ceil(groundBelow(here.above())), here.getZ()), SpiderTuning.SPIN_SEARCH, 3).filterState(state -> state.is(BlockTags.LOGS))
				.forEach((pos, state) -> {
					if (trunkBase(level, pos, SpiderTuning.LARDER_HEIGHT_MAX + 1)) {
						out.add(pos.immutable());
					}
				});
		return out;
	}

	/** Webs already round here (spun webs near it): the cap that keeps a forest from being buried. */
	private int websAround(ServerLevel level) {
		double r = SpiderTuning.AREA_RADIUS;
		return level.getEntitiesOfClass(SpunWeb.class, getBoundingBox().inflate(r, 12.0, r)).size();
	}

	// --- hurt: grip and little spiders --------------------------------------------------------------------

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		boolean hurt = super.hurtServer(level, source, damage);
		if (!hurt || !isAlive()) {
			return hurt;
		}
		if ((phases.is(Task.HAUL) || phases.is(Task.CLIMB)) && catchHeld != null && source.getEntity() != null) {
			grip -= DrownedMind.gripPoints(level, source.getWeaponItem(), damage) * SpiderTuning.GRIP_HIT_FACTOR;
			if (grip <= 0.0F) {
				letGo(true);
			}
		}
		if (source.getEntity() instanceof LivingEntity attacker && attacker != this) {
			callSpiderlings(level, attacker);
		}
		return hurt;
	}

	/** Calls little spiders on {@code attacker}: a few at a time, capped, then a cooldown. Returns how many came. */
	public int callSpiderlings(ServerLevel level, LivingEntity attacker) {
		if (spiderlingCooldown > 0) {
			return 0;
		}
		int alive = level.getEntitiesOfClass(Spider.class, getBoundingBox().inflate(16.0), s -> s.entityTags().contains(SPIDERLING_TAG)).size();
		int count = Math.min(SpiderTuning.SPIDERLINGS_PER_CALL, SpiderTuning.SPIDERLINGS_CAP - alive);
		int made = 0;
		for (int i = 0; i < count; i++) {
			Spider small = EntityTypes.SPIDER.create(level, EntitySpawnReason.MOB_SUMMONED);
			if (small == null) {
				break;
			}
			small.getAttribute(Attributes.SCALE).setBaseValue(SpiderTuning.SPIDERLING_SCALE);
			small.getAttribute(Attributes.MAX_HEALTH).setBaseValue(SpiderTuning.SPIDERLING_HEALTH);
			small.setHealth((float) SpiderTuning.SPIDERLING_HEALTH);
			small.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(SpiderTuning.SPIDERLING_ATTACK);
			small.addTag(SPIDERLING_TAG);
			Direction side = Direction.Plane.HORIZONTAL.getRandomDirection(random);
			small.snapTo(getX() + side.getStepX() * 1.5, getY(), getZ() + side.getStepZ() * 1.5, side.toYRot(), 0.0F);
			small.setTarget(attacker);
			level.addFreshEntity(small);
			made++;
		}
		if (made > 0) {
			spiderlingCooldown = SpiderTuning.SPIDERLING_COOLDOWN_TICKS;
			playSound(SoundEvents.SPIDER_AMBIENT, 1.5F, 0.5F);
		}
		return made;
	}

	/** Never despawns while it has a catch, a climb, or a cocoon to feed on (it would leave a cocoon behind). */
	@Override
	public boolean requiresCustomPersistence() {
		return super.requiresCustomPersistence() || !phases.is(Task.ROAM);
	}

	@Override
	public void die(DamageSource source) {
		endTask();
		super.die(source);
	}

	/** It comes down out of the trees on silk: no fall damage. */
	@Override
	public boolean causeFallDamage(double fallDistance, float damageModifier, DamageSource damageSource) {
		return false;
	}

	/** The catch rides its back on the ground; while it climbs rear first it hangs below its head. */
	@Override
	protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
		if (haulingUp()) {
			return new Vec3(0.0, dimensions.height() * 0.5 - dimensions.width() * 0.5 - passenger.getBbHeight(), 0.0);
		}
		return new Vec3(0.0, dimensions.height() * 0.15, 0.0);
	}

	@Override
	public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
		return passenger.position();
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.store("OwnWebs", OWN_WEBS_CODEC, List.copyOf(ownWebs));
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		ownWebs.clear();
		ownWebs.addAll(input.read("OwnWebs", OWN_WEBS_CODEC).orElse(List.of()));
		clearHome();
		// tasks aren't saved: it reloads roaming, on the ground
		setNoGravity(false);
	}

	/** Spawn rule: monster rules, and no other giant within GIANT_SPACING (how many roam a forest). */
	public static boolean checkGiantSpawnRules(EntityType<GiantSpider> type, net.minecraft.world.level.ServerLevelAccessor level,
			EntitySpawnReason reason, BlockPos pos, net.minecraft.util.RandomSource random) {
		if (!Monster.checkMonsterSpawnRules(type, level, reason, pos, random)) {
			return false;
		}
		double r = SpiderTuning.GIANT_SPACING;
		return level.getEntitiesOfClass(GiantSpider.class, new AABB(pos).inflate(r, 64.0, r)).isEmpty();
	}
}
