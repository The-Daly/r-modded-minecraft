package com.rmodded.military;

import com.mojang.serialization.MapCodec;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.*;

/** Rare faction headquarters: a walled compound with a commander and a sealed vault. */
public final class Headquarters extends Structure {
    static final MapCodec<Headquarters> CODEC=simpleCodec(Headquarters::new);
    /** Half-width of the compound footprint, in blocks. */
    static final int RADIUS=22;
    /** Maximum height difference tolerated across the footprint before the site is rejected. */
    static final int MAX_SLOPE=5;

    public Headquarters(StructureSettings settings) { super(settings); }
    @Override public StructureType<?> type() { return MilitaryModule.HQ_TYPE.get(); }

    private static int ground(GenerationContext c,int x,int z) {
        return c.chunkGenerator().getFirstOccupiedHeight(x,z,Heightmap.Types.OCEAN_FLOOR_WG,
            c.heightAccessor(),c.randomState());
    }

    @Override public Optional<GenerationStub> findGenerationPoint(GenerationContext c) {
        int x=c.chunkPos().getMiddleBlockX(), z=c.chunkPos().getMiddleBlockZ();
        int y=ground(c,x,z);
        if(y-10<c.heightAccessor().getMinBuildHeight() || y+16>=c.heightAccessor().getMaxBuildHeight()) return Optional.empty();
        int sea=c.chunkGenerator().getSeaLevel();
        for(int dx=-RADIUS;dx<=RADIUS;dx+=RADIUS/2) for(int dz=-RADIUS;dz<=RADIUS;dz+=RADIUS/2) {
            int h=ground(c,x+dx,z+dz);
            if(h<sea || Math.abs(h-y)>MAX_SLOPE) return Optional.empty();
        }
        var center=new BlockPos(x,y,z);
        var piece=new Compound(center,c.random().nextLong());
        return Optional.of(new GenerationStub(center,builder->builder.addPiece(piece)));
    }
}
