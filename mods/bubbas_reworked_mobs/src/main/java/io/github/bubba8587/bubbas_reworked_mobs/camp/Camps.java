// dte:C1,B15,B17,B21
package io.github.bubba8587.bubbas_reworked_mobs.camp;

import io.github.bubba8587.bubbas_reworked_mobs.BubbasReworkedMobs;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.storage.loot.LootTable;

/** Monster camp registration and event wiring. */
public final class Camps {
	public static final StructureType<CampStructure> CAMP = Registry.register(BuiltInRegistries.STRUCTURE_TYPE, BubbasReworkedMobs.id("monster_camp"),
			() -> CampStructure.CODEC);
	public static final StructurePieceType CAMP_PIECE = Registry.register(BuiltInRegistries.STRUCTURE_PIECE, BubbasReworkedMobs.id("monster_camp"),
			(StructurePieceType.ContextlessType) CampPiece::new);
	public static final ResourceKey<Structure> CAMP_KEY = ResourceKey.create(Registries.STRUCTURE, BubbasReworkedMobs.id("monster_camp"));
	public static final ResourceKey<LootTable> CAMP_LOOT = ResourceKey.create(Registries.LOOT_TABLE, BubbasReworkedMobs.id("chests/monster_camp"));
	public static final ResourceKey<LootTable> CAMP_ROOM_LOOT = ResourceKey.create(Registries.LOOT_TABLE, BubbasReworkedMobs.id("chests/camp_room"));
	public static final ResourceKey<LootTable> CAMP_HALL_LOOT = ResourceKey.create(Registries.LOOT_TABLE, BubbasReworkedMobs.id("chests/camp_hall"));
	public static final ResourceKey<LootTable> CAMP_HOARD_LOOT = ResourceKey.create(Registries.LOOT_TABLE, BubbasReworkedMobs.id("chests/camp_hoard"));
	public static final ResourceKey<LootTable> CAMP_HOARD_LESSER_LOOT = ResourceKey.create(Registries.LOOT_TABLE, BubbasReworkedMobs.id("chests/camp_hoard_lesser"));
	public static final ResourceKey<LootTable> CAMP_TOWER_LOOT = ResourceKey.create(Registries.LOOT_TABLE, BubbasReworkedMobs.id("chests/camp_tower"));
	public static final ResourceKey<LootTable> CAMP_SKULL_LOOT = ResourceKey.create(Registries.LOOT_TABLE, BubbasReworkedMobs.id("chests/camp_skull"));
	public static final StructureType<NetherOutpostStructure> NETHER_OUTPOST = Registry.register(BuiltInRegistries.STRUCTURE_TYPE,
			BubbasReworkedMobs.id("nether_outpost"), () -> NetherOutpostStructure.CODEC);
	public static final ResourceKey<Structure> OUTPOST_KEY = ResourceKey.create(Registries.STRUCTURE, BubbasReworkedMobs.id("nether_outpost"));
	public static final ResourceKey<LootTable> OUTPOST_LOOT = ResourceKey.create(Registries.LOOT_TABLE, BubbasReworkedMobs.id("chests/nether_outpost"));
	public static final ResourceKey<LootTable> OUTPOST_ROOM_LOOT = ResourceKey.create(Registries.LOOT_TABLE, BubbasReworkedMobs.id("chests/nether_outpost_room"));

	private Camps() {
	}

	public static void initialize() {
		ServerTickEvents.END_LEVEL_TICK.register(CampSites::tick);
		ServerTickEvents.END_LEVEL_TICK.register(CampPatrols::tick);
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> CampPatrols.died(entity));
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity instanceof net.minecraft.world.entity.Mob mob && entity.entityTags().contains(CampTuning.CAMP_TAG) && !CampHaunting.isHaunted(mob)) {
				CampSite site = CampSites.siteOf(level, mob);
				if (site != null && site.haunted && site.members.contains(mob.getUUID())) {
					CampHaunting.mark(mob);
				}
			}
		});
		ServerEntityEvents.ENTITY_UNLOAD.register((entity, level) -> {
			var reason = entity.getRemovalReason();
			if (reason != null && reason.shouldDestroy() && entity.entityTags().contains(CampTuning.CAMP_TAG)) {
				CampSites.removed(level, entity);
			}
			if (entity instanceof io.github.bubba8587.bubbas_reworked_mobs.bosspiglin.BossPiglin boss && boss.siteId() != null) {
				CampSite site = CampSites.get(level, boss.siteId());
				if (site != null) {
					CampSites.bossLeft(level, site, boss, reason != null && reason.shouldDestroy());
				}
			}
		});
		ServerLivingEntityEvents.MOB_CONVERSION.register((from, to, params) -> {
			if (to.level() instanceof ServerLevel level && from.entityTags().contains(CampTuning.CAMP_TAG)) {
				CampSites.converted(level, from, to);
			}
		});
	}
}
