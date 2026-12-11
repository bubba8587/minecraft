// dte:A2
package io.github.bubba8587.worldaudit;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.google.gson.GsonBuilder;
import com.mojang.datafixers.util.Pair;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.component.TypedDataComponent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.context.ContextKey;
import net.minecraft.util.context.ContextKeySet;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.entity.npc.villager.VillagerType;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.world.level.block.entity.vault.VaultBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSpawnOverride;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** {@code /worldaudit}: a real source in a generated world for everything Bubba's mods add (specs/quality/world-audit.md). */
public final class WorldAudit implements ModInitializer {
	/** True while tables are rolled (explorer maps skip their search). */
	public static volatile boolean rolling;
	private static final int CHEST_ROLLS = 3000;
	private static final int OTHER_ROLLS = 600;
	private static final int BLOCK_ROLLS = 40;
	private static final int TRADE_ROLLS = 40;
	private static final int STRUCTURE_INSTANCES = 3;
	private static final int MAX_STRUCTURE_CHUNKS = 15;
	private static final int SEARCH_RADIUS_CHUNKS = 200;

	/** Every find: item key to its sources. */
	private final Map<String, Set<String>> found = new TreeMap<>();
	/** Loot tables seen on real containers: table to the structures they were in. */
	private final Map<String, Set<String>> containerTables = new TreeMap<>();
	private final Map<String, String> structures = new TreeMap<>();
	private final Map<String, Set<String>> entitiesSeen = new TreeMap<>();
	private final Map<String, Set<String>> naturalSpawns = new TreeMap<>();
	private final Map<String, Set<String>> blocksSeen = new TreeMap<>();
	private final List<String> notes = new ArrayList<>();
	private final Set<String> namespaces = new TreeSet<>();
	/** Wander puzzle sites found: kind to how many and where the first was. */
	private final Map<String, int[]> siteCounts = new TreeMap<>();
	private final Map<String, String> siteFirst = new TreeMap<>();
	/** Where each found structure stands (first instance): its level and a spot a player could stand at. */
	private final Map<String, List<Pair<ServerLevel, BoundingBox>>> spots = new TreeMap<>();
	/** Structures a player visits so their own player-near spawning runs. */
	private static final List<String> VISITS = List.of("bubbas_reworked_mobs:monster_camp", "bubbas_reworked_mobs:nether_outpost",
			"bubbas_reworked_mobs:spider_lair", "bubbas_reworked_mobs:crypt_yard", "bubbas_reworked_mobs:trader_post",
			"bubbas_reworked_mobs:ancient_fabricator", "bubbas_world_tweaks:deepsea_fortress");
	private static final int VISIT_TICKS = 200;

	/** The audit's jobs, one a server tick, so the chunks a structure scan loads can unload before the next. */
	private static final java.util.ArrayDeque<Runnable> WORK = new java.util.ArrayDeque<>();

	@Override
	public void onInitialize() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registry, environment) -> dispatcher.register(
				Commands.literal("worldaudit").then(Commands.literal("sites")
						.then(Commands.argument("biome", net.minecraft.commands.arguments.StringArgument.word())
								.then(Commands.argument("radius", net.minecraft.commands.arguments.IntegerArgument.integer(1, 80)).executes(c -> {
									new WorldAudit().siteSurvey(c.getSource(), com.mojang.brigadier.arguments.StringArgumentType.getString(c, "biome"),
											com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c, "radius"));
									return 1;
								}))))
				.then(Commands.literal("outposts").executes(c -> {
					outposts(c.getSource());
					return 1;
				})).then(Commands.literal("run").executes(c -> {
					new WorldAudit().run(c.getSource());
					return 1;
				}))));
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(server -> {
			Runnable job = WORK.poll();
			if (job != null) {
				job.run();
			}
		});
	}

	private void run(CommandSourceStack source) {
		MinecraftServer server = source.getServer();
		long t0 = System.currentTimeMillis();
		FabricLoader.getInstance().getAllMods().forEach(m -> {
			String id = m.getMetadata().getId();
			if (id.startsWith("bubbas_")) {
				namespaces.add(id);
			}
		});
		say(source, "namespaces " + namespaces);
		long[] mark = {System.currentTimeMillis()};
		Registry<Structure> registry = server.registryAccess().lookupOrThrow(Registries.STRUCTURE);
		for (var entry : registry.entrySet()) {
			WORK.add(() -> step(source, null, () -> structure(server, registry, entry.getKey().identifier(), entry.getValue())));
		}
		WORK.add(() -> say(source, "worldaudit structures " + (System.currentTimeMillis() - mark[0]) / 1000 + " s"));
		WORK.add(() -> step(source, "natural spawns", () -> naturalSpawns(server)));
		WORK.add(() -> step(source, "natural areas", () -> naturalAreas(server)));
		WORK.add(() -> wanderSurvey(source, server));
		WORK.add(() -> {
			for (String id : VISITS) {
				for (int i = 0; i < spots.getOrDefault(id, List.of()).size(); i++) {
					visit(source, id, i);
				}
			}
			WORK.addFirst(() -> step(source, "fortress spawning", () -> fortressSpawning(server)));
		});
		WORK.add(() -> {
			rolling = true;
			step(source, "loot tables", () -> lootTables(server));
			step(source, "trades", () -> trades(server));
			rolling = false;
			step(source, "crafting", () -> crafting(server));
			step(source, "write", () -> write(server));
			say(source, "worldaudit done in " + (System.currentTimeMillis() - t0) / 1000 + " s");
		});
	}

	private void step(CommandSourceStack source, String name, Runnable r) {
		long t = System.currentTimeMillis();
		try {
			r.run();
		} catch (RuntimeException | OutOfMemoryError e) {
			notes.add((name == null ? "a structure" : name) + " FAILED: " + e);
			e.printStackTrace();
		}
		if (name != null) {
			say(source, "worldaudit " + name + " " + (System.currentTimeMillis() - t) / 1000 + " s");
		}
	}

	private static void say(CommandSourceStack source, String text) {
		source.sendSuccess(() -> Component.literal(text), false);
		System.out.println("[worldaudit] " + text);
	}

	private boolean ours(Identifier id) {
		return namespaces.contains(id.getNamespace());
	}

	// ---- structures: locate, generate, scan

	private void structure(MinecraftServer server, Registry<Structure> registry, Identifier id, Structure structure) {
		List<ServerLevel> levels = List.of(server.overworld(), server.getLevel(Level.NETHER), server.getLevel(Level.END));
		{
			Holder<Structure> holder = registry.wrapAsHolder(structure);
			int instances = ours(id) ? STRUCTURE_INSTANCES : 1;
			StringBuilder where = new StringBuilder();
			for (ServerLevel level : levels) {
				Set<Holder<Biome>> possible = level.getChunkSource().getGenerator().getBiomeSource().possibleBiomes();
				if (structure.biomes().stream().noneMatch(possible::contains)) {
					continue;
				}
				int got = 0;
				for (int i = 0; i < 6 && got < instances; i++) {
					int r = level.dimension() == Level.END ? 1200 + i * 2500 : i * 3000;
					BlockPos origin = new BlockPos(r * (i % 2 == 0 ? 1 : -1), 64, i * 1500);
					Pair<BlockPos, Holder<Structure>> at = level.getChunkSource().getGenerator()
							.findNearestMapStructure(level, HolderSet.direct(holder), origin, SEARCH_RADIUS_CHUNKS, false);
					if (at == null) {
						at = byPlacement(level, holder, structure, origin, where);
					}
					if (at == null) {
						continue;
					}
					BlockPos pos = at.getFirst();
					String label = id + " @" + level.dimension().identifier().getPath() + " " + pos.getX() + "," + pos.getZ();
					if (where.indexOf(pos.getX() + "," + pos.getZ()) >= 0) {
						continue;
					}
					got++;
					where.append(where.isEmpty() ? "" : "; ").append(level.dimension().identifier().getPath()).append(' ').append(pos.getX()).append(',').append(pos.getZ());
					scanStructure(level, structure, pos, label);
				}
				if (got > 0) {
					break;
				}
			}
			structures.put(id.toString(), where.isEmpty() ? "NOT FOUND" : where.toString());
		}
	}

	/** For a placement vanilla's locate can't search (a custom one): every chunk within reach whose placement says so, whose start is real. */
	private static Pair<BlockPos, Holder<Structure>> byPlacement(ServerLevel level, Holder<Structure> holder, Structure structure, BlockPos origin, StringBuilder skip) {
		var state = level.getChunkSource().getGeneratorState();
		var placements = state.getPlacementsForStructure(holder);
		if (placements.stream().allMatch(p -> p instanceof net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement
				|| p instanceof net.minecraft.world.level.levelgen.structure.placement.ConcentricRingsStructurePlacement)) {
			return null;
		}
		ChunkPos o = ChunkPos.containing(origin);
		for (BlockPos.MutableBlockPos sp : BlockPos.spiralAround(new BlockPos(o.x(), 0, o.z()), SEARCH_RADIUS_CHUNKS, net.minecraft.core.Direction.EAST,
				net.minecraft.core.Direction.SOUTH)) {
			int x = sp.getX();
			int z = sp.getZ();
			if (skip.indexOf(((x << 4) + 8) + ",") >= 0) {
				continue;
			}
			for (var p : placements) {
				if (p.isStructureChunk(state, x, z)) {
					StructureStart start = level.getChunk(x, z, ChunkStatus.STRUCTURE_STARTS, true).getStartForStructure(structure);
					if (start != null && !start.getPieces().isEmpty()) {
						return Pair.of(new BlockPos((x << 4) + 8, 64, (z << 4) + 8), holder);
					}
				}
			}
		}
		return null;
	}

	private void scanStructure(ServerLevel level, Structure structure, BlockPos pos, String label) {
		ChunkPos c = ChunkPos.containing(pos);
		StructureStart start = level.getChunk(c.x(), c.z(), ChunkStatus.STRUCTURE_STARTS, true).getStartForStructure(structure);
		BoundingBox box = start != null && !start.getPieces().isEmpty() ? start.getBoundingBox() : new BoundingBox(pos).inflatedBy(48);
		spots.computeIfAbsent(label.substring(0, label.indexOf(" @")), k -> new ArrayList<>()).add(Pair.of(level, box));
		int minX = box.minX() >> 4;
		int maxX = box.maxX() >> 4;
		int minZ = box.minZ() >> 4;
		int maxZ = box.maxZ() >> 4;
		if (maxX - minX >= MAX_STRUCTURE_CHUNKS || maxZ - minZ >= MAX_STRUCTURE_CHUNKS) {
			int cx = (minX + maxX) / 2;
			int cz = (minZ + maxZ) / 2;
			minX = cx - MAX_STRUCTURE_CHUNKS / 2;
			maxX = minX + MAX_STRUCTURE_CHUNKS - 1;
			minZ = cz - MAX_STRUCTURE_CHUNKS / 2;
			maxZ = minZ + MAX_STRUCTURE_CHUNKS - 1;
		}
		for (int x = minX; x <= maxX; x++) {
			for (int z = minZ; z <= maxZ; z++) {
				LevelChunk chunk = level.getChunk(x, z);
				scanChunk(level, chunk, label);
			}
		}
		AABB area = new AABB(minX << 4, level.getMinY(), minZ << 4, (maxX + 1) << 4, level.getMaxY(), (maxZ + 1) << 4);
		for (Entity e : level.getEntitiesOfClass(Entity.class, area, e -> true)) {
			entitiesSeen.computeIfAbsent(key(e.getType()), k -> new TreeSet<>()).add(label);
			Consumer<ItemStack> add = s -> addFind(s, "worn/held/shown by " + key(e.getType()) + " in " + label);
			if (e instanceof LivingEntity l) {
				for (EquipmentSlot slot : EquipmentSlot.values()) {
					add.accept(l.getItemBySlot(slot));
				}
			}
			if (e instanceof ItemFrame f) {
				add.accept(f.getItem());
			}
			if (e instanceof ItemEntity i) {
				add.accept(i.getItem());
			}
			if (e instanceof net.minecraft.world.entity.Display.ItemDisplay d) {
				add.accept(d.getSlot(0).get());
			}
			if (e instanceof RandomizableContainer r && r.getLootTable() != null) {
				containerTables.computeIfAbsent(r.getLootTable().identifier().toString(), k -> new TreeSet<>()).add(label + " (" + key(e.getType()) + ")");
			}
		}
	}

	private void scanChunk(ServerLevel level, LevelChunk chunk, String label) {
		for (BlockEntity be : chunk.getBlockEntities().values()) {
			ResourceKey<LootTable> table = null;
			if (be instanceof RandomizableContainer r) {
				table = r.getLootTable();
				if (be instanceof net.minecraft.world.Container container) {
					for (int i = 0; i < container.getContainerSize(); i++) {
						addFind(container.getItem(i), "placed in a " + key(be.getType()) + " in " + label);
					}
				}
			} else if (be instanceof BrushableBlockEntity b) {
				table = brushTable(b);
			} else if (be instanceof VaultBlockEntity v) {
				table = v.getConfig().lootTable();
			}
			if (table != null) {
				containerTables.computeIfAbsent(table.identifier().toString(), k -> new TreeSet<>()).add(label + " (" + key(be.getType()) + ")");
			}
		}
		for (LevelChunkSection section : chunk.getSections()) {
			if (!section.hasOnlyAir() && section.getStates().maybeHas(s -> s.getBlock() instanceof net.minecraft.world.level.block.LiquidBlock
					&& ours(BuiltInRegistries.BLOCK.getKey(s.getBlock())))) {
				bucketTry(level, chunk, section, label);
			}
		}
		for (LevelChunkSection section : chunk.getSections()) {
			if (section.hasOnlyAir() || !section.getStates().maybeHas(s -> ours(BuiltInRegistries.BLOCK.getKey(s.getBlock())))) {
				continue;
			}
			section.getStates().getAll(s -> {
				Identifier id = BuiltInRegistries.BLOCK.getKey(s.getBlock());
				if (ours(id)) {
					blocksSeen.computeIfAbsent(id.toString(), k -> new TreeSet<>()).add(label);
				}
			});
		}
	}

	/** A bucket on the first source block of our fluids in this section: what a player scoops up. */
	private void bucketTry(ServerLevel level, LevelChunk chunk, LevelChunkSection section, String label) {
		int base = chunk.getSectionYFromSectionIndex(java.util.Arrays.asList(chunk.getSections()).indexOf(section)) << 4;
		for (int x = 0; x < 16; x++) {
			for (int y = 0; y < 16; y++) {
				for (int z = 0; z < 16; z++) {
					BlockState state = section.getBlockState(x, y, z);
					if (state.getBlock() instanceof net.minecraft.world.level.block.LiquidBlock liquid && ours(BuiltInRegistries.BLOCK.getKey(state.getBlock()))
							&& state.getFluidState().isSource()) {
						BlockPos pos = chunk.getPos().getBlockAt(x, base + y, z);
						ItemStack got = liquid.pickupBlock(null, level, pos, state);
						level.setBlock(pos, state, net.minecraft.world.level.block.Block.UPDATE_NONE);
						addFind(got, "bucket on " + BuiltInRegistries.BLOCK.getKey(state.getBlock()) + " in " + label);
						return;
					}
				}
			}
		}
	}

	private static ResourceKey<LootTable> brushTable(BrushableBlockEntity b) {
		try {
			var f = BrushableBlockEntity.class.getDeclaredField("lootTable");
			f.setAccessible(true);
			@SuppressWarnings("unchecked")
			ResourceKey<LootTable> t = (ResourceKey<LootTable>) f.get(b);
			return t;
		} catch (ReflectiveOperationException e) {
			return null;
		}
	}

	// ---- natural areas: plain ground worldgen fills, outside any structure

	private void naturalAreas(MinecraftServer server) {
		area(server.overworld(), BlockPos.ZERO, "overworld spawn");
		area(server.getLevel(Level.NETHER), BlockPos.ZERO, "nether spawn");
		area(server.getLevel(Level.END), new BlockPos(0, 64, 0), "the end's main island");
		area(server.getLevel(Level.END), new BlockPos(1500, 64, 0), "the outer end");
		ServerLevel nether = server.getLevel(Level.NETHER);
		for (var biome : List.of("soul_sand_valley", "basalt_deltas", "crimson_forest", "warped_forest", "nether_wastes")) {
			var near = nether.findClosestBiome3d(b -> b.is(ResourceKey.create(Registries.BIOME, Identifier.withDefaultNamespace(biome))), BlockPos.ZERO.atY(64), 6400, 32, 32);
			if (near != null) {
				int r = biome.equals("soul_sand_valley") ? 8 : 3;
				area(nether, near.getFirst(), "natural " + biome, r);
				BlockPos centre = near.getFirst();
				var key = ResourceKey.create(Registries.BIOME, Identifier.withDefaultNamespace(biome));
				List<ChunkPos> chunks = ChunkPos.rangeClosed(ChunkPos.containing(centre), r).toList();
				int all = chunks.size();
				int in = (int) chunks.stream().filter(cp -> nether.getBiome(cp.getMiddleBlockPosition(centre.getY())).is(key)).count();
				notes.add("natural " + biome + " area: " + (2 * r + 1) + "x" + (2 * r + 1) + " chunks, " + (100 * in / all) + "% of it that biome at y " + near.getFirst().getY());
			} else {
				notes.add("no " + biome + " found near nether spawn");
			}
		}
		ServerLevel overworld = server.overworld();
		for (var biome : List.of("deep_dark", "snowy_plains", "desert", "jungle", "mushroom_fields", "deep_ocean", "badlands")) {
			var near = overworld.findClosestBiome3d(b -> b.is(ResourceKey.create(Registries.BIOME, Identifier.withDefaultNamespace(biome))), BlockPos.ZERO.atY(64), 6400, 32, 32);
			if (near != null) {
				area(overworld, near.getFirst(), "natural " + biome);
			} else {
				notes.add("no " + biome + " found near overworld spawn");
			}
		}
	}

	private void area(ServerLevel level, BlockPos at, String label) {
		area(level, at, label, 3);
	}

	private void area(ServerLevel level, BlockPos at, String label, int r) {
		ChunkPos c = ChunkPos.containing(at);
		for (int x = c.x() - r; x <= c.x() + r; x++) {
			for (int z = c.z() - r; z <= c.z() + r; z++) {
				scanChunk(level, level.getChunk(x, z), label + " @" + level.dimension().identifier().getPath() + " " + at.getX() + "," + at.getZ());
			}
		}
		AABB box = new AABB((c.x() - r) << 4, level.getMinY(), (c.z() - r) << 4, (c.x() + r + 1) << 4, level.getMaxY(), (c.z() + r + 1) << 4);
		for (Entity e : level.getEntitiesOfClass(Entity.class, box, e -> true)) {
			entitiesSeen.computeIfAbsent(key(e.getType()), k -> new TreeSet<>()).add(label);
		}
	}

	// ---- Wander's puzzle sites, read off the chunks they are recorded on

	private static final Pattern SITE_KIND = Pattern.compile("kind=([A-Z_]+)");

	private void sites(net.minecraft.world.level.chunk.ChunkAccess chunk, String label) {
		var type = net.fabricmc.fabric.impl.attachment.AttachmentRegistryImpl.get(Identifier.fromNamespaceAndPath("bubbas_wanderings", "sites"));
		Object list = type == null ? null : chunk.getAttached(type);
		if (!(list instanceof List<?> sites)) {
			return;
		}
		for (Object site : sites) {
			Matcher m = SITE_KIND.matcher(String.valueOf(site));
			if (m.find()) {
				String kind = m.group(1).toLowerCase(Locale.ROOT);
				siteCounts.computeIfAbsent(kind, k -> new int[1])[0]++;
				siteFirst.putIfAbsent(kind, label + " chunk " + chunk.getPos().x() + "," + chunk.getPos().z());
			}
		}
	}

	/** {@code /worldaudit sites <biome> <radius>}: Wander sites in a square of chunks round the nearest such biome, a job a row. */
	private void siteSurvey(CommandSourceStack source, String biome, int r) {
		ServerLevel level = source.getServer().overworld();
		var near = level.findClosestBiome3d(b -> b.is(ResourceKey.create(Registries.BIOME, Identifier.withDefaultNamespace(biome))), BlockPos.ZERO.atY(64), 6400, 32, 32);
		if (near == null) {
			say(source, "worldaudit sites: no " + biome);
			return;
		}
		ChunkPos c = ChunkPos.containing(near.getFirst());
		int[] inBiome = {0};
		var key = ResourceKey.create(Registries.BIOME, Identifier.withDefaultNamespace(biome));
		for (int x = c.x() - r; x <= c.x() + r; x++) {
			int row = x;
			WORK.add(() -> {
				for (int z = c.z() - r; z <= c.z() + r; z++) {
					var chunk = level.getChunk(row, z, ChunkStatus.FEATURES, true);
					sites(chunk, biome);
					if (level.getBiome(new ChunkPos(row, z).getMiddleBlockPosition(70)).is(key)) {
						inBiome[0]++;
					}
				}
			});
		}
		WORK.add(() -> {
			Map<String, Integer> counts = new TreeMap<>();
			siteCounts.forEach((k, v) -> counts.put(k, v[0]));
			say(source, "worldaudit sites " + biome + ": " + (2 * r + 1) * (2 * r + 1) + " chunks (" + inBiome[0] + " of them " + biome + ") round "
					+ near.getFirst().getX() + "," + near.getFirst().getZ() + ": " + counts + "; first " + siteFirst);
		});
	}

	/** Chunks generated to features (where sites are placed) round spawn and in each flower ring and mushroom ring biome, a job a row. */
	private void wanderSurvey(CommandSourceStack source, MinecraftServer server) {
		ServerLevel level = server.overworld();
		List<Runnable> jobs = new ArrayList<>();
		java.util.function.BiConsumer<BlockPos, Integer> square = (at, r) -> {
			ChunkPos c = ChunkPos.containing(at);
			for (int x = c.x() - r; x <= c.x() + r; x++) {
				int row = x;
				jobs.add(() -> {
					for (int z = c.z() - r; z <= c.z() + r; z++) {
						sites(level.getChunk(row, z, ChunkStatus.FEATURES, true), "overworld");
					}
				});
			}
		};
		square.accept(BlockPos.ZERO, 20);
		for (String biome : List.of("plains", "sunflower_plains", "meadow", "flower_forest", "birch_forest", "cherry_grove", "savanna", "swamp",
				"forest", "taiga", "dark_forest", "desert", "snowy_plains", "badlands", "jungle", "windswept_hills", "stony_peaks")) {
			var near = level.findClosestBiome3d(b -> b.is(ResourceKey.create(Registries.BIOME, Identifier.withDefaultNamespace(biome))), BlockPos.ZERO.atY(64), 6400, 32, 32);
			if (near != null) {
				square.accept(near.getFirst(), 8);
			} else {
				notes.add("wander survey: no " + biome + " found");
			}
		}
		jobs.add(() -> say(source, "worldaudit wander survey done"));
		for (int i = jobs.size() - 1; i >= 0; i--) {
			WORK.addFirst(jobs.get(i));
		}
	}

	// ---- outposts: every Nether outpost candidate chunk in 8 x 8 km round origin, which get one and how big

	private static void outposts(CommandSourceStack source) {
		MinecraftServer server = source.getServer();
		ServerLevel level = server.getLevel(Level.NETHER);
		var registry = server.registryAccess().lookupOrThrow(Registries.STRUCTURE);
		Holder<Structure> holder = registry.getOrThrow(ResourceKey.create(Registries.STRUCTURE, Identifier.fromNamespaceAndPath("bubbas_reworked_mobs", "nether_outpost")));
		var state = level.getChunkSource().getGeneratorState();
		var placement = (net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement) state.getPlacementsForStructure(holder).getFirst();
		int spacing = placement.spacing();
		int cells = 4000 / 16 / spacing;
		int candidates = 0;
		Map<Integer, Integer> widths = new TreeMap<>();
		List<String> where = new ArrayList<>();
		for (int gx = -cells; gx <= cells; gx++) {
			for (int gz = -cells; gz <= cells; gz++) {
				ChunkPos c = placement.getPotentialStructureChunk(state.getLevelSeed(), gx * spacing, gz * spacing);
				if (!placement.isStructureChunk(state, c.x(), c.z())) {
					continue;
				}
				candidates++;
				StructureStart start = level.getChunk(c.x(), c.z(), ChunkStatus.STRUCTURE_STARTS, true).getStartForStructure(holder.value());
				if (start != null && !start.getPieces().isEmpty()) {
					widths.merge(start.getBoundingBox().getXSpan(), 1, Integer::sum);
					if (where.size() < 12) {
						BlockPos cen = start.getPieces().getFirst().getLocatorPosition();
						where.add(start.getBoundingBox().getXSpan() + "@" + cen.getX() + "," + cen.getY() + "," + cen.getZ());
					}
				}
			}
		}
		int built = widths.values().stream().mapToInt(Integer::intValue).sum();
		say(source, "worldaudit outposts: " + candidates + " candidate chunks in 8x8 km, " + built + " outposts; by box width (small 31, medium 33, large 39): " + widths + "; first: " + where);
	}

	// ---- visits: a stand-in player at a structure, so what comes when a player is near comes

	private void visit(CommandSourceStack source, String id, int which) {
		Pair<ServerLevel, BoundingBox> spot = spots.get(id).get(which);
		ServerLevel level = spot.getFirst();
		BoundingBox box = spot.getSecond();
		BlockPos centre = box.getCenter();
		int[] yy = {box.minY() + 2};
		ChunkPos c = ChunkPos.containing(centre);
		List<Runnable> jobs = new ArrayList<>();
		FakePlayer[] who = new FakePlayer[1];
		jobs.add(() -> {
			for (int x = c.x() - 3; x <= c.x() + 3; x++) {
				for (int z = c.z() - 3; z <= c.z() + 3; z++) {
					level.setChunkForced(x, z, true);
				}
			}
			level.getChunk(c.x(), c.z());
			if (level.dimension() == Level.OVERWORLD) {
				yy[0] = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, centre.getX(), centre.getZ());
			}
			FakePlayer p = FakePlayer.get(level);
			p.snapTo(centre.getX() + 0.5, yy[0], centre.getZ() + 0.5, 0.0F, 0.0F);
			level.addNewPlayer(p);
			who[0] = p;
		});
		for (int i = 0; i < VISIT_TICKS; i++) {
			jobs.add(() -> {
			});
		}
		jobs.add(() -> {
			AABB area = new AABB(centre).inflate(64.0, 48.0, 64.0);
			Map<String, Integer> came = new TreeMap<>();
			for (Entity e : level.getEntitiesOfClass(Entity.class, area, e -> !(e instanceof FakePlayer))) {
				came.merge(key(e.getType()), 1, Integer::sum);
			}
			notes.add("visit " + id + " #" + (which + 1) + " at " + centre.getX() + "," + yy[0] + "," + centre.getZ() + ": " + came);
			for (Entity e : level.getEntitiesOfClass(Entity.class, area, e -> !(e instanceof FakePlayer))) {
				entitiesSeen.computeIfAbsent(key(e.getType()), k -> new TreeSet<>()).add("came when a player stood at " + id);
				if (e instanceof LivingEntity l) {
					for (EquipmentSlot slot : EquipmentSlot.values()) {
						addFind(l.getItemBySlot(slot), "worn/held by " + key(e.getType()) + " that came when a player stood at " + id);
					}
				}
			}
			level.removePlayerImmediately(who[0], Entity.RemovalReason.DISCARDED);
			for (int x = c.x() - 3; x <= c.x() + 3; x++) {
				for (int z = c.z() - 3; z <= c.z() + 3; z++) {
					level.setChunkForced(x, z, false);
				}
			}
			say(source, "worldaudit visited " + id);
		});
		for (int i = jobs.size() - 1; i >= 0; i--) {
			WORK.addFirst(jobs.get(i));
		}
	}

	/** Vanilla's natural spawner run many times on a real fortress's floor, with a stand-in player 30 blocks off: do captains come? */
	private void fortressSpawning(MinecraftServer server) {
		Pair<ServerLevel, BoundingBox> spot = spots.containsKey("minecraft:fortress") ? spots.get("minecraft:fortress").getFirst() : null;
		if (spot == null) {
			notes.add("no fortress to spawn in");
			return;
		}
		ServerLevel level = spot.getFirst();
		BoundingBox box = spot.getSecond();
		List<BlockPos> floor = new ArrayList<>();
		for (BlockPos p : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
			if (level.getBlockState(p.below()).is(net.minecraft.world.level.block.Blocks.NETHER_BRICKS) && level.getBlockState(p).isAir()
					&& level.getBlockState(p.above()).isAir()) {
				floor.add(p.immutable());
			}
		}
		if (floor.isEmpty()) {
			notes.add("the fortress has no open floor in loaded chunks");
			return;
		}
		FakePlayer p = FakePlayer.get(level);
		BlockPos first = floor.getFirst();
		p.snapTo(first.getX() + 30.5, first.getY(), first.getZ() + 0.5, 0.0F, 0.0F);
		level.addNewPlayer(p);
		Map<String, Integer> spawned = new TreeMap<>();
		var random = level.getRandom();
		for (int i = 0; i < 4000; i++) {
			BlockPos at = floor.get(random.nextInt(floor.size()));
			net.minecraft.world.level.NaturalSpawner.spawnCategoryForPosition(MobCategory.MONSTER, level, at);
		}
		for (Entity e : level.getEntitiesOfClass(Entity.class, AABB.of(box).inflate(16.0), e -> !(e instanceof FakePlayer))) {
			spawned.merge(key(e.getType()), 1, Integer::sum);
			entitiesSeen.computeIfAbsent(key(e.getType()), k -> new TreeSet<>()).add("natural spawning in minecraft:fortress");
		}
		level.removePlayerImmediately(p, Entity.RemovalReason.DISCARDED);
		notes.add("fortress natural spawning, 4000 tries on " + floor.size() + " floor spots: " + spawned);
	}

	// ---- natural spawns: each possible biome, the mobs its spawn settings list there

	private void naturalSpawns(MinecraftServer server) {
		for (ServerLevel level : server.getAllLevels()) {
			var generator = level.getChunkSource().getGenerator();
			for (Holder<Biome> biome : generator.getBiomeSource().possibleBiomes()) {
				String name = biome.unwrapKey().map(k -> k.identifier().toString()).orElse("?");
				var near = level.findClosestBiome3d(b -> b == biome, BlockPos.ZERO.atY(64), 6400, 64, 64);
				if (near == null) {
					notes.add("biome not found near spawn: " + name + " in " + level.dimension().identifier());
					continue;
				}
				BlockPos pos = near.getFirst();
				level.getChunk(pos.getX() >> 4, pos.getZ() >> 4, ChunkStatus.BIOMES, true);
				for (MobCategory category : MobCategory.values()) {
					var mobs = generator.getMobsAt(level, level.structureManager(), category, pos);
					for (var w : mobs.unwrap()) {
						naturalSpawns.computeIfAbsent(key(w.value().type()), k -> new TreeSet<>()).add(name);
					}
				}
			}
		}
		Registry<Structure> registry = server.registryAccess().lookupOrThrow(Registries.STRUCTURE);
		for (var entry : registry.entrySet()) {
			for (StructureSpawnOverride o : entry.getValue().spawnOverrides().values()) {
				for (var w : o.spawns().unwrap()) {
					naturalSpawns.computeIfAbsent(key(w.value().type()), k -> new TreeSet<>()).add("structure " + entry.getKey().identifier());
				}
			}
		}
	}

	// ---- loot tables: every table, rolled with a full context of its kind

	private void lootTables(MinecraftServer server) {
		ServerLevel level = server.overworld();
		FakePlayer player = FakePlayer.get(level);
		Map<ResourceKey<LootTable>, String> entityTables = new HashMap<>();
		Map<ResourceKey<LootTable>, EntityType<?>> tableEntity = new HashMap<>();
		for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
			type.getDefaultLootTable().ifPresent(t -> {
				tableEntity.put(t, type);
				String how = entitiesSeen.containsKey(key(type)) ? "seen in a structure"
						: naturalSpawns.containsKey(key(type)) ? "spawns naturally" : "NOT SEEN SPAWNING";
				entityTables.put(t, key(type) + ", " + how);
			});
		}
		Map<ResourceKey<LootTable>, Block> tableBlock = new HashMap<>();
		for (Block block : BuiltInRegistries.BLOCK) {
			block.getLootTable().ifPresent(t -> tableBlock.put(t, block));
		}
		var tables = server.reloadableRegistries().lookup().lookupOrThrow(Registries.LOOT_TABLE).listElementIds().toList();
		int done = 0;
		int rolled = 0;
		long started = System.currentTimeMillis();
		for (ResourceKey<LootTable> key : tables) {
			if (++done % 200 == 0) {
				System.out.println("[worldaudit] loot tables " + done + " of " + tables.size() + ", " + (System.currentTimeMillis() - started) / 1000 + " s");
			}
			String id = key.identifier().toString();
			LootTable table = server.reloadableRegistries().getLootTable(key);
			String path = key.identifier().getPath();
			String source;
			int rolls;
			if (containerTables.containsKey(id)) {
				source = "container table " + id + " in " + String.join(" | ", containerTables.get(id).stream().limit(3).toList());
				rolls = CHEST_ROLLS;
			} else if (tableEntity.containsKey(key)) {
				source = "mob drop " + entityTables.get(key);
				rolls = OTHER_ROLLS;
			} else if (tableBlock.containsKey(key)) {
				source = "block drop " + id;
				rolls = BLOCK_ROLLS;
			} else if (path.startsWith("gameplay/") || path.contains("fishing") || path.startsWith("shearing/") || path.startsWith("brush/")
					|| path.startsWith("equipment/") || path.startsWith("pots/") || path.startsWith("dispensers/") || path.startsWith("harvest/")
					|| path.startsWith("carve/") || path.startsWith("charged_creeper/")) {
				source = "gameplay table " + id;
				rolls = OTHER_ROLLS;
			} else {
				source = "table not seen on a real container: " + id;
				rolls = CHEST_ROLLS / 3;
			}
			LivingEntity mob = null;
			EntityType<?> type = tableEntity.get(key);
			if (type != null) {
				Entity e = type.create(level, EntitySpawnReason.COMMAND);
				mob = e instanceof LivingEntity l ? l : null;
			}
			List<ItemStack> tools = tableBlock.containsKey(key) ? blockTools(level) : java.util.Collections.singletonList(null);
			for (ItemStack tool : tools) {
			LootParams params = params(level, table.getParamSet(), player, mob, tableBlock.get(key), tool);
			if (params == null) {
				notes.add("not rolled (no context for " + table.getParamSet() + "): " + id);
				continue;
			}
			String how = tool == null ? source : source + " with " + toolName(tool);
			for (int i = 0; i < rolls; i++) {
				try {
					for (ItemStack s : table.getRandomItems(params)) {
						addFind(s, how);
					}
				} catch (RuntimeException e) {
					notes.add("roll failed for " + id + ": " + e);
					break;
				}
			}
			}
			rolled++;
		}
		notes.add("loot tables rolled: " + rolled + " of " + tables.size());
	}

	/** A plain pickaxe, a Silk Touch pickaxe and shears: block drops as players mine them. */
	private static List<ItemStack> blockTools(ServerLevel level) {
		ItemStack silk = new ItemStack(Items.NETHERITE_PICKAXE);
		silk.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(net.minecraft.world.item.enchantment.Enchantments.SILK_TOUCH), 1);
		return List.of(new ItemStack(Items.NETHERITE_PICKAXE), silk, new ItemStack(Items.SHEARS));
	}

	private static String toolName(ItemStack tool) {
		return tool.isEnchanted() ? "a silk touch pickaxe" : BuiltInRegistries.ITEM.getKey(tool.getItem()).getPath().replace('_', ' ');
	}

	private static LootParams params(ServerLevel level, ContextKeySet set, FakePlayer player, LivingEntity mob, Block block, ItemStack blockTool) {
		Vec3 origin = new Vec3(0.5, 64, 0.5);
		LootParams.Builder b = new LootParams.Builder(level).withLuck(0.0F);
		for (ContextKey<?> k : set.allowed()) {
			if (k == LootContextParams.ORIGIN) {
				b.withParameter(LootContextParams.ORIGIN, origin);
			} else if (k == LootContextParams.THIS_ENTITY) {
				Entity self = mob != null ? mob : set == LootContextParamSets.FISHING ? new FishingHook(player, level, 0, 0) : player;
				b.withParameter(LootContextParams.THIS_ENTITY, self);
			} else if (k == LootContextParams.LAST_DAMAGE_PLAYER) {
				b.withParameter(LootContextParams.LAST_DAMAGE_PLAYER, player);
			} else if (k == LootContextParams.ATTACKING_ENTITY) {
				b.withParameter(LootContextParams.ATTACKING_ENTITY, player);
			} else if (k == LootContextParams.DIRECT_ATTACKING_ENTITY) {
				b.withParameter(LootContextParams.DIRECT_ATTACKING_ENTITY, player);
			} else if (k == LootContextParams.DAMAGE_SOURCE) {
				b.withParameter(LootContextParams.DAMAGE_SOURCE, level.damageSources().playerAttack(player));
			} else if (k == LootContextParams.TOOL) {
				ItemStack tool = set == LootContextParamSets.FISHING ? new ItemStack(Items.FISHING_ROD)
						: set == LootContextParamSets.ARCHAEOLOGY ? new ItemStack(Items.BRUSH) : blockTool != null ? blockTool : new ItemStack(Items.NETHERITE_PICKAXE);
				b.withParameter(LootContextParams.TOOL, tool);
			} else if (k == LootContextParams.BLOCK_STATE) {
				b.withParameter(LootContextParams.BLOCK_STATE, (block != null ? block : net.minecraft.world.level.block.Blocks.STONE).defaultBlockState());
			} else if (k == LootContextParams.INTERACTING_ENTITY) {
				b.withParameter(LootContextParams.INTERACTING_ENTITY, player);
			} else if (k == LootContextParams.TARGET_ENTITY) {
				b.withParameter(LootContextParams.TARGET_ENTITY, mob != null ? mob : player);
			}
		}
		try {
			return b.create(set);
		} catch (RuntimeException e) {
			return null;
		}
	}

	// ---- trades

	private void trades(MinecraftServer server) {
		ServerLevel level = server.overworld();
		var professions = server.registryAccess().lookupOrThrow(Registries.VILLAGER_PROFESSION);
		List<Holder.Reference<VillagerType>> types = server.registryAccess().lookupOrThrow(Registries.VILLAGER_TYPE).listElements().toList();
		for (var prof : professions.listElements().toList()) {
			for (int lvl = 1; lvl <= 5; lvl++) {
				for (int i = 0; i < TRADE_ROLLS; i++) {
					Villager v = (Villager) net.minecraft.world.entity.EntityTypes.VILLAGER.create(level, EntitySpawnReason.COMMAND);
					if (v == null) {
						continue;
					}
					v.setVillagerData(v.getVillagerData().withProfession(prof).withLevel(lvl).withType(types.get(i % types.size())));
					offers(v, "trade: " + prof.key().identifier().getPath() + " level " + lvl);
					v.discard();
				}
			}
		}
		for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
			if (type == net.minecraft.world.entity.EntityTypes.VILLAGER) {
				continue;
			}
			for (int i = 0; i < TRADE_ROLLS * 5; i++) {
				Entity e = type.create(level, EntitySpawnReason.COMMAND);
				if (!(e instanceof AbstractVillager trader)) {
					break;
				}
				offers(trader, "trade: " + key(type));
				e.discard();
			}
		}
	}

	private void offers(AbstractVillager trader, String source) {
		for (MerchantOffer offer : trader.getOffers()) {
			addFind(offer.getResult(), source);
		}
	}

	// ---- crafting: closure over every recipe from what was found plus every vanilla item

	private void crafting(MinecraftServer server) {
		ServerLevel level = server.overworld();
		Set<Item> have = new HashSet<>();
		for (Item item : BuiltInRegistries.ITEM) {
			Identifier id = BuiltInRegistries.ITEM.getKey(item);
			if (id.getNamespace().equals("minecraft") || found.containsKey(id.toString())) {
				have.add(item);
			}
		}
		var context = SlotDisplayContext.fromLevel(level);
		List<RecipeHolder<?>> recipes = new ArrayList<>(server.getRecipeManager().getRecipes());
		boolean grew = true;
		Set<RecipeHolder<?>> used = new HashSet<>();
		while (grew) {
			grew = false;
			for (RecipeHolder<?> r : recipes) {
				if (used.contains(r)) {
					continue;
				}
				var placement = r.value().placementInfo();
				if (placement.isImpossibleToPlace() && r.value().display().isEmpty()) {
					continue;
				}
				boolean ok = true;
				for (Ingredient ing : placement.ingredients()) {
					if (ing.items().noneMatch(h -> have.contains(h.value()))) {
						ok = false;
						break;
					}
				}
				if (!ok) {
					continue;
				}
				used.add(r);
				for (RecipeDisplay d : r.value().display()) {
					for (ItemStack s : d.result().resolveForStacks(context)) {
						if (!s.isEmpty()) {
							addFind(s, "crafted: " + r.id().identifier());
							grew |= have.add(s.getItem());
						}
					}
				}
			}
		}
		for (RecipeHolder<?> r : recipes) {
			if (r.value().display().isEmpty() && ours(r.id().identifier())) {
				notes.add("special recipe (no display, not followed): " + r.id().identifier());
			}
		}
	}

	// ---- finds

	private static final Pattern FIELD = Pattern.compile("\\b(effect|tier|form|variant|kind|type|size)=([^,\\]\\)]+)");

	private void addFind(ItemStack stack, String source) {
		if (stack == null || stack.isEmpty()) {
			return;
		}
		Identifier id = BuiltInRegistries.ITEM.getKey(stack.getItem());
		add(id.toString(), source);
		for (var k : List.of(DataComponents.STORED_ENCHANTMENTS, DataComponents.ENCHANTMENTS)) {
			ItemEnchantments e = stack.get(k);
			if (e != null) {
				for (Holder<Enchantment> h : e.keySet()) {
					String ench = h.unwrapKey().map(x -> x.identifier().toString()).orElse("?");
					add("enchantment " + ench + (k == DataComponents.STORED_ENCHANTMENTS ? " (book)" : " (on " + id.getPath() + ")"), source);
				}
			}
		}
		var potion = stack.get(DataComponents.POTION_CONTENTS);
		if (potion != null && potion.potion().isPresent()) {
			add(id + " of " + potion.potion().get().unwrapKey().map(x -> x.identifier().toString()).orElse("?"), source);
		}
		for (TypedDataComponent<?> c : stack.getComponents()) {
			Identifier type = BuiltInRegistries.DATA_COMPONENT_TYPE.getKey(c.type());
			if (type == null || !ours(type)) {
				continue;
			}
			StringBuilder variant = new StringBuilder();
			Matcher m = FIELD.matcher(String.valueOf(c.value()));
			while (m.find()) {
				String v = m.group(2);
				int at = v.lastIndexOf(" / ");
				variant.append(variant.isEmpty() ? "" : " ").append(m.group(1)).append('=').append(at >= 0 ? v.substring(at + 3) : v);
			}
			add(id + " {" + type.getPath() + (variant.isEmpty() ? "" : ": " + variant) + "}", source);
		}
	}

	private void add(String key, String source) {
		Set<String> s = found.computeIfAbsent(key, k -> new TreeSet<>());
		if (s.size() < 12) {
			s.add(source);
		}
	}

	private static String key(EntityType<?> type) {
		return BuiltInRegistries.ENTITY_TYPE.getKey(type).toString();
	}

	private static String key(net.minecraft.world.level.block.entity.BlockEntityType<?> type) {
		Identifier id = BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(type);
		return id == null ? "?" : id.getPath();
	}

	// ---- report

	private void write(MinecraftServer server) {
		Map<String, Object> out = new TreeMap<>();
		Map<String, Object> ourItems = new TreeMap<>();
		for (Item item : BuiltInRegistries.ITEM) {
			Identifier id = BuiltInRegistries.ITEM.getKey(item);
			if (ours(id)) {
				ourItems.put(id.toString(), found.getOrDefault(id.toString(), Set.of()));
			}
		}
		Map<String, Object> ourEnchantments = new TreeMap<>();
		for (var e : server.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).entrySet()) {
			Identifier id = e.getKey().identifier();
			if (ours(id)) {
				Set<String> any = new TreeSet<>();
				found.forEach((k, v) -> {
					if (k.startsWith("enchantment " + id + " ")) {
						any.add(k.substring(("enchantment " + id).length()).trim() + ": " + String.join(" | ", v.stream().limit(3).toList()));
					}
				});
				ourEnchantments.put(id.toString(), any);
			}
		}
		Map<String, Object> ourEntities = new TreeMap<>();
		for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
			if (ours(BuiltInRegistries.ENTITY_TYPE.getKey(type))) {
				String k = key(type);
				Map<String, Object> how = new TreeMap<>();
				how.put("seen", entitiesSeen.getOrDefault(k, Set.of()).stream().limit(5).toList());
				how.put("natural", naturalSpawns.getOrDefault(k, Set.of()).stream().limit(8).toList());
				ourEntities.put(k, how);
			}
		}
		Map<String, Object> ourBlocks = new TreeMap<>();
		for (Block block : BuiltInRegistries.BLOCK) {
			Identifier id = BuiltInRegistries.BLOCK.getKey(block);
			if (ours(id)) {
				ourBlocks.put(id.toString(), blocksSeen.getOrDefault(id.toString(), Set.of()).stream().limit(5).toList());
			}
		}
		Map<String, Object> variants = new TreeMap<>();
		found.forEach((k, v) -> {
			if (k.contains(" {") || k.contains(" of ")) {
				variants.put(k, v);
			}
		});
		out.put("items", ourItems);
		out.put("enchantments", ourEnchantments);
		out.put("entities", ourEntities);
		out.put("blocks_in_world", ourBlocks);
		out.put("structures", structures);
		out.put("container_tables", containerTables);
		out.put("variants", variants);
		out.put("notes", notes);
		Map<String, Object> wander = new TreeMap<>();
		siteCounts.forEach((k, v) -> wander.put(k, v[0] + " found, first in " + siteFirst.get(k)));
		out.put("wander_sites", wander);
		out.put("namespaces", namespaces);
		try {
			Path dir = server.getServerDirectory().resolve("worldaudit");
			Files.createDirectories(dir);
			Files.writeString(dir.resolve("report.json"), new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(out));
			Map<String, Object> all = new TreeMap<>(found);
			Files.writeString(dir.resolve("all-finds.json"), new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(all));
		} catch (IOException e) {
			throw new RuntimeException(e);
		}
	}

	@SuppressWarnings("unused")
	private static String lower(String s) {
		return s.toLowerCase(Locale.ROOT);
	}
}
