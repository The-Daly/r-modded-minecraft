package com.rmodded.bosses;

import com.mojang.serialization.MapCodec;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.*;

/** Haunted warship adrift at sea: the Drowned Admiral's deck. */
public final class GhostShip extends Structure {
    static final MapCodec<GhostShip> CODEC=simpleCodec(GhostShip::new);
    static final int MIN_DEPTH=6;
    public GhostShip(StructureSettings settings) { super(settings); }
    @Override public StructureType<?> type() { return BossesModule.GHOST_TYPE.get(); }
    @Override public Optional<GenerationStub> findGenerationPoint(GenerationContext c) {
        int x=c.chunkPos().getMiddleBlockX(), z=c.chunkPos().getMiddleBlockZ();
        int sea=c.chunkGenerator().getSeaLevel();
        for(int a=-GhostPiece.HALF_LENGTH;a<=GhostPiece.HALF_LENGTH;a+=GhostPiece.HALF_LENGTH/2)
            for(int b=-GhostPiece.HALF_WIDTH;b<=GhostPiece.HALF_WIDTH;b+=GhostPiece.HALF_WIDTH)
                if(sea-floor(c,x+a,z+b)<MIN_DEPTH || sea-floor(c,x+b,z+a)<MIN_DEPTH) return Optional.empty();
        var center=new BlockPos(x,sea,z);
        var piece=new GhostPiece(center,c.random().nextLong());
        return Optional.of(new GenerationStub(center,b->b.addPiece(piece)));
    }
    private static int floor(GenerationContext c,int x,int z) {
        return c.chunkGenerator().getFirstOccupiedHeight(x,z,Heightmap.Types.OCEAN_FLOOR_WG,c.heightAccessor(),c.randomState());
    }
}
