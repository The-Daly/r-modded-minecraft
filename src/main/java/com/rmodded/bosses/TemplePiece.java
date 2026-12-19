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

/** Mossy stone temple around an open courtyard arena; y=0 is the courtyard floor.
 * A secret cache is buried under a loose mossy block in one of four corners, picked by seed.
 */
final class TemplePiece extends StructurePiece {
    static final int R=Temple.RADIUS, COURT=7;
    static final int V4_RADIUS=50, V4_DEPTH=16, V4_HEIGHT=35;
    final long seed;
    final int architecture;
    TemplePiece(BlockPos p,long seed) {
        super(BossesModule.TEMPLE_PIECE.get(),0,new BoundingBox(p.getX()-V4_RADIUS,p.getY()-V4_DEPTH,p.getZ()-V4_RADIUS,p.getX()+V4_RADIUS,p.getY()+V4_HEIGHT,p.getZ()+V4_RADIUS));
        this.seed=seed;
        this.architecture=10;
    }
    TemplePiece(CompoundTag tag) { super(BossesModule.TEMPLE_PIECE.get(),tag); seed=tag.getLong("Plan"); architecture=tag.getInt("Architecture"); }
    @Override protected void addAdditionalSaveData(StructurePieceSerializationContext ctx,CompoundTag tag) { tag.putLong("Plan",seed); tag.putInt("Architecture",architecture); }
    BlockPos center() { return boundingBox.getCenter().atY(boundingBox.minY()+(architecture>=4?V4_DEPTH:8)); }
    BlockPos at(int x,int y,int z) {
        for(int i=0;i<(seed&3);i++) { int a=x; x=-z; z=a; }
        return center().offset(x,y,z);
    }
    /** Corner offset of the secret cache, below the courtyard floor. */
    BlockPos cache() {
        int corner=(int)((seed>>>2)&3);
        int sx=(corner&1)==0?-1:1, sz=(corner&2)==0?-1:1;
        return at(sx*(COURT-1),-1,sz*(COURT-1));
    }
    boolean cracked(int x,int y,int z) {
        long h=seed^(x*0x9E3779B97F4A7C15L)^(y*0xC2B2AE3D27D4EB4FL)^(z*0x165667B19E3779F9L);
        h^=h>>>29; h*=0xBF58476D1CE4E5B9L; h^=h>>>32;
        return Math.floorMod(h,100L)<30;
    }

    @Override public void postProcess(WorldGenLevel world,StructureManager manager,ChunkGenerator generator,
            RandomSource random,BoundingBox clip,ChunkPos chunk,BlockPos origin) {
        java.util.function.BiConsumer<BlockPos,Block> put=(p,b)->{ if(clip.isInside(p)) world.setBlock(p,b.defaultBlockState(),2); };
        if(architecture>=3) new DungeonArchitecture(world,boundingBox,clip,this::at).forestV3();
        else {
        for(int x=-R;x<=R;x++) for(int z=-R;z<=R;z++) {
            if(!clip.isInside(at(x,0,z))) continue;
            for(int y=-1;y>=-8;y--) {
                var p=at(x,y,z);
                if(world.getBlockState(p).isSolidRender(world,p)) break;
                put.accept(p,COBBLESTONE);
            }
            int ring=Math.max(Math.abs(x),Math.abs(z));
            Block floor=ring<=COURT?(cracked(x,0,z)?MOSSY_STONE_BRICKS:STONE_BRICKS):(cracked(x,0,z)?MOSS_BLOCK:GRASS_BLOCK);
            put.accept(at(x,0,z),floor);
            for(int y=1;y<=14;y++) put.accept(at(x,y,z),AIR);
            // Temple walls ring the court, open on the entrance side.
            if(ring==COURT+2 && !(z==COURT+2 && Math.abs(x)<=2))
                for(int y=1;y<=6;y++) put.accept(at(x,y,z),y==6?CHISELED_STONE_BRICKS:cracked(x,y,z)?MOSSY_STONE_BRICKS:STONE_BRICKS);
            if(ring==COURT+2 && cracked(x,9,z)) put.accept(at(x,7,z),MOSS_CARPET);
        }
        // Pillars with shroomlight crowns inside the court.
        for(int sx:new int[]{-1,1}) for(int sz:new int[]{-1,1}) {
            int px=sx*(COURT-2), pz=sz*(COURT-2);
            for(int y=1;y<=7;y++) put.accept(at(px,y,pz),y==7?SHROOMLIGHT:MOSSY_STONE_BRICK_WALL);
        }
        // Gate posts and the guardian's dais.
        for(int sx:new int[]{-1,1}) for(int y=1;y<=8;y++) put.accept(at(sx*3,y,COURT+2),y==8?SHROOMLIGHT:CHISELED_STONE_BRICKS);
        for(int x=-1;x<=1;x++) for(int z=-1;z<=1;z++) put.accept(at(x,0,z),POLISHED_ANDESITE);
        // Overgrowth.
        for(int x=-COURT;x<=COURT;x++) for(int z=-COURT;z<=COURT;z++)
            if(cracked(x,1,z) && cracked(z,2,x) && Math.max(Math.abs(x),Math.abs(z))>2) put.accept(at(x,1,z),MOSS_CARPET);
        }
        // Secret cache under a loose block.
        // New production pieces adopt the approved Concept A; saved legacy starts retain their layout.
        if(architecture>=1 && architecture<3) new DungeonArchitecture(world,boundingBox,clip,this::at).forest();
        if(architecture==2) new DungeonArchitecture(world,boundingBox,clip,this::at).forestGrand();
        if(architecture>=4) new DungeonExpansion(world,boundingBox,clip,this::at,architecture>=7).forest();
        if(architecture>=5) new DungeonExpansion(world,boundingBox,clip,this::at,architecture>=7).forestScenery();
        if(architecture>=6) new DungeonExpansion(world,boundingBox,clip,this::at,architecture>=7).forestInterior();
        if(architecture>=8) new DungeonExpansion(world,boundingBox,clip,this::at,true).forestFacade();
        if(architecture>=9) new DungeonExpansion(world,boundingBox,clip,this::at,true).forestLandscape();
        if(architecture>=10) new DungeonExpansion(world,boundingBox,clip,this::at,true).forestCrown();
        if(architecture>=3) {
            var supply=ResourceKey.create(Registries.LOOT_TABLE,net.minecraft.resources.ResourceLocation.withDefaultNamespace("chests/jungle_temple"));
            if(architecture>=5 && clip.isInside(at(14,1,34))) createChest(world,clip,random,at(14,1,34),supply,null);
            if(architecture>=4) {
                if(clip.isInside(at(-36,1,28))) createChest(world,clip,random,at(-36,1,28),supply,null);
                if(clip.isInside(at(-35,11,29))) createChest(world,clip,random,at(-35,11,29),supply,null);
                if(clip.isInside(at(36,1,9))) createChest(world,clip,random,at(36,1,9),supply,null);
                if(clip.isInside(at(40,1,14))) createChest(world,clip,random,at(40,1,14),supply,null);
            }
            if(clip.isInside(at(-12,1,-11))) createChest(world,clip,random,at(-12,1,-11),supply,null);
            if(clip.isInside(at(12,1,14))) createChest(world,clip,random,at(12,1,14),supply,null);
            if(architecture>=9 && clip.isInside(at(-42,1,16))) createChest(world,clip,random,at(-42,1,16),supply,null);
        }
        var cache=cache();
        if(clip.isInside(cache)) {
            put.accept(cache.above(),MOSSY_COBBLESTONE);
            createChest(world,clip,random,cache,ResourceKey.create(Registries.LOOT_TABLE,RModded.id("chests/temple_cache")),null);
        }
        // The guardian, bound to the dais.
        var home=at(0,1,0);
        if(clip.isInside(home) && world.getDifficulty()!=net.minecraft.world.Difficulty.PEACEFUL) {
            var boss=BossesModule.HOLLOW_GUARDIAN.get().create(world.getLevel());
            if(boss!=null) {
                boss.moveTo(home.getBottomCenter());
                boss.bind(home);
                world.addFreshEntity(boss);
            }
        }
    }
}
