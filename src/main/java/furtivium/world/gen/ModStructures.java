package furtivium.world.gen;

import com.mojang.datafixers.util.Pair;
import net.minecraft.registry.Registerable;
import net.minecraft.registry.RegistryEntryLookup;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.structure.StructureSet;
import net.minecraft.structure.pool.StructurePool;
import net.minecraft.structure.pool.StructurePoolElement;
import net.minecraft.structure.pool.StructurePools;
import net.minecraft.util.Identifier;
import net.minecraft.world.Heightmap;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.GenerationStep;
import net.minecraft.world.gen.StructureTerrainAdaptation;
import net.minecraft.world.gen.chunk.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.gen.chunk.placement.SpreadType;
import net.minecraft.world.gen.heightprovider.ConstantHeightProvider;
import net.minecraft.world.gen.structure.JigsawStructure;
import net.minecraft.world.gen.structure.Structure;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The sculk ruin, described in code. Running datagen turns these into the same JSON files you'd
 * otherwise write by hand: a template pool, the structure, and the structure set (how often it spawns).
 *
 * NOTE: written from memory of the 1.20.1 constructors. If one doesn't match, compare with how vanilla
 * registers a simple jigsaw structure (for example the village or bastion bootstrap classes).
 */
public final class ModStructures {

    // The structure file you saved with the structure block: data/furtivium/structures/sculk_ruin.nbt
    private static final String RUIN_TEMPLATE = "furtivium:sculk_furtivium_lab_spadone_ver";
    private static final String RUIN_TEMPLATE_2 = "furtivium:sculk_furtivium_lab_gladius_ver";
    private static final String RUIN_TEMPLATE_3 = "furtivium:sculk_furtivium_lab_glaive_ver";

    public static final RegistryKey<StructurePool> SCULK_RUIN_POOL = RegistryKey.of(RegistryKeys.TEMPLATE_POOL, id("sculk_ruin/start"));
    public static final RegistryKey<Structure> SCULK_RUIN = RegistryKey.of(RegistryKeys.STRUCTURE, id("sculk_ruin"));
    public static final RegistryKey<StructureSet> SCULK_RUIN_SET = RegistryKey.of(RegistryKeys.STRUCTURE_SET, id("sculk_ruin"));

    public static final RegistryKey<StructurePool> SCULK_RUIN_POOL_2 = RegistryKey.of(RegistryKeys.TEMPLATE_POOL, id("sculk_ruin_2/start"));
    public static final RegistryKey<Structure> SCULK_RUIN_2 = RegistryKey.of(RegistryKeys.STRUCTURE, id("sculk_ruin_2"));
    public static final RegistryKey<StructureSet> SCULK_RUIN_SET_2 = RegistryKey.of(RegistryKeys.STRUCTURE_SET, id("sculk_ruin_2"));

    public static final RegistryKey<StructurePool> SCULK_RUIN_POOL_3 = RegistryKey.of(RegistryKeys.TEMPLATE_POOL, id("sculk_ruin_3/start"));
    public static final RegistryKey<Structure> SCULK_RUIN_3 = RegistryKey.of(RegistryKeys.STRUCTURE, id("sculk_ruin_3"));
    public static final RegistryKey<StructureSet> SCULK_RUIN_SET_3 = RegistryKey.of(RegistryKeys.STRUCTURE_SET, id("sculk_ruin_3"));

    private ModStructures() {}

    /** 1. The template pool: which .nbt files the structure is built from. */
    public static void bootstrapPools(Registerable<StructurePool> context) {
        RegistryEntryLookup<StructurePool> pools = context.getRegistryLookup(RegistryKeys.TEMPLATE_POOL);
        net.minecraft.registry.entry.RegistryEntry<StructurePool> empty = pools.getOrThrow(StructurePools.EMPTY);

        context.register(SCULK_RUIN_POOL, new StructurePool(empty, List.of(Pair.of(StructurePoolElement.ofSingle(RUIN_TEMPLATE), 1)), StructurePool.Projection.RIGID));
        context.register(SCULK_RUIN_POOL_2, new StructurePool(empty, List.of(Pair.of(StructurePoolElement.ofSingle(RUIN_TEMPLATE_2), 1)), StructurePool.Projection.RIGID));
        context.register(SCULK_RUIN_POOL_3, new StructurePool(empty, List.of(Pair.of(StructurePoolElement.ofSingle(RUIN_TEMPLATE_3), 1)), StructurePool.Projection.RIGID));
    }

    /** 2. The structure itself: where it can appear and how it sits on the terrain. */
    public static void bootstrapStructures(Registerable<Structure> context) {
        RegistryEntryLookup<Biome> biomes = context.getRegistryLookup(RegistryKeys.BIOME);
        RegistryEntryLookup<StructurePool> pools = context.getRegistryLookup(RegistryKeys.TEMPLATE_POOL);

        context.register(SCULK_RUIN, new JigsawStructure(
                new Structure.Config(biomes.getOrThrow(ModBiomeTags.HAS_SCULK_RUIN),
                        Map.of(), GenerationStep.Feature.SURFACE_STRUCTURES, StructureTerrainAdaptation.BEARD_THIN),
                pools.getOrThrow(SCULK_RUIN_POOL), Optional.empty(), 1, ConstantHeightProvider.ZERO,
                false, Optional.of(Heightmap.Type.WORLD_SURFACE_WG), 80));

        context.register(SCULK_RUIN_2, new JigsawStructure(
                new Structure.Config(biomes.getOrThrow(ModBiomeTags.HAS_SCULK_RUIN),
                        Map.of(), GenerationStep.Feature.SURFACE_STRUCTURES, StructureTerrainAdaptation.BEARD_THIN),
                pools.getOrThrow(SCULK_RUIN_POOL_2), Optional.empty(), 1, ConstantHeightProvider.ZERO,
                false, Optional.of(Heightmap.Type.WORLD_SURFACE_WG), 80));

        context.register(SCULK_RUIN_3, new JigsawStructure(
                new Structure.Config(biomes.getOrThrow(ModBiomeTags.HAS_SCULK_RUIN),
                        Map.of(), GenerationStep.Feature.SURFACE_STRUCTURES, StructureTerrainAdaptation.BEARD_THIN),
                pools.getOrThrow(SCULK_RUIN_POOL_3), Optional.empty(), 1, ConstantHeightProvider.ZERO,
                false, Optional.of(Heightmap.Type.WORLD_SURFACE_WG), 80));
    }

    /** 3. The structure set: how often and how spread out it is. */
    public static void bootstrapStructureSets(Registerable<StructureSet> context) {
        RegistryEntryLookup<Structure> structures = context.getRegistryLookup(RegistryKeys.STRUCTURE);

        context.register(SCULK_RUIN_SET, new StructureSet(
                structures.getOrThrow(SCULK_RUIN),
                new RandomSpreadStructurePlacement(100, 8, SpreadType.LINEAR, 123456789)));

        context.register(SCULK_RUIN_SET_2, new StructureSet(
                structures.getOrThrow(SCULK_RUIN_2),
                new RandomSpreadStructurePlacement(150, 8, SpreadType.LINEAR, 123456789)));

        context.register(SCULK_RUIN_SET_3, new StructureSet(
                structures.getOrThrow(SCULK_RUIN_3),
                new RandomSpreadStructurePlacement(125, 8, SpreadType.LINEAR, 123456789)));
    }

    // Change "furtivium" if your mod id is different
    private static Identifier id(String path) {
        return new Identifier("furtivium", path);
    }
}