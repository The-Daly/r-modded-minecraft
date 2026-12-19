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

/** Haunted galleon: x runs bow (+X) to stern, y=0 is sea level, open main deck at DECK.
 * A sealed hold below carries the cache, reached through a cracked plank marker on deck.
 */
final class GhostPiece extends StructurePiece {
    static final int HALF_LENGTH=20, HALF_WIDTH=6, DECK=3, KEEL=-3;
    static final int V4_RADIUS=44, V4_DEPTH=7, V4_HEIGHT=28;
    final long seed;
    final int architecture;
    GhostPiece(BlockPos p,long seed) {
        super(BossesModule.GHOST_PIECE.get(),0,new BoundingBox(p.getX()-V4_RADIUS,p.getY()-V4_DEPTH,p.getZ()-V4_RADIUS,p.getX()+V4_RADIUS,p.getY()+V4_HEIGHT,p.getZ()+V4_RADIUS));
        this.seed=seed;
        this.architecture=10;
    }
    GhostPiece(CompoundTag tag) { super(BossesModule.GHOST_PIECE.get(),tag); seed=tag.getLong("Plan"); architecture=tag.getInt("Architecture"); }
    @Override protected void addAdditionalSaveData(StructurePieceSerializationContext ctx,CompoundTag tag) { tag.putLong("Plan",seed); tag.putInt("Architecture",architecture); }
    BlockPos center() { return boundingBox.getCenter().atY(boundingBox.minY()+(architecture>=4?V4_DEPTH:-KEEL+1)); }
    BlockPos at(int x,int y,int z) {
        for(int i=0;i<(seed&3);i++) { int a=x; x=-z; z=a; }
        return center().offset(x,y,z);
    }
    static int beam(int x) {
        if(x>HALF_LENGTH-7) return Math.max(0,HALF_WIDTH-(x-(HALF_LENGTH-7)+1)/2);
        return HALF_WIDTH;
    }
    BlockPos quarterdeck() { return at(-12,DECK+1,0); }
    BlockPos cache() { return at(4,KEEL+2,0); }
    BlockPos marker() { return at(4,DECK,0); }

    @Override public void postProcess(WorldGenLevel world,StructureManager manager,ChunkGenerator generator,
            RandomSource random,BoundingBox clip,ChunkPos chunk,BlockPos origin) {
        java.util.function.BiConsumer<BlockPos,Block> put=(p,b)->{ if(clip.isInside(p)) world.setBlock(p,b.defaultBlockState(),2); };
        for(int x=-HALF_LENGTH;x<=HALF_LENGTH;x++) {
            int w=beam(x);
            boolean end=Math.abs(x)==HALF_LENGTH || w==0;
            for(int y=KEEL;y<DECK;y++) {
                int hw=Math.max(0,w-Math.max(0,1-y));
                for(int z=-hw;z<=hw;z++) put.accept(at(x,y,z),(end || y==KEEL || Math.abs(z)==hw)?DARK_OAK_PLANKS:(y==KEEL+1?STRIPPED_DARK_OAK_WOOD:AIR));
            }
            for(int z=-w;z<=w;z++) {
                put.accept(at(x,DECK,z),Math.abs(z)==w?STRIPPED_DARK_OAK_LOG:(x+z)%5==0?MOSSY_COBBLESTONE_SLAB:DARK_OAK_PLANKS);
                for(int y=DECK+1;y<=DECK+16;y++) put.accept(at(x,y,z),y==DECK+1 && (Math.abs(z)==w || end)?DARK_OAK_FENCE:AIR);
            }
        }
        // Boarding gaps in the rail amidships.
        for(int side:new int[]{-1,1}) for(int x=-1;x<=1;x++) {
            put.accept(at(x,DECK+1,side*HALF_WIDTH),AIR);
            put.accept(at(x,DECK-1,side*(HALF_WIDTH+1)),DARK_OAK_PLANKS);
            put.accept(at(x,DECK-2,side*(HALF_WIDTH+2)),DARK_OAK_PLANKS);
        }
        // Masts with torn grey sails and soul lanterns.
        for(int mx:new int[]{-4,8}) {
            for(int y=DECK+1;y<=DECK+14;y++) put.accept(at(mx,y,0),DARK_OAK_LOG);
            for(int z=-4;z<=4;z++) for(int y=DECK+6;y<=DECK+12;y++)
                if(((z*7+y*3+mx)&3)!=0) put.accept(at(mx+1,y,z),(y+z)%3==0?LIGHT_GRAY_WOOL:GRAY_WOOL);
            put.accept(at(mx,DECK+15,0),SOUL_LANTERN);
        }
        // Raised quarterdeck at the stern.
        for(int x=-HALF_LENGTH+1;x<=-10;x++) for(int z=-HALF_WIDTH+1;z<=HALF_WIDTH-1;z++) put.accept(at(x,DECK,z),SPRUCE_PLANKS);
        for(int sz:new int[]{-1,1}) put.accept(at(-14,DECK+1,sz*4),SOUL_LANTERN);
        put.accept(at(-16,DECK+1,0),LECTERN);
        // Sealed cache in the hold beneath a cracked deck plank marker.
        for(int dx=-1;dx<=1;dx++) for(int dz=-1;dz<=1;dz++) for(int y=KEEL+1;y<=DECK-1;y++)
            if(!(dx==0 && dz==0 && y<=KEEL+2+0 && y>=KEEL+2)) put.accept(at(4+dx,y,dz),DARK_OAK_PLANKS);
        for(int y=KEEL+3;y<DECK;y++) put.accept(at(4,y,0),DARK_OAK_PLANKS);
        // New production pieces adopt the approved Concept A; saved legacy starts retain their layout.
        if(architecture>=1 && architecture<3) new DungeonArchitecture(world,boundingBox,clip,this::at).ship();
        if(architecture==2) new DungeonArchitecture(world,boundingBox,clip,this::at).shipGrand();
        if(architecture>=3) new DungeonArchitecture(world,boundingBox,clip,this::at).shipV3();
        if(architecture>=4) new DungeonExpansion(world,boundingBox,clip,this::at,architecture>=7).ship();
        if(architecture>=5) new DungeonExpansion(world,boundingBox,clip,this::at,architecture>=7).shipScenery();
        if(architecture>=6) new DungeonExpansion(world,boundingBox,clip,this::at,architecture>=7).shipInterior();
        if(architecture>=8) new DungeonExpansion(world,boundingBox,clip,this::at,true).shipFacade();
        if(architecture>=9) new DungeonExpansion(world,boundingBox,clip,this::at,true).shipLandscape();
        if(architecture>=10) new DungeonExpansion(world,boundingBox,clip,this::at,true).shipCrown();
        if(architecture>=3) {
            var supply=ResourceKey.create(Registries.LOOT_TABLE,net.minecraft.resources.ResourceLocation.withDefaultNamespace("chests/shipwreck_supply"));
            if(architecture>=5 && clip.isInside(at(-18,4,20))) createChest(world,clip,random,at(-18,4,20),supply,null);
            if(architecture>=4) {
                if(clip.isInside(at(-30,4,2))) createChest(world,clip,random,at(-30,4,2),supply,null);
                if(clip.isInside(at(-30,11,2))) createChest(world,clip,random,at(-30,11,2),supply,null);
                if(clip.isInside(at(33,-1,3))) createChest(world,clip,random,at(33,-1,3),supply,null);
                if(clip.isInside(at(32,4,5))) createChest(world,clip,random,at(32,4,5),supply,null);
            }
            if(clip.isInside(at(-16,4,1))) createChest(world,clip,random,at(-16,4,1),supply,null);
            if(clip.isInside(at(14,4,1))) createChest(world,clip,random,at(14,4,1),supply,null);
            if(architecture>=9 && clip.isInside(at(35,4,2))) createChest(world,clip,random,at(35,4,2),supply,null);
        }
        var cache=cache();
        if(clip.isInside(cache)) createChest(world,clip,random,cache,ResourceKey.create(Registries.LOOT_TABLE,RModded.id("chests/ghost_ship_cache")),null);
        put.accept(marker(),MOSSY_COBBLESTONE);
        var home=quarterdeck();
        if(clip.isInside(home) && world.getDifficulty()!=net.minecraft.world.Difficulty.PEACEFUL) {
            var boss=BossesModule.DROWNED_ADMIRAL.get().create(world.getLevel());
            if(boss!=null) { boss.moveTo(home.getBottomCenter()); boss.bind(home); world.addFreshEntity(boss); }
        }
    }
}
