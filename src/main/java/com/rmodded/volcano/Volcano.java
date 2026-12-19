package com.rmodded.volcano;

import com.mojang.serialization.MapCodec;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

public final class Volcano extends Structure {
    static final MapCodec<Volcano> CODEC = simpleCodec(Volcano::new);
    public Volcano(StructureSettings settings) { super(settings); }
    @Override public StructureType<?> type() { return VolcanoModule.TYPE.get(); }

    private static int ground(GenerationContext c, int x, int z) {
        return c.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG,
                c.heightAccessor(), c.randomState());
    }

    @Override public Optional<GenerationStub> findGenerationPoint(GenerationContext c) {
        int x = c.chunkPos().getMiddleBlockX(), z = c.chunkPos().getMiddleBlockZ();
        int floor = ground(c,x,z) - 8;
        int height = 100 + c.random().nextInt(31);
        if (floor <= c.heightAccessor().getMinBuildHeight()+12 ||
                floor+height+12 >= c.heightAccessor().getMaxBuildHeight()) return Optional.empty();
        // Reject coastlines and steep sites. Save both tunnel grades so all chunks agree.
        int west = ground(c,x-53,z)-floor, east = ground(c,x+53,z)-floor;
        int sea = c.chunkGenerator().getSeaLevel();
        if (Math.min(west,east)<1 || Math.max(west,east)>17 || floor+Math.min(west,east)<sea) return Optional.empty();
        for (int dx : new int[]{-34,0,34}) for (int dz : new int[]{-34,0,34}) {
            int y = ground(c,x+dx,z+dz);
            if (y<sea || y<floor-8 || y>floor+23) return Optional.empty();
        }
        BlockPos center = new BlockPos(x,floor,z);
        return Optional.of(new GenerationStub(center, builder -> builder.addPiece(new Cone(center,height,west,east))));
    }
}
