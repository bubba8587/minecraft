// dte:C1,B15,B16,B17
package io.github.bubba8587.bubbas_reworked_mobs.test;

import java.util.ArrayList;
import java.util.List;

import io.github.bubba8587.bubbas_reworked_mobs.BubbasReworkedMobs;
import io.github.bubba8587.bubbas_reworked_mobs.bosspiglin.BossPiglin;
import io.github.bubba8587.bubbas_reworked_mobs.bosspiglin.BossPiglinTuning;
import io.github.bubba8587.bubbas_reworked_mobs.bosspiglin.BossPiglins;
import io.github.bubba8587.bubbas_reworked_mobs.bosspiglin.ZombifiedBossPiglin;
import io.github.bubba8587.bubbas_reworked_mobs.camp.CampCommand;
import io.github.bubba8587.bubbas_reworked_mobs.camp.CampKind;
import io.github.bubba8587.bubbas_reworked_mobs.camp.CampPiece;
import io.github.bubba8587.bubbas_reworked_mobs.camp.CampRoster;
import io.github.bubba8587.bubbas_reworked_mobs.camp.CampSite;
import io.github.bubba8587.bubbas_reworked_mobs.camp.CampSites;
import io.github.bubba8587.bubbas_reworked_mobs.camp.CampTuning;
import io.github.bubba8587.shared.test.TestCleanup;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.ZombieAttackGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.hoglin.Hoglin;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.entity.monster.zombie.ZombifiedPiglin;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

/** The Boss Piglin (specs/boss-piglin.md "Milestone test objectives"). Milestone; one core smoke test. */
public class BossPiglinGameTest {
	private static final BlockPos OUTPOST = new BlockPos(16, 8, 24);

	/** A medium outpost built in the test field, with its portal in the state asked for (null: any). */
	static CampPiece outpost(GameTestHelper helper, CampPiece.Portal portal) {
		BlockPos at = helper.absolutePos(OUTPOST);
		long seed = 5L;
		while (portal != null && new CampPiece(seed, at, CampKind.PIGLIN, CampTuning.Size.MEDIUM).portal() != portal) {
			seed++;
		}
		return CampsGameTest.build(helper, at, CampKind.PIGLIN, CampTuning.Size.MEDIUM, seed);
	}

	static CampSite site(GameTestHelper helper, CampPiece piece) {
		for (CampSite site : CampSites.all(helper.getLevel())) {
			if (site.centre().equals(piece.centre())) {
				return site;
			}
		}
		throw helper.assertionException("outpost not registered");
	}

	/** The outpost's roster, its hoglins and its boss, cleared away when the test is done. */
	static List<Mob> roster(GameTestHelper helper, CampSite site) {
		ServerLevel level = helper.getLevel();
		List<Mob> roster = CampRoster.spawn(level, site);
		TestCleanup.whenDone(helper, () -> {
			clear(helper, site);
			BossPiglin.of(level, site).forEach(Entity::discard);
			level.getEntitiesOfClass(Hoglin.class, AABB.of(site.box()), h -> h.entityTags().contains(CampRoster.LIVESTOCK_TAG)).forEach(Entity::discard);
		});
		return roster;
	}

	/** Every living member of the outpost's roster gone (the camp counts them off). */
	static void clear(GameTestHelper helper, CampSite site) {
		for (var uuid : site.members()) {
			Entity e = helper.getLevel().getEntity(uuid);
			if (e != null) {
				e.discard();
			}
		}
	}

	static BossPiglin boss(GameTestHelper helper, CampSite site) {
		List<BossPiglin> bosses = BossPiglin.of(helper.getLevel(), site);
		helper.assertTrue(bosses.size() == 1, "one boss for the outpost, found " + bosses.size());
		return bosses.getFirst();
	}

	/** Chased toward the edge of a high ledge with a lava lake below, a fleeing boss runs off it into the lava. */
	@GameTest(structure = CampsGameTest.FIELD, skyAccess = true, maxTicks = 300)
	public void chasedOffACliffIntoLava(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		// the field's grass (y 7) is the ledge; beside it a pit 6 deep with a lava lake at its bottom (the field's ceiling is barriers at y 14)
		for (int x = 15; x <= 28; x++) {
			for (int z = 4; z <= 28; z++) {
				helper.setBlock(new BlockPos(x, 1, z), Blocks.LAVA);
				for (int y = 2; y <= 7; y++) {
					helper.setBlock(new BlockPos(x, y, z), Blocks.AIR);
				}
			}
		}
		TestCleanup.whenDone(helper, () -> CampsGameTest.resetField(helper));
		BossPiglin boss = BossPiglins.BOSS_PIGLIN.create(level, EntitySpawnReason.COMMAND);
		Vec3 at = helper.absoluteVec(new Vec3(11.5, 8.0, 16.5));
		boss.snapTo(at.x, at.y, at.z, 90.0F, 0.0F);
		level.addFreshEntity(boss);
		ServerPlayer player = TestPlayers.survival(helper);
		TestCleanup.whenDone(helper, () -> TestPlayers.remove(helper, player));
		player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 20 * 30, 4, false, false));
		Vec3 p = helper.absoluteVec(new Vec3(4.5, 8.0, 16.5));
		player.snapTo(p.x, p.y, p.z, -90.0F, 0.0F);
		helper.startSequence()
				.thenIdle(200)
				.thenExecute(() -> helper.assertTrue(boss.isRemoved() || boss.isInLava() || boss.getY() < at.y - 4.0,
						"didn't run off the ledge: at " + helper.relativeVec(boss.position()) + " fleeing " + boss.isFleeing() + " onGround " + boss.onGround() + " noGravity " + boss.isNoGravity() + " below " + level.getBlockState(boss.blockPosition().below()) + " v " + boss.getDeltaMovement() + " player " + helper.relativeVec(player.position())))
				.thenSucceed();
	}

	/** Core: a built medium outpost has a throne, and its roster comes with a boss seated on it, not counted as a member. */
	public void mediumOutpostHasASeatedBoss(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		CampPiece piece = outpost(helper, null);
		CampSite site = site(helper, piece);
		CampSite.Throne throne = site.throne();
		helper.assertTrue(throne != null, "a medium outpost has a throne");
		helper.assertTrue(BossPiglins.stands(level, throne), "the throne is built");
		List<Mob> roster = roster(helper, site);
		BossPiglin boss = boss(helper, site);
		helper.assertTrue(!site.members().contains(boss.getUUID()) && site.members().size() == roster.size(), "the boss is not on the roster");
		helper.runAfterDelay(20, () -> {
			helper.assertTrue(boss.isAlive() && boss.isSeated(), "the boss sits");
			helper.assertTrue(boss.position().distanceTo(throne.seat()) < 0.1, "the boss sits on its throne: " + boss.position() + " seat " + throne.seat());
			helper.succeed();
		});
	}

	/** Thrones only in medium and large Nether outposts, and every one of those has one. */
	@GameTest(structure = CampsGameTest.FIELD, skyAccess = true, maxTicks = 1)
	public void thronesInMediumAndLargeOutposts(GameTestHelper helper) {
		BlockPos at = helper.absolutePos(OUTPOST);
		List<String> wrong = new ArrayList<>();
		for (CampKind kind : CampKind.values()) {
			for (CampTuning.Size size : CampTuning.Size.values()) {
				boolean wanted = kind.nether() && size != CampTuning.Size.SMALL;
				for (long seed = 0; seed < 64; seed++) {
					CampPiece piece = new CampPiece(seed * 7919L + kind.ordinal(), at, kind, size);
					boolean has = piece.throne() != null && piece.footprints().stream().anyMatch(f -> f.what().equals("throne"));
					if (has != wanted) {
						wrong.add(kind.id() + "/" + size.id() + "/" + seed + (has ? ": a throne" : ": no throne"));
					}
				}
			}
		}
		helper.assertTrue(wrong.isEmpty(), wrong.size() + " wrong, e.g. " + wrong.subList(0, Math.min(6, wrong.size())));
		helper.succeed();
	}

	/**
	 * Seated and harmless while its roster lives (a gold-wearing player right by it is never touched); once the last
	 * member dies it stands and moves away from the player.
	 */
	@GameTest(structure = CampsGameTest.FIELD, skyAccess = true, maxTicks = 240)
	public void seatedWhileTheRosterLivesThenFlees(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		CampPiece piece = outpost(helper, CampPiece.Portal.UNLIT);
		CampSite site = site(helper, piece);
		List<Mob> roster = roster(helper, site);
		BossPiglin boss = boss(helper, site);
		Vec3 seat = site.throne().seat();
		Vec3 front = seat.add(site.throne().facing().getStepX() * 4.2, 0.0, site.throne().facing().getStepZ() * 4.2);
		ServerPlayer player = TestPlayers.survival(helper);
		TestCleanup.whenDone(helper, () -> TestPlayers.remove(helper, player));
		player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.GOLDEN_HELMET));
		player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 20 * 30, 4, false, false));
		player.snapTo(front.x, Math.floor(seat.y), front.z, 0.0F, 0.0F);
		double[] start = new double[1];
		helper.startSequence()
				.thenIdle(50)
				.thenExecute(() -> {
					helper.assertTrue(boss.isSeated() && boss.position().distanceTo(seat) < 0.1, "seated while its roster lives: seated " + boss.isSeated() + ", " + boss.position().distanceTo(seat) + " off the seat; " + io.github.bubba8587.shared.test.Explain.entity(helper, boss));
					helper.assertTrue(player.getHealth() == player.getMaxHealth() && boss.getLastHurtMob() == null, "harmless while seated: player hp " + player.getHealth() + ", boss last hurt " + boss.getLastHurtMob());
					clear(helper, site);
				})
				.thenWaitUntil(() -> helper.assertTrue(!boss.isSeated() && boss.isFleeing(), "stands once the roster is gone"))
				.thenExecute(() -> start[0] = boss.distanceTo(player))
				.thenWaitUntil(() -> helper.assertTrue(boss.distanceTo(player) > start[0] + 3.0,
						"moves away from the player: " + boss.distanceTo(player) + " from " + start[0] + " boss " + helper.relativeVec(boss.position()) + " player " + helper.relativeVec(player.position()) + " path " + pathOf(helper, boss)))
				.thenSucceed();
	}

	/** Seated, his head follows a player behind the throne only as far as a neck turns (75 degrees either side of his seat). */
	@GameTest(structure = CampsGameTest.FIELD, skyAccess = true, maxTicks = 200)
	public void seatedHeadTurnsNoFurtherThanItsNeck(GameTestHelper helper) {
		CampPiece piece = outpost(helper, CampPiece.Portal.UNLIT);
		CampSite site = site(helper, piece);
		keepOneStill(roster(helper, site));
		BossPiglin boss = boss(helper, site);
		Vec3 seat = site.throne().seat();
		Vec3 behind = seat.add(-site.throne().facing().getStepX() * 4.5, 0.0, -site.throne().facing().getStepZ() * 4.5);
		ServerPlayer player = TestPlayers.survival(helper);
		TestCleanup.whenDone(helper, () -> TestPlayers.remove(helper, player));
		player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.GOLDEN_HELMET));
		player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 20 * 30, 4, false, false));
		player.snapTo(behind.x, Math.floor(seat.y) + 1.0, behind.z, 0.0F, 0.0F);
		float[] worst = new float[1];
		helper.startSequence()
				.thenIdle(20)
				.thenExecuteFor(60, () -> {
					if (boss.isSeated()) {
						worst[0] = Math.max(worst[0], Math.abs(net.minecraft.util.Mth.wrapDegrees(boss.getYHeadRot() - boss.getYRot())));
					}
				})
				.thenExecute(() -> {
					helper.assertTrue(boss.isSeated(), "still seated with a player behind his throne");
					helper.assertTrue(worst[0] <= boss.getMaxHeadYRot() + 0.5F, "head turned " + worst[0] + " degrees from his seat, more than " + boss.getMaxHeadYRot());
				})
				.thenSucceed();
	}

	/** His current route as test-relative cells from the next node on, for failure messages. */
	private static String pathOf(GameTestHelper helper, Mob mob) {
		var path = mob.getNavigation().getPath();
		if (path == null) {
			return "none";
		}
		StringBuilder out = new StringBuilder();
		for (int i = path.getNextNodeIndex(); i < path.getNodeCount(); i++) {
			out.append(helper.relativePos(path.getNodePos(i)).toShortString()).append(' ');
		}
		return out.toString();
	}

	/** One roster member kept, standing still (no AI), so the roster lives and nobody else joins the fight. */
	private static void keepOneStill(List<Mob> roster) {
		Mob keep = roster.getFirst();
		keep.setNoAi(true);
		for (Mob member : roster) {
			if (member != keep) {
				member.discard();
			}
		}
	}

	/**
	 * Hit on his throne while his roster lives, he stands within a second and punches the player; once the player is
	 * no foe (creative) he lets go within a second, walks back and sits on his throne again.
	 */
	@GameTest(structure = CampsGameTest.FIELD, skyAccess = true, maxTicks = 700)
	public void hitOnHisThroneHeStandsAndFights(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		CampPiece piece = outpost(helper, CampPiece.Portal.UNLIT);
		CampSite site = site(helper, piece);
		List<Mob> roster = roster(helper, site);
		BossPiglin boss = boss(helper, site);
		keepOneStill(roster);
		Vec3 seat = site.throne().seat();
		Vec3 front = seat.add(site.throne().facing().getStepX() * 4.5, 0.0, site.throne().facing().getStepZ() * 4.5);
		ServerPlayer player = TestPlayers.connected(helper, GameType.SURVIVAL);
		TestCleanup.whenDone(helper, () -> TestPlayers.remove(helper, player));
		player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 20 * 60, 2, false, false));
		player.snapTo(front.x, Math.floor(seat.y), front.z, 0.0F, 0.0F);
		long[] at = new long[1];
		helper.startSequence()
				.thenIdle(20)
				.thenExecute(() -> {
					helper.assertTrue(boss.isSeated() && boss.mind() == BossPiglin.Mind.SEATED, "seated while his roster lives");
					player.setHealth(player.getMaxHealth());
					boss.hurtServer(level, level.damageSources().playerAttack(player), 1.0F);
					at[0] = helper.getTick();
				})
				.thenWaitUntil(() -> helper.assertTrue(!boss.isSeated() && boss.mind() == BossPiglin.Mind.FIGHTING, "hit, he stands up: "
						+ io.github.bubba8587.shared.test.MobTrace.minds(boss)))
				.thenExecute(() -> helper.assertTrue(helper.getTick() - at[0] <= 20, "stands within a second, took " + (helper.getTick() - at[0]) + " ticks"))
				.thenWaitUntil(() -> helper.assertTrue(boss.getTarget() == player && player.getHealth() < player.getMaxHealth(),
						"he punches the player: " + io.github.bubba8587.shared.test.MobTrace.minds(boss)))
				.thenExecute(() -> {
					player.setGameMode(GameType.CREATIVE);
					at[0] = helper.getTick();
				})
				.thenWaitUntil(() -> helper.assertTrue(boss.mind() == BossPiglin.Mind.RETURNING, "with the player no foe, he heads back: "
						+ io.github.bubba8587.shared.test.MobTrace.minds(boss)))
				.thenExecute(() -> helper.assertTrue(helper.getTick() - at[0] <= 20, "lets go within a second, took " + (helper.getTick() - at[0]) + " ticks"))
				.thenWaitUntil(() -> helper.assertTrue(boss.isSeated() && boss.position().distanceTo(seat) < 0.1,
						"sits on his throne again: at " + boss.position() + " seat " + seat + " " + io.github.bubba8587.shared.test.MobTrace.minds(boss)))
				.thenSucceed();
	}

	/**
	 * Warded off (an avoid target in his brain, as a Totem of Warding's pulse leaves; Totems & Artifacts' warding tests
	 * check the pulse itself): seated, fighting or walking back, he leaves the state within a tick or two, and when the
	 * scare wears off he heads back and sits down again.
	 */
	@GameTest(structure = CampsGameTest.FIELD, skyAccess = true, maxTicks = 600)
	public void wardedOffHeLeavesEveryStateThenSitsAgain(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BossPiglin boss = BossPiglins.BOSS_PIGLIN.create(level, EntitySpawnReason.COMMAND);
		Vec3 seat = helper.absoluteVec(new Vec3(11.5, 8.0, 16.5));
		boss.snapTo(seat.x, seat.y, seat.z, 90.0F, 0.0F);
		level.addFreshEntity(boss);
		boss.seatAt(seat, 90.0F);
		TestCleanup.whenDone(helper, boss::discard);
		ServerPlayer player = TestPlayers.connected(helper, GameType.SURVIVAL);
		TestCleanup.whenDone(helper, () -> TestPlayers.remove(helper, player));
		player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 20 * 60, 4, false, false));
		Vec3 p = helper.absoluteVec(new Vec3(6.5, 8.0, 16.5));
		player.snapTo(p.x, p.y, p.z, -90.0F, 0.0F);
		long[] at = new long[1];
		Runnable ward = () -> {
			boss.getBrain().setMemoryWithExpiry(net.minecraft.world.entity.ai.memory.MemoryModuleType.AVOID_TARGET, player, 40L);
			at[0] = helper.getTick();
		};
		Runnable leftAtOnce = () -> {
			helper.assertTrue(boss.mind() == BossPiglin.Mind.WARDED && !boss.isSeated() && boss.getTarget() == null,
					"warded off, he leaves what he was doing: " + io.github.bubba8587.shared.test.MobTrace.minds(boss));
			helper.assertTrue(helper.getTick() - at[0] <= 2, "within a tick or two, took " + (helper.getTick() - at[0]));
		};
		Runnable seatedAgain = () -> helper.assertTrue(boss.isSeated() && boss.position().distanceTo(seat) < 0.1,
				"the scare over, he sits on his throne again: at " + boss.position() + " " + io.github.bubba8587.shared.test.MobTrace.minds(boss));
		helper.startSequence()
				.thenIdle(5)
				.thenExecute(() -> {
					helper.assertTrue(boss.mind() == BossPiglin.Mind.SEATED, "seated to start");
					ward.run();
				})
				.thenWaitUntil(leftAtOnce)
				.thenWaitUntil(() -> helper.assertTrue(boss.mind() == BossPiglin.Mind.RETURNING, "the scare wears off: " + io.github.bubba8587.shared.test.MobTrace.minds(boss)))
				.thenWaitUntil(seatedAgain)
				.thenExecute(() -> boss.hurtServer(level, level.damageSources().playerAttack(player), 1.0F))
				.thenWaitUntil(() -> helper.assertTrue(boss.mind() == BossPiglin.Mind.FIGHTING && !boss.settling(), "hit, he fights: " + io.github.bubba8587.shared.test.MobTrace.minds(boss)))
				.thenExecute(ward)
				.thenWaitUntil(leftAtOnce)
				.thenWaitUntil(() -> helper.assertTrue(boss.mind() == BossPiglin.Mind.RETURNING, "the scare wears off: " + io.github.bubba8587.shared.test.MobTrace.minds(boss)))
				.thenExecute(ward)
				.thenWaitUntil(leftAtOnce)
				.thenWaitUntil(seatedAgain)
				.thenSucceed();
	}

	/**
	 * A roster that is only in unloaded chunks (removed the way a chunk unload removes them, so still on the outpost's
	 * list) doesn't keep him seated: he waits out the chunk-loading grace, then stands and flees.
	 */
	@GameTest(structure = CampsGameTest.FIELD, skyAccess = true, maxTicks = 300)
	public void standsWhenHisRosterIsOnlyInUnloadedChunks(GameTestHelper helper) {
		CampPiece piece = outpost(helper, CampPiece.Portal.UNLIT);
		CampSite site = site(helper, piece);
		List<Mob> roster = roster(helper, site);
		BossPiglin boss = boss(helper, site);
		long[] at = new long[1];
		helper.startSequence()
				.thenIdle(5)
				.thenExecute(() -> {
					roster.forEach(m -> m.remove(Entity.RemovalReason.UNLOADED_TO_CHUNK));
					helper.assertTrue(site.members().size() == roster.size(), "unloaded members stay on the outpost's list");
					at[0] = helper.getTick();
				})
				.thenIdle(BossPiglinTuning.ROSTER_GONE_TICKS / 2)
				.thenExecute(() -> helper.assertTrue(boss.isSeated(), "he waits while chunks might still be loading"))
				.thenWaitUntil(() -> helper.assertTrue(boss.isFleeing(), "stands once no member is loaded: " + io.github.bubba8587.shared.test.MobTrace.minds(boss)))
				.thenExecute(() -> {
					long took = helper.getTick() - at[0];
					helper.assertTrue(took <= BossPiglinTuning.ROSTER_GONE_TICKS + 2 * BossPiglinTuning.ROSTER_CHECK, "stands within the grace, took " + took);
				})
				.thenSucceed();
	}

	/**
	 * With a lit portal: if a path from its throne fits him he walks into the portal and is gone, dropping nothing;
	 * if he is too wide for the tunnel (intended, owner) he gives up on the portal with a grunt and keeps fleeing.
	 */
	@GameTest(structure = CampsGameTest.FIELD, skyAccess = true, maxTicks = 900)
	public void headsForALitPortal(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		CampPiece piece = outpost(helper, CampPiece.Portal.LIT);
		CampSite site = site(helper, piece);
		helper.assertTrue(level.getBlockState(piece.portalInside()).is(Blocks.NETHER_PORTAL), "the portal is lit");
		roster(helper, site);
		BossPiglin boss = boss(helper, site);
		helper.runAfterDelay(2, () -> clear(helper, site));
		AABB room = AABB.of(site.box()).inflate(4.0);
		boolean[] fits = new boolean[1];
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(boss.isFleeing(), "stands once the roster is gone"))
				.thenIdle(5)
				.thenExecute(() -> {
					var path = boss.getNavigation().createPath(piece.portalInside(), 0);
					fits[0] = path != null && path.canReach();
					System.out.println("BOSS PIGLIN: a path from the throne to the portal " + (fits[0] ? "fits him" : "doesn't fit him: "
							+ (path == null ? "none" : "ends at " + path.getEndNode())));
				})
				.thenWaitUntil(() -> helper.assertTrue(fits[0] ? boss.isRemoved() : boss.gaveUpOnPortal(), fits[0]
						? "escaped: now at " + boss.blockPosition().toShortString() + ", portal " + piece.portalInside().toShortString()
						: "gives up on the portal"))
				.thenExecute(() -> {
					if (fits[0]) {
						helper.assertTrue(boss.getRemovalReason() == Entity.RemovalReason.DISCARDED, "gone, not killed: " + boss.getRemovalReason());
						helper.assertTrue(level.getEntitiesOfClass(ItemEntity.class, room).isEmpty(), "no drops left behind");
					} else {
						helper.assertTrue(boss.isAlive() && boss.isFleeing(), "gave up: still fleeing");
					}
				})
				.thenSucceed();
	}

	/** A fleeing boss that reaches a lit portal (put beside it in the room) steps in and is gone, dropping nothing. */
	@GameTest(structure = CampsGameTest.FIELD, skyAccess = true, maxTicks = 200)
	public void escapesWhenItReachesTheLitPortal(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		CampPiece piece = outpost(helper, CampPiece.Portal.LIT);
		CampSite site = site(helper, piece);
		roster(helper, site);
		BossPiglin boss = boss(helper, site);
		helper.runAfterDelay(2, () -> clear(helper, site));
		BlockPos before = piece.portalInside().relative(piece.portalStairs(), 2);
		AABB room = AABB.of(site.box()).inflate(4.0);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(boss.isFleeing(), "stands once the roster is gone"))
				.thenExecute(() -> {
					Vec3 at = Vec3.atBottomCenterOf(before).add(piece.portalAlong().getStepX() * 0.5, 0.0, piece.portalAlong().getStepZ() * 0.5);
					boss.snapTo(at.x, at.y, at.z, piece.portalStairs().getOpposite().toYRot(), 0.0F);
				})
				.thenWaitUntil(() -> helper.assertTrue(boss.isRemoved(), "escaped: now at " + boss.blockPosition().toShortString() + ", portal "
						+ piece.portalInside().toShortString()))
				.thenExecute(() -> {
					helper.assertTrue(boss.getRemovalReason() == Entity.RemovalReason.DISCARDED, "gone, not killed: " + boss.getRemovalReason());
					helper.assertTrue(level.getEntitiesOfClass(ItemEntity.class, room).isEmpty(), "no drops left behind");
				})
				.thenSucceed();
	}

	/** With an unlit portal it keeps fleeing round the outpost and never leaves. */
	@GameTest(structure = CampsGameTest.FIELD, skyAccess = true, maxTicks = 300)
	public void staysWhenThePortalIsUnlit(GameTestHelper helper) {
		CampPiece piece = outpost(helper, CampPiece.Portal.UNLIT);
		CampSite site = site(helper, piece);
		roster(helper, site);
		BossPiglin boss = boss(helper, site);
		helper.startSequence()
				.thenIdle(2)
				.thenExecute(() -> clear(helper, site))
				.thenWaitUntil(() -> helper.assertTrue(boss.isFleeing(), "stands once the roster is gone (" + site.members().size() + " left)"))
				.thenIdle(200)
				.thenExecute(() -> helper.assertTrue(boss.isAlive() && !boss.isRemoved() && boss.isFleeing() && !boss.gaveUpOnPortal(),
						"still at the outpost: removed " + boss.getRemovalReason() + " fleeing " + boss.isFleeing()))
				.thenSucceed();
	}

	/**
	 * Cornered (a player within 2 blocks for a moment): the first time he throws a piglin barter at the player and
	 * does no damage; the next time he slaps about as hard as a piglin's punch, with knockback.
	 */
	@GameTest(maxTicks = 200)
	public void corneredHeBribesThenSlaps(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		TestFloors.stone(helper);
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				if (dx != 0 || dz != 0) {
					for (int y = 1; y <= 3; y++) {
						helper.setBlock(new BlockPos(3 + dx, y, 3 + dz), Blocks.GLASS);
					}
				}
			}
		}
		BossPiglin boss = BossPiglins.BOSS_PIGLIN.create(level, EntitySpawnReason.COMMAND);
		Vec3 at = helper.absoluteVec(new Vec3(3.5, 1.0, 3.5));
		boss.snapTo(at.x, at.y, at.z, 0.0F, 0.0F);
		boss.finalizeSpawn(level, level.getCurrentDifficultyAt(boss.blockPosition()), EntitySpawnReason.COMMAND, null);
		boss.setImmuneToZombification(true);
		level.addFreshEntity(boss);
		TestCleanup.whenDone(helper, boss::discard);
		AABB area = helper.getBounds().inflate(2.0);
		TestCleanup.whenDone(helper, () -> level.getEntitiesOfClass(ItemEntity.class, area).forEach(Entity::discard));
		ServerPlayer player = TestPlayers.survivalAt(helper, 3.5, 5.1);
		TestCleanup.whenDone(helper, () -> TestPlayers.remove(helper, player));
		Piglin piglin = EntityTypes.PIGLIN.create(level, EntitySpawnReason.COMMAND);
		double punch = piglin.getAttributeBaseValue(Attributes.ATTACK_DAMAGE);
		piglin.discard();
		helper.assertTrue(boss.getAttributeValue(Attributes.ATTACK_DAMAGE) == punch, "a piglin's punch: " + boss.getAttributeValue(Attributes.ATTACK_DAMAGE)
				+ " vs " + punch);
		helper.assertTrue(boss.getAttributeValue(Attributes.ATTACK_KNOCKBACK) > 0.0, "the slap knocks back");
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(boss.bribed(), "cornered: no bribe yet"))
				.thenExecute(() -> {
					List<ItemEntity> thrown = level.getEntitiesOfClass(ItemEntity.class, area);
					helper.assertTrue(!thrown.isEmpty(), "a barter thrown at the player");
					helper.assertTrue(player.getHealth() == player.getMaxHealth(), "the bribe does no damage: " + player.getHealth());
				})
				.thenWaitUntil(() -> {
					float lost = player.getMaxHealth() - player.getHealth();
					helper.assertTrue(lost > 0.0F, "not slapped yet");
					helper.assertTrue(lost >= punch * 0.5 && lost <= punch * 1.5 + 1.0, "slapped for " + lost + " (a piglin's punch " + punch + ")");
				})
				.thenSucceed();
	}

	/** Its outpost's reset brings it back seated: a new one when it's gone, the same one sat back down while it lives. */
	@GameTest(structure = CampsGameTest.FIELD, skyAccess = true, maxTicks = 100)
	public void comesBackWithTheRoster(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		CampPiece piece = outpost(helper, CampPiece.Portal.UNLIT);
		CampSite site = site(helper, piece);
		List<Mob> roster = roster(helper, site);
		BossPiglin first = boss(helper, site);
		helper.runAfterDelay(2, () -> clear(helper, site));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(first.isFleeing(), "stands once the roster is gone"))
				.thenExecute(() -> {
					CampSites.resetCheck(level, site, true);
					helper.assertTrue(!site.spawned(), "the cleared outpost resets");
					List<Mob> again = roster(helper, site);
					helper.assertTrue(!again.isEmpty(), "the roster is back");
					BossPiglin boss = boss(helper, site);
					helper.assertTrue(boss == first && boss.isSeated() && boss.position().distanceTo(site.throne().seat()) < 0.1, "the living boss sits back down");
					clear(helper, site);
				})
				.thenWaitUntil(() -> helper.assertTrue(first.isFleeing(), "stands again"))
				.thenExecute(() -> {
					first.discard();
					CampSites.resetCheck(level, site, true);
					roster(helper, site);
					BossPiglin boss = boss(helper, site);
					helper.assertTrue(boss != first && boss.isSeated(), "a new boss on the throne");
				})
				.thenSucceed();
	}

	/**
	 * The outpost remembers its boss: one that wandered 60 blocks past it is still the one sat back down on a reset (no
	 * second boss); one gone with his chunk loaded is replaced; one off in unloaded chunks leaves the throne empty.
	 */
	@GameTest(structure = CampsGameTest.FIELD, skyAccess = true, maxTicks = 200)
	public void oneBossWhenHeWanderedFar(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		CampPiece piece = outpost(helper, CampPiece.Portal.UNLIT);
		CampSite site = site(helper, piece);
		roster(helper, site);
		BossPiglin first = boss(helper, site);
		BossPiglin[] second = new BossPiglin[1];
		BlockPos far = new BlockPos(site.box().maxX() + 60, (int) first.getY(), site.centre().getZ());
		net.minecraft.world.level.ChunkPos farChunk = net.minecraft.world.level.ChunkPos.containing(far);
		if (level.setChunkForced(farChunk.x(), farChunk.z(), true)) { // only ours to unforce: it may be another test's area, which the runner forces
			TestCleanup.whenDone(helper, () -> level.setChunkForced(farChunk.x(), farChunk.z(), false));
		}
		helper.runAfterDelay(2, () -> clear(helper, site));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(first.isFleeing(), "stands once the roster is gone"))
				.thenWaitUntil(() -> helper.assertTrue(level.areEntitiesLoaded(farChunk.pack()), "the far chunk isn't loaded yet"))
				.thenExecute(() -> {
					first.snapTo(far.getX() + 0.5, far.getY(), far.getZ() + 0.5, 0.0F, 0.0F);
					helper.assertTrue(level.getEntity(first.getUUID()) == first, "the boss is loaded where he wandered: " + io.github.bubba8587.shared.test.Explain.entity(helper, first) + ", entity ticking " + level.isPositionEntityTicking(first.blockPosition()));
					TestCleanup.whenDone(helper, first::discard);
					CampSites.resetCheck(level, site, true);
					roster(helper, site);
					helper.assertTrue(bossesOf(helper, site).size() == 1, "one boss for the outpost, found " + bossesOf(helper, site).size());
					helper.assertTrue(bossesOf(helper, site).getFirst() == first && (first.isSeated() || first.mind() == BossPiglin.Mind.RETURNING),
							"the boss that wandered off sits back down, or walks back with a player near: " + io.github.bubba8587.shared.test.MobTrace.minds(first));
					first.seatAt(site.throne().seat(), site.throne().facing().toYRot());
					clear(helper, site);
				})
				.thenWaitUntil(() -> helper.assertTrue(first.isFleeing(), "stands again"))
				.thenExecute(() -> {
					first.remove(Entity.RemovalReason.UNLOADED_TO_CHUNK);
					CampSites.resetCheck(level, site, true);
					roster(helper, site);
					second[0] = boss(helper, site);
					helper.assertTrue(second[0] != first && second[0].isSeated(), "gone with his chunk loaded: a new boss on the throne; got " + (second[0] == null ? "none" : io.github.bubba8587.shared.test.Explain.entity(helper, second[0])));
					clear(helper, site);
				})
				.thenWaitUntil(() -> helper.assertTrue(second[0].isFleeing(), "the new boss stands"))
				.thenExecute(() -> {
					second[0].snapTo(second[0].getX() + 4000.0, second[0].getY(), second[0].getZ(), 0.0F, 0.0F);
				})
				.thenIdle(BossPiglinTuning.ROSTER_CHECK + 1)
				.thenExecute(() -> {
					second[0].remove(Entity.RemovalReason.UNLOADED_TO_CHUNK);
					CampSites.resetCheck(level, site, true);
					roster(helper, site);
					helper.assertTrue(BossPiglin.of(level, site).isEmpty(), "a boss made while the outpost's boss is off in unloaded chunks: " + BossPiglin.of(level, site).stream().map(b -> io.github.bubba8587.shared.test.Explain.entity(helper, b)).toList());
				})
				.thenSucceed();
	}

	// --- going home, claiming thrones, seated reactions, cushion thrones, the boss bar (owner, 2026-11-30) ------

	/** His roster dead and nobody near for the quiet minute, he walks home and sits alone; a player within 16 gets him up again. */
	@GameTest(structure = CampsGameTest.FIELD, skyAccess = true, maxTicks = 500)
	public void goesHomeAfterTheQuietMinuteAndGetsUpForAPlayer(GameTestHelper helper) {
		CampPiece piece = outpost(helper, CampPiece.Portal.UNLIT);
		CampSite site = site(helper, piece);
		roster(helper, site);
		BossPiglin boss = boss(helper, site);
		Vec3 seat = site.throne().seat();
		Vec3 away = seat.add(site.throne().facing().getStepX() * 6.0, 0.0, site.throne().facing().getStepZ() * 6.0);
		ServerPlayer[] player = new ServerPlayer[1];
		TestCleanup.whenDone(helper, () -> {
			if (player[0] != null) {
				TestPlayers.remove(helper, player[0]);
			}
		});
		long[] at = new long[1];
		helper.runAfterDelay(2, () -> clear(helper, site));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(boss.isFleeing() && !boss.settling(), "stands once the roster is gone"))
				.thenExecute(() -> {
					boss.snapTo(away.x, Math.floor(seat.y), away.z, 0.0F, 0.0F);
					boss.quietFor(BossPiglinTuning.HOME_QUIET_TICKS - 2 * BossPiglinTuning.ROSTER_CHECK);
				})
				.thenWaitUntil(() -> helper.assertTrue(boss.mind() == BossPiglin.Mind.HOMING, "the quiet minute over, he heads home: "
						+ io.github.bubba8587.shared.test.MobTrace.minds(boss)))
				.thenWaitUntil(() -> helper.assertTrue(boss.mind() == BossPiglin.Mind.ALONE && boss.isSeated() && boss.position().distanceTo(seat) < 0.1,
						"home, he sits alone on his throne: at " + boss.position() + " seat " + seat + " " + io.github.bubba8587.shared.test.MobTrace.minds(boss)))
				.thenExecute(() -> {
					player[0] = TestPlayers.survival(helper);
					player[0].addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 20 * 30, 4, false, false));
					player[0].snapTo(away.x, Math.floor(seat.y), away.z, 0.0F, 0.0F);
					at[0] = helper.getTick();
				})
				.thenWaitUntil(() -> helper.assertTrue(boss.isFleeing() && !boss.isSeated(), "a player within 16 gets him up: " + io.github.bubba8587.shared.test.MobTrace.minds(boss)))
				.thenExecute(() -> helper.assertTrue(helper.getTick() - at[0] <= 2, "at once, took " + (helper.getTick() - at[0]) + " ticks"))
				.thenSucceed();
	}

	/** On a roster reset with a survival player within 32 he walks back to the throne instead of being snapped onto it. */
	@GameTest(structure = CampsGameTest.FIELD, skyAccess = true, maxTicks = 500)
	public void walksBackOnAResetWithAPlayerNear(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		CampPiece piece = outpost(helper, CampPiece.Portal.UNLIT);
		CampSite site = site(helper, piece);
		roster(helper, site);
		BossPiglin boss = boss(helper, site);
		Vec3 seat = site.throne().seat();
		Vec3 away = seat.add(site.throne().facing().getStepX() * 6.0, 0.0, site.throne().facing().getStepZ() * 6.0);
		ServerPlayer player = TestPlayers.connected(helper, GameType.SURVIVAL);
		TestCleanup.whenDone(helper, () -> TestPlayers.remove(helper, player));
		player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 20 * 30, 4, false, false));
		Vec3 p = seat.add(site.throne().facing().getStepX() * 24.0, 0.0, site.throne().facing().getStepZ() * 24.0);
		player.snapTo(p.x, Math.floor(seat.y) + 6.0, p.z, 0.0F, 0.0F);
		player.setNoGravity(true);
		helper.runAfterDelay(2, () -> clear(helper, site));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(boss.isFleeing() && !boss.settling(), "stands once the roster is gone"))
				.thenExecute(() -> {
					boss.snapTo(away.x, Math.floor(seat.y), away.z, 0.0F, 0.0F);
					helper.assertTrue(boss.distanceTo(player) > BossPiglinTuning.FLEE_DISTANCE && boss.distanceTo(player) < BossPiglinTuning.RESET_WALK_RANGE,
							"the player is within 32 but not 16: " + boss.distanceTo(player));
					CampSites.resetCheck(level, site, true);
					roster(helper, site);
					helper.assertTrue(boss(helper, site) == boss, "the same boss");
					helper.assertTrue(boss.mind() == BossPiglin.Mind.RETURNING && !boss.isSeated(), "with a player near he walks back, not snapped: "
							+ io.github.bubba8587.shared.test.MobTrace.minds(boss));
				})
				.thenWaitUntil(() -> helper.assertTrue(boss.isSeated() && boss.mind() == BossPiglin.Mind.SEATED && boss.position().distanceTo(seat) < 0.1,
						"walks back and sits: at " + boss.position() + " " + io.github.bubba8587.shared.test.MobTrace.minds(boss)))
				.thenSucceed();
	}

	/**
	 * An egg or command boss with no outpost, put near a free outpost throne (its roster spawned and its own boss gone for good,
	 * so the camp tick can't bring a boss of its own), adopts the outpost and sits on it; the roster's seating finds him.
	 */
	@GameTest(structure = CampsGameTest.FIELD, skyAccess = true, maxTicks = 400)
	public void eggBossClaimsAFreeThrone(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		CampPiece piece = outpost(helper, CampPiece.Portal.UNLIT);
		CampSite site = site(helper, piece);
		roster(helper, site);
		boss(helper, site).discard();
		Vec3 seat = site.throne().seat();
		Vec3 near = seat.add(site.throne().facing().getStepX() * 7.0, 0.0, site.throne().facing().getStepZ() * 7.0);
		BossPiglin egg = eggBoss(helper, near.x, Math.floor(seat.y), near.z);
		helper.assertTrue(egg.siteId() == null && CampSites.boss(level, site).free(), "an egg boss and a free throne");
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(Long.valueOf(site.id()).equals(egg.siteId()) && site.boss() != null && site.boss().id().equals(egg.getUUID()),
						"claims the outpost: " + io.github.bubba8587.shared.test.MobTrace.minds(egg)))
				.thenWaitUntil(() -> helper.assertTrue(egg.isSeated() && egg.position().distanceTo(seat) < 0.1,
						"walks over and sits: at " + egg.position() + " seat " + seat + " " + io.github.bubba8587.shared.test.MobTrace.minds(egg)))
				.thenExecute(() -> {
					helper.assertTrue(BossPiglins.seat(level, site) == egg, "the roster's seating finds him");
					helper.assertTrue(bossesOf(helper, site).size() == 1 && boss(helper, site) == egg, "the roster brings no second boss");
				})
				.thenSucceed();
	}

	/** An egg boss doesn't claim a throne whose outpost has a living boss. */
	@GameTest(structure = CampsGameTest.FIELD, skyAccess = true, maxTicks = 200)
	public void eggBossLeavesAThroneWithALivingBoss(GameTestHelper helper) {
		CampPiece piece = outpost(helper, CampPiece.Portal.UNLIT);
		CampSite site = site(helper, piece);
		roster(helper, site);
		BossPiglin owner = boss(helper, site);
		Vec3 seat = site.throne().seat();
		Vec3 near = seat.add(site.throne().facing().getStepX() * 7.0, 0.0, site.throne().facing().getStepZ() * 7.0);
		BossPiglin egg = eggBoss(helper, near.x, Math.floor(seat.y), near.z);
		helper.startSequence()
				.thenIdle(4 * BossPiglinTuning.CLAIM_CHECK)
				.thenExecute(() -> {
					helper.assertTrue(egg.siteId() == null && egg.seat() == null, "the egg boss claims nothing: " + io.github.bubba8587.shared.test.MobTrace.minds(egg));
					helper.assertTrue(owner.isAlive() && site.boss().id().equals(owner.getUUID()), "the outpost keeps its boss");
				})
				.thenSucceed();
	}

	/** An egg-spawned boss standing at {@code (x, y, z)} (absolute), immune to zombifying, cleared when the test is done. */
	private static BossPiglin eggBoss(GameTestHelper helper, double x, double y, double z) {
		ServerLevel level = helper.getLevel();
		BossPiglin boss = BossPiglins.BOSS_PIGLIN.create(level, EntitySpawnReason.SPAWN_ITEM_USE);
		boss.snapTo(x, y, z, 0.0F, 0.0F);
		boss.finalizeSpawn(level, level.getCurrentDifficultyAt(boss.blockPosition()), EntitySpawnReason.SPAWN_ITEM_USE, null);
		boss.setImmuneToZombification(true);
		level.addFreshEntity(boss);
		TestCleanup.whenDone(helper, boss::discard);
		return boss;
	}

	/** One roster member left with no AI, the rest gone, so the roster lives and nobody fights. */
	private static Mob stillGuard(List<Mob> roster) {
		keepOneStill(roster);
		return roster.getFirst();
	}

	/** While a guard has a player as its target he urges it on (the urging pose); when none does, he stops. */
	@GameTest(structure = CampsGameTest.FIELD, skyAccess = true, maxTicks = 200)
	public void urgesHisGuardsOnWhileOneTargetsAPlayer(GameTestHelper helper) {
		CampPiece piece = outpost(helper, CampPiece.Portal.UNLIT);
		CampSite site = site(helper, piece);
		Mob guard = stillGuard(roster(helper, site));
		BossPiglin boss = boss(helper, site);
		ServerPlayer player = TestPlayers.connected(helper, GameType.SURVIVAL);
		TestCleanup.whenDone(helper, () -> TestPlayers.remove(helper, player));
		player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 20 * 30, 4, false, false));
		Vec3 p = site.throne().seat().add(site.throne().facing().getStepX() * 8.0, 0.0, site.throne().facing().getStepZ() * 8.0);
		player.snapTo(p.x, Math.floor(p.y), p.z, 0.0F, 0.0F);
		long[] at = new long[1];
		helper.startSequence()
				.thenIdle(5)
				.thenExecute(() -> {
					helper.assertTrue(boss.isSeated() && boss.seatPose() == BossPiglin.POSE_NONE, "seated, no pose");
					aimGuard(guard, player);
					at[0] = helper.getTick();
				})
				.thenWaitUntil(() -> helper.assertTrue(boss.seatPose() == BossPiglin.POSE_URGING, "a guard targets the player: he urges it on"))
				.thenExecute(() -> {
					helper.assertTrue(helper.getTick() - at[0] <= BossPiglinTuning.ROSTER_CHECK + 1, "on the roster check, took " + (helper.getTick() - at[0]));
					helper.assertTrue(boss.isSeated(), "still seated");
					aimGuard(guard, null);
				})
				.thenWaitUntil(() -> helper.assertTrue(boss.seatPose() == BossPiglin.POSE_NONE, "no guard targets a player: he stops"))
				.thenSucceed();
	}

	private static void aimGuard(Mob guard, @org.jspecify.annotations.Nullable ServerPlayer player) {
		guard.setTarget(player);
		if (guard instanceof net.minecraft.world.entity.monster.piglin.AbstractPiglin piglin) {
			if (player == null) {
				piglin.getBrain().eraseMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.ATTACK_TARGET);
			} else {
				piglin.getBrain().setMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.ATTACK_TARGET, player);
			}
		}
	}

	/** A guard hitting a player sets him cheering in his seat for CHEER_TICKS, then he stops. */
	@GameTest(structure = CampsGameTest.FIELD, skyAccess = true, maxTicks = 200)
	public void cheersWhenAGuardHitsAPlayer(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		CampPiece piece = outpost(helper, CampPiece.Portal.UNLIT);
		CampSite site = site(helper, piece);
		Mob guard = stillGuard(roster(helper, site));
		BossPiglin boss = boss(helper, site);
		ServerPlayer player = TestPlayers.connected(helper, GameType.SURVIVAL);
		TestCleanup.whenDone(helper, () -> TestPlayers.remove(helper, player));
		player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 20 * 30, 1, false, false));
		player.snapTo(guard.getX() + 1.0, guard.getY(), guard.getZ(), 0.0F, 0.0F);
		long[] at = new long[1];
		helper.startSequence()
				.thenIdle(65) // a newly joined player's spawn protection (vanilla 60 ticks)
				.thenExecute(() -> {
					helper.assertTrue(boss.isSeated() && boss.seatPose() == BossPiglin.POSE_NONE, "seated, no pose");
					helper.assertTrue(guard.doHurtTarget(level, player), "the guard's hit lands");
					at[0] = helper.getTick();
				})
				.thenWaitUntil(() -> helper.assertTrue(boss.seatPose() == BossPiglin.POSE_CHEERING, "a guard hit the player: he cheers"))
				.thenExecute(() -> helper.assertTrue(helper.getTick() - at[0] <= BossPiglinTuning.ROSTER_CHECK + 1, "on the roster check, took " + (helper.getTick() - at[0])))
				.thenWaitUntil(() -> helper.assertTrue(boss.seatPose() == BossPiglin.POSE_NONE && helper.getTick() - at[0] >= BossPiglinTuning.CHEER_TICKS,
						"the cheer ends after " + BossPiglinTuning.CHEER_TICKS + " ticks"))
				.thenSucceed();
	}

	/** A 2 x 2 square of cushions on the field's grass at (x, z)..(x+1, z+1); cleared when the test is done. */
	private static List<net.minecraft.world.entity.decoration.Cushion> cushions(GameTestHelper helper, int x, int z) {
		ServerLevel level = helper.getLevel();
		List<net.minecraft.world.entity.decoration.Cushion> out = new ArrayList<>();
		for (int dx = 0; dx < 2; dx++) {
			for (int dz = 0; dz < 2; dz++) {
				var cushion = EntityTypes.CUSHION.create(level, EntitySpawnReason.COMMAND);
				Vec3 at = helper.absoluteVec(new Vec3(x + dx + 0.5, 8.0, z + dz + 0.5));
				cushion.setPos(at.x, at.y, at.z);
				level.addFreshEntity(cushion);
				out.add(cushion);
			}
		}
		TestCleanup.whenDone(helper, () -> out.forEach(Entity::discard));
		return out;
	}

	/**
	 * An egg boss claims a 2 x 2 cushion square and sits on it facing away from the blocks behind it; a player right
	 * next to him doesn't get him up; one cushion broken, he stands.
	 */
	@GameTest(structure = CampsGameTest.FIELD, skyAccess = true, maxTicks = 400)
	public void claimsACushionThroneFacingAwayFromItsBackrest(GameTestHelper helper) {
		List<net.minecraft.world.entity.decoration.Cushion> square = cushions(helper, 10, 20);
		for (int x = 10; x <= 11; x++) {
			for (int y = 8; y <= 9; y++) {
				helper.setBlock(new BlockPos(x, y, 22), Blocks.POLISHED_BLACKSTONE_BRICKS);
			}
		}
		TestCleanup.whenDone(helper, () -> CampsGameTest.resetField(helper));
		Vec3 from = helper.absoluteVec(new Vec3(15.5, 8.0, 12.5));
		BossPiglin egg = eggBoss(helper, from.x, from.y, from.z);
		Vec3 seat = helper.absoluteVec(new Vec3(11.0, 8.25, 21.0 - (1.0 - io.github.bubba8587.bubbas_reworked_mobs.bosspiglin.ThroneDesign.SEAT_DEPTH)));
		ServerPlayer[] player = new ServerPlayer[1];
		TestCleanup.whenDone(helper, () -> {
			if (player[0] != null) {
				TestPlayers.remove(helper, player[0]);
			}
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(egg.cushions() != null, "claims the cushion square: " + io.github.bubba8587.shared.test.MobTrace.minds(egg)))
				.thenWaitUntil(() -> helper.assertTrue(egg.isSeated() && egg.mind() == BossPiglin.Mind.SEATED && egg.position().distanceTo(seat) < 0.1,
						"sits on it: at " + helper.relativeVec(egg.position()) + " seat " + helper.relativeVec(seat) + " " + io.github.bubba8587.shared.test.MobTrace.minds(egg)))
				.thenExecute(() -> {
					float facing = net.minecraft.core.Direction.NORTH.toYRot();
					helper.assertTrue(Math.abs(net.minecraft.util.Mth.wrapDegrees(egg.getYRot() - facing)) < 1.0F, "faces away from the backrest (north): yaw " + egg.getYRot());
					player[0] = TestPlayers.survival(helper);
					player[0].addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 20 * 30, 4, false, false));
					Vec3 p = helper.absoluteVec(new Vec3(11.0, 8.0, 18.0));
					player[0].snapTo(p.x, p.y, p.z, 0.0F, 0.0F);
				})
				.thenIdle(60)
				.thenExecute(() -> {
					helper.assertTrue(egg.isSeated() && egg.mind() == BossPiglin.Mind.SEATED, "a player next to him on his cushions doesn't get him up: "
							+ io.github.bubba8587.shared.test.MobTrace.minds(egg));
					square.getFirst().discard();
				})
				.thenWaitUntil(() -> helper.assertTrue(!egg.isSeated() && egg.isFleeing() && egg.cushions() == null, "a cushion gone, he stands: "
						+ io.github.bubba8587.shared.test.MobTrace.minds(egg)))
				.thenSucceed();
	}

	/** A boss whose outpost owns him (his throne standing) never takes a cushion throne. */
	@GameTest(structure = CampsGameTest.FIELD, skyAccess = true, maxTicks = 300)
	public void outpostBossIgnoresACushionThrone(GameTestHelper helper) {
		CampPiece piece = outpost(helper, CampPiece.Portal.UNLIT);
		CampSite site = site(helper, piece);
		roster(helper, site);
		BossPiglin boss = boss(helper, site);
		BlockPos front = BlockPos.containing(helper.relativeVec(site.throne().seat().add(site.throne().facing().getStepX() * 5.0, 0.0,
				site.throne().facing().getStepZ() * 5.0)));
		helper.runAfterDelay(2, () -> clear(helper, site));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(boss.isFleeing() && !boss.settling(), "stands once the roster is gone"))
				.thenExecute(() -> cushions(helper, front.getX(), front.getZ()))
				.thenIdle(4 * BossPiglinTuning.CLAIM_CHECK)
				.thenExecute(() -> helper.assertTrue(boss.cushions() == null && boss.seat().distanceTo(site.throne().seat()) < 0.1,
						"keeps his outpost throne: " + io.github.bubba8587.shared.test.MobTrace.minds(boss)))
				.thenSucceed();
	}

	/** A player who comes into view of a boss (vanilla's entity tracker calls startSeenByPlayer) is in his boss bar (yellow, progress), and its progress follows his health after a hit. */
	@GameTest(maxTicks = 100)
	public void bossBarFollowsHisHealth(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		TestFloors.stone(helper);
		BossPiglin boss = standingBoss(helper, 3.5, 3.5);
		boss.setImmuneToZombification(true);
		TestCleanup.whenDone(helper, boss::discard);
		ServerPlayer player = TestPlayers.survivalAt(helper, 3.5, 7.5);
		TestCleanup.whenDone(helper, () -> TestPlayers.remove(helper, player));
		helper.assertTrue(boss.bossEvent().getColor() == net.minecraft.world.BossEvent.BossBarColor.YELLOW
				&& boss.bossEvent().getOverlay() == net.minecraft.world.BossEvent.BossBarOverlay.PROGRESS, "a yellow progress bar");
		helper.startSequence()
				.thenExecute(() -> {
					boss.startSeenByPlayer(player);
					helper.assertTrue(boss.bossEvent().getPlayers().contains(player), "the player who sees him sees his bar");
				})
				.thenExecute(() -> boss.hurtServer(level, level.damageSources().playerAttack(player), 10.0F))
				.thenWaitUntil(() -> helper.assertTrue(boss.getHealth() < boss.getMaxHealth()
						&& Math.abs(boss.bossEvent().getProgress() - boss.getHealth() / boss.getMaxHealth()) < 0.001F,
						"the bar follows his health: " + boss.bossEvent().getProgress() + " for " + boss.getHealth() + " / " + boss.getMaxHealth()))
				.thenSucceed();
	}

	/** Every loaded boss tied to the outpost, wherever he is. */
	private static List<BossPiglin> bossesOf(GameTestHelper helper, CampSite site) {
		List<BossPiglin> out = new ArrayList<>();
		for (BossPiglin boss : helper.getLevel().getEntities(BossPiglins.BOSS_PIGLIN, b -> b.isAlive() && Long.valueOf(site.id()).equals(b.siteId()))) {
			out.add(boss);
		}
		return out;
	}

	/** Gold every time; each armour piece it drops keeps its trim; every piece, a gold block and the snout template turn up. */
	@GameTest(maxTicks = 5)
	public void dropsRollAsSpecified(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BossPiglin boss = BossPiglins.BOSS_PIGLIN.create(level, EntitySpawnReason.COMMAND);
		boss.snapTo(helper.absoluteVec(new Vec3(2.5, 1.0, 2.5)));
		ResourceKey<LootTable> table = ResourceKey.create(Registries.LOOT_TABLE, BubbasReworkedMobs.id("entities/boss_piglin"));
		helper.assertTrue(boss.getType().getDefaultLootTable().orElse(null) == table, "its loot table is entities/boss_piglin");
		int rolls = 100;
		int[] pieces = new int[BossPiglin.Gear.values().length];
		int blocks = 0;
		int templates = 0;
		for (int i = 0; i < rolls; i++) {
			List<ItemStack> drops = new ArrayList<>();
			boss.dropFromLootTable(level, level.damageSources().generic(), false, table, drops::add);
			helper.assertTrue(drops.stream().anyMatch(s -> s.is(Items.GOLD_INGOT)) && drops.stream().anyMatch(s -> s.is(Items.GOLD_NUGGET)),
					"gold every time: " + drops);
			for (BossPiglin.Gear gear : BossPiglin.Gear.values()) {
				for (ItemStack stack : drops) {
					if (stack.is(gear.item)) {
						var trim = stack.get(DataComponents.TRIM);
						helper.assertTrue(trim != null && trim.pattern().is(gear.pattern) && trim.material().is(gear.material), gear + " keeps its trim: " + trim);
						pieces[gear.ordinal()]++;
					}
				}
			}
			blocks += drops.stream().filter(s -> s.is(Items.GOLD_BLOCK)).count();
			templates += drops.stream().filter(s -> s.is(Items.SNOUT_ARMOR_TRIM_SMITHING_TEMPLATE)).count();
		}
		for (BossPiglin.Gear gear : BossPiglin.Gear.values()) {
			int n = pieces[gear.ordinal()];
			helper.assertTrue(n > 0, "no " + gear + " in " + rolls);
		}
		helper.assertTrue(blocks > 0, "no gold block in " + rolls);
		helper.assertTrue(templates > 0, "no snout template in " + rolls);
		helper.succeed();
	}

	// --- zombified ---------------------------------------------------------------------------------------

	/** A boss on a stone floor at (x, 1, z), finalised as an egg or command one is. */
	private static BossPiglin standingBoss(GameTestHelper helper, double x, double z) {
		ServerLevel level = helper.getLevel();
		BossPiglin boss = BossPiglins.BOSS_PIGLIN.create(level, EntitySpawnReason.COMMAND);
		Vec3 at = helper.absoluteVec(new Vec3(x, 1.0, z));
		boss.snapTo(at.x, at.y, at.z, 0.0F, 0.0F);
		boss.finalizeSpawn(level, level.getCurrentDifficultyAt(boss.blockPosition()), EntitySpawnReason.COMMAND, null);
		level.addFreshEntity(boss);
		return boss;
	}

	private static List<ZombifiedBossPiglin> zombifiedBosses(GameTestHelper helper) {
		return helper.getLevel().getEntitiesOfClass(ZombifiedBossPiglin.class, helper.getBounds().inflate(4.0), Entity::isAlive);
	}

	/** Worn: the boss's trimmed gold, empty hands. */
	private static void assertBossGear(GameTestHelper helper, Mob mob) {
		for (BossPiglin.Gear gear : BossPiglin.Gear.values()) {
			ItemStack worn = mob.getItemBySlot(gear.slot);
			var trim = worn.get(DataComponents.TRIM);
			helper.assertTrue(worn.is(gear.item) && trim != null && trim.pattern().is(gear.pattern) && trim.material().is(gear.material), gear + ": " + worn);
			helper.assertTrue(mob.getDropChances().byEquipment(gear.slot) == 0.0F, gear + " never drops as equipment");
		}
		helper.assertTrue(mob.getMainHandItem().isEmpty(), "empty hands: " + mob.getMainHandItem());
	}

	/** Vanilla zombified piglin goals: its melee attack, hurt-by targeting and the anger-gated player target. */
	private static void assertZombifiedPiglinGoals(GameTestHelper helper, Mob mob) {
		helper.assertTrue(((io.github.bubba8587.shared.test.mixin.MobAccessor) mob).sharedTest$goals().getAvailableGoals().stream().anyMatch(g -> g.getGoal() instanceof ZombieAttackGoal), "vanilla's zombie attack goal");
		helper.assertTrue(((io.github.bubba8587.shared.test.mixin.MobAccessor) mob).sharedTest$targets().getAvailableGoals().stream().anyMatch(g -> g.getGoal() instanceof HurtByTargetGoal), "a hurt-by target goal");
		helper.assertTrue(((io.github.bubba8587.shared.test.mixin.MobAccessor) mob).sharedTest$targets().getAvailableGoals().stream().anyMatch(g -> g.getGoal() instanceof NearestAttackableTargetGoal<?>),
				"vanilla's anger-gated player target goal");
	}

	/**
	 * Outside the Nether a boss that isn't immune zombifies into the zombified Boss Piglin: a vanilla ZombifiedPiglin
	 * subclass at the boss's size, with vanilla's goals, his gear, health ratio, name and persistence, and nausea.
	 */
	@GameTest(maxTicks = 100)
	public void zombifiesIntoTheZombifiedBoss(GameTestHelper helper) {
		TestFloors.stone(helper);
		BossPiglin boss = standingBoss(helper, 3.5, 3.5);
		TestCleanup.whenDone(helper, () -> zombifiedBosses(helper).forEach(Entity::discard));
		TestCleanup.whenDone(helper, boss::discard);
		helper.assertTrue(boss.isConverting(), "an egg or command boss in the Overworld zombifies");
		boss.setHealth(boss.getMaxHealth() * 0.5F);
		boss.setCustomName(net.minecraft.network.chat.Component.literal("Gordo"));
		boss.setTimeInOverworld(net.minecraft.world.entity.monster.piglin.AbstractPiglin.CONVERSION_TIME);
		ServerPlayer player = TestPlayers.survivalAt(helper, 3.5, 7.5);
		TestCleanup.whenDone(helper, () -> TestPlayers.remove(helper, player));
		player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 20 * 30, 4, false, false));
		ZombifiedBossPiglin[] made = new ZombifiedBossPiglin[1];
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(boss.isRemoved() && zombifiedBosses(helper).size() == 1, "converted"))
				.thenExecute(() -> {
					ZombifiedBossPiglin z = zombifiedBosses(helper).getFirst();
					made[0] = z;
					helper.assertTrue(z instanceof ZombifiedPiglin && z.getType() == BossPiglins.ZOMBIFIED_BOSS_PIGLIN, "a ZombifiedPiglin subclass of its own type");
					helper.assertTrue(z.getBbWidth() == boss.getBbWidth() && z.getBbHeight() == boss.getBbHeight() && !z.isBaby(),
							"the boss's size: " + z.getBbWidth() + " x " + z.getBbHeight());
					helper.assertTrue(z.getMaxHealth() == boss.getMaxHealth() && Math.abs(z.getHealth() / z.getMaxHealth() - 0.5F) < 0.01F,
							"health ratio kept: " + z.getHealth() + " / " + z.getMaxHealth());
					helper.assertTrue(z.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE)
							== io.github.bubba8587.bubbas_reworked_mobs.bosspiglin.BossPiglinTuning.ZOMBIFIED_ATTACK_DAMAGE, "hits as hard as tuned");
					helper.assertTrue(z.getCustomName() != null && z.getCustomName().getString().equals("Gordo"), "name kept");
					helper.assertTrue(z.isPersistenceRequired() || !z.removeWhenFarAway(1.0E6), "stays put");
					helper.assertTrue(z.hasEffect(MobEffects.NAUSEA), "vanilla's conversion nausea");
					helper.assertTrue(!z.isNoGravity() && z.fireImmune(), "falls, and fire doesn't hurt it (as a zombified piglin)");
					assertBossGear(helper, z);
					assertZombifiedPiglinGoals(helper, z);
					helper.assertTrue(z.bossEvent().getColor() == net.minecraft.world.BossEvent.BossBarColor.GREEN, "a green boss bar");
					z.startSeenByPlayer(player);
				})
				.thenWaitUntil(() -> {
					ZombifiedBossPiglin z = made[0];
					helper.assertTrue(z.bossEvent().getPlayers().contains(player) && Math.abs(z.bossEvent().getProgress() - 0.5F) < 0.01F
							&& z.bossEvent().getName().getString().equals("Gordo"), "the zombified boss's bar works: progress " + z.bossEvent().getProgress()
							+ " name " + z.bossEvent().getName().getString() + " seen " + z.bossEvent().getPlayers().contains(player));
				})
				.thenSucceed();
	}

	/** Neutral like a vanilla zombified piglin: leaves a survival player alone until hit, then fights and rouses zombified piglins round it. */
	@GameTest(maxTicks = 160)
	public void zombifiedBossIsNeutralUntilHit(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		TestFloors.stone(helper);
		ZombifiedBossPiglin boss = BossPiglins.ZOMBIFIED_BOSS_PIGLIN.spawn(level, helper.absolutePos(new BlockPos(2, 1, 2)), EntitySpawnReason.COMMAND);
		ZombifiedPiglin other = EntityTypes.ZOMBIFIED_PIGLIN.spawn(level, helper.absolutePos(new BlockPos(6, 1, 2)), EntitySpawnReason.COMMAND);
		TestCleanup.whenDone(helper, () -> {
			boss.discard();
			other.discard();
		});
		ServerPlayer player = TestPlayers.survivalAt(helper, 4.5, 5.5);
		TestCleanup.whenDone(helper, () -> TestPlayers.remove(helper, player));
		player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 20 * 30, 4, false, false));
		helper.startSequence()
				.thenIdle(60)
				.thenExecute(() -> {
					helper.assertTrue(boss.getTarget() == null && other.getTarget() == null && player.getHealth() == player.getMaxHealth(),
							"left alone while not hit: target " + boss.getTarget());
					boss.hurtServer(level, level.damageSources().playerAttack(player), 1.0F);
				})
				.thenWaitUntil(() -> helper.assertTrue(boss.getTarget() == player, "fights back: target " + boss.getTarget()))
				.thenWaitUntil(() -> helper.assertTrue(other.getTarget() == player, "a nearby zombified piglin joins in: " + other.getTarget()))
				.thenSucceed();
	}

	/** The spawn egg makes a full-size zombified boss in his trimmed gold with empty hands, never a baby or a vanilla zombified piglin. */
	@GameTest(maxTicks = 5)
	public void zombifiedBossSpawnEgg(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		TestFloors.stone(helper);
		ItemStack egg = new ItemStack(io.github.bubba8587.bubbas_reworked_mobs.registry.ModItems.ZOMBIFIED_BOSS_PIGLIN_SPAWN_EGG);
		helper.assertTrue(net.minecraft.world.item.SpawnEggItem.spawnsEntity(egg, BossPiglins.ZOMBIFIED_BOSS_PIGLIN), "the egg's type");
		ServerPlayer player = TestPlayers.connected(helper, net.minecraft.world.level.GameType.CREATIVE);
		TestCleanup.whenDone(helper, () -> TestPlayers.remove(helper, player));
		TestCleanup.whenDone(helper, () -> zombifiedBosses(helper).forEach(Entity::discard));
		int made = 0;
		for (int i = 0; i < 4; i++) {
			BlockPos floor = helper.absolutePos(new BlockPos(1 + 2 * i, 0, 3));
			player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, egg.copy());
			player.getMainHandItem().useOn(new net.minecraft.world.item.context.UseOnContext(player, net.minecraft.world.InteractionHand.MAIN_HAND,
					new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(floor).add(0.0, 0.5, 0.0), net.minecraft.core.Direction.UP, floor, false)));
			made++;
		}
		List<ZombifiedBossPiglin> spawned = zombifiedBosses(helper);
		helper.assertTrue(spawned.size() == made, made + " eggs used, " + spawned.size() + " zombified bosses");
		for (ZombifiedBossPiglin z : spawned) {
			helper.assertTrue(!z.isBaby() && z.getBbWidth() == 1.8F && z.getMaxHealth() == io.github.bubba8587.bubbas_reworked_mobs.bosspiglin.BossPiglinTuning.HEALTH, "full size and health: baby " + z.isBaby()
					+ " width " + z.getBbWidth() + " health " + z.getMaxHealth());
			assertBossGear(helper, z);
		}
		helper.succeed();
	}

	/** Its drops: the Boss Piglin's own table (trimmed gold, gold, template), plus a zombified piglin's rotten flesh. */
	@GameTest(maxTicks = 5)
	public void zombifiedBossDropsTheBossLoot(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ZombifiedBossPiglin z = BossPiglins.ZOMBIFIED_BOSS_PIGLIN.create(level, EntitySpawnReason.COMMAND);
		z.snapTo(helper.absoluteVec(new Vec3(2.5, 1.0, 2.5)));
		ResourceKey<LootTable> table = ResourceKey.create(Registries.LOOT_TABLE, BubbasReworkedMobs.id("entities/zombified_boss_piglin"));
		helper.assertTrue(z.getType().getDefaultLootTable().orElse(null) == table, "its loot table is entities/zombified_boss_piglin");
		int rolls = 100;
		int[] pieces = new int[BossPiglin.Gear.values().length];
		int flesh = 0;
		int templates = 0;
		for (int i = 0; i < rolls; i++) {
			List<ItemStack> drops = new ArrayList<>();
			z.dropFromLootTable(level, level.damageSources().generic(), false, table, drops::add);
			helper.assertTrue(drops.stream().anyMatch(s -> s.is(Items.GOLD_INGOT)) && drops.stream().anyMatch(s -> s.is(Items.GOLD_NUGGET)),
					"the boss's gold every time: " + drops);
			for (BossPiglin.Gear gear : BossPiglin.Gear.values()) {
				pieces[gear.ordinal()] += (int) drops.stream().filter(s -> s.is(gear.item) && s.get(DataComponents.TRIM) != null).count();
			}
			flesh += drops.stream().filter(s -> s.is(Items.ROTTEN_FLESH)).mapToInt(ItemStack::getCount).sum();
			templates += drops.stream().filter(s -> s.is(Items.SNOUT_ARMOR_TRIM_SMITHING_TEMPLATE)).count();
		}
		for (BossPiglin.Gear gear : BossPiglin.Gear.values()) {
			int n = pieces[gear.ordinal()];
			helper.assertTrue(n > 0, "no trimmed " + gear + " in " + rolls);
		}
		helper.assertTrue(flesh > 0, "no rotten flesh in " + rolls);
		helper.assertTrue(templates > 0, "no snout template in " + rolls);
		z.discard();
		helper.succeed();
	}

	/** It wears the trimmed gold armour the loot table drops, and none of it drops as equipment. */
	@GameTest(maxTicks = 5)
	public void wearsTrimmedGold(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BossPiglin boss = BossPiglins.BOSS_PIGLIN.create(level, EntitySpawnReason.COMMAND);
		boss.finalizeSpawn(level, level.getCurrentDifficultyAt(BlockPos.ZERO), EntitySpawnReason.COMMAND, null);
		for (BossPiglin.Gear gear : BossPiglin.Gear.values()) {
			ItemStack worn = boss.getItemBySlot(gear.slot);
			var trim = worn.get(DataComponents.TRIM);
			helper.assertTrue(worn.is(gear.item) && trim != null && trim.pattern().is(gear.pattern) && trim.material().is(gear.material), gear + ": " + worn);
		}
		helper.assertTrue(boss.getMainHandItem().isEmpty(), "empty hands: it slaps");
		boss.discard();
		helper.succeed();
	}

	/** A boss alive when his outpost turns haunted stays flesh and blood; one seated after a boss was slain comes back ghostly. */
	@GameTest(structure = CampsGameTest.FIELD, skyAccess = true, maxTicks = 20)
	public void hauntedOutpostBossIsGhostlyOnlyAfterHeWasSlain(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		CampPiece piece = outpost(helper, CampPiece.Portal.UNLIT);
		CampSite site = site(helper, piece);
		roster(helper, site);
		BossPiglin first = boss(helper, site);
		CampSites.haunt(level, site);
		helper.assertTrue(!io.github.bubba8587.bubbas_reworked_mobs.camp.CampHaunting.isHaunted(first), "the living boss stays flesh and blood");
		first.discard();
		helper.runAfterDelay(1, () -> {
			helper.assertTrue(site.bossSlain(), "the outpost remembers its boss was slain");
			BossPiglin second = BossPiglins.seat(level, site);
			helper.assertTrue(second != null && second != first, "a new boss is seated");
			helper.assertTrue(io.github.bubba8587.bubbas_reworked_mobs.camp.CampHaunting.isHaunted(second), "the new boss comes back ghostly");
			helper.succeed();
		});
	}
}