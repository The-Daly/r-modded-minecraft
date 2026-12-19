package com.rmodded.bosses;

import com.mojang.serialization.MapCodec;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.*;

/** Ice palace: the Frost Matriarch's throne hall. */
public final class IcePalace extends Structure {
    static final MapCodec<IcePalace> CODEC=simpleCodec(IcePalace::new);
    static final int MAX_SLOPE=6;
    public IcePalace(StructureSettings settings) { super(settings); }
    @Override public StructureType<?> type() { return BossesModule.PALACE_TYPE.get(); }
    private static int ground(GenerationContext c,int x,int z) {
        return c.chunkGenerator().getFirstOccupiedHeight(x,z,Heightmap.Types.OCEAN_FLOOR_WG,c.heightAccessor(),c.randomState());
    }
    @Override public Optional<GenerationStub> findGenerationPoint(GenerationContext c) {
        int x=c.chunkPos().getMiddleBlockX(), z=c.chunkPos().getMiddleBlockZ();
        int y=ground(c,x,z);
        int r=PalacePiece.R;
        if(y<c.chunkGenerator().getSeaLevel() || y-PalacePiece.FOUNDATION<c.heightAccessor().getMinBuildHeight() || y+30>=c.heightAccessor().getMaxBuildHeight()) return Optional.empty();
        for(int dx=-r;dx<=r;dx+=r) for(int dz=-r;dz<=r;dz+=r) if(Math.abs(ground(c,x+dx,z+dz)-y)>MAX_SLOPE) return Optional.empty();
        if(!DungeonSite.land(c,x,y,z,PalacePiece.V4_RADIUS,PalacePiece.V4_DEPTH,PalacePiece.V4_HEIGHT)) return Optional.empty();
        var center=new BlockPos(x,y,z);
        var piece=new PalacePiece(center,c.random().nextLong());
        return Optional.of(new GenerationStub(center,b->b.addPiece(piece)));
    }
}
