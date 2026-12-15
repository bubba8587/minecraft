// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.spider;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.bubba8587.bubbas_reworked_mobs.world.Absence;

import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.spider.Spider;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The brain of one cave nest (specs/spiders/nests.md "How it's built"). */
public class SpiderNest extends Entity {
	/** One of its spiders, hanging or dropped, and where it was last seen. */
	private record Member(UUID id, BlockPos lastAt) {
		static final Codec<Member> CODEC = RecordCodecBuilder.create(i -> i.group(
				UUIDUtil.CODEC.fieldOf("id").forGetter(Member::id),
				BlockPos.CODEC.fieldOf("at").forGetter(Member::lastAt)).apply(i, Member::new));
	}

	/** Its spiders still alive; null until it has counted the ones it started with. */
	private @Nullable List<Member> members;
	/** How many it started with: it refills only back up to this. */
	private int budget;
	/** How deep below the nest it looks (the room's height, measured at worldgen; generous for old nests). */
	private int depth = 32;
	private int cooldown;

	public SpiderNest(EntityType<? extends SpiderNest> type, Level level) {
		super(type, level);
		noPhysics = true;
		setNoGravity(true);
		setInvisible(true);
	}

	public void setDepth(int depth) {
		this.depth = depth;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
	}

	@Override
	public void tick() {
		super.tick();
		if (!(level() instanceof ServerLevel level)) {
			return;
		}
		if (cooldown > 0) {
			cooldown--;
		}
		int phase = (int) ((level.getGameTime() + getId()) % SpiderTuning.NEST_SCAN_TICKS);
		if (phase == 0 && cooldown == 0) {
			scan(level);
		}
		if ((level.getGameTime() + getId()) % SpiderTuning.REFILL_CHECK_TICKS == 0) {
			upkeep(level);
		}
	}

	/** The column under the nest where a player sets off a drop. */
	public AABB triggerBox() {
		double r = SpiderTuning.TRIGGER_RADIUS;
		return new AABB(getX() - r, getY() - depth, getZ() - r, getX() + r, getY(), getZ() + r);
	}

	private AABB nestBox() {
		double r = SpiderTuning.NEST_RADIUS + 1.0;
		return new AABB(getX() - r, getY() - 2.5, getZ() - r, getX() + r, getY() + 1.0, getZ() + r);
	}

	public List<NestSpider> sleepers(ServerLevel level) {
		return level.getEntitiesOfClass(NestSpider.class, nestBox(), NestSpider::sleeping);
	}

	private void scan(ServerLevel level) {
		List<ServerPlayer> players = level.getEntitiesOfClass(ServerPlayer.class, triggerBox(),
				p -> EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(p) && p.isAlive() && NestSpider.grabbable(level, null, p)
						&& !io.github.bubba8587.bubbas_reworked_mobs.sense.Warded.inWard(level, p.blockPosition()));
		if (players.isEmpty()) {
			return;
		}
		ServerPlayer player = players.getFirst();
		double bestPlayerDist = player.distanceToSqr(this);
		for (int i = 1; i < players.size(); i++) {
			ServerPlayer candidate = players.get(i);
			double d = candidate.distanceToSqr(this);
			if (d < bestPlayerDist) {
				bestPlayerDist = d;
				player = candidate;
			}
		}
		NestSpider best = null;
		double bestDist = Double.MAX_VALUE;
		for (NestSpider spider : sleepers(level)) {
			if (io.github.bubba8587.bubbas_reworked_mobs.sense.Warded.from(spider) != null
					|| io.github.bubba8587.bubbas_reworked_mobs.sense.Warded.inWard(level, spider.blockPosition())) {
				continue;
			}
			double dx = spider.getX() - player.getX();
			double dz = spider.getZ() - player.getZ();
			double d = dx * dx + dz * dz;
			if (d < bestDist) {
				bestDist = d;
				best = spider;
			}
		}
		if (best != null) {
			best.drop(player);
			cooldown = SpiderTuning.DROP_COOLDOWN_TICKS;
		}
	}

	private void upkeep(ServerLevel level) {
		if (!enoughWebs(level)) {
			discard();
			return;
		}
		if (counted(level) && random.nextFloat() < SpiderTuning.REFILL_CHANCE) {
			refill(level);
		}
	}

	/**
	 * Hangs a new sleeper if fewer of its spiders are alive than it started with and no player is in or near its room
	 * (the whole drop below it, not just round the nest); true if it did.
	 */
	public boolean refill(ServerLevel level) {
		if (!counted(level)) {
			return false;
		}
		recount(level);
		if (members.size() >= budget) {
			return false;
		}
		if (!level.getEntitiesOfClass(ServerPlayer.class, triggerBox().inflate(SpiderTuning.REFILL_QUIET_RADIUS), ServerPlayer::isAlive).isEmpty()) {
			return false;
		}
		return hang(level, this, random.nextInt()) != null;
	}

	/** Whether it has counted its starting spiders, counting them now if its surroundings are loaded. */
	private boolean counted(ServerLevel level) {
		if (members == null && Absence.aroundLoaded(level, chunkPosition())) {
			countStarters(level);
		}
		return members != null;
	}

	/** Its first count: every spider in its room is its own, and it keeps that many (2-3 from worldgen). */
	private void countStarters(ServerLevel level) {
		members = new ArrayList<>();
		for (Spider spider : level.getEntitiesOfClass(Spider.class, triggerBox().inflate(SpiderTuning.NEST_RADIUS), Entity::isAlive)) {
			members.add(new Member(spider.getUUID(), spider.blockPosition()));
		}
		budget = Math.clamp(members.size(), SpiderTuning.NEST_SLEEPERS_MIN, SpiderTuning.NEST_SLEEPERS_MAX);
	}

	/** Forgets its spiders that are surely gone (killed, or not loaded while everything round their last spot is). */
	private void recount(ServerLevel level) {
		members.replaceAll(m -> level.getEntity(m.id()) instanceof Entity e && e.isAlive() ? new Member(m.id(), e.blockPosition()) : m);
		members.removeIf(m -> level.getEntity(m.id()) instanceof Entity e ? !e.isAlive() : Absence.surelyGone(level, m.id(), m.lastAt()));
	}

	/** {@code from} became {@code to} (its thread snapped): the nest it hung in keeps counting it. */
	public static void handOff(ServerLevel level, NestSpider from, Entity to) {
		AABB near = new AABB(BlockPos.containing(from.anchor())).inflate(SpiderTuning.NEST_RADIUS + 2.0);
		for (SpiderNest nest : level.getEntitiesOfClass(SpiderNest.class, near)) {
			if (nest.members != null && nest.members.removeIf(m -> m.id().equals(from.getUUID()))) {
				nest.members.add(new Member(to.getUUID(), to.blockPosition()));
			}
		}
	}

	private boolean enoughWebs(ServerLevel level) {
		BlockPos centre = blockPosition();
		int r = SpiderTuning.NEST_RADIUS;
		return level.findBlocksIn(centre.offset(-r, -2, -r), centre.offset(r, 1, r)).filterState(state -> state.is(Blocks.COBWEB))
				.atLeastMatched(SpiderTuning.NEST_MIN_WEBS_ALIVE);
	}

	/** Hangs a new sleeper round the nest's centre where it fits (specs/spiders/nests.md); null if there's no room. */
	public static @Nullable NestSpider hang(Level level, SpiderNest nest, int seed) {
		BlockPos centre = nest.blockPosition();
		net.minecraft.util.RandomSource rnd = net.minecraft.util.RandomSource.create(seed);
		List<BlockPos> spots = new ArrayList<>();
		BlockPos.betweenClosed(centre.offset(-1, 0, -1), centre.offset(1, 0, 1)).forEach(p -> spots.add(p.immutable()));
		net.minecraft.util.Util.shuffle(spots, rnd);
		List<BlockPos> taken = level.getEntitiesOfClass(NestSpider.class, nest.nestBox()).stream().map(s -> BlockPos.containing(s.anchor())).toList();
		for (BlockPos spot : spots) {
			// Spaced like worldgen's sleepers: none right beside another (diagonal is fine)
			if (taken.stream().anyMatch(t -> Math.abs(t.getX() - spot.getX()) + Math.abs(t.getZ() - spot.getZ()) < 2)) {
				continue;
			}
			BlockPos at = spot;
			// Walk up to the ceiling.
			int up = 0;
			while (up < 3 && !level.getBlockState(at.above()).isCollisionShapeFullBlock(level, at.above())) {
				at = at.above();
				up++;
			}
			if (!level.getBlockState(at.above()).isCollisionShapeFullBlock(level, at.above())) {
				continue;
			}
			Vec3 anchor = new Vec3(at.getX() + 0.5, at.getY() + 1.0, at.getZ() + 0.5);
			NestSpider spider = NestSpider.hanging(level, anchor, rnd.nextFloat() * 360.0F);
			if (spider == null) {
				return null;
			}
			if (!NestSpider.fits(level, spider)) {
				continue;
			}
			level.addFreshEntity(spider);
			if (nest.members != null) {
				nest.members.add(new Member(spider.getUUID(), spider.blockPosition()));
			}
			return spider;
		}
		return null;
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		return false;
	}

	@Override
	public boolean isPickable() {
		return false;
	}

	@Override
	public boolean isAttackable() {
		return false;
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		output.putInt("Depth", depth);
		output.putInt("Cooldown", cooldown);
		if (members != null) {
			output.store("Members", Member.CODEC.listOf(), List.copyOf(members));
			output.putInt("Budget", budget);
		}
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		depth = input.getIntOr("Depth", 32);
		cooldown = input.getIntOr("Cooldown", 0);
		members = input.read("Members", Member.CODEC.listOf()).<List<Member>>map(ArrayList::new).orElse(null);
		budget = input.getIntOr("Budget", SpiderTuning.NEST_SLEEPERS_MAX);
	}
}
