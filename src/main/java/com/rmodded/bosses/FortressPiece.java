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

/** Blackstone fortress: walls (half-width WALL) with buttress towers, a gate at +Z, and an open
 * forge arena with magma vents sealed under glass-free blackstone grates. Lava is enclosed so it
 * never spreads or starts fires. y=0 is the arena floor.
 */
final class FortressPiece extends StructurePiece {
    static final int R=16, WALL=13, FOUNDATION=9;
    static final int V4_RADIUS=60, V4_DEPTH=16, V4_HEIGHT=38;
    final long seed;
    final int architecture;
    FortressPiece(BlockPos p,long seed) {
        super(BossesModule.FORTRESS_PIECE.get(),0,new BoundingBox(p.getX()-V4_RADIUS,p.getY()-V4_DEPTH,p.getZ()-V4_RADIUS,p.getX()+V4_RADIUS,p.getY()+V4_HEIGHT,p.getZ()+V4_RADIUS));
        this.seed=seed;
        this.architecture=10;
    }
    FortressPiece(CompoundTag tag) { super(BossesModule.FORTRESS_PIECE.get(),tag); seed=tag.getLong("Plan"); architecture=tag.getInt("Architecture"); }
    @Override protected void addAdditionalSaveData(StructurePieceSerializationContext ctx,CompoundTag tag) { tag.putLong("Plan",seed); tag.putInt("Architecture",architecture); }
    BlockPos center() { return boundingBox.getCenter().atY(boundingBox.minY()+(architecture>=4?V4_DEPTH:FOUNDATION)); }
    BlockPos at(int x,int y,int z) {
        for(int i=0;i<(seed&3);i++) { int a=x; x=-z; z=a; }
        return center().offset(x,y,z);
    }
    BlockPos forge() { return at(0,1,-5); }
    int cacheX() { return (int)Math.floorMod(seed>>>3,15L)-7; }
    BlockPos cache() { return at(cacheX(),1,-WALL-2); }
    BlockPos marker() { return at(cacheX(),1,-WALL); }

    @Override public void postProcess(WorldGenLevel world,StructureManager manager,ChunkGenerator generator,
            RandomSource random,BoundingBox clip,ChunkPos chunk,BlockPos origin) {
        java.util.function.BiConsumer<BlockPos,Block> put=(p,b)->{ if(clip.isInside(p)) world.setBlock(p,b.defaultBlockState(),2); };
        if(architecture>=3) new DungeonArchitecture(world,boundingBox,clip,this::at).fortressV3();
        else {
        for(int x=-R;x<=R;x++) for(int z=-R;z<=R;z++) {
            if(!clip.isInside(at(x,0,z))) continue;
            for(int y=-1;y>=-FOUNDATION;y--) {
                var p=at(x,y,z);
                if(world.getBlockState(p).isSolidRender(world,p)) break;
                put.accept(p,BLACKSTONE);
            }
            int ring=Math.max(Math.abs(x),Math.abs(z));
            put.accept(at(x,0,z),ring<WALL?((x*x+z*z)%5==0?POLISHED_BLACKSTONE_BRICKS:BASALT):BLACKSTONE);
            for(int y=1;y<=20;y++) put.accept(at(x,y,z),AIR);
            if(ring>=WALL && ring<=WALL+2 && !(z>=WALL && Math.abs(x)<=2))
                for(int y=1;y<=(ring==WALL+1?10:8);y++) put.accept(at(x,y,z),(x+y+z)%5==0?CRACKED_POLISHED_BLACKSTONE_BRICKS:POLISHED_BLACKSTONE_BRICKS);
        }
        // Buttress towers.
        for(int sx:new int[]{-1,1}) for(int sz:new int[]{-1,1}) for(int a=-1;a<=1;a++) for(int b=-1;b<=1;b++)
            for(int y=1;y<=14;y++) put.accept(at(sx*(WALL+1)+a,y,sz*(WALL+1)+b),y==14?MAGMA_BLOCK:POLISHED_BASALT);
        // Enclosed lava vents: lava sits under a full blackstone lid with iron-bar windows only on the sides of the pit.
        for(int sx:new int[]{-1,1}) for(int sz:new int[]{-1,1}) {
            int vx=sx*7, vz=sz*6;
            for(int a=-1;a<=1;a++) for(int b=-1;b<=1;b++) {
                put.accept(at(vx+a,-2,vz+b),BLACKSTONE);
                put.accept(at(vx+a,-1,vz+b),a==0 && b==0?LAVA:BLACKSTONE);
                put.accept(at(vx+a,0,vz+b),a==0 && b==0?IRON_BARS:POLISHED_BLACKSTONE);
            }
            put.accept(at(vx,1,vz),AIR);
        }
        // Forge dais with anvils and a smithing table.
        for(int x=-2;x<=2;x++) for(int z=-8;z<=-4;z++) put.accept(at(x,0,z),z<=-7?GILDED_BLACKSTONE:POLISHED_BLACKSTONE);
        put.accept(at(-2,1,-8),ANVIL);
        put.accept(at(2,1,-8),SMITHING_TABLE);
        put.accept(at(0,1,-8),BLAST_FURNACE);
        for(int sx:new int[]{-1,1}) put.accept(at(sx*4,1,-2),LANTERN);
        }
        // Cache sealed in the back wall behind a gilded marker.
        int cx=cacheX();
        for(int dy=-1;dy<=1;dy++) for(int dx=-1;dx<=1;dx++) for(int dz=1;dz<=3;dz++)
            if(!(dx==0 && dy==0 && dz==2)) put.accept(at(cx+dx,1+dy,-WALL-dz),POLISHED_BLACKSTONE_BRICKS);
        // New production pieces adopt the approved Concept A; saved legacy starts retain their layout.
        if(architecture>=1 && architecture<3) new DungeonArchitecture(world,boundingBox,clip,this::at).fortress();
        if(architecture==2) new DungeonArchitecture(world,boundingBox,clip,this::at).fortressGrand();
        if(architecture>=4) new DungeonExpansion(world,boundingBox,clip,this::at,architecture>=7).fortress();
        if(architecture>=5) new DungeonExpansion(world,boundingBox,clip,this::at,architecture>=7).fortressScenery();
        if(architecture>=6) new DungeonExpansion(world,boundingBox,clip,this::at,architecture>=7).fortressInterior();
        if(architecture>=8) new DungeonExpansion(world,boundingBox,clip,this::at,true).fortressFacade();
        if(architecture>=9) new DungeonExpansion(world,boundingBox,clip,this::at,true).fortressLandscape();
        if(architecture>=10) new DungeonExpansion(world,boundingBox,clip,this::at,true).fortressCrown();
        if(architecture>=3) {
            var supply=ResourceKey.create(Registries.LOOT_TABLE,net.minecraft.resources.ResourceLocation.withDefaultNamespace("chests/nether_bridge"));
            if(architecture>=5 && clip.isInside(at(23,1,44))) createChest(world,clip,random,at(23,1,44),supply,null);
            if(architecture>=4) {
                if(clip.isInside(at(-39,1,25))) createChest(world,clip,random,at(-39,1,25),supply,null);
                if(clip.isInside(at(-39,12,24))) createChest(world,clip,random,at(-39,12,24),supply,null);
                if(clip.isInside(at(40,1,-18))) createChest(world,clip,random,at(40,1,-18),supply,null);
                if(clip.isInside(at(43,1,-12))) createChest(world,clip,random,at(43,1,-12),supply,null);
            }
            if(clip.isInside(at(-12,1,8))) createChest(world,clip,random,at(-12,1,8),supply,null);
            if(clip.isInside(at(12,1,10))) createChest(world,clip,random,at(12,1,10),supply,null);
            if(architecture>=9 && clip.isInside(at(42,1,13))) createChest(world,clip,random,at(42,1,13),supply,null);
        }
        var cache=cache();
        if(clip.isInside(cache)) createChest(world,clip,random,cache,ResourceKey.create(Registries.LOOT_TABLE,RModded.id("chests/fortress_cache")),null);
        put.accept(marker(),GILDED_BLACKSTONE);
        var home=forge();
        if(clip.isInside(home) && world.getDifficulty()!=net.minecraft.world.Difficulty.PEACEFUL) {
            var boss=BossesModule.CINDER_TITAN.get().create(world.getLevel());
            if(boss!=null) { boss.moveTo(home.getBottomCenter()); boss.bind(home); world.addFreshEntity(boss); }
        }
    }
}
