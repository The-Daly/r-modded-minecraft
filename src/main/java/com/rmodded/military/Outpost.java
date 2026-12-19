package com.rmodded.military;

import com.mojang.serialization.MapCodec;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.*;

public final class Outpost extends Structure {
    static final MapCodec<Outpost> CODEC = simpleCodec(Outpost::new);
    public Outpost(StructureSettings settings) { super(settings); }
    @Override public StructureType<?> type() { return MilitaryModule.TYPE.get(); }

    private static int ground(GenerationContext c,int x,int z) {
        return c.chunkGenerator().getFirstOccupiedHeight(x,z,Heightmap.Types.OCEAN_FLOOR_WG,
            c.heightAccessor(),c.randomState());
    }

    @Override public Optional<GenerationStub> findGenerationPoint(GenerationContext c) {
        int x=c.chunkPos().getMiddleBlockX(), z=c.chunkPos().getMiddleBlockZ();
        int y=ground(c,x,z);
        if(y-8<c.heightAccessor().getMinBuildHeight() || y+16>=c.heightAccessor().getMaxBuildHeight()) return Optional.empty();
        boolean fort=c.random().nextInt(8)==0;
        int r=fort?16:12;
        int stride=fort?8:6;
        for(int dx=-r;dx<=r;dx+=stride) for(int dz=-r;dz<=r;dz+=stride) {
            int h=ground(c,x+dx,z+dz);
            if(h<c.chunkGenerator().getSeaLevel() || Math.abs(h-y)>4) return Optional.empty();
        }
        var center=new BlockPos(x,y,z);
        var piece=new Camp(center,fort,c.random().nextLong());
        return Optional.of(new GenerationStub(center,builder->builder.addPiece(piece)));
    }
}
