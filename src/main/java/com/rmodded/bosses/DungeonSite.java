package com.rmodded.bosses;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
/** Coarse terrain envelope for larger land sites. Avoid deep water and steep cliffs. */
final class DungeonSite {
    static boolean land(Structure.GenerationContext c,int x,int y,int z,int radius,int depth,int height) {
        if(y-depth<c.heightAccessor().getMinBuildHeight() || y+height>=c.heightAccessor().getMaxBuildHeight()) return false;
        int sea=c.chunkGenerator().getSeaLevel();
        for(int dx:new int[]{-radius,-radius/2,0,radius/2,radius})
            for(int dz:new int[]{-radius,-radius/2,0,radius/2,radius}){
                int h=c.chunkGenerator().getFirstOccupiedHeight(x+dx,z+dz,Heightmap.Types.OCEAN_FLOOR_WG,c.heightAccessor(),c.randomState());
                if(h<sea-1 || h<y-depth+2 || h>y+8) return false;
            }
        return true;
    }
}
