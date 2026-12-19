package com.rmodded.bosses;

import com.mojang.serialization.MapCodec;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.*;

/** Underground goblin stronghold: a ruined shaft head on the surface over the Goblin King's hall. */
public final class GoblinHold extends Structure {
    static final MapCodec<GoblinHold> CODEC=simpleCodec(GoblinHold::new);
    public GoblinHold(StructureSettings settings) { super(settings); }
    @Override public StructureType<?> type() { return BossesModule.HOLD_TYPE.get(); }
    private static int ground(GenerationContext c,int x,int z) {
        return c.chunkGenerator().getFirstOccupiedHeight(x,z,Heightmap.Types.OCEAN_FLOOR_WG,c.heightAccessor(),c.randomState());
    }
    @Override public Optional<GenerationStub> findGenerationPoint(GenerationContext c) {
        int x=c.chunkPos().getMiddleBlockX(), z=c.chunkPos().getMiddleBlockZ();
        int y=ground(c,x,z);
        int sea=c.chunkGenerator().getSeaLevel();
        if(y<sea || y+HoldPiece.FLOOR-4<c.heightAccessor().getMinBuildHeight()+8 || y+HoldPiece.V4_HEIGHT>=c.heightAccessor().getMaxBuildHeight()) return Optional.empty();
        for(int dx=-4;dx<=4;dx+=4) for(int dz=4;dz<=12;dz+=4)
            if(Math.abs(ground(c,x+dx,z+dz)-y)>3 || Math.abs(ground(c,x+dz,z+dx)-y)>3 || Math.abs(ground(c,x-dx,z-dz)-y)>3 || Math.abs(ground(c,x-dz,z-dx)-y)>3) return Optional.empty();
        var center=new BlockPos(x,y,z);
        var piece=new HoldPiece(center,c.random().nextLong());
        return Optional.of(new GenerationStub(center,b->b.addPiece(piece)));
    }
}
