package furtivium.world.gen;

import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.Identifier;
import net.minecraft.world.biome.Biome;

public final class ModBiomeTags {

    /** Biomes the sculk ruin can generate in. Filled in by ModBiomeTagProvider. */
    public static final TagKey<Biome> HAS_SCULK_RUIN =
            TagKey.of(RegistryKeys.BIOME, new Identifier("furtivium", "has_structure/sculk_ruin"));

    private ModBiomeTags() {}
}