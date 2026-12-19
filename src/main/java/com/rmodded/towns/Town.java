package com.rmodded.towns;

import com.mojang.serialization.MapCodec;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.*;

public final class Town extends Structure {
    static final MapCodec<Town> CODEC = simpleCodec(Town::new);
    public Town(StructureSettings settings) { super(settings); }
    @Override public StructureType<?> type() { return TownsModule.TYPE.get(); }

    private static int ground(GenerationContext c,int x,int z) {
        return c.chunkGenerator().getFirstOccupiedHeight(x,z,Heightmap.Types.OCEAN_FLOOR_WG,
            c.heightAccessor(),c.randomState());
    }

    @Override public Optional<GenerationStub> findGenerationPoint(GenerationContext c) {
        int x=c.chunkPos().getMiddleBlockX(), z=c.chunkPos().getMiddleBlockZ();
        int y=ground(c,x,z);
        if(y-8<c.heightAccessor().getMinBuildHeight() || y+28>=c.heightAccessor().getMaxBuildHeight()) return Optional.empty();
        for(int dx=-16;dx<=16;dx+=8) for(int dz=-16;dz<=16;dz+=8) {
            int h=ground(c,x+dx,z+dz);
            if(h<c.chunkGenerator().getSeaLevel() || Math.abs(h-y)>4) return Optional.empty();
        }
        for(int edge:new int[]{-22,22}) for(int a=-22;a<=22;a+=11) {
            for(int h:new int[]{ground(c,x+edge,z+a),ground(c,x+a,z+edge)})
                if(h<c.chunkGenerator().getSeaLevel() || Math.abs(h-y)>5) return Optional.empty();
        }
        int variant=c.random().nextInt(128);
        int[] approaches=new int[4];
        for(int i=0;i<4;i++) {
            int dx=i==1?30:i==3?-30:0, dz=i==0?-30:i==2?30:0;
            if((variant&4)!=0) dx=-dx;
            for(int turn=0;turn<(variant&3);turn++) { int swap=dx; dx=-dz; dz=swap; }
            approaches[i]=ground(c,x+dx,z+dz)-y;
            if(Math.abs(approaches[i])>4 || y+approaches[i]<c.chunkGenerator().getSeaLevel()) return Optional.empty();
        }
        var center=new BlockPos(x,y,z);
        var piece=new District(center,District.choose(c.random().nextInt(100)),variant,approaches);
        return Optional.of(new GenerationStub(center,builder->builder.addPiece(piece)));
    }
}
