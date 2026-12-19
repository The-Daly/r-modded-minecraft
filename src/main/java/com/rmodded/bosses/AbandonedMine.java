package com.rmodded.bosses;

import com.mojang.serialization.MapCodec;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.*;

/** Abandoned mine: a timbered shaft head over the Broodmother's nest cavern. */
public final class AbandonedMine extends Structure {
    static final MapCodec<AbandonedMine> CODEC=simpleCodec(AbandonedMine::new);
    public AbandonedMine(StructureSettings settings) { super(settings); }
    @Override public StructureType<?> type() { return BossesModule.MINE_TYPE.get(); }
    private static int ground(GenerationContext c,int x,int z) {
        return c.chunkGenerator().getFirstOccupiedHeight(x,z,Heightmap.Types.OCEAN_FLOOR_WG,c.heightAccessor(),c.randomState());
    }
    @Override public Optional<GenerationStub> findGenerationPoint(GenerationContext c) {
        int x=c.chunkPos().getMiddleBlockX(), z=c.chunkPos().getMiddleBlockZ();
        int y=ground(c,x,z);
        if(y<c.chunkGenerator().getSeaLevel() || y+MinePiece.FLOOR-4<c.heightAccessor().getMinBuildHeight()+8 || y+MinePiece.V4_HEIGHT>=c.heightAccessor().getMaxBuildHeight()) return Optional.empty();
        for(int dx=-3;dx<=3;dx+=3) for(int dz=MinePiece.SHAFT_Z-3;dz<=MinePiece.SHAFT_Z+3;dz+=3)
            if(Math.abs(ground(c,x+dx,z+dz)-y)>3 || Math.abs(ground(c,x+dz,z+dx)-y)>3 || Math.abs(ground(c,x-dx,z-dz)-y)>3 || Math.abs(ground(c,x-dz,z-dx)-y)>3) return Optional.empty();
        var center=new BlockPos(x,y,z);
        var piece=new MinePiece(center,c.random().nextLong());
        return Optional.of(new GenerationStub(center,b->b.addPiece(piece)));
    }
}
