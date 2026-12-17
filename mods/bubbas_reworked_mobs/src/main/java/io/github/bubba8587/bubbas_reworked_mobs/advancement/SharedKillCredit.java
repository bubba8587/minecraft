// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.advancement;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.function.Predicate;

import io.github.bubba8587.bubbas_reworked_mobs.BubbasReworkedMobs;
import io.github.bubba8587.bubbas_reworked_mobs.bosspiglin.BossPiglins;
import io.github.bubba8587.bubbas_reworked_mobs.captain.Captains;
import io.github.bubba8587.bubbas_reworked_mobs.slime.SlimeTuning;
import io.github.bubba8587.bubbas_reworked_mobs.spider.Spiders;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.cubemob.Slime;

/**
 * A boss's kill advancement goes to every player who hurt it in its last minute and is still near when it dies, not
 * only the killer, as vanilla shares the Ender Dragon (specs/advancements.md, "Shared boss kills").
 */
public final class SharedKillCredit {
	/** A boss and its kill advancement's criterion. */
	public record Boss(Predicate<LivingEntity> is, Identifier advancement, String criterion) {
	}

	public static final List<Boss> BOSSES = List.of(
			new Boss(e -> e.getType() == Captains.WITHER_CAPTAIN, BubbasReworkedMobs.id("dead/wither_captain"), "captain"),
			new Boss(e -> e.getType() == BossPiglins.BOSS_PIGLIN, BubbasReworkedMobs.id("dead/boss_piglin"), "boss_piglin"),
			new Boss(e -> e.getType() == Spiders.GIANT_SPIDER, BubbasReworkedMobs.id("wild/giant_spider"), "giant_spider"),
			new Boss(e -> e instanceof Slime slime && slime.getType() == EntityTypes.SLIME && slime.getSize() >= SlimeTuning.LARGEST_SIZE,
					BubbasReworkedMobs.id("wild/largest_slime"), "largest_slime"),
			new Boss(e -> e.entityTags().contains("bubbas_reworked_mobs.camp.leader"), BubbasReworkedMobs.id("dead/camp_leader"), "leader"));
	/** How long a hit counts toward the kill, and how near the player must be when it dies. */
	public static final int WINDOW_TICKS = 1200;
	public static final double RANGE = 64.0;

	/** Who hurt each boss, and when (server thread). */
	private static final Map<LivingEntity, Map<UUID, Long>> HITS = new WeakHashMap<>();

	private SharedKillCredit() {
	}

	public static void initialize() {
		ServerLivingEntityEvents.AFTER_DAMAGE.register((victim, source, baseTaken, taken, blocked) -> {
			if (source.getEntity() instanceof ServerPlayer player && !player.isSpectator() && boss(victim) != null) {
				HITS.computeIfAbsent(victim, v -> new HashMap<>()).put(player.getUUID(), victim.level().getGameTime());
			}
		});
		ServerLivingEntityEvents.AFTER_DEATH.register((victim, source) -> credit(victim));
	}

	private static Boss boss(LivingEntity entity) {
		for (Boss b : BOSSES) {
			if (b.is().test(entity)) {
				return b;
			}
		}
		return null;
	}

	/** Who is fighting a boss: survival or adventure players in its level who hurt it in the window and are within {@code range}. */
	public static List<ServerPlayer> fighters(LivingEntity boss, double range) {
		Map<UUID, Long> hits = HITS.get(boss);
		if (hits == null || !(boss.level() instanceof ServerLevel level)) {
			return new java.util.ArrayList<>();
		}
		long now = level.getGameTime();
		List<ServerPlayer> out = new java.util.ArrayList<>();
		hits.forEach((id, at) -> {
			ServerPlayer player = level.getServer().getPlayerList().getPlayer(id);
			if (player != null && now - at <= WINDOW_TICKS && player.level() == level && player.isAlive() && !player.isSpectator()
					&& !player.isCreative() && player.distanceToSqr(boss) <= range * range) {
				out.add(player);
			}
		});
		return out;
	}

	/** On a boss's death: its kill advancement to every player who hurt it in the window and is within RANGE. */
	static void credit(LivingEntity victim) {
		Map<UUID, Long> hits = HITS.remove(victim);
		Boss boss = hits == null ? null : boss(victim);
		if (boss == null || !(victim.level() instanceof ServerLevel level)) {
			return;
		}
		AdvancementHolder advancement = level.getServer().getAdvancements().get(boss.advancement());
		if (advancement == null) {
			return;
		}
		long now = level.getGameTime();
		hits.forEach((id, at) -> {
			ServerPlayer player = level.getServer().getPlayerList().getPlayer(id);
			if (player != null && now - at <= WINDOW_TICKS && player.level() == level && player.distanceToSqr(victim) <= RANGE * RANGE) {
				player.getAdvancements().award(advancement, boss.criterion());
			}
		});
	}
}
