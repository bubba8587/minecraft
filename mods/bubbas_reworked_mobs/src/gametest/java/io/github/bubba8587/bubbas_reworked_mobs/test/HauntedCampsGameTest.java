// dte:C1,C6,B22
package io.github.bubba8587.bubbas_reworked_mobs.test;

import java.util.ArrayList;
import java.util.List;

import io.github.bubba8587.bubbas_reworked_mobs.api.Ghostly;
import io.github.bubba8587.bubbas_reworked_mobs.camp.CampBanners;
import io.github.bubba8587.bubbas_reworked_mobs.camp.CampHaunting;
import io.github.bubba8587.bubbas_reworked_mobs.camp.CampKind;
import io.github.bubba8587.bubbas_reworked_mobs.camp.CampPiece;
import io.github.bubba8587.bubbas_reworked_mobs.camp.CampRoster;
import io.github.bubba8587.bubbas_reworked_mobs.camp.CampSite;
import io.github.bubba8587.bubbas_reworked_mobs.camp.CampSites;
import io.github.bubba8587.bubbas_reworked_mobs.camp.CampTuning;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.entity.BannerBlockEntity;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

/** Haunted camps (specs/monster-camps/haunted.md, Tests). Milestone. */
public class HauntedCampsGameTest {
	private static final BlockPos CENTRE = new BlockPos(16, 8, 16);

	private static CampPiece camp(GameTestHelper helper, CampKind kind, long seed) {
		return CampsGameTest.build(helper, helper.absolutePos(CENTRE), kind, CampTuning.Size.SMALL, seed);
	}

	private static CampSite site(GameTestHelper helper, CampPiece piece) {
		for (CampSite site : CampSites.all(helper.getLevel())) {
			if (site.centre().equals(piece.centre())) {
				return site;
			}
		}
		throw helper.assertionException("camp not registered");
	}

	private static List<BannerBlockEntity> banners(ServerLevel level, BoundingBox box) {
		List<BannerBlockEntity> found = new ArrayList<>();
		for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
			if (level.getBlockEntity(pos) instanceof BannerBlockEntity banner) {
				found.add(banner);
			}
		}
		return found;
	}

	private static List<Mob> members(ServerLevel level, CampSite site) {
		List<Mob> out = new ArrayList<>();
		for (var id : site.members()) {
			if (level.getEntity(id) instanceof Mob mob) {
				out.add(mob);
			}
		}
		return out;
	}

	/**
	 * Turning haunted: every banner the camp flew is a white Beginning banner where it stood, the broken one put back
	 * too; the living roster turns ghostly and tougher where it stands. Break every white banner and it is cleared and
	 * never resets. Banners left standing, it refills haunted.
	 */
	@GameTest(structure = CampsGameTest.FIELD, skyAccess = true, maxTicks = 40)
	public void hauntingSwapsTheBannersAndClearsTheNormalWay(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		CampPiece piece = camp(helper, CampKind.ZOMBIE, 11L);
		CampSite site = site(helper, piece);
		List<BannerBlockEntity> before = banners(level, piece.getBoundingBox());
		helper.assertTrue(!before.isEmpty(), "the camp flies banners");
		CampSites.recheck(level, site);
		helper.assertTrue(site.keys().size() == before.size(), "every banner spot remembered, %d of %d".formatted(site.keys().size(), before.size()));
		List<Mob> roster = CampRoster.spawn(level, site);
		helper.assertTrue(roster.stream().noneMatch(CampHaunting::isHaunted), "a normal roster before haunting");
		float normalHealth = roster.getFirst().getMaxHealth();
		BlockPos broken = before.getFirst().getBlockPos().immutable();
		level.setBlock(broken, Blocks.AIR.defaultBlockState(), 3);
		helper.assertTrue(CampSites.haunt(level, site) && site.haunted(), "the camp turns haunted");
		List<BannerBlockEntity> after = banners(level, piece.getBoundingBox());
		helper.assertTrue(after.size() == before.size(), "a banner at every spot again, %d of %d".formatted(after.size(), before.size()));
		helper.assertTrue(after.stream().allMatch(CampHaunting::isHauntedBanner), "every banner is the haunted banner");
		helper.assertTrue(after.stream().noneMatch(b -> CampBanners.matches(b, CampKind.ZOMBIE)), "no zombie banner left");
		helper.assertTrue(level.getBlockEntity(broken) instanceof BannerBlockEntity b && CampHaunting.isHauntedBanner(b), "the broken one is back, white");
		helper.assertTrue(site.armed() && site.spawned(), "armed, and the living roster still out");
		for (Mob mob : roster) {
			helper.assertTrue(CampHaunting.isHaunted(mob) && Ghostly.isGhostly(mob), "the living roster turns ghostly: " + mob);
		}
		Mob first = roster.getFirst();
		helper.assertTrue(Math.abs(first.getMaxHealth() - normalHealth * (1.0 + CampTuning.HAUNTED_HEALTH)) < 0.01,
				"tougher: %.1f max health from %.1f".formatted(first.getMaxHealth(), normalHealth));
		// Banners left standing: it refills haunted.
		roster.forEach(Entity::discard);
		helper.runAfterDelay(2, () -> {
			CampSites.resetCheck(level, site, true);
			helper.assertTrue(!site.spawned(), "white banners standing: it resets");
			List<Mob> again = CampRoster.spawn(level, site);
			helper.assertTrue(!again.isEmpty() && again.stream().allMatch(CampHaunting::isHaunted), "and refills haunted");
			// Break every white banner: cleared for good.
			for (BannerBlockEntity banner : banners(level, piece.getBoundingBox())) {
				level.setBlock(banner.getBlockPos(), Blocks.AIR.defaultBlockState(), 3);
			}
			helper.assertTrue(Boolean.FALSE.equals(CampSites.recheck(level, site)) && !site.armed(), "every white banner gone: cleared");
			again.forEach(Entity::discard);
			helper.runAfterDelay(2, () -> {
				CampSites.resetCheck(level, site, true);
				helper.assertTrue(site.spawned() && site.members().isEmpty(), "a cleared haunted camp never resets");
				helper.succeed();
			});
		});
	}

	/** A haunted camp's own fire doesn't quiet it: with a lit campfire in its area the roster still appears, ghostly. */
	@GameTest(environment = "bubbas_reworked_mobs-test:camp_night", structure = CampsGameTest.FIELD, skyAccess = true, maxTicks = 120)
	public void aHauntedCampIgnoresItsFire(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		CampPiece piece = camp(helper, CampKind.SKELETON, 17L);
		CampSite site = site(helper, piece);
		helper.assertTrue(CampSites.haunt(level, site) && site.armed() && !site.spawned(), "a fresh camp turns haunted, armed and waiting");
		BlockPos fire = piece.centre().offset(-4, 1, 3);
		level.setBlock(fire, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true), 3);
		CampSites.recheck(level, site);
		helper.assertTrue(site.quiet() && !site.quieted(), "the fire burns, but it doesn't quiet a haunted camp");
		ServerPlayer player = TestPlayers.survival(helper);
		Vec3 at = helper.absoluteVec(new Vec3(2.5, 8.0, 2.5));
		player.snapTo(at.x, at.y, at.z, 0.0F, 0.0F);
		helper.succeedWhen(() -> {
			helper.assertTrue(site.spawned(), "the roster appears by the lit fire");
			List<Mob> roster = members(level, site);
			helper.assertTrue(!roster.isEmpty() && roster.stream().allMatch(m -> CampHaunting.isHaunted(m) && Ghostly.isGhostly(m)), "every member ghostly");
			roster.forEach(Entity::discard);
		});
	}

	/** Before Finality nothing changes: the roster appears as before, its banners its kind's, and no member is ghostly. */
	@GameTest(environment = "bubbas_reworked_mobs-test:camp_night", structure = CampsGameTest.FIELD, skyAccess = true, maxTicks = 120)
	public void beforeFinalityNothingChanges(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		helper.assertFalse(CampHaunting.awakened(level.getServer()), "a new test world hasn't reached Finality (Totems & Artifacts' state)");
		CampPiece piece = camp(helper, CampKind.ZOMBIE, 23L);
		CampSite site = site(helper, piece);
		int count = banners(level, piece.getBoundingBox()).size();
		ServerPlayer player = TestPlayers.survival(helper);
		Vec3 at = helper.absoluteVec(new Vec3(2.5, 8.0, 2.5));
		player.snapTo(at.x, at.y, at.z, 0.0F, 0.0F);
		helper.succeedWhen(() -> {
			helper.assertTrue(site.spawned(), "the roster appears");
			helper.assertTrue(!site.haunted(), "the camp isn't haunted");
			List<BannerBlockEntity> banners = banners(level, piece.getBoundingBox());
			helper.assertTrue(banners.size() == count && banners.stream().allMatch(b -> CampBanners.matches(b, CampKind.ZOMBIE)), "its own banners");
			List<Mob> roster = members(level, site);
			helper.assertTrue(roster.stream().noneMatch(m -> CampHaunting.isHaunted(m) || Ghostly.isGhostly(m)), "no ghostly member");
			roster.forEach(Entity::discard);
		});
	}

	/** A ghostly member killed by a player drops nothing: no loot, gear or experience. */
	@GameTest(structure = CampsGameTest.FIELD, skyAccess = true, maxTicks = 20)
	public void ghostsDropNothing(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		CampPiece piece = camp(helper, CampKind.ZOMBIE, 29L);
		CampSite site = site(helper, piece);
		CampSites.haunt(level, site);
		List<Mob> roster = CampRoster.spawn(level, site);
		Mob leader = roster.stream().filter(CampRoster::isLeader).findFirst().orElseThrow(() -> helper.assertionException("a leader"));
		helper.assertTrue(CampHaunting.isHaunted(leader), "the leader is ghostly too");
		ServerPlayer player = TestPlayers.survival(helper);
		player.snapTo(leader.getX() + 2, leader.getY(), leader.getZ());
		leader.hurtServer(level, level.damageSources().playerAttack(player), 10000.0F);
		helper.assertTrue(!leader.isAlive(), "the leader dies");
		helper.runAfterDelay(2, () -> {
			AABB around = leader.getBoundingBox().inflate(4);
			helper.assertTrue(level.getEntitiesOfClass(ItemEntity.class, around).isEmpty(), "no loot or gear dropped");
			helper.assertTrue(level.getEntitiesOfClass(ExperienceOrb.class, around).isEmpty(), "no experience dropped");
			roster.forEach(Entity::discard);
			helper.succeed();
		});
	}

	/** A ghostly member gives back what it picked up (a dead player's sword), and a converted member stays ghostly. */
	@GameTest(structure = CampsGameTest.FIELD, skyAccess = true, maxTicks = 20)
	public void ghostsGiveBackPickedUpItemsAndStayGhostlyWhenConverted(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		CampPiece piece = camp(helper, CampKind.ZOMBIE, 31L);
		CampSite site = site(helper, piece);
		CampSites.haunt(level, site);
		List<Mob> roster = CampRoster.spawn(level, site);
		Mob holder = roster.get(0);
		Mob converting = roster.stream().filter(m -> m != holder && m instanceof net.minecraft.world.entity.monster.zombie.Zombie).findFirst()
				.orElseThrow(() -> helper.assertionException("a second zombie"));
		holder.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_SWORD));
		holder.setGuaranteedDrop(net.minecraft.world.entity.EquipmentSlot.MAINHAND);
		ServerPlayer player = TestPlayers.survival(helper);
		player.snapTo(holder.getX() + 2, holder.getY(), holder.getZ());
		holder.hurtServer(level, level.damageSources().playerAttack(player), 10000.0F);
		Mob drowned = converting.convertTo(net.minecraft.world.entity.EntityTypes.DROWNED, net.minecraft.world.entity.ConversionParams.single(converting, true, true), m -> { });
		helper.assertTrue(drowned != null, "the zombie converts");
		helper.assertTrue(CampHaunting.isHaunted(drowned) && Ghostly.isGhostly(drowned), "the drowned is still a ghostly member");
		helper.runAfterDelay(2, () -> {
			AABB around = holder.getBoundingBox().inflate(4);
			List<ItemEntity> items = level.getEntitiesOfClass(ItemEntity.class, around);
			helper.assertTrue(items.size() == 1 && items.get(0).getItem().is(net.minecraft.world.item.Items.DIAMOND_SWORD), "only the picked-up sword drops: " + items);
			helper.assertTrue(level.getEntitiesOfClass(ExperienceOrb.class, around).isEmpty(), "no experience dropped");
			roster.forEach(Entity::discard);
			drowned.discard();
			items.forEach(Entity::discard);
			helper.succeed();
		});
	}
}
