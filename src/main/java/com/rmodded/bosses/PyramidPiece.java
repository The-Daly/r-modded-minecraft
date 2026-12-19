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

/** Stepped sandstone pyramid (half-base R) with an entrance corridor from +Z into a tomb hall.
 * y=0 is the hall floor at ground level.
 */
final class PyramidPiece extends StructurePiece {
    static final int R=14, HALL=6, HALL_HEIGHT=6, FOUNDATION=9;
    static final int V4_RADIUS=55, V4_DEPTH=16, V4_HEIGHT=26;
    final long seed;
    final int architecture;
    PyramidPiece(BlockPos p,long seed) {
        super(BossesModule.PYRAMID_PIECE.get(),0,new BoundingBox(p.getX()-V4_RADIUS,p.getY()-V4_DEPTH,p.getZ()-V4_RADIUS,p.getX()+V4_RADIUS,p.getY()+V4_HEIGHT,p.getZ()+V4_RADIUS));
        this.seed=seed;
        this.architecture=10;
    }
    PyramidPiece(CompoundTag tag) { super(BossesModule.PYRAMID_PIECE.get(),tag); seed=tag.getLong("Plan"); architecture=tag.getInt("Architecture"); }
    @Override protected void addAdditionalSaveData(StructurePieceSerializationContext ctx,CompoundTag tag) { tag.putLong("Plan",seed); tag.putInt("Architecture",architecture); }
    BlockPos center() { return boundingBox.getCenter().atY(boundingBox.minY()+(architecture>=4?V4_DEPTH:FOUNDATION)); }
    BlockPos at(int x,int y,int z) {
        for(int i=0;i<(seed&3);i++) { int a=x; x=-z; z=a; }
        return center().offset(x,y,z);
    }
    BlockPos sarcophagus() { return at(0,1,-3); }
    /** Cache sealed inside the west wall behind a chiseled block, z by seed. */
    int cacheZ() { return (int)Math.floorMod(seed>>>4,9L)-4; }
    BlockPos cache() { return at(-HALL-2,1,cacheZ()); }
    BlockPos marker() { return at(-HALL-1,1,cacheZ()); }

    @Override public void postProcess(WorldGenLevel world,StructureManager manager,ChunkGenerator generator,
            RandomSource random,BoundingBox clip,ChunkPos chunk,BlockPos origin) {
        java.util.function.BiConsumer<BlockPos,Block> put=(p,b)->{ if(clip.isInside(p)) world.setBlock(p,b.defaultBlockState(),2); };
        for(int x=-R;x<=R;x++) for(int z=-R;z<=R;z++) {
            if(!clip.isInside(at(x,0,z))) continue;
            for(int y=-1;y>=-FOUNDATION;y--) {
                var p=at(x,y,z);
                if(world.getBlockState(p).isSolidRender(world,p)) break;
                put.accept(p,SANDSTONE);
            }
            int ring=Math.max(Math.abs(x),Math.abs(z));
            int top=R-ring;                         // stepped: one layer per ring
            for(int y=0;y<=top;y++) put.accept(at(x,y,z),y==top?(top%3==0?CUT_SANDSTONE:SMOOTH_SANDSTONE):SANDSTONE);
            for(int y=top+1;y<=R+2;y++) put.accept(at(x,y,z),AIR);
        }
        put.accept(at(0,R,0),GOLD_BLOCK);
        // Tomb hall and corridor.
        for(int x=-HALL;x<=HALL;x++) for(int z=-HALL;z<=HALL;z++) {
            put.accept(at(x,0,z),(x+z)%2==0?CHISELED_SANDSTONE:SMOOTH_SANDSTONE);
            for(int y=1;y<=HALL_HEIGHT;y++) put.accept(at(x,y,z),AIR);
            put.accept(at(x,HALL_HEIGHT+1,z),CUT_SANDSTONE);
        }
        for(int z=HALL+1;z<=R;z++) for(int x=-1;x<=1;x++) {
            for(int y=1;y<=3;y++) put.accept(at(x,y,z),AIR);
            put.accept(at(x,0,z),SMOOTH_SANDSTONE);
        }
        // Pillars with orange glazed caps, floor lanterns, sarcophagus dais.
        for(int sx:new int[]{-1,1}) for(int sz:new int[]{-1,1}) {
            for(int y=1;y<=HALL_HEIGHT;y++) put.accept(at(sx*4,y,sz*4),y==HALL_HEIGHT?ORANGE_TERRACOTTA:CUT_SANDSTONE);
            put.accept(at(sx*5,1,sz*5),LANTERN);
        }
        for(int x=-1;x<=1;x++) for(int z=-5;z<=-2;z++) put.accept(at(x,0,z),z<=-4?GOLD_BLOCK:BLUE_TERRACOTTA);
        put.accept(at(0,1,-5),CHISELED_SANDSTONE);
        // Sealed cache.
        int cz=cacheZ();
        for(int dy=-1;dy<=1;dy++) for(int dz=-1;dz<=1;dz++) for(int dx=2;dx<=3;dx++)
            if(!(dx==2 && dy==0 && dz==0)) put.accept(at(-HALL-dx,1+dy,cz+dz),SANDSTONE);
        // New production pieces adopt the approved Concept A; saved legacy starts retain their layout.
        if(architecture>=1 && architecture<3) new DungeonArchitecture(world,boundingBox,clip,this::at).pyramid();
        if(architecture==2) new DungeonArchitecture(world,boundingBox,clip,this::at).pyramidGrand();
        if(architecture>=3) new DungeonArchitecture(world,boundingBox,clip,this::at).pyramidV3();
        if(architecture>=4) new DungeonExpansion(world,boundingBox,clip,this::at,architecture>=7).pyramid();
        if(architecture>=5) new DungeonExpansion(world,boundingBox,clip,this::at,architecture>=7).pyramidScenery();
        if(architecture>=6) new DungeonExpansion(world,boundingBox,clip,this::at,architecture>=7).pyramidInterior();
        if(architecture>=8) new DungeonExpansion(world,boundingBox,clip,this::at,true).pyramidFacade();
        if(architecture>=9) new DungeonExpansion(world,boundingBox,clip,this::at,true).pyramidLandscape();
        if(architecture>=10) new DungeonExpansion(world,boundingBox,clip,this::at,true).pyramidCrown();
        if(architecture>=3) {
            var supply=ResourceKey.create(Registries.LOOT_TABLE,net.minecraft.resources.ResourceLocation.withDefaultNamespace("chests/desert_pyramid"));
            if(architecture>=5 && clip.isInside(at(17,1,41))) createChest(world,clip,random,at(17,1,41),supply,null);
            if(architecture>=4) {
                if(clip.isInside(at(-35,1,24))) createChest(world,clip,random,at(-35,1,24),supply,null);
                if(clip.isInside(at(35,1,30))) createChest(world,clip,random,at(35,1,30),supply,null);
                if(clip.isInside(at(35,9,28))) createChest(world,clip,random,at(35,9,28),supply,null);
                if(clip.isInside(at(40,9,34))) createChest(world,clip,random,at(40,9,34),supply,null);
            }
            if(clip.isInside(at(-12,1,16))) createChest(world,clip,random,at(-12,1,16),supply,null);
            if(clip.isInside(at(12,1,16))) createChest(world,clip,random,at(12,1,16),supply,null);
            if(architecture>=9 && clip.isInside(at(-36,1,45))) createChest(world,clip,random,at(-36,1,45),supply,null);
        }
        var cache=cache();
        if(clip.isInside(cache)) createChest(world,clip,random,cache,ResourceKey.create(Registries.LOOT_TABLE,RModded.id("chests/pyramid_cache")),null);
        put.accept(marker(),CHISELED_RED_SANDSTONE);
        // The pharaoh.
        var home=sarcophagus();
        if(clip.isInside(home) && world.getDifficulty()!=net.minecraft.world.Difficulty.PEACEFUL) {
            var boss=BossesModule.FORGOTTEN_PHARAOH.get().create(world.getLevel());
            if(boss!=null) { boss.moveTo(home.getBottomCenter()); boss.bind(home); world.addFreshEntity(boss); }
        }
    }
}
