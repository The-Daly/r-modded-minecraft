package com.rmodded.guide;

import com.mojang.serialization.MapCodec;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.*;

/** Abandoned Project REMMY greenhouse laboratory (environmental storytelling site). */
public final class Laboratory extends Structure {
    static final MapCodec<Laboratory> CODEC=simpleCodec(Laboratory::new);
    static final int RADIUS=12, MAX_SLOPE=4;

    public Laboratory(StructureSettings settings) { super(settings); }
    @Override public StructureType<?> type() { return GuideModule.LAB_TYPE.get(); }

    private static int ground(GenerationContext c,int x,int z) {
        return c.chunkGenerator().getFirstOccupiedHeight(x,z,Heightmap.Types.OCEAN_FLOOR_WG,c.heightAccessor(),c.randomState());
    }

    @Override public Optional<GenerationStub> findGenerationPoint(GenerationContext c) {
        int x=c.chunkPos().getMiddleBlockX(), z=c.chunkPos().getMiddleBlockZ();
        int y=ground(c,x,z);
        if(y-8<c.heightAccessor().getMinBuildHeight() || y+12>=c.heightAccessor().getMaxBuildHeight()) return Optional.empty();
        int sea=c.chunkGenerator().getSeaLevel();
        for(int dx=-RADIUS;dx<=RADIUS;dx+=RADIUS) for(int dz=-RADIUS;dz<=RADIUS;dz+=RADIUS) {
            int h=ground(c,x+dx,z+dz);
            if(h<sea || Math.abs(h-y)>MAX_SLOPE) return Optional.empty();
        }
        var center=new BlockPos(x,y,z);
        var piece=new LabSite(center,c.random().nextLong());
        return Optional.of(new GenerationStub(center,builder->builder.addPiece(piece)));
    }
}
