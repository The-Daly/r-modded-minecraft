package com.rmodded.bosses;

import com.mojang.serialization.MapCodec;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.*;

/** Forest temple: the Hollow Guardian's arena. */
public final class Temple extends Structure {
    static final MapCodec<Temple> CODEC=simpleCodec(Temple::new);
    static final int RADIUS=13, MAX_SLOPE=8;
    public Temple(StructureSettings settings) { super(settings); }
    @Override public StructureType<?> type() { return BossesModule.TEMPLE_TYPE.get(); }
    private static int ground(GenerationContext c,int x,int z) {
        return c.chunkGenerator().getFirstOccupiedHeight(x,z,Heightmap.Types.OCEAN_FLOOR_WG,c.heightAccessor(),c.randomState());
    }
    @Override public Optional<GenerationStub> findGenerationPoint(GenerationContext c) {
        int x=c.chunkPos().getMiddleBlockX(), z=c.chunkPos().getMiddleBlockZ();
        int centerGround=ground(c,x,z);
        // A forest clearing can be rolling; anchor near the middle of its local
        // terrain instead of rejecting every small rise from the center sample.
        int[] surface=new int[9]; int n=0;
        for(int dx=-RADIUS;dx<=RADIUS;dx+=RADIUS) for(int dz=-RADIUS;dz<=RADIUS;dz+=RADIUS)
            surface[n++]=ground(c,x+dx,z+dz);
        java.util.Arrays.sort(surface);
        int sea=c.chunkGenerator().getSeaLevel();
        if(surface[0]<sea) return Optional.empty();
        int low=Math.max(centerGround-3,surface[8]-MAX_SLOPE);
        int high=Math.min(centerGround+3,surface[0]+MAX_SLOPE);
        // Solve for a feasible anchor across the expanded site's envelope,
        // keeping DungeonSite's existing terrain safety limits unchanged.
        int radius=TemplePiece.V4_RADIUS;
        for(int dx:new int[]{-radius,-radius/2,0,radius/2,radius})
            for(int dz:new int[]{-radius,-radius/2,0,radius/2,radius}) {
                int h=ground(c,x+dx,z+dz);
                if(h<sea-1) return Optional.empty();
                low=Math.max(low,h-8);
                high=Math.min(high,h+TemplePiece.V4_DEPTH-2);
            }
        if(low>high) return Optional.empty();
        int y=Math.max(low,Math.min(high,surface[4]));
        if(y-8<c.heightAccessor().getMinBuildHeight() || y+24>=c.heightAccessor().getMaxBuildHeight()) return Optional.empty();
        if(!DungeonSite.land(c,x,y,z,TemplePiece.V4_RADIUS,TemplePiece.V4_DEPTH,TemplePiece.V4_HEIGHT)) return Optional.empty();
        var center=new BlockPos(x,y,z);
        var piece=new TemplePiece(center,c.random().nextLong());
        return Optional.of(new GenerationStub(center,b->b.addPiece(piece)));
    }
}
