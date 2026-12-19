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

/** y=0 is the surface. The hall spans x,z in [-HALL,HALL] with its floor at FLOOR;
 * a scaffold shaft at (0, SHAFT_Z) links it to the ruined shaft head above.
 */
final class HoldPiece extends StructurePiece {
    static final int HALL=10, FLOOR=-18, CEILING=-10, SHAFT_Z=8;
    static final int V4_RADIUS=52, V4_DEPTH=19, V4_HEIGHT=15;
    final long seed;
    final int architecture;
    HoldPiece(BlockPos p,long seed) {
        super(BossesModule.HOLD_PIECE.get(),0,new BoundingBox(p.getX()-V4_RADIUS,p.getY()-V4_DEPTH,p.getZ()-V4_RADIUS,p.getX()+V4_RADIUS,p.getY()+V4_HEIGHT,p.getZ()+V4_RADIUS));
        this.seed=seed;
        this.architecture=10;
    }
    HoldPiece(CompoundTag tag) { super(BossesModule.HOLD_PIECE.get(),tag); seed=tag.getLong("Plan"); architecture=tag.getInt("Architecture"); }
    @Override protected void addAdditionalSaveData(StructurePieceSerializationContext ctx,CompoundTag tag) { tag.putLong("Plan",seed); tag.putInt("Architecture",architecture); }
    BlockPos surface() { return boundingBox.getCenter().atY(boundingBox.minY()+(architecture>=4?V4_DEPTH:-FLOOR+1)); }
    BlockPos at(int x,int y,int z) {
        for(int i=0;i<(seed&3);i++) { int a=x; x=-z; z=a; }
        return surface().offset(x,y,z);
    }
    BlockPos throne() { return at(0,FLOOR+1,-6); }
    int cacheZ() { return (int)Math.floorMod(seed>>>3,13L)-6; }
    /** Sealed alcove behind the cracked brick in the east wall, z picked by seed. */
    BlockPos cache() { return at(HALL+2,FLOOR+1,cacheZ()); }
    BlockPos crack() { return at(HALL+1,FLOOR+1,cacheZ()); }
    boolean worn(int x,int y,int z,int pct) {
        long h=seed^(x*0x9E3779B97F4A7C15L)^(y*0xC2B2AE3D27D4EB4FL)^(z*0x165667B19E3779F9L);
        h^=h>>>29; h*=0xBF58476D1CE4E5B9L; h^=h>>>32;
        return Math.floorMod(h,100L)<pct;
    }

    @Override public void postProcess(WorldGenLevel world,StructureManager manager,ChunkGenerator generator,
            RandomSource random,BoundingBox clip,ChunkPos chunk,BlockPos origin) {
        java.util.function.BiConsumer<BlockPos,Block> put=(p,b)->{ if(clip.isInside(p)) world.setBlock(p,b.defaultBlockState(),2); };
        // Hall shell: solid walls, floor and ceiling so caves and water stay out.
        for(int x=-HALL-1;x<=HALL+1;x++) for(int z=-HALL-1;z<=HALL+1;z++) for(int y=FLOOR-1;y<=CEILING;y++) {
            boolean shell=Math.abs(x)==HALL+1 || Math.abs(z)==HALL+1 || y==FLOOR-1 || y==CEILING;
            Block b;
            if(shell) b=worn(x,y,z,25)?MOSSY_COBBLESTONE:worn(x,y,z,40)?COBBLED_DEEPSLATE:DEEPSLATE_BRICKS;
            else if(y==FLOOR) b=worn(x,y,z,20)?GRAVEL:worn(x,y,z,35)?COBBLED_DEEPSLATE:POLISHED_DEEPSLATE;
            else b=AIR;
            put.accept(at(x,y,z),b);
        }
        // Support pillars and floor lanterns.
        for(int sx:new int[]{-1,1}) for(int sz:new int[]{-1,1}) {
            for(int y=FLOOR+1;y<CEILING;y++) put.accept(at(sx*6,y,sz*5),y%3==0?CHISELED_DEEPSLATE:DEEPSLATE_TILES);
            put.accept(at(sx*6+sx,FLOOR+1,sz*5),LANTERN);
        }
        // Throne dais with a small hoard.
        for(int x=-2;x<=2;x++) for(int z=-9;z<=-5;z++) put.accept(at(x,FLOOR,z),z<=-8?GOLD_BLOCK:POLISHED_BLACKSTONE_BRICKS);
        put.accept(at(0,FLOOR+1,-9),GILDED_BLACKSTONE);
        put.accept(at(-1,FLOOR+1,-9),GILDED_BLACKSTONE);
        put.accept(at(1,FLOOR+1,-9),GILDED_BLACKSTONE);
        for(int sx:new int[]{-1,1}) { put.accept(at(sx*8,FLOOR+1,-8),RAW_GOLD_BLOCK); put.accept(at(sx*8,FLOOR+1,8),COBWEB); }
        // Shaft: 3x3 walled tube with a scaffold column, from the hall up through the surface.
        for(int y=CEILING;y<=0;y++) for(int x=-2;x<=2;x++) for(int z=SHAFT_Z-2;z<=SHAFT_Z+2;z++) {
            boolean wall=Math.abs(x)==2 || Math.abs(z-SHAFT_Z)==2;
            if(y==CEILING && !wall) { put.accept(at(x,y,z),AIR); continue; }
            put.accept(at(x,y,z),wall?(worn(x,y,z,30)?MOSSY_COBBLESTONE:COBBLESTONE):AIR);
        }
        for(int y=FLOOR+1;y<=0;y++) put.accept(at(0,y,SHAFT_Z),SCAFFOLDING);
        // Ruined shaft head on the surface.
        for(int x=-3;x<=3;x++) for(int z=SHAFT_Z-3;z<=SHAFT_Z+3;z++) {
            boolean ring=Math.abs(x)==3 || Math.abs(z-SHAFT_Z)==3;
            if(!ring) continue;
            int h=worn(x,1,z,50)?1:worn(x,2,z,50)?2:3;
            for(int y=1;y<=h;y++) put.accept(at(x,y,z),worn(x,y,z,40)?MOSSY_COBBLESTONE:COBBLESTONE);
        }
        for(int sx:new int[]{-1,1}) for(int y=1;y<=4;y++) put.accept(at(sx*3,y,SHAFT_Z+3),y==4?CHISELED_STONE_BRICKS:STONE_BRICKS);
        // Secret cache behind a cracked brick.
        // New production pieces adopt the approved Concept A; saved legacy starts retain their layout.
        if(architecture>=1 && architecture<3) new DungeonArchitecture(world,boundingBox,clip,this::at).goblin();
        if(architecture==2) new DungeonArchitecture(world,boundingBox,clip,this::at).goblinGrand();
        if(architecture>=3) new DungeonArchitecture(world,boundingBox,clip,this::at).goblinV3();
        if(architecture>=4) new DungeonExpansion(world,boundingBox,clip,this::at,architecture>=7).goblin();
        if(architecture>=5) new DungeonExpansion(world,boundingBox,clip,this::at,architecture>=7).goblinScenery();
        if(architecture>=6) new DungeonExpansion(world,boundingBox,clip,this::at,architecture>=7).goblinInterior();
        if(architecture>=8) new DungeonExpansion(world,boundingBox,clip,this::at,true).goblinFacade();
        if(architecture>=9) new DungeonExpansion(world,boundingBox,clip,this::at,true).goblinLandscape();
        if(architecture>=10) new DungeonExpansion(world,boundingBox,clip,this::at,true).goblinCrown();
        if(architecture>=3) {
            var supply=ResourceKey.create(Registries.LOOT_TABLE,net.minecraft.resources.ResourceLocation.withDefaultNamespace("chests/abandoned_mineshaft"));
            if(architecture>=5 && clip.isInside(at(15,1,25))) createChest(world,clip,random,at(15,1,25),supply,null);
            if(architecture>=4) {
                if(clip.isInside(at(-35,-17,0))) createChest(world,clip,random,at(-35,-17,0),supply,null);
                if(clip.isInside(at(-35,-12,-12))) createChest(world,clip,random,at(-35,-12,-12),supply,null);
                if(clip.isInside(at(35,-17,15))) createChest(world,clip,random,at(35,-17,15),supply,null);
                if(clip.isInside(at(42,-17,23))) createChest(world,clip,random,at(42,-17,23),supply,null);
            }
            if(clip.isInside(at(-8,-17,6))) createChest(world,clip,random,at(-8,-17,6),supply,null);
            if(clip.isInside(at(9,-17,8))) createChest(world,clip,random,at(9,-17,8),supply,null);
            if(architecture>=9 && clip.isInside(at(-6,1,39))) createChest(world,clip,random,at(-6,1,39),supply,null);
        }
        var cache=cache();
        int cz=cacheZ();
        for(int dy=-1;dy<=1;dy++) for(int dz=-1;dz<=1;dz++) for(int dx=2;dx<=3;dx++)
            if(!(dx==2 && dy==0 && dz==0)) put.accept(at(HALL+dx,FLOOR+1+dy,cz+dz),DEEPSLATE_BRICKS);
        if(clip.isInside(cache)) createChest(world,clip,random,cache,ResourceKey.create(Registries.LOOT_TABLE,RModded.id("chests/hold_cache")),null);
        put.accept(crack(),CRACKED_DEEPSLATE_BRICKS);
        // The king.
        var home=throne();
        if(clip.isInside(home) && world.getDifficulty()!=net.minecraft.world.Difficulty.PEACEFUL) {
            var king=BossesModule.GOBLIN_KING.get().create(world.getLevel());
            if(king!=null) {
                king.moveTo(home.getBottomCenter());
                king.bind(home);
                world.addFreshEntity(king);
            }
        }
    }
}
