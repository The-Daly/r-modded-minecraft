package com.rmodded.bosses;

import com.mojang.serialization.MapCodec;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.*;

/** Volcanic fortress: the Cinder Titan's forge arena. */
public final class Fortress extends Structure {
    static final MapCodec<Fortress> CODEC=simpleCodec(Fortress::new);
    static final int MAX_SLOPE=6;
    public Fortress(StructureSettings settings) { super(settings); }
    @Override public StructureType<?> type() { return BossesModule.FORTRESS_TYPE.get(); }
    private static int ground(GenerationContext c,int x,int z) {
        return c.chunkGenerator().getFirstOccupiedHeight(x,z,Heightmap.Types.OCEAN_FLOOR_WG,c.heightAccessor(),c.randomState());
    }
    @Override public Optional<GenerationStub> findGenerationPoint(GenerationContext c) {
        int x=c.chunkPos().getMiddleBlockX(), z=c.chunkPos().getMiddleBlockZ();
        int y=ground(c,x,z);
        int r=FortressPiece.R;
        if(y<c.chunkGenerator().getSeaLevel() || y-FortressPiece.FOUNDATION<c.heightAccessor().getMinBuildHeight() || y+28>=c.heightAccessor().getMaxBuildHeight()) return Optional.empty();
        for(int dx=-r;dx<=r;dx+=r) for(int dz=-r;dz<=r;dz+=r) if(Math.abs(ground(c,x+dx,z+dz)-y)>MAX_SLOPE) return Optional.empty();
        if(!DungeonSite.land(c,x,y,z,FortressPiece.V4_RADIUS,FortressPiece.V4_DEPTH,FortressPiece.V4_HEIGHT)) return Optional.empty();
        var center=new BlockPos(x,y,z);
        var piece=new FortressPiece(center,c.random().nextLong());
        return Optional.of(new GenerationStub(center,b->b.addPiece(piece)));
    }
}
