package com.rmodded.guide;

import com.rmodded.RModded;
import com.rmodded.creatures.CreaturesModule;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import static net.minecraft.world.level.block.Blocks.*;

/** Lab layout: research building at -X, greenhouse wing at +X, y=0 is the floor. */
final class LabSite extends StructurePiece {
    static final int R=Laboratory.RADIUS;
    static final String[] VARIETIES={"bell","jalapeno","frost","ghost","volcano"};
    /** Anomalies that took over the site: two gremlins in the wing, a troll in the broken cell. */
    static final int ANOMALIES=3;
    /** Mature crops in the beds; beds are watered so they persist. */
    static final int BEDS=4;

    final long seed;
    LabSite(BlockPos p,long seed) {
        super(GuideModule.LAB_PIECE.get(),0,new BoundingBox(p.getX()-R,p.getY()-8,p.getZ()-R,p.getX()+R,p.getY()+10,p.getZ()+R));
        this.seed=seed;
    }
    LabSite(CompoundTag tag) {
        super(GuideModule.LAB_PIECE.get(),tag);
        seed=tag.getLong("Plan");
    }
    @Override protected void addAdditionalSaveData(StructurePieceSerializationContext ctx,CompoundTag tag) { tag.putLong("Plan",seed); }
    BlockPos center() { return boundingBox.getCenter().atY(boundingBox.minY()+8); }
    BlockPos at(int x,int y,int z) {
        for(int i=0;i<(seed&3);i++) { int a=x; x=-z; z=a; }
        return center().offset(x,y,z);
    }
    /** Deterministic per-cell decay so every chunk agrees on which panes broke. */
    boolean decayed(int x,int y,int z,int percent) {
        long h=seed^(x*0x9E3779B97F4A7C15L)^(y*0xC2B2AE3D27D4EB4FL)^(z*0x165667B19E3779F9L);
        h^=h>>>29; h*=0xBF58476D1CE4E5B9L; h^=h>>>32;
        return Math.floorMod(h,100L)<percent;
    }

    @Override public void postProcess(WorldGenLevel world,StructureManager manager,ChunkGenerator generator,
            RandomSource random,BoundingBox clip,ChunkPos chunk,BlockPos origin) {
        new Site(world,clip,random).build();
    }

    private final class Site {
        final WorldGenLevel world; final BoundingBox clip; final RandomSource random;
        Site(WorldGenLevel world,BoundingBox clip,RandomSource random) { this.world=world; this.clip=clip; this.random=random; }
        void set(int x,int y,int z,BlockState s) { var p=at(x,y,z); if(clip.isInside(p)) world.setBlock(p,s,2); }
        void put(int x,int y,int z,Block b) { set(x,y,z,b.defaultBlockState()); }
        void chest(int x,int z,String table) {
            createChest(world,clip,random,at(x,1,z),ResourceKey.create(Registries.LOOT_TABLE,RModded.id("chests/"+table)),null);
        }
        void anomaly(EntityType<? extends Mob> type,int x,int y,int z) {
            var p=at(x,y,z);
            if(!clip.isInside(p) || world.getDifficulty()==Difficulty.PEACEFUL
                || !world.getLevel().getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) return;
            var mob=type.create(world.getLevel());
            if(mob==null) return;
            mob.moveTo(p.getBottomCenter());
            mob.setPersistenceRequired();
            mob.addTag("rmodded:lab_anomaly");
            world.addFreshEntity(mob);
        }
        void build() {
            for(int x=-R;x<=R;x++) for(int z=-R;z<=R;z++) {
                if(!clip.isInside(at(x,0,z))) continue;
                for(int y=-1;y>=-8;y--) {
                    var p=at(x,y,z);
                    if(world.getBlockState(p).isSolidRender(world,p)) break;
                    put(x,y,z,COBBLESTONE);
                }
                put(x,0,z,decayed(x,0,z,25)?MOSS_BLOCK:decayed(x,0,z,40)?COARSE_DIRT:GRASS_BLOCK);
                for(int y=1;y<=10;y++) put(x,y,z,AIR);
            }
            research();
            greenhouse();
            put(-11,1,8,decayed(1,1,1,50)?MOSSY_COBBLESTONE_WALL:COBBLESTONE_WALL);
            anomaly(CreaturesModule.GREMLIN.get(),5,1,-1);
            anomaly(CreaturesModule.GREMLIN.get(),5,1,1);
            anomaly(CreaturesModule.TROLL.get(),-7,1,3);
        }
        void research() {
            // Concrete block, x -10..1, z -6..6, ceiling at y=5, cracked walls and roof.
            for(int x=-10;x<=1;x++) for(int z=-6;z<=6;z++) {
                put(x,0,z,decayed(x,0,z,20)?CRACKED_STONE_BRICKS:SMOOTH_STONE);
                boolean wall=x==-10 || x==1 || Math.abs(z)==6;
                boolean door=x==1 && Math.abs(z)<=1;
                for(int y=1;y<=4;y++) {
                    if(wall && !door) {
                        boolean window=y==2 && (x+z)%3==0;
                        put(x,y,z,decayed(x,y,z,12)?AIR:window?(decayed(x,y,z,50)?AIR:GLASS_PANE):(y==1?LIGHT_GRAY_CONCRETE:WHITE_CONCRETE));
                    } else if(!wall && decayed(x,y,z,4) && y==1) put(x,y,z,COBWEB);
                }
                put(x,5,z,decayed(x,5,z,18)?AIR:decayed(x,5,z,30)?MOSSY_STONE_BRICKS:SMOOTH_STONE_SLAB);
            }
            // Benches and equipment.
            for(int x=-8;x<=-3;x++) put(x,1,-4,WHITE_CONCRETE);
            put(-7,2,-4,BREWING_STAND);
            put(-5,2,-4,BREWING_STAND);
            put(-4,2,-4,FLOWER_POT);
            put(-8,1,-1,CAULDRON);
            put(-3,1,-1,LECTERN);
            put(-9,1,-5,BARREL);
            put(-9,2,-5,BARREL);
            chest(-6,-1,"remmy_lab");
            chest(-2,-5,"remmy_lab");
            // Containment cell, x -9..-6, z 2..5, its iron bars partly torn out.
            for(int x=-9;x<=-6;x++) for(int z=2;z<=5;z++) {
                if(x==-6 || z==2) for(int y=1;y<=3;y++) put(x,y,z,decayed(x,y,z,35)?AIR:IRON_BARS);
                put(x,0,z,POLISHED_DEEPSLATE);
            }
            put(-7,3,4,LANTERN);
            put(-8,1,5,SCULK_VEIN);
        }
        void greenhouse() {
            // Glass wing x 2..10, z -5..5 with watered pepper beds; many panes broken.
            for(int x=2;x<=10;x++) for(int z=-5;z<=5;z++) {
                boolean wall=x==10 || Math.abs(z)==5;
                for(int y=1;y<=5;y++) {
                    boolean roof=y==5;
                    if((wall && y<5) || roof) put(x,y,z,decayed(x,y,z,roof?45:30)?AIR:GLASS);
                }
                put(x,0,z,SMOOTH_STONE);
            }
            var crops=new java.util.ArrayList<BlockState>();
            for(var v:VARIETIES) {
                var block=BuiltInRegistries.BLOCK.getOptional(RModded.id(v+"_pepper_crop"));
                block.ifPresent(b->crops.add(b instanceof CropBlock crop?crop.getStateForAge(crop.getMaxAge()):b.defaultBlockState()));
            }
            for(int bed=0;bed<BEDS;bed++) {
                int z=bed<2?-3+bed:2+(bed-2);
                // Keep all six crops within the center chunk for every quarter-turn.
                // This avoids crop neighbor updates across partially placed chunks.
                for(int x=2;x<=7;x++) {
                    set(x,0,z,FARMLAND.defaultBlockState().setValue(net.minecraft.world.level.block.FarmBlock.MOISTURE,7));
                    if(!crops.isEmpty()) set(x,1,z,crops.get((int)Math.floorMod(seed+x*7L+z*13L,(long)crops.size())));
                }
            }
            for(int x=2;x<=7;x++) put(x,0,0,WATER);
            // Supplemental greenhouse lamps keep the plants viable under nearby forest canopy.
            for(int x:new int[]{3,6}) for(int z:new int[]{-2,2}) put(x,4,z,SEA_LANTERN);
            for(int x=3;x<=8;x+=5) for(int z:new int[]{-4,4}) put(x,1,z,MOSS_CARPET);
            put(9,1,-4,COMPOSTER);
        }
    }
}
