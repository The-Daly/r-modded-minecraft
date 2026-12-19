package com.rmodded.casino;

import com.mojang.serialization.MapCodec;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.*;

/** Remy's Big Slot House: a rare two-storey casino on open, fairly flat ground. */
public final class Casino extends Structure {
    static final MapCodec<Casino> CODEC=simpleCodec(Casino::new);
    static final int MAX_SLOPE=6;
    public Casino(StructureSettings settings) { super(settings); }
    @Override public StructureType<?> type() { return CasinoModule.CASINO_TYPE.get(); }
    private static int ground(GenerationContext c,int x,int z) {
        return c.chunkGenerator().getFirstOccupiedHeight(x,z,Heightmap.Types.OCEAN_FLOOR_WG,c.heightAccessor(),c.randomState());
    }
    @Override public Optional<GenerationStub> findGenerationPoint(GenerationContext c) {
        int x=c.chunkPos().getMiddleBlockX(), z=c.chunkPos().getMiddleBlockZ();
        int y=ground(c,x,z);
        int r=CasinoPiece.HALF;
        if(y<c.chunkGenerator().getSeaLevel() || y-CasinoPiece.FOUNDATION<c.heightAccessor().getMinBuildHeight() || y+CasinoPiece.TOP+2>=c.heightAccessor().getMaxBuildHeight()) return Optional.empty();
        for(int dx=-r;dx<=r;dx+=r) for(int dz=-r;dz<=r;dz+=r) if(Math.abs(ground(c,x+dx,z+dz)-y)>MAX_SLOPE) return Optional.empty();
        var center=new BlockPos(x,y,z);
        var piece=new CasinoPiece(center,c.random().nextLong());
        return Optional.of(new GenerationStub(center,b->b.addPiece(piece)));
    }
}
