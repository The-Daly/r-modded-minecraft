package com.rmodded.military;

import com.rmodded.RModded;
import java.util.UUID;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import static net.minecraft.world.level.block.Blocks.*;

/** Battleship piece. Layout x runs bow (+X) to stern (-X), z is beam, y=0 is sea level.
 * Main deck is y=2; the hold below (y=-2..1) is sealed by a hatch the captain holds shut.
 */
final class Warship extends StructurePiece {
    static final int HALF_LENGTH=22, HALF_WIDTH=6;
    static final int DECK=2, KEEL=-4;
    /** Crew size including the captain. */
    static final int CREW=9;
    /** Hold hatch in the main deck, relative to the centre. */
    static final int HATCH_X=-4;

    final long seed;
    Warship(BlockPos p,long seed) {
        super(MilitaryModule.SHIP_PIECE.get(),0,new BoundingBox(p.getX()-HALF_LENGTH-2,p.getY()+KEEL-1,p.getZ()-HALF_LENGTH-2,
            p.getX()+HALF_LENGTH+2,p.getY()+16,p.getZ()+HALF_LENGTH+2));
        this.seed=seed;
    }
    Warship(CompoundTag tag) {
        super(MilitaryModule.SHIP_PIECE.get(),tag);
        seed=tag.getLong("Plan");
    }
    @Override protected void addAdditionalSaveData(StructurePieceSerializationContext ctx,CompoundTag tag) {
        tag.putLong("Plan",seed);
    }
    BlockPos center() { return boundingBox.getCenter().atY(boundingBox.minY()-KEEL+1); }
    BlockPos at(int x,int y,int z) {
        for(int i=0;i<(seed&3);i++) { int a=x; x=-z; z=a; }
        return center().offset(x,y,z);
    }
    BoundingBox hatch() { return BoundingBox.fromCorners(at(HATCH_X-1,DECK,-1),at(HATCH_X+1,DECK,1)); }

    /** Half-beam of the hull at a given x: tapered towards the bow and slightly at the stern. */
    static int beam(int x) {
        if(x>HALF_LENGTH-8) return Math.max(0,HALF_WIDTH-(x-(HALF_LENGTH-8)+1)/2);
        if(x<-HALF_LENGTH+3) return HALF_WIDTH-1;
        return HALF_WIDTH;
    }

    ResourceLocation faction(LevelReader world) {
        var biome=world.getBiome(center());
        boolean cold=biome.is(BiomeTags.SPAWNS_COLD_VARIANT_FROGS) || biome.is(BiomeTags.SPAWNS_SNOW_FOXES);
        return MarineFaction.choose(cold,false,(int)Math.floorMod(seed>>>4,100L));
    }

    @Override public void postProcess(WorldGenLevel world,StructureManager manager,ChunkGenerator generator,
            RandomSource random,BoundingBox clip,ChunkPos chunk,BlockPos origin) {
        new Site(world,clip,random).build();
    }

    private final class Site {
        final WorldGenLevel world;
        final BoundingBox clip;
        final RandomSource random;
        final ResourceLocation faction;
        final Block stripe;
        final UUID crew=new UUID(seed^0x5417L,center().asLong());
        Site(WorldGenLevel world,BoundingBox clip,RandomSource random) {
            this.world=world; this.clip=clip; this.random=random;
            faction=faction(world);
            stripe=MarineFaction.RUSSIAN.equals(faction)?RED_CONCRETE:MarineFaction.FREE_COMPANY.equals(faction)?BLACK_CONCRETE:BLUE_CONCRETE;
        }
        void put(int x,int y,int z,Block b) {
            var p=at(x,y,z);
            if(clip.isInside(p)) world.setBlock(p,b.defaultBlockState(),2);
        }
        void chest(int x,int y,int z,String table) {
            createChest(world,clip,random,at(x,y,z),ResourceKey.create(Registries.LOOT_TABLE,RModded.id("chests/"+table)),null);
        }
        void sailor(int x,int y,int z,MarineRole role,int kit) {
            var p=at(x,y,z);
            if(!clip.isInside(p) || world.getDifficulty()==Difficulty.PEACEFUL ||
                !world.getLevel().getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) return;
            var marine=MilitaryModule.MARINE.get().create(world.getLevel());
            if(marine==null) return;
            marine.setPos(p.getBottomCenter());
            marine.deployClass(crew,faction,Marine.Mood.HOSTILE,null,0,role,kit);
            marine.guard(p);
            if(role==MarineRole.OFFICER) marine.command(hatch());
            world.addFreshEntity(marine);
        }
        void turret(int x) {
            for(int a=-2;a<=2;a++) for(int b=-2;b<=2;b++) {
                if(Math.abs(a)+Math.abs(b)<=3) { put(x+a,DECK+1,b,GRAY_CONCRETE); put(x+a,DECK+2,b,LIGHT_GRAY_CONCRETE); }
            }
            int dir=x>0?1:-1;
            for(int i=3;i<=7;i++) for(int b:new int[]{-1,1}) put(x+dir*i,DECK+2,b,IRON_BARS);
            put(x,DECK+3,0,LIGHTNING_ROD);
        }
        void build() {
            // Hull: V-shaped shell from keel to deck, hollow hold, rails above the deck.
            for(int x=-HALF_LENGTH;x<=HALF_LENGTH;x++) {
                int w=beam(x);
                boolean end=Math.abs(x)==HALF_LENGTH || w==0;
                for(int y=KEEL;y<DECK;y++) {
                    int hw=Math.max(0,w-(1-y));
                    for(int z=-hw;z<=hw;z++) {
                        boolean shell=end || y==KEEL || Math.abs(z)==hw || x==-HALF_LENGTH+1;
                        put(x,y,z,shell?(y==1?stripe:DARK_OAK_PLANKS):(y==KEEL+1?SPRUCE_PLANKS:AIR));
                    }
                }
                for(int z=-w;z<=w;z++) {
                    put(x,DECK,z,Math.abs(z)==w?POLISHED_DEEPSLATE:SPRUCE_PLANKS);
                    for(int y=DECK+1;y<=DECK+13;y++) put(x,y,z,y==DECK+1 && (Math.abs(z)==w || end)?COBBLESTONE_WALL:AIR);
                }
            }
            // Hold: hatch sealed with the vault gate block, loot and supplies.
            for(int dx=-1;dx<=1;dx++) for(int dz=-1;dz<=1;dz++) put(HATCH_X+dx,DECK,dz,Compound.GATE);
            put(HATCH_X,KEEL+2,0,LANTERN);
            for(int y=KEEL+2;y<DECK;y++) put(HATCH_X,y,1,SCAFFOLDING);
            chest(HATCH_X-3,KEEL+2,-2,"battleship_hold");
            chest(HATCH_X-3,KEEL+2,2,"battleship_hold");
            chest(HATCH_X+3,KEEL+2,-2,"naval_armory");
            put(HATCH_X+3,KEEL+2,2,BARREL);
            // Bridge superstructure amidships.
            for(int x=-12;x<=-6;x++) for(int z=-3;z<=3;z++) for(int y=DECK+1;y<=DECK+7;y++) {
                boolean wall=x==-12 || x==-6 || Math.abs(z)==3;
                boolean window=(y==DECK+3 || y==DECK+6) && wall && (x+z)%2==0;
                boolean floor=y==DECK+4;
                if(wall) put(x,y,z,window?GLASS_PANE:LIGHT_GRAY_CONCRETE);
                else if(floor) put(x,y,z,SPRUCE_PLANKS);
            }
            for(int y=DECK+1;y<=DECK+3;y++) put(-6,y,0,AIR);
            for(int y=DECK+1;y<=DECK+4;y++) put(-11,y,2,SCAFFOLDING);
            for(int x=-12;x<=-6;x++) for(int z=-3;z<=3;z++) put(x,DECK+8,z,GRAY_CONCRETE);
            put(-9,DECK+5,0,LECTERN);
            put(-8,DECK+5,-2,CARTOGRAPHY_TABLE);
            chest(-10,DECK+5,-2,"field_supplies");
            // Funnel and mast.
            for(int y=DECK+9;y<=DECK+12;y++) for(int x=-10;x<=-8;x++) put(x,y,0,y==DECK+12?BLACK_CONCRETE:stripe);
            put(-9,DECK+13,0,CAMPFIRE);
            for(int y=DECK+1;y<=DECK+12;y++) put(2,y,0,SPRUCE_FENCE);
            for(int z=-2;z<=2;z++) put(2,DECK+10,z,SPRUCE_FENCE);
            put(2,DECK+12,1,stripe);
            put(2,DECK+12,2,stripe);
            turret(11);
            turret(-17);
            // Boarding steps on each beam: step from a boat onto the lower block, then up to a gap in the rail.
            for(int side:new int[]{-1,1}) for(int x=-1;x<=1;x++) {
                put(x,0,side*(HALF_WIDTH+2),SPRUCE_PLANKS);
                put(x,1,side*(HALF_WIDTH+1),SPRUCE_PLANKS);
                put(x,DECK+1,side*HALF_WIDTH,AIR);
            }
            // Anchor chain at the bow.
            for(int y=-1;y<=DECK;y++) put(HALF_LENGTH-6,y,beam(HALF_LENGTH-6)+1,CHAIN);
            // Crew of 9: deck watch, turret gunners, bridge snipers, captain by the hatch.
            sailor(14,DECK+1,0,MarineRole.HEAVY_GUNNER,3);
            sailor(-14,DECK+1,0,MarineRole.HEAVY_GUNNER,2);
            sailor(6,DECK+1,-3,MarineRole.RIFLEMAN,0);
            sailor(6,DECK+1,3,MarineRole.RIFLEMAN,3);
            sailor(-2,DECK+1,-4,MarineRole.MARKSMAN,1);
            sailor(-9,DECK+5,1,MarineRole.SNIPER,1);
            sailor(-2,DECK+1,4,MarineRole.SCOUT,0);
            sailor(HATCH_X-2,DECK+1,2,MarineRole.ELITE_GUARD,2);
            sailor(HATCH_X+2,DECK+1,0,MarineRole.OFFICER,2);
        }
    }
}
