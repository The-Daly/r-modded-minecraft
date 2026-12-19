package com.rmodded.bosses;

import com.rmodded.RModded;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import static net.minecraft.world.level.block.Blocks.*;

/** y=0 is the surface. The sealed nest cavern spans x,z in [-HALL,HALL], floor at FLOOR, ceiling at CEILING;
 * a scaffold shaft at (0, SHAFT_Z) climbs to a timbered shaft head.
 */
final class MinePiece extends StructurePiece {
    static final int HALL=11, FLOOR=-22, CEILING=-14, SHAFT_Z=9;
    static final int V4_RADIUS=45, V4_DEPTH=23, V4_HEIGHT=16;
    final long seed;
    final int architecture;
    MinePiece(BlockPos p,long seed) {
        super(BossesModule.MINE_PIECE.get(),0,new BoundingBox(p.getX()-V4_RADIUS,p.getY()-V4_DEPTH,p.getZ()-V4_RADIUS,p.getX()+V4_RADIUS,p.getY()+V4_HEIGHT,p.getZ()+V4_RADIUS));
        this.seed=seed;
        this.architecture=10;
    }
    MinePiece(CompoundTag tag) { super(BossesModule.MINE_PIECE.get(),tag); seed=tag.getLong("Plan"); architecture=tag.getInt("Architecture"); }
    @Override protected void addAdditionalSaveData(StructurePieceSerializationContext ctx,CompoundTag tag) { tag.putLong("Plan",seed); tag.putInt("Architecture",architecture); }
    BlockPos surface() { return boundingBox.getCenter().atY(boundingBox.minY()+(architecture>=4?V4_DEPTH:-FLOOR+1)); }
    BlockPos at(int x,int y,int z) {
        for(int i=0;i<(seed&3);i++) { int a=x; x=-z; z=a; }
        return surface().offset(x,y,z);
    }
    BlockPos nest() { return at(0,FLOOR+1,-4); }
    int cacheZ() { return (int)Math.floorMod(seed>>>3,15L)-7; }
    BlockPos cache() { return at(-HALL-2,FLOOR+1,cacheZ()); }
    BlockPos crack() { return at(-HALL-1,FLOOR+1,cacheZ()); }
    boolean worn(int x,int y,int z,int pct) {
        long h=seed^(x*0x9E3779B97F4A7C15L)^(y*0xC2B2AE3D27D4EB4FL)^(z*0x165667B19E3779F9L);
        h^=h>>>29; h*=0xBF58476D1CE4E5B9L; h^=h>>>32;
        return Math.floorMod(h,100L)<pct;
    }

    @Override public void postProcess(WorldGenLevel world,StructureManager manager,ChunkGenerator generator,
            RandomSource random,BoundingBox clip,ChunkPos chunk,BlockPos origin) {
        java.util.function.BiConsumer<BlockPos,Block> put=(p,b)->{ if(clip.isInside(p)) world.setBlock(p,b.defaultBlockState(),2); };
        for(int x=-HALL-1;x<=HALL+1;x++) for(int z=-HALL-1;z<=HALL+1;z++) for(int y=FLOOR-1;y<=CEILING;y++) {
            boolean shell=Math.abs(x)==HALL+1 || Math.abs(z)==HALL+1 || y==FLOOR-1 || y==CEILING;
            Block b;
            if(shell) b=worn(x,y,z,20)?TUFF:worn(x,y,z,30)?ANDESITE:STONE;
            else if(y==FLOOR) b=worn(x,y,z,25)?GRAVEL:worn(x,y,z,25)?COARSE_DIRT:STONE;
            else b=AIR;
            put.accept(at(x,y,z),b);
        }
        // Timber support frames every four blocks along X, with lanterns and old rails.
        for(int x=-8;x<=8;x+=4) for(int z:new int[]{-HALL,HALL}) {
            for(int y=FLOOR+1;y<CEILING;y++) put.accept(at(x,y,z),DARK_OAK_LOG);
        }
        for(int x=-8;x<=8;x+=4) for(int z=-HALL;z<=HALL;z++) put.accept(at(x,CEILING-1,z),DARK_OAK_PLANKS);
        for(int x=-HALL;x<=HALL;x++) if(!worn(x,0,0,30)) put.accept(at(x,FLOOR+1,6),RAIL);
        for(int sx:new int[]{-1,1}) for(int sz:new int[]{-1,1}) put.accept(at(sx*6,FLOOR+1,sz*7),LANTERN);
        // Webbed corners and an egg-sack nest.
        for(int x=-HALL;x<=HALL;x++) for(int z=-HALL;z<=HALL;z++) {
            int edge=Math.min(HALL-Math.abs(x),HALL-Math.abs(z));
            if(edge<=1 && worn(x,3,z,35)) put.accept(at(x,CEILING-2,z),COBWEB);
        }
        for(int x=-2;x<=2;x++) for(int z=-7;z<=-5;z++) put.accept(at(x,FLOOR,z),worn(x,1,z,50)?SLIME_BLOCK:MOSS_BLOCK);
        // Shaft and timbered head.
        for(int y=CEILING;y<=0;y++) for(int x=-2;x<=2;x++) for(int z=SHAFT_Z-2;z<=SHAFT_Z+2;z++) {
            boolean wall=Math.abs(x)==2 || Math.abs(z-SHAFT_Z)==2;
            if(y==CEILING && !wall) { put.accept(at(x,y,z),AIR); continue; }
            put.accept(at(x,y,z),wall?((Math.abs(x)==2 && Math.abs(z-SHAFT_Z)==2)?DARK_OAK_LOG:STONE):AIR);
        }
        for(int y=FLOOR+1;y<=0;y++) put.accept(at(0,y,SHAFT_Z),SCAFFOLDING);
        for(int sx:new int[]{-1,1}) for(int sz:new int[]{-1,1}) for(int y=1;y<=4;y++) put.accept(at(sx*2,y,SHAFT_Z+sz*2),DARK_OAK_LOG);
        for(int x=-2;x<=2;x++) for(int z=SHAFT_Z-2;z<=SHAFT_Z+2;z++) if(Math.abs(x)==2 || Math.abs(z-SHAFT_Z)==2) put.accept(at(x,5,z),DARK_OAK_SLAB);
        put.accept(at(0,5,SHAFT_Z),CHAIN);
        // Sealed cache behind cracked stone in the west wall.
        int cz=cacheZ();
        for(int dy=-1;dy<=1;dy++) for(int dz=-1;dz<=1;dz++) for(int dx=2;dx<=3;dx++)
            if(!(dx==2 && dy==0 && dz==0)) put.accept(at(-HALL-dx,FLOOR+1+dy,cz+dz),STONE);
        // New production pieces adopt the approved Concept A; saved legacy starts retain their layout.
        if(architecture>=1 && architecture<3) new DungeonArchitecture(world,boundingBox,clip,this::at).mine();
        if(architecture==2) new DungeonArchitecture(world,boundingBox,clip,this::at).mineGrand();
        if(architecture>=3) new DungeonArchitecture(world,boundingBox,clip,this::at).mineV3();
        if(architecture>=4) new DungeonExpansion(world,boundingBox,clip,this::at,architecture>=7).mine();
        if(architecture>=5) new DungeonExpansion(world,boundingBox,clip,this::at,architecture>=7).mineScenery();
        if(architecture>=6) new DungeonExpansion(world,boundingBox,clip,this::at,architecture>=7).mineInterior();
        if(architecture>=8) new DungeonExpansion(world,boundingBox,clip,this::at,true).mineFacade();
        if(architecture>=9) new DungeonExpansion(world,boundingBox,clip,this::at,true).mineLandscape();
        if(architecture>=10) new DungeonExpansion(world,boundingBox,clip,this::at,true).mineCrown();
        if(architecture>=3) {
            var supply=ResourceKey.create(Registries.LOOT_TABLE,net.minecraft.resources.ResourceLocation.withDefaultNamespace("chests/abandoned_mineshaft"));
            if(architecture>=5 && clip.isInside(at(-21,1,26))) createChest(world,clip,random,at(-21,1,26),supply,null);
            if(architecture>=4) {
                if(clip.isInside(at(32,-21,0))) createChest(world,clip,random,at(32,-21,0),supply,null);
                if(clip.isInside(at(-32,-21,29))) createChest(world,clip,random,at(-32,-21,29),supply,null);
                if(clip.isInside(at(-32,-16,19))) createChest(world,clip,random,at(-32,-16,19),supply,null);
                if(clip.isInside(at(36,-21,5))) createChest(world,clip,random,at(36,-21,5),supply,null);
            }
            if(clip.isInside(at(8,-21,7))) createChest(world,clip,random,at(8,-21,7),supply,null);
            if(clip.isInside(at(-8,-21,7))) createChest(world,clip,random,at(-8,-21,7),supply,null);
            if(architecture>=9 && clip.isInside(at(11,1,39))) createChest(world,clip,random,at(11,1,39),supply,null);
        }
        var cache=cache();
        if(clip.isInside(cache)) createChest(world,clip,random,cache,ResourceKey.create(Registries.LOOT_TABLE,RModded.id("chests/mine_cache")),null);
        put.accept(crack(),CRACKED_STONE_BRICKS);
        var home=nest();
        if(clip.isInside(home) && world.getDifficulty()!=net.minecraft.world.Difficulty.PEACEFUL) {
            var boss=BossesModule.BROODMOTHER.get().create(world.getLevel());
            if(boss!=null) { boss.moveTo(home.getBottomCenter()); boss.bind(home); world.addFreshEntity(boss); }
        }
    }
}
