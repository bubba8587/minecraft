// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.traderpost;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.bubba8587.bubbas_reworked_mobs.BubbasReworkedMobs;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/**
 * Walking onto a trader post's plaza may call a wanderer there: a chance per post, then a cooldown of days, apart from
 * vanilla's own daily trader (specs/monster-camps/trader-posts.md, "Calling a trader").
 */
public final class TraderPostVisits {
	/** Chance a visit calls a wanderer, and the in-game days before the same post can be tried again. */
	public static final float CHANCE = 0.5F;
	public static final int COOLDOWN_DAYS = 3;
	public static final long COOLDOWN_TICKS = COOLDOWN_DAYS * 24000L;
	/** Ticks between checks of where players stand. */
	private static final int CHECK_TICKS = 20;
	/** Every trader a post can call (vanilla's and other mods' wanderers). */
	public static final TagKey<EntityType<?>> TRADERS = TagKey.create(Registries.ENTITY_TYPE, BubbasReworkedMobs.id("trader_post_traders"));

	/** A post's next try (by its centre) on this level's clock. */
	public record Cooldown(long post, long until) {
		static final Codec<Cooldown> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.LONG.fieldOf("post").forGetter(Cooldown::post),
				Codec.LONG.fieldOf("until").forGetter(Cooldown::until)).apply(i, Cooldown::new));
	}

	public static final AttachmentType<List<Cooldown>> SAVED = AttachmentRegistry.createPersistent(BubbasReworkedMobs.id("trader_post_visits"),
			Cooldown.CODEC.listOf());

	/** What a visit did. */
	public enum Visit {
		CALLED, UNLUCKY, COOLING_DOWN, TRADER_THERE, BLOCKED
	}

	private TraderPostVisits() {
	}

	public static void tick(ServerLevel level) {
		if (level.dimension() != Level.OVERWORLD || level.getGameTime() % CHECK_TICKS != 0) {
			return;
		}
		for (ServerPlayer player : level.players()) {
			if (!EntitySelector.NO_SPECTATORS.test(player)) {
				continue;
			}
			TraderPostPiece post = TraderPosts.nearest(level, player.blockPosition(), 32, false);
			if (post != null && onPlaza(post, player.getBlockX(), player.getBlockZ())) {
				visit(level, post, level.getRandom().nextFloat());
			}
		}
	}

	/** Whether this column is on the post's plaza. */
	static boolean onPlaza(TraderPostPiece post, int x, int z) {
		TraderPostPiece.Footprint p = post.plaza();
		return x >= p.minX() && x <= p.maxX() && z >= p.minZ() && z <= p.maxZ();
	}

	/** A player stands on the plaza: if the post is due and no wanderer is there, {@code roll} under CHANCE calls one. */
	public static Visit visit(ServerLevel level, TraderPostPiece post, float roll) {
		long now = level.getGameTime();
		long key = post.centre().asLong();
		List<Cooldown> saved = new ArrayList<>(level.getAttachedOrElse(SAVED, List.of()));
		saved.removeIf(c -> c.until() <= now);
		if (saved.stream().anyMatch(c -> c.post() == key)) {
			level.setAttached(SAVED, saved);
			return Visit.COOLING_DOWN;
		}
		if (traderThere(level, post)) {
			return Visit.TRADER_THERE;
		}
		saved.add(new Cooldown(key, now + COOLDOWN_TICKS));
		level.setAttached(SAVED, saved);
		if (roll >= CHANCE) {
			return Visit.UNLUCKY;
		}
		WanderingTrader trader = TraderPosts.arrive(level, post);
		if (trader == null) {
			return Visit.BLOCKED;
		}
		level.playSound(null, trader.blockPosition(), SoundEvents.WANDERING_TRADER_REAPPEARED, SoundSource.NEUTRAL, 1.0F, 1.0F);
		level.sendParticles(ParticleTypes.CLOUD, trader.getX(), trader.getY() + 1.0, trader.getZ(), 12, 0.4, 0.6, 0.4, 0.02);
		return Visit.CALLED;
	}

	/** The post's next try, or null when it may be tried now. */
	public static @Nullable Long cooldownUntil(ServerLevel level, TraderPostPiece post) {
		long key = post.centre().asLong();
		long now = level.getGameTime();
		return level.getAttachedOrElse(SAVED, List.<Cooldown>of()).stream().filter(c -> c.post() == key && c.until() > now)
				.map(Cooldown::until).findFirst().orElse(null);
	}

	private static boolean traderThere(ServerLevel level, TraderPostPiece post) {
		TraderPostPiece.Footprint p = post.plaza();
		AABB box = new AABB(p.minX() - 8, post.centre().getY() - 6, p.minZ() - 8, p.maxX() + 9, post.centre().getY() + 10, p.maxZ() + 9);
		return !level.getEntitiesOfClass(net.minecraft.world.entity.Entity.class, box, e -> e.isAlive() && e.is(TRADERS)).isEmpty();
	}
}
