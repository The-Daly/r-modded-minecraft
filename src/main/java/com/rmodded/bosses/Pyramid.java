package com.rmodded.bosses;

import com.mojang.serialization.MapCodec;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.*;

/** Desert pyramid: the Forgotten Pharaoh's tomb. */
public final class Pyramid extends Structure {
    static final MapCodec<Pyramid> CODEC=simpleCodec(Pyramid::new);
    /** Dunes are uneven; the foundation fills up to FOUNDATION blocks below the floor. */
    static final int MAX_SLOPE=7;
    public Pyramid(StructureSettings settings) { super(settings); }
    @Override public StructureType<?> type() { return BossesModule.PYRAMID_TYPE.get(); }
    private static int ground(GenerationContext c,int x,int z) {
        return c.chunkGenerator().getFirstOccupiedHeight(x,z,Heightmap.Types.OCEAN_FLOOR_WG,c.heightAccessor(),c.randomState());
    }
    @Override public Optional<GenerationStub> findGenerationPoint(GenerationContext c) {
        int x=c.chunkPos().getMiddleBlockX(), z=c.chunkPos().getMiddleBlockZ();
        int y=ground(c,x,z);
        if(y<c.chunkGenerator().getSeaLevel() || y-PyramidPiece.FOUNDATION<c.heightAccessor().getMinBuildHeight() || y+18>=c.heightAccessor().getMaxBuildHeight()) return Optional.empty();
        int r=PyramidPiece.R;
        for(int dx=-r;dx<=r;dx+=r) for(int dz=-r;dz<=r;dz+=r) if(Math.abs(ground(c,x+dx,z+dz)-y)>MAX_SLOPE) return Optional.empty();
        // The new outer terrace tolerates gentle terrain variation within its foundation depth.
        for(int dx=-21;dx<=21;dx+=21) for(int dz=-21;dz<=21;dz+=21) {
            int outer=ground(c,x+dx,z+dz);
            if(Math.abs(outer-y)>9) return Optional.empty();
        }
        var center=new BlockPos(x,y,z);
        var piece=new PyramidPiece(center,c.random().nextLong());
        return Optional.of(new GenerationStub(center,b->b.addPiece(piece)));
    }
}
