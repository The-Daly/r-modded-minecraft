package com.rmodded.bosses;

import com.mojang.serialization.MapCodec;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.*;

/** Forest temple: the Hollow Guardian's arena. */
public final class Temple extends Structure {
    static final MapCodec<Temple> CODEC=simpleCodec(Temple::new);
    static final int RADIUS=13, MAX_SLOPE=4;
    public Temple(StructureSettings settings) { super(settings); }
    @Override public StructureType<?> type() { return BossesModule.TEMPLE_TYPE.get(); }
    private static int ground(GenerationContext c,int x,int z) {
        return c.chunkGenerator().getFirstOccupiedHeight(x,z,Heightmap.Types.OCEAN_FLOOR_WG,c.heightAccessor(),c.randomState());
    }
    @Override public Optional<GenerationStub> findGenerationPoint(GenerationContext c) {
        int x=c.chunkPos().getMiddleBlockX(), z=c.chunkPos().getMiddleBlockZ();
        int y=ground(c,x,z);
        if(y-8<c.heightAccessor().getMinBuildHeight() || y+24>=c.heightAccessor().getMaxBuildHeight()) return Optional.empty();
        int sea=c.chunkGenerator().getSeaLevel();
        for(int dx=-RADIUS;dx<=RADIUS;dx+=RADIUS) for(int dz=-RADIUS;dz<=RADIUS;dz+=RADIUS) {
            int h=ground(c,x+dx,z+dz);
            if(h<sea || Math.abs(h-y)>MAX_SLOPE) return Optional.empty();
        }
        // The new outer terrace tolerates gentle terrain variation within its foundation depth.
        for(int dx=-21;dx<=21;dx+=21) for(int dz=-21;dz<=21;dz+=21) {
            int outer=ground(c,x+dx,z+dz);
            if(Math.abs(outer-y)>8) return Optional.empty();
        }
        var center=new BlockPos(x,y,z);
        var piece=new TemplePiece(center,c.random().nextLong());
        return Optional.of(new GenerationStub(center,b->b.addPiece(piece)));
    }
}
