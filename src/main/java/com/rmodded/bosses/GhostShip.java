package com.rmodded.bosses;

import com.mojang.serialization.MapCodec;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.*;

/** Haunted warship adrift at sea: the Drowned Admiral's deck. */
public final class GhostShip extends Structure {
    static final MapCodec<GhostShip> CODEC=simpleCodec(GhostShip::new);
    static final int MIN_DEPTH=8;
    public GhostShip(StructureSettings settings) { super(settings); }
    @Override public StructureType<?> type() { return BossesModule.GHOST_TYPE.get(); }
    @Override public Optional<GenerationStub> findGenerationPoint(GenerationContext c) {
        int x=c.chunkPos().getMiddleBlockX(), z=c.chunkPos().getMiddleBlockZ();
        int sea=c.chunkGenerator().getSeaLevel();
        if(sea-GhostPiece.V4_DEPTH<c.heightAccessor().getMinBuildHeight() || sea+GhostPiece.V4_HEIGHT>=c.heightAccessor().getMaxBuildHeight()) return Optional.empty();
        long seed=c.random().nextLong();
        for(int a:new int[]{-41,-28,-14,0,14,28,41}) for(int b:new int[]{-13,0,13}) {
            int dx=a,dz=b;
            for(int i=0;i<(seed&3);i++){int t=dx;dx=-dz;dz=t;}
            if(sea-floor(c,x+dx,z+dz)<MIN_DEPTH) return Optional.empty();
        }
        var center=new BlockPos(x,sea,z);
        var piece=new GhostPiece(center,seed);
        return Optional.of(new GenerationStub(center,b->b.addPiece(piece)));
    }
    private static int floor(GenerationContext c,int x,int z) {
        return c.chunkGenerator().getFirstOccupiedHeight(x,z,Heightmap.Types.OCEAN_FLOOR_WG,c.heightAccessor(),c.randomState());
    }
}
