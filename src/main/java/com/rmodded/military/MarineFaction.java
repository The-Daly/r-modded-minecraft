package com.rmodded.military;

import com.rmodded.RModded;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.core.registries.Registries;

/** Known fictional faction identities (see docs/PROJECT_REMMY.md).
 * The synced index selects uniforms on the client; unknown saved identities
 * keep their id but render and equip like the American baseline.
 */
final class MarineFaction {
    private MarineFaction() {}

    static final ResourceLocation AMERICAN=Marine.AMERICAN;
    static final ResourceLocation RUSSIAN=RModded.id("russian_expeditionary");
    static final ResourceLocation FREE_COMPANY=RModded.id("free_company");
    /** Index order is part of the network format; append only. */
    static final List<ResourceLocation> KNOWN=List.of(AMERICAN,RUSSIAN,FREE_COMPANY);

    private static final TagKey<Biome> COLD=TagKey.create(Registries.BIOME,ResourceLocation.parse("c:is_cold"));
    private static final TagKey<Biome> DRY=TagKey.create(Registries.BIOME,ResourceLocation.parse("c:is_dry"));

    static int index(ResourceLocation faction) {
        int i=KNOWN.indexOf(faction);
        return Math.max(i,0);
    }

    static ResourceLocation byIndex(int index) {
        return index>=0 && index<KNOWN.size()?KNOWN.get(index):AMERICAN;
    }

    /** Texture name stem; the American baseline keeps its original files. */
    static String textureStem(int index) {
        return index<=0 || index>=KNOWN.size()?"marine_":"marine_"+KNOWN.get(index).getPath()+"_";
    }

    /** Regional weighting for expanded patrols. Pure so tests can cover every branch. */
    static ResourceLocation choose(boolean cold,boolean dry,int roll) {
        if(cold) return roll<55?RUSSIAN:roll<85?AMERICAN:FREE_COMPANY;
        if(dry) return roll<50?FREE_COMPANY:roll<80?AMERICAN:RUSSIAN;
        return roll<70?AMERICAN:roll<85?FREE_COMPANY:RUSSIAN;
    }

    static ResourceLocation forRegion(ServerLevel level,BlockPos pos,RandomSource random) {
        var biome=level.getBiome(pos);
        return choose(biome.is(COLD) || biome.is(BiomeTags.SPAWNS_COLD_VARIANT_FROGS),
            biome.is(DRY) || biome.is(BiomeTags.IS_BADLANDS),random.nextInt(100));
    }
}
