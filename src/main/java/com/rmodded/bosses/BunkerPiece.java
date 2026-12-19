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

/** Concrete compound: perimeter wall with wire (half-width WALL), a gate at +Z, sandbag cover in the
 * yard, and a roofed command bunker at -Z whose sealed strongroom holds the cache. y=0 is the yard.
 */
final class BunkerPiece extends StructurePiece {
    static final int R=15, WALL=13, FOUNDATION=8;
    static final int V4_RADIUS=55, V4_DEPTH=16, V4_HEIGHT=28;
    final long seed;
    final int architecture;
    BunkerPiece(BlockPos p,long seed) {
        super(BossesModule.BUNKER_PIECE.get(),0,new BoundingBox(p.getX()-V4_RADIUS,p.getY()-V4_DEPTH,p.getZ()-V4_RADIUS,p.getX()+V4_RADIUS,p.getY()+V4_HEIGHT,p.getZ()+V4_RADIUS));
        this.seed=seed;
        this.architecture=10;
    }
    BunkerPiece(CompoundTag tag) { super(BossesModule.BUNKER_PIECE.get(),tag); seed=tag.getLong("Plan"); architecture=tag.getInt("Architecture"); }
    @Override protected void addAdditionalSaveData(StructurePieceSerializationContext ctx,CompoundTag tag) { tag.putLong("Plan",seed); tag.putInt("Architecture",architecture); }
    BlockPos center() { return boundingBox.getCenter().atY(boundingBox.minY()+(architecture>=4?V4_DEPTH:FOUNDATION)); }
    BlockPos at(int x,int y,int z) {
        for(int i=0;i<(seed&3);i++) { int a=x; x=-z; z=a; }
        return center().offset(x,y,z);
    }
    BlockPos post() { return at(0,1,-2); }
    int cacheX() { return (int)Math.floorMod(seed>>>3,9L)-4; }
    BlockPos cache() { return at(cacheX(),1,-11); }
    BlockPos marker() { return at(cacheX(),1,-9); }

    @Override public void postProcess(WorldGenLevel world,StructureManager manager,ChunkGenerator generator,
            RandomSource random,BoundingBox clip,ChunkPos chunk,BlockPos origin) {
        java.util.function.BiConsumer<BlockPos,Block> put=(p,b)->{ if(clip.isInside(p)) world.setBlock(p,b.defaultBlockState(),2); };
        if(architecture>=3) new DungeonArchitecture(world,boundingBox,clip,this::at).bunkerV3();
        else {
        for(int x=-R;x<=R;x++) for(int z=-R;z<=R;z++) {
            if(!clip.isInside(at(x,0,z))) continue;
            for(int y=-1;y>=-FOUNDATION;y--) {
                var p=at(x,y,z);
                if(world.getBlockState(p).isSolidRender(world,p)) break;
                put.accept(p,STONE);
            }
            int ring=Math.max(Math.abs(x),Math.abs(z));
            put.accept(at(x,0,z),ring<WALL?((x+z)%4==0?GRAVEL:GRAY_CONCRETE):COARSE_DIRT);
            for(int y=1;y<=14;y++) put.accept(at(x,y,z),AIR);
            if(ring==WALL && !(z==WALL && Math.abs(x)<=2)) {
                for(int y=1;y<=4;y++) put.accept(at(x,y,z),LIGHT_GRAY_CONCRETE);
                put.accept(at(x,5,z),IRON_BARS);
            }
        }
        // Gate posts and watch platforms at the corners.
        for(int sx:new int[]{-1,1}) for(int y=1;y<=6;y++) put.accept(at(sx*3,y,WALL),GRAY_CONCRETE);
        for(int sx:new int[]{-1,1}) for(int sz:new int[]{-1,1}) {
            int tx=sx*(WALL-1), tz=sz*(WALL-1);
            for(int y=1;y<=5;y++) put.accept(at(tx,y,tz),POLISHED_ANDESITE);
            for(int a=-1;a<=1;a++) for(int b=-1;b<=1;b++) put.accept(at(tx+a,6,tz+b),SMOOTH_STONE_SLAB);
        }
        // Sandbag cover (brown wool) in the yard so players can break machine-gun sight lines.
        int[][] bags={{-6,4},{6,4},{-3,8},{3,8},{-8,-3},{8,-3}};
        for(var b:bags) for(int d=-1;d<=1;d++) for(int y=1;y<=2;y++) put.accept(at(b[0]+d,y,b[1]),BROWN_WOOL);
        // Command bunker x -6..6, z -12..-6, roofed, door facing the yard.
        for(int x=-6;x<=6;x++) for(int z=-12;z<=-6;z++) {
            boolean wall=Math.abs(x)==6 || z==-12 || z==-6;
            put.accept(at(x,0,z),SMOOTH_STONE);
            for(int y=1;y<=4;y++) put.accept(at(x,y,z),wall && !(z==-6 && Math.abs(x)<=1 && y<=3)?GRAY_CONCRETE:(wall?GRAY_CONCRETE:AIR));
            put.accept(at(x,5,z),POLISHED_ANDESITE);
        }
        for(int x=-1;x<=1;x++) for(int y=1;y<=3;y++) put.accept(at(x,y,-6),AIR);
        put.accept(at(-4,1,-8),LECTERN);
        put.accept(at(4,1,-8),CARTOGRAPHY_TABLE);
        for(int sx:new int[]{-1,1}) put.accept(at(sx*3,4,-9),LANTERN);
        }
        // Sealed strongroom cache behind an iron block marker in the bunker wall.
        int cx=cacheX();
        for(int dy=-1;dy<=1;dy++) for(int dx=-1;dx<=1;dx++) for(int dz=-1;dz<=1;dz++)
            if(!(dx==0 && dy==0 && dz==0)) put.accept(at(cx+dx,1+dy,-11+dz),GRAY_CONCRETE);
        put.accept(at(cx,1,-10),GRAY_CONCRETE);
        // New production pieces adopt the approved Concept A; saved legacy starts retain their layout.
        if(architecture>=1 && architecture<3) new DungeonArchitecture(world,boundingBox,clip,this::at).bunker();
        if(architecture==2) new DungeonArchitecture(world,boundingBox,clip,this::at).bunkerGrand();
        if(architecture>=4) new DungeonExpansion(world,boundingBox,clip,this::at,architecture>=7).bunker();
        if(architecture>=5) new DungeonExpansion(world,boundingBox,clip,this::at,architecture>=7).bunkerScenery();
        if(architecture>=6) new DungeonExpansion(world,boundingBox,clip,this::at,architecture>=7).bunkerInterior();
        if(architecture>=8) new DungeonExpansion(world,boundingBox,clip,this::at,true).bunkerFacade();
        if(architecture>=9) new DungeonExpansion(world,boundingBox,clip,this::at,true).bunkerLandscape();
        if(architecture>=10) new DungeonExpansion(world,boundingBox,clip,this::at,true).bunkerCrown();
        if(architecture>=3) {
            var supply=ResourceKey.create(Registries.LOOT_TABLE,net.minecraft.resources.ResourceLocation.withDefaultNamespace("chests/pillager_outpost"));
            if(architecture>=5 && clip.isInside(at(17,1,24))) createChest(world,clip,random,at(17,1,24),supply,null);
            if(architecture>=4) {
                if(clip.isInside(at(-38,1,23))) createChest(world,clip,random,at(-38,1,23),supply,null);
                if(clip.isInside(at(-35,-11,-5))) createChest(world,clip,random,at(-35,-11,-5),supply,null);
                if(clip.isInside(at(37,1,-16))) createChest(world,clip,random,at(37,1,-16),supply,null);
                if(clip.isInside(at(43,1,-13))) createChest(world,clip,random,at(43,1,-13),supply,null);
            }
            if(clip.isInside(at(-10,1,-5))) createChest(world,clip,random,at(-10,1,-5),supply,null);
            if(clip.isInside(at(11,1,10))) createChest(world,clip,random,at(11,1,10),supply,null);
            if(architecture>=9 && clip.isInside(at(-28,1,51))) createChest(world,clip,random,at(-28,1,51),supply,null);
        }
        var cache=cache();
        if(clip.isInside(cache)) createChest(world,clip,random,cache,ResourceKey.create(Registries.LOOT_TABLE,RModded.id("chests/bunker_cache")),null);
        put.accept(marker(),CHISELED_TUFF);
        var home=post();
        if(clip.isInside(home) && world.getDifficulty()!=net.minecraft.world.Difficulty.PEACEFUL) {
            var boss=BossesModule.IRON_COMMANDER.get().create(world.getLevel());
            if(boss!=null) { boss.moveTo(home.getBottomCenter()); boss.bind(home); world.addFreshEntity(boss); }
        }
    }
}
