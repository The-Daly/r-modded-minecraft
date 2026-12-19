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

/** Ice palace: a packed-ice hall (half-width HALL) open to the sky, four spires, an entrance arch at +Z.
 * y=0 is the hall floor. Ice is packed or blue so it never melts.
 */
final class PalacePiece extends StructurePiece {
    static final int R=15, HALL=10, FOUNDATION=8;
    static final int V4_RADIUS=60, V4_DEPTH=16, V4_HEIGHT=40;
    final long seed;
    final int architecture;
    PalacePiece(BlockPos p,long seed) {
        super(BossesModule.PALACE_PIECE.get(),0,new BoundingBox(p.getX()-V4_RADIUS,p.getY()-V4_DEPTH,p.getZ()-V4_RADIUS,p.getX()+V4_RADIUS,p.getY()+V4_HEIGHT,p.getZ()+V4_RADIUS));
        this.seed=seed;
        this.architecture=10;
    }
    PalacePiece(CompoundTag tag) { super(BossesModule.PALACE_PIECE.get(),tag); seed=tag.getLong("Plan"); architecture=tag.getInt("Architecture"); }
    @Override protected void addAdditionalSaveData(StructurePieceSerializationContext ctx,CompoundTag tag) { tag.putLong("Plan",seed); tag.putInt("Architecture",architecture); }
    BlockPos center() { return boundingBox.getCenter().atY(boundingBox.minY()+(architecture>=4?V4_DEPTH:FOUNDATION)); }
    BlockPos at(int x,int y,int z) {
        for(int i=0;i<(seed&3);i++) { int a=x; x=-z; z=a; }
        return center().offset(x,y,z);
    }
    BlockPos throne() { return at(0,1,-5); }
    int spire() { return (int)((seed>>>3)&3); }
    BlockPos cache() { int t=spire(); return at(((t&1)==0?-1:1)*(HALL+2),1,((t&2)==0?-1:1)*(HALL+2)); }
    BlockPos marker() { int t=spire(); int sx=(t&1)==0?-1:1, sz=(t&2)==0?-1:1; return at(sx*(HALL+2)-sx*2,1,sz*(HALL+2)); }

    @Override public void postProcess(WorldGenLevel world,StructureManager manager,ChunkGenerator generator,
            RandomSource random,BoundingBox clip,ChunkPos chunk,BlockPos origin) {
        java.util.function.BiConsumer<BlockPos,Block> put=(p,b)->{ if(clip.isInside(p)) world.setBlock(p,b.defaultBlockState(),2); };
        if(architecture>=3) new DungeonArchitecture(world,boundingBox,clip,this::at).iceV3();
        else {
        for(int x=-R;x<=R;x++) for(int z=-R;z<=R;z++) {
            if(!clip.isInside(at(x,0,z))) continue;
            for(int y=-1;y>=-FOUNDATION;y--) {
                var p=at(x,y,z);
                if(world.getBlockState(p).isSolidRender(world,p)) break;
                put.accept(p,PACKED_ICE);
            }
            int ring=Math.max(Math.abs(x),Math.abs(z));
            put.accept(at(x,0,z),ring<=HALL?((x+z)%3==0?BLUE_ICE:POLISHED_DIORITE):SNOW_BLOCK);
            for(int y=1;y<=24;y++) put.accept(at(x,y,z),AIR);
            if(ring==HALL && !(z==HALL && Math.abs(x)<=2))
                for(int y=1;y<=9;y++) put.accept(at(x,y,z),y==9?BLUE_ICE:(x+z+y)%4==0?BLUE_ICE:PACKED_ICE);
        }
        // Spires at the corners.
        for(int sx:new int[]{-1,1}) for(int sz:new int[]{-1,1}) {
            int tx=sx*(HALL+2), tz=sz*(HALL+2);
            for(int a=-2;a<=2;a++) for(int b=-2;b<=2;b++) {
                int d=Math.max(Math.abs(a),Math.abs(b));
                int top=d==2?12:d==1?16:20;
                for(int y=1;y<=top;y++) put.accept(at(tx+a,y,tz+b),d==2 || y>12?PACKED_ICE:AIR);
                put.accept(at(tx+a,0,tz+b),PACKED_ICE);
            }
            put.accept(at(tx,21,tz),SEA_LANTERN);
        }
        // Entrance arch.
        for(int sx:new int[]{-1,1}) for(int y=1;y<=11;y++) put.accept(at(sx*3,y,HALL),BLUE_ICE);
        for(int x=-3;x<=3;x++) put.accept(at(x,11,HALL),BLUE_ICE);
        // Ice pillars with sea lanterns, throne dais.
        for(int sx:new int[]{-1,1}) for(int sz:new int[]{-1,1}) for(int y=1;y<=7;y++)
            put.accept(at(sx*6,y,sz*5),y==7?SEA_LANTERN:PACKED_ICE);
        for(int x=-2;x<=2;x++) for(int z=-8;z<=-4;z++) put.accept(at(x,0,z),z<=-7?LIGHT_BLUE_GLAZED_TERRACOTTA:BLUE_ICE);
        put.accept(at(0,1,-8),BLUE_ICE);
        put.accept(at(0,2,-8),BLUE_ICE);
        }
        // Cache sealed in a spire base behind a blue ice marker.
        int t=spire(); int sx=(t&1)==0?-1:1, sz=(t&2)==0?-1:1;
        int tx=sx*(HALL+2), tz=sz*(HALL+2);
        for(int a=-1;a<=1;a++) for(int b=-1;b<=1;b++) for(int y=1;y<=2;y++)
            if(!(a==0 && b==0 && y==1)) put.accept(at(tx+a,y,tz+b),PACKED_ICE);
        // New production pieces adopt the approved Concept A; saved legacy starts retain their layout.
        if(architecture>=1 && architecture<3) new DungeonArchitecture(world,boundingBox,clip,this::at).ice();
        if(architecture==2) new DungeonArchitecture(world,boundingBox,clip,this::at).iceGrand();
        if(architecture>=4) new DungeonExpansion(world,boundingBox,clip,this::at,architecture>=7).ice();
        if(architecture>=5) new DungeonExpansion(world,boundingBox,clip,this::at,architecture>=7).iceScenery();
        if(architecture>=6) new DungeonExpansion(world,boundingBox,clip,this::at,architecture>=7).iceInterior();
        if(architecture>=8) new DungeonExpansion(world,boundingBox,clip,this::at,true).iceFacade();
        if(architecture>=9) new DungeonExpansion(world,boundingBox,clip,this::at,true).iceLandscape();
        if(architecture>=10) new DungeonExpansion(world,boundingBox,clip,this::at,true).iceCrown();
        if(architecture>=3) {
            var supply=ResourceKey.create(Registries.LOOT_TABLE,net.minecraft.resources.ResourceLocation.withDefaultNamespace("chests/igloo_chest"));
            if(architecture>=5 && clip.isInside(at(18,1,32))) createChest(world,clip,random,at(18,1,32),supply,null);
            if(architecture>=4) {
                if(clip.isInside(at(-34,1,21))) createChest(world,clip,random,at(-34,1,21),supply,null);
                if(clip.isInside(at(35,1,13))) createChest(world,clip,random,at(35,1,13),supply,null);
                if(clip.isInside(at(35,12,15))) createChest(world,clip,random,at(35,12,15),supply,null);
                if(clip.isInside(at(40,12,20))) createChest(world,clip,random,at(40,12,20),supply,null);
            }
            if(clip.isInside(at(-15,1,-3))) createChest(world,clip,random,at(-15,1,-3),supply,null);
            if(clip.isInside(at(15,1,-3))) createChest(world,clip,random,at(15,1,-3),supply,null);
            if(architecture>=9 && clip.isInside(at(-23,1,55))) createChest(world,clip,random,at(-23,1,55),supply,null);
        }
        var cache=cache();
        if(clip.isInside(cache)) createChest(world,clip,random,cache,ResourceKey.create(Registries.LOOT_TABLE,RModded.id("chests/palace_cache")),null);
        put.accept(marker(),BLUE_ICE);
        var home=throne();
        if(clip.isInside(home) && world.getDifficulty()!=net.minecraft.world.Difficulty.PEACEFUL) {
            var boss=BossesModule.FROST_MATRIARCH.get().create(world.getLevel());
            if(boss!=null) { boss.moveTo(home.getBottomCenter()); boss.bind(home); world.addFreshEntity(boss); }
        }
    }
}
