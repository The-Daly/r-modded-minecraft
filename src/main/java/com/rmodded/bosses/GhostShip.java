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
            if(!deepEnough(c,x,z,sea,seed,a,b)) return Optional.empty();
        }
        // The V5 salvage tender sits beyond the main beam; sample its own
        // hull corners, center and gangway in the same rotation as the piece.
        for(int[] p:new int[][]{{-23,17},{-13,17},{-23,23},{-13,23},{-18,20},{-18,16}})
            if(!deepEnough(c,x,z,sea,seed,p[0],p[1])) return Optional.empty();
        var center=new BlockPos(x,sea,z);
        var piece=new GhostPiece(center,seed);
        return Optional.of(new GenerationStub(center,b->b.addPiece(piece)));
    }
    private static boolean deepEnough(GenerationContext c,int x,int z,int sea,long seed,int dx,int dz) {
        for(int i=0;i<(seed&3);i++){int t=dx;dx=-dz;dz=t;}
        return sea-floor(c,x+dx,z+dz)>=MIN_DEPTH;
    }
    private static int floor(GenerationContext c,int x,int z) {
        return c.chunkGenerator().getFirstOccupiedHeight(x,z,Heightmap.Types.OCEAN_FLOOR_WG,c.heightAccessor(),c.randomState());
    }
}
