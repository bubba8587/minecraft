// dte:C1,C6,B22
package io.github.bubba8587.bubbas_reworked_mobs.camp;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Predicate;

import com.mojang.serialization.Codec;
import io.github.bubba8587.bubbas_reworked_mobs.BubbasReworkedMobs;
import io.github.bubba8587.bubbas_reworked_mobs.api.Ghostly;
import io.github.bubba8587.bubbas_reworked_mobs.world.LoadedBlockEntities;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BannerBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.WallBannerBlock;
import net.minecraft.world.level.block.entity.BannerBlockEntity;
import net.minecraft.world.level.block.entity.BannerPattern;
import net.minecraft.world.level.block.entity.BannerPatternLayers;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/**
 * Haunted camps, the camps' NG+ layer after The Beginning's Finality (specs/monster-camps/haunted.md): white Beginning
 * banners, ghostly members, a fire that no longer quiets the camp.
 */
public final class CampHaunting {
	/** On a mob: it is a haunted camp's member (saved; the look is api/Ghostly's mark). */
	public static final AttachmentType<Boolean> HAUNTED = AttachmentRegistry.createPersistent(BubbasReworkedMobs.id("haunted"), Codec.BOOL);

	private static final Identifier TOUGHER = BubbasReworkedMobs.id("haunted");
	private static Predicate<MinecraftServer> finality = server -> false;
	private static BiConsumer<ServerLevel, AABB> cleared = (level, area) -> {
	};

	private CampHaunting() {
	}

	// --- when ---------------------------------------------------------------------------------------

	/** Camps haunt once this holds (Totems & Artifacts: the world has reached Finality). */
	public static void awakenWhen(Predicate<MinecraftServer> reached) {
		finality = reached;
	}

	/** Listener for a cleared haunted camp (Totems & Artifacts' advancement). */
	public static void onCleared(BiConsumer<ServerLevel, AABB> listener) {
		cleared = listener;
	}

	static void notifyCleared(ServerLevel level, AABB area) {
		cleared.accept(level, area);
	}

	/** Whether the world's camps haunt now. */
	public static boolean awakened(MinecraftServer server) {
		return finality.test(server);
	}

	// --- the banner ---------------------------------------------------------------------------------

	/** The haunted banner's layers: the Beginning's ring and four spokes. */
	public static BannerPatternLayers layers(HolderGetter<BannerPattern> patterns) {
		BannerPatternLayers.Builder builder = new BannerPatternLayers.Builder();
		for (HauntedCampRules.Layer layer : HauntedCampRules.LAYERS) {
			builder.add(patterns.getOrThrow(ResourceKey.create(Registries.BANNER_PATTERN, Identifier.withDefaultNamespace(layer.pattern()))), layer.color());
		}
		return builder.build();
	}

	/** The haunted banner as an item (what one drops). */
	public static ItemStack banner(HolderLookup.Provider registries) {
		ItemStack stack = new ItemStack(Blocks.BANNER.pick(HauntedCampRules.BASE).asItem());
		stack.set(DataComponents.BANNER_PATTERNS, layers(registries.lookupOrThrow(Registries.BANNER_PATTERN)));
		return stack;
	}

	/** Whether this banner is the haunted banner. */
	public static boolean isHauntedBanner(BannerBlockEntity banner) {
		if (banner.getBaseColor() != HauntedCampRules.BASE) {
			return false;
		}
		List<BannerPatternLayers.Layer> layers = banner.getPatterns().layers();
		if (layers.size() != HauntedCampRules.LAYERS.size()) {
			return false;
		}
		for (int i = 0; i < layers.size(); i++) {
			HauntedCampRules.Layer want = HauntedCampRules.LAYERS.get(i);
			if (!layers.get(i).pattern().is(Identifier.withDefaultNamespace(want.pattern())) || layers.get(i).color() != want.color()) {
				return false;
			}
		}
		return true;
	}

	/** Whether a banner is one of the camp's keys: its kind's (any, for a pillager outpost), or the haunted banner once camps haunt. */
	static boolean isKey(BannerBlockEntity banner, CampSite site, boolean awake) {
		return HauntedCampRules.isKey(CampBanners.matches(banner, site.kind), isHauntedBanner(banner), awake || site.haunted);
	}

	/** The haunted banner's block standing as {@code old} stood (its rotation or facing), or null if {@code old} is no banner. */
	static @Nullable BlockState whiteLike(BlockState old) {
		if (old.getBlock() instanceof WallBannerBlock) {
			return Blocks.WALL_BANNER.pick(HauntedCampRules.BASE).defaultBlockState().setValue(WallBannerBlock.FACING, old.getValue(WallBannerBlock.FACING));
		}
		if (old.getBlock() instanceof BannerBlock) {
			return Blocks.BANNER.pick(HauntedCampRules.BASE).defaultBlockState().setValue(BannerBlock.ROTATION, old.getValue(BannerBlock.ROTATION));
		}
		return null;
	}

	// --- remembering where the banners stand ------------------------------------------------------

	/** Remembers where each key banner stands (as built, or put back); true if a spot was new. */
	static boolean remember(CampSite site, List<BannerBlockEntity> banners, boolean awake) {
		boolean changed = false;
		for (BannerBlockEntity banner : banners) {
			if (site.keys.size() >= CampTuning.HAUNT_KEY_SPOTS) {
				break;
			}
			BlockPos pos = banner.getBlockPos();
			if (isKey(banner, site, awake) && site.keys.stream().noneMatch(key -> key.pos().equals(pos))) {
				site.keys.add(new CampSite.Key(pos.immutable(), banner.getBlockState()));
				changed = true;
			}
		}
		return changed;
	}

	// --- turning haunted ----------------------------------------------------------------------------

	/** Turns a camp haunted, once; false if its box isn't loaded. */
	static boolean haunt(ServerLevel level, CampSite site) {
		List<BannerBlockEntity> banners = LoadedBlockEntities.in(level, BannerBlockEntity.class, site.box);
		if (banners == null) {
			return false;
		}
		remember(site, banners, false);
		Set<BlockPos> done = new HashSet<>();
		int placed = 0;
		for (BannerBlockEntity banner : banners) {
			BlockPos pos = banner.getBlockPos().immutable();
			if (CampBanners.matches(banner, site.kind) && !isHauntedBanner(banner) && put(level, pos, banner.getBlockState())) {
				placed++;
			}
			done.add(pos);
		}
		for (CampSite.Key key : site.keys) {
			if (!done.contains(key.pos()) && level.getBlockState(key.pos()).canBeReplaced() && level.getFluidState(key.pos()).isEmpty() && put(level, key.pos(), key.state())) {
				placed++;
				done.add(key.pos());
			}
		}
		Boolean stands = CampBanners.standsIn(level, site.box, site.kind, true);
		HauntedCampRules.Outcome outcome = HauntedCampRules.haunt(stands != null && stands, site.spawned, site.members.isEmpty(), placed);
		site.haunted = true;
		site.armed = outcome.armed();
		site.spawned = outcome.spawned();
		site.rearmed = false;
		for (Mob member : members(level, site)) {
			mark(member);
			appear(level, member);
		}
		if (site.armed) {
			cue(level, site);
		}
		return true;
	}

	/** Puts the haunted banner at {@code pos} standing as {@code like} stood; false if the spot can't hold it. */
	private static boolean put(ServerLevel level, BlockPos pos, BlockState like) {
		BlockState white = whiteLike(like);
		if (white == null || !white.canSurvive(level, pos)) {
			return false;
		}
		if (!level.setBlock(pos, white, 3)) {
			return false;
		}
		if (level.getBlockEntity(pos) instanceof BannerBlockEntity banner) {
			banner.applyComponentsFromItemStack(banner(level.registryAccess()));
			banner.setChanged();
		}
		return true;
	}

	// --- the members --------------------------------------------------------------------------------

	/** Whether a mob is a haunted camp's ghostly member. */
	public static boolean isHaunted(Entity entity) {
		return Boolean.TRUE.equals(entity.getAttached(HAUNTED));
	}

	/** Makes a camp mob a haunted member: ghostly, tougher, dropping nothing. */
	public static void mark(Mob mob) {
		if (isHaunted(mob)) {
			return;
		}
		float share = mob.getHealth() / mob.getMaxHealth();
		mob.setAttached(HAUNTED, true);
		Ghostly.mark(mob);
		modify(mob, Attributes.MAX_HEALTH, CampTuning.HAUNTED_HEALTH, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
		modify(mob, Attributes.ATTACK_DAMAGE, CampTuning.HAUNTED_DAMAGE, AttributeModifier.Operation.ADD_VALUE);
		modify(mob, Attributes.MOVEMENT_SPEED, CampTuning.HAUNTED_SPEED, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
		mob.setHealth(mob.getMaxHealth() * (mob.tickCount > 0 ? share : 1.0F));
	}

	private static void modify(Mob mob, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute, double amount,
			AttributeModifier.Operation operation) {
		AttributeInstance instance = mob.getAttribute(attribute);
		if (instance != null) {
			instance.addOrReplacePermanentModifier(new AttributeModifier(TOUGHER, amount, operation));
		}
	}

	/** A camp's members loaded now. */
	static List<Mob> members(ServerLevel level, CampSite site) {
		List<Mob> out = new ArrayList<>();
		for (var id : site.members) {
			if (level.getEntity(id) instanceof Mob mob && mob.isAlive()) {
				out.add(mob);
			}
		}
		return out;
	}

	// --- the beats ----------------------------------------------------------------------------------

	/** A ghostly member appears: a soul's sigh and a white puff. */
	public static void appear(ServerLevel level, Mob mob) {
		level.playSound(null, mob.blockPosition(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.HOSTILE, 1.0F, 0.7F);
		puff(level, mob, 16);
	}

	private static void puff(ServerLevel level, Entity entity, int count) {
		double x = entity.getX();
		double y = entity.getY() + entity.getBbHeight() * 0.5;
		double z = entity.getZ();
		double w = entity.getBbWidth() * 0.6;
		level.sendParticles(ParticleTypes.WHITE_SMOKE, x, y, z, count / 2, w, entity.getBbHeight() * 0.35, w, 0.02);
		level.sendParticles(ParticleTypes.END_ROD, x, y, z, count, w, entity.getBbHeight() * 0.35, w, 0.04);
	}

	/** The cue when a camp turns haunted: a beacon waking low, a soul's sigh, and white glints rising from its centre. */
	static void cue(ServerLevel level, CampSite site) {
		BlockPos centre = site.isOutpost() && site.tower != null ? site.tower.getCenter() : site.centre;
		BlockPos at = site.kind != null && site.kind.nether() ? centre.above()
				: centre.atY(level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, centre.getX(), centre.getZ()));
		level.playSound(null, at, SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, CampTuning.HAUNT_VOLUME, 0.5F);
		level.playSound(null, at, SoundEvents.SOUL_ESCAPE.value(), SoundSource.HOSTILE, CampTuning.HAUNT_VOLUME, 0.6F);
		var random = level.getRandom();
		for (int i = 0; i < CampTuning.HAUNT_GLINTS; i++) {
			double a = Math.PI * 2.0 * i / CampTuning.HAUNT_GLINTS;
			level.sendParticles(ParticleTypes.END_ROD, true, true, at.getX() + 0.5 + Math.cos(a) * CampTuning.CLEARED_RING, at.getY() + 0.5,
					at.getZ() + 0.5 + Math.sin(a) * CampTuning.CLEARED_RING, 0, 0.0, 1.0, 0.0, 0.1 + random.nextDouble() * 0.05);
		}
		level.sendParticles(ParticleTypes.WHITE_SMOKE, true, true, at.getX() + 0.5, at.getY() + 1.0, at.getZ() + 0.5, CampTuning.HAUNT_GLINTS / 2, 1.5, 1.0, 1.5, 0.02);
	}

	/** Now and then, near a player, a haunted camp whispers (the motes are api/Ghostly's). */
	static void ambient(ServerLevel level, CampSite site) {
		var random = level.getRandom();
		if (random.nextFloat() >= CampTuning.HAUNT_WHISPER_CHANCE) {
			return;
		}
		List<Mob> members = members(level, site);
		if (!members.isEmpty()) {
			Mob mob = members.get(random.nextInt(members.size()));
			level.playSound(null, mob.blockPosition(), SoundEvents.AMBIENT_SOUL_SAND_VALLEY_ADDITIONS.value(), SoundSource.HOSTILE,
					CampTuning.HAUNT_WHISPER_VOLUME, 1.2F);
		}
	}
}
