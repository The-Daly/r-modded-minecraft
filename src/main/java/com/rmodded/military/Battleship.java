package com.rmodded.military;

import com.mojang.serialization.MapCodec;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.*;

/** Anchored enemy warship at sea. Players sail up, board by the side scaffolds and fight the crew. */
public final class Battleship extends Structure {
    static final MapCodec<Battleship> CODEC=simpleCodec(Battleship::new);
    /** Minimum water depth below sea level under the whole hull, so the keel never meets the floor. */
    static final int MIN_DEPTH=7;

    public Battleship(StructureSettings settings) { super(settings); }
    @Override public StructureType<?> type() { return MilitaryModule.SHIP_TYPE.get(); }

    @Override public Optional<GenerationStub> findGenerationPoint(GenerationContext c) {
        int x=c.chunkPos().getMiddleBlockX(), z=c.chunkPos().getMiddleBlockZ();
        int sea=c.chunkGenerator().getSeaLevel();
        if(sea+16>=c.heightAccessor().getMaxBuildHeight()) return Optional.empty();
        // Check depth across the hull in both orientations, since the plan may rotate.
        for(int a=-Warship.HALF_LENGTH;a<=Warship.HALF_LENGTH;a+=Warship.HALF_LENGTH/2)
            for(int b=-Warship.HALF_WIDTH;b<=Warship.HALF_WIDTH;b+=Warship.HALF_WIDTH) {
                if(sea-floor(c,x+a,z+b)<MIN_DEPTH || sea-floor(c,x+b,z+a)<MIN_DEPTH) return Optional.empty();
            }
        var center=new BlockPos(x,sea,z);
        var piece=new Warship(center,c.random().nextLong());
        return Optional.of(new GenerationStub(center,builder->builder.addPiece(piece)));
    }
    private static int floor(GenerationContext c,int x,int z) {
        return c.chunkGenerator().getFirstOccupiedHeight(x,z,Heightmap.Types.OCEAN_FLOOR_WG,c.heightAccessor(),c.randomState());
    }
}
