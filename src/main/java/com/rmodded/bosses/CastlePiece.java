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

/** Ruined castle: curtain wall (half-width WALL) with four broken towers, a gatehouse at +Z,
 * a courtyard arena and a roofless keep with a throne at -Z. y=0 is the courtyard floor.
 */
final class CastlePiece extends StructurePiece {
    static final int R=16, WALL=13, FOUNDATION=8;
    static final int V4_RADIUS=65, V4_DEPTH=16, V4_HEIGHT=34;
    final long seed;
    final int architecture;
    CastlePiece(BlockPos p,long seed) {
        super(BossesModule.CASTLE_PIECE.get(),0,new BoundingBox(p.getX()-V4_RADIUS,p.getY()-V4_DEPTH,p.getZ()-V4_RADIUS,p.getX()+V4_RADIUS,p.getY()+V4_HEIGHT,p.getZ()+V4_RADIUS));
        this.seed=seed;
        this.architecture=10;
    }
    CastlePiece(CompoundTag tag) { super(BossesModule.CASTLE_PIECE.get(),tag); seed=tag.getLong("Plan"); architecture=tag.getInt("Architecture"); }
    @Override protected void addAdditionalSaveData(StructurePieceSerializationContext ctx,CompoundTag tag) { tag.putLong("Plan",seed); tag.putInt("Architecture",architecture); }
    BlockPos center() { return boundingBox.getCenter().atY(boundingBox.minY()+(architecture>=4?V4_DEPTH:FOUNDATION)); }
    BlockPos at(int x,int y,int z) {
        for(int i=0;i<(seed&3);i++) { int a=x; x=-z; z=a; }
        return center().offset(x,y,z);
    }
    BlockPos throne() { return at(0,1,-6); }
    /** Cache in the base of a seeded tower, behind a mossy block. */
    int tower() { return (int)((seed>>>3)&3); }
    BlockPos cache() { int t=tower(); return at(((t&1)==0?-1:1)*(WALL+1),1,((t&2)==0?-1:1)*(WALL+1)); }
    BlockPos marker() { int t=tower(); int sx=(t&1)==0?-1:1, sz=(t&2)==0?-1:1; return at(sx*(WALL+1)-sx*2,1,sz*(WALL+1)); }
    boolean ruined(int x,int y,int z,int pct) {
        long h=seed^(x*0x9E3779B97F4A7C15L)^(y*0xC2B2AE3D27D4EB4FL)^(z*0x165667B19E3779F9L);
        h^=h>>>29; h*=0xBF58476D1CE4E5B9L; h^=h>>>32;
        return Math.floorMod(h,100L)<pct;
    }

    @Override public void postProcess(WorldGenLevel world,StructureManager manager,ChunkGenerator generator,
            RandomSource random,BoundingBox clip,ChunkPos chunk,BlockPos origin) {
        java.util.function.BiConsumer<BlockPos,Block> put=(p,b)->{ if(clip.isInside(p)) world.setBlock(p,b.defaultBlockState(),2); };
        if(architecture>=3) new DungeonArchitecture(world,boundingBox,clip,this::at).castleV3();
        else {
        for(int x=-R;x<=R;x++) for(int z=-R;z<=R;z++) {
            if(!clip.isInside(at(x,0,z))) continue;
            for(int y=-1;y>=-FOUNDATION;y--) {
                var p=at(x,y,z);
                if(world.getBlockState(p).isSolidRender(world,p)) break;
                put.accept(p,COBBLESTONE);
            }
            int ring=Math.max(Math.abs(x),Math.abs(z));
            put.accept(at(x,0,z),ring<WALL?(ruined(x,0,z,30)?COBBLESTONE:ruined(x,0,z,25)?MOSSY_STONE_BRICKS:STONE_BRICKS):GRASS_BLOCK);
            for(int y=1;y<=16;y++) put.accept(at(x,y,z),AIR);
            // Curtain wall, broken in places, gate opening at +Z.
            if(ring==WALL && !(z==WALL && Math.abs(x)<=2)) {
                int h=ruined(x,9,z,25)?2+(int)Math.floorMod(seed+x+z,3L):7;
                for(int y=1;y<=h;y++) put.accept(at(x,y,z),ruined(x,y,z,30)?CRACKED_STONE_BRICKS:STONE_BRICKS);
                if(h==7 && (x+z)%2==0) put.accept(at(x,8,z),STONE_BRICK_WALL);
            }
        }
        // Corner towers, one fully standing, others broken.
        for(int sx:new int[]{-1,1}) for(int sz:new int[]{-1,1}) {
            int tx=sx*(WALL+1), tz=sz*(WALL+1);
            int height=ruined(sx,0,sz,50)?6:12;
            for(int a=-2;a<=2;a++) for(int b=-2;b<=2;b++) {
                boolean shell=Math.abs(a)==2 || Math.abs(b)==2;
                for(int y=1;y<=height;y++) put.accept(at(tx+a,y,tz+b),shell?(ruined(a,y,b,25)?MOSSY_STONE_BRICKS:STONE_BRICKS):(a==0 && b==0 && y==1?AIR:AIR));
                put.accept(at(tx+a,0,tz+b),STONE_BRICKS);
            }
        }
        // Gatehouse posts with banners of iron bars.
        for(int sx:new int[]{-1,1}) for(int y=1;y<=9;y++) put.accept(at(sx*3,y,WALL),y==9?CHISELED_STONE_BRICKS:STONE_BRICKS);
        for(int x=-2;x<=2;x++) put.accept(at(x,7,WALL),IRON_BARS);
        // Keep: roofless hall behind the throne.
        for(int x=-6;x<=6;x++) for(int z=-12;z<=-4;z++) {
            boolean wall=Math.abs(x)==6 || z==-12;
            if(wall) for(int y=1;y<=(ruined(x,5,z,30)?4:8);y++) put.accept(at(x,y,z),ruined(x,y,z,20)?CRACKED_STONE_BRICKS:POLISHED_ANDESITE);
            put.accept(at(x,0,z),(x+z)%2==0?POLISHED_ANDESITE:STONE_BRICKS);
        }
        for(int x=-1;x<=1;x++) put.accept(at(x,0,-7),RED_CARPET);
        put.accept(at(0,1,-8),POLISHED_ANDESITE);
        put.accept(at(0,2,-8),POLISHED_ANDESITE_STAIRS);
        for(int sx:new int[]{-1,1}) { put.accept(at(sx*4,1,-6),LANTERN); put.accept(at(sx*8,1,4),LANTERN); put.accept(at(sx*8,1,-2),ANVIL); }
        // Cache sealed in the base of one tower; the tower's inner face shows a mossy marker.
        // New production pieces adopt the approved Concept A; saved legacy starts retain their layout.
        }
        if(architecture>=1 && architecture<3) new DungeonArchitecture(world,boundingBox,clip,this::at).castle();
        if(architecture==2) new DungeonArchitecture(world,boundingBox,clip,this::at).castleGrand();
        if(architecture>=4) new DungeonExpansion(world,boundingBox,clip,this::at,architecture>=7).castle();
        if(architecture>=5) new DungeonExpansion(world,boundingBox,clip,this::at,architecture>=7).castleScenery();
        if(architecture>=6) new DungeonExpansion(world,boundingBox,clip,this::at,architecture>=7).castleInterior();
        if(architecture>=8) new DungeonExpansion(world,boundingBox,clip,this::at,true).castleFacade();
        if(architecture>=9) new DungeonExpansion(world,boundingBox,clip,this::at,true).castleLandscape();
        if(architecture>=10) new DungeonExpansion(world,boundingBox,clip,this::at,true).castleCrown();
        if(architecture>=3) {
            var supply=ResourceKey.create(Registries.LOOT_TABLE,net.minecraft.resources.ResourceLocation.withDefaultNamespace("chests/pillager_outpost"));
            if(architecture>=5 && clip.isInside(at(22,7,52))) createChest(world,clip,random,at(22,7,52),supply,null);
            if(architecture>=4) {
                if(clip.isInside(at(-42,1,28))) createChest(world,clip,random,at(-42,1,28),supply,null);
                if(clip.isInside(at(-40,11,30))) createChest(world,clip,random,at(-40,11,30),supply,null);
                if(clip.isInside(at(41,1,-16))) createChest(world,clip,random,at(41,1,-16),supply,null);
                if(clip.isInside(at(47,1,-13))) createChest(world,clip,random,at(47,1,-13),supply,null);
            }
            if(clip.isInside(at(-13,1,4))) createChest(world,clip,random,at(-13,1,4),supply,null);
            if(clip.isInside(at(5,1,-11))) createChest(world,clip,random,at(5,1,-11),supply,null);
            if(architecture>=9 && clip.isInside(at(-18,1,59))) createChest(world,clip,random,at(-18,1,59),supply,null);
        }
        var cache=cache();
        int t=tower(); int sx=(t&1)==0?-1:1, sz=(t&2)==0?-1:1;
        int tx=sx*(WALL+1), tz=sz*(WALL+1);
        for(int a=-1;a<=1;a++) for(int b=-1;b<=1;b++) for(int y=1;y<=2;y++)
            if(!(a==0 && b==0 && y==1)) put.accept(at(tx+a,y,tz+b),STONE_BRICKS);
        if(clip.isInside(cache)) createChest(world,clip,random,cache,ResourceKey.create(Registries.LOOT_TABLE,RModded.id("chests/castle_cache")),null);
        put.accept(marker(),MOSSY_COBBLESTONE);
        // The knight.
        var home=throne();
        if(clip.isInside(home) && world.getDifficulty()!=net.minecraft.world.Difficulty.PEACEFUL) {
            var boss=BossesModule.FALLEN_KNIGHT.get().create(world.getLevel());
            if(boss!=null) { boss.moveTo(home.getBottomCenter()); boss.bind(home); world.addFreshEntity(boss); }
        }
    }
}
