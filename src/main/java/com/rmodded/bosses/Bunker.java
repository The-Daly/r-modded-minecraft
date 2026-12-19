package com.rmodded.bosses;

import com.mojang.serialization.MapCodec;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.*;

/** Military bunker compound: the Iron Commander's yard. */
public final class Bunker extends Structure {
    static final MapCodec<Bunker> CODEC=simpleCodec(Bunker::new);
    static final int MAX_SLOPE=5;
    public Bunker(StructureSettings settings) { super(settings); }
    @Override public StructureType<?> type() { return BossesModule.BUNKER_TYPE.get(); }
    private static int ground(GenerationContext c,int x,int z) {
        return c.chunkGenerator().getFirstOccupiedHeight(x,z,Heightmap.Types.OCEAN_FLOOR_WG,c.heightAccessor(),c.randomState());
    }
    @Override public Optional<GenerationStub> findGenerationPoint(GenerationContext c) {
        int x=c.chunkPos().getMiddleBlockX(), z=c.chunkPos().getMiddleBlockZ();
        int y=ground(c,x,z);
        int r=BunkerPiece.R;
        if(y<c.chunkGenerator().getSeaLevel() || y-BunkerPiece.FOUNDATION<c.heightAccessor().getMinBuildHeight() || y+20>=c.heightAccessor().getMaxBuildHeight()) return Optional.empty();
        for(int dx=-r;dx<=r;dx+=r) for(int dz=-r;dz<=r;dz+=r) if(Math.abs(ground(c,x+dx,z+dz)-y)>MAX_SLOPE) return Optional.empty();
        // The new outer terrace tolerates gentle terrain variation within its foundation depth.
        for(int dx=-21;dx<=21;dx+=21) for(int dz=-21;dz<=21;dz+=21) {
            int outer=ground(c,x+dx,z+dz);
            if(Math.abs(outer-y)>8) return Optional.empty();
        }
        var center=new BlockPos(x,y,z);
        var piece=new BunkerPiece(center,c.random().nextLong());
        return Optional.of(new GenerationStub(center,b->b.addPiece(piece)));
    }
}
