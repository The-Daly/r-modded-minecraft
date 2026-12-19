package com.rmodded.military;

import com.rmodded.RModded;
import java.util.UUID;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.*;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import static net.minecraft.world.level.block.Blocks.*;

/** Headquarters compound piece. Layout coordinates are relative to the centre,
 * with -Z towards the command building and +Z towards the main gate.
 */
final class Compound extends StructurePiece {
    static final int R=Headquarters.RADIUS;
    /** Garrison size including the commander; bounded so a compound never floods the area. */
    static final int GARRISON=12;
    /** Vault gate, relative to the centre: x in [-1,1], y in [1,3], z = GATE_Z. */
    static final int GATE_Z=-10;
    static final Block GATE=REINFORCED_DEEPSLATE;
    private static final TagKey<Biome> COLD=TagKey.create(Registries.BIOME,ResourceLocation.parse("c:is_cold"));
    private static final TagKey<Biome> DRY=TagKey.create(Registries.BIOME,ResourceLocation.parse("c:is_dry"));

    final long seed;
    Compound(BlockPos p,long seed) {
        super(MilitaryModule.HQ_PIECE.get(),0,new BoundingBox(p.getX()-R,p.getY()-10,p.getZ()-R,p.getX()+R,p.getY()+14,p.getZ()+R));
        this.seed=seed;
    }
    Compound(CompoundTag tag) {
        super(MilitaryModule.HQ_PIECE.get(),tag);
        seed=tag.getLong("Plan");
    }
    @Override protected void addAdditionalSaveData(StructurePieceSerializationContext ctx,CompoundTag tag) {
        tag.putLong("Plan",seed);
    }
    BlockPos center() { return boundingBox.getCenter().atY(boundingBox.minY()+10); }

    /** Rotates a layout offset by the plan's quarter turns, matching {@link Site#at}. */
    BlockPos at(int x,int y,int z) {
        for(int i=0;i<(seed&3);i++) { int a=x; x=-z; z=a; }
        return center().offset(x,y,z);
    }
    BoundingBox gate() { return BoundingBox.fromCorners(at(-1,1,GATE_Z),at(1,3,GATE_Z)); }

    /** Faction is fixed by plan seed and the biome at the centre, so every chunk agrees. */
    ResourceLocation faction(LevelReader world) {
        var biome=world.getBiome(center());
        return MarineFaction.choose(biome.is(COLD) || biome.is(BiomeTags.SPAWNS_COLD_VARIANT_FROGS),
            biome.is(DRY) || biome.is(BiomeTags.IS_BADLANDS),(int)Math.floorMod(seed>>>4,100L));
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
        final Block banner;
        final UUID squad=new UUID(seed,center().asLong());
        Site(WorldGenLevel world,BoundingBox clip,RandomSource random) {
            this.world=world; this.clip=clip; this.random=random;
            faction=faction(world);
            banner=MarineFaction.RUSSIAN.equals(faction)?RED_WOOL:MarineFaction.FREE_COMPANY.equals(faction)?BLACK_WOOL:BLUE_WOOL;
        }
        void put(int x,int y,int z,Block b) {
            var p=at(x,y,z);
            if(clip.isInside(p)) world.setBlock(p,b.defaultBlockState(),2);
        }
        void pillar(int x,int z,int from,int to,Block b) { for(int y=from;y<=to;y++) put(x,y,z,b); }
        void chest(int x,int y,int z,String table) {
            createChest(world,clip,random,at(x,y,z),ResourceKey.create(Registries.LOOT_TABLE,RModded.id("chests/"+table)),null);
        }
        void guard(int x,int y,int z,MarineRole role,int kit) {
            var p=at(x,y,z);
            if(!clip.isInside(p) || world.getDifficulty()==Difficulty.PEACEFUL ||
                !world.getLevel().getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) return;
            var marine=MilitaryModule.MARINE.get().create(world.getLevel());
            if(marine==null) return;
            marine.setPos(p.getBottomCenter());
            marine.deployClass(squad,faction,Marine.Mood.HOSTILE,null,0,role,kit);
            marine.guard(p);
            if(role==MarineRole.OFFICER) marine.command(gate());
            world.addFreshEntity(marine);
        }
        void tower(int x,int z) {
            for(int a=-2;a<=2;a++) for(int b=-2;b<=2;b++) {
                if(Math.abs(a)==2 && Math.abs(b)==2) pillar(x+a,z+b,1,8,STONE_BRICKS);
                put(x+a,5,z+b,DARK_OAK_PLANKS);
                if(Math.max(Math.abs(a),Math.abs(b))==2) put(x+a,6,z+b,COBBLESTONE_WALL);
                put(x+a,9,z+b,DEEPSLATE_TILES);
            }
            pillar(x,z,1,4,STONE_BRICKS);
            put(x,6,z,LANTERN);
            put(x,10,z,banner);
        }
        void tent(int x,int z) {
            for(int i=-2;i<=2;i++) for(int j=-2;j<=2;j++) {
                int top=4-Math.abs(i);
                put(x+i,0,z+j,SPRUCE_PLANKS);
                put(x+i,top,z+j,j==-2 || j==2?banner:LIGHT_GRAY_WOOL);
                if(Math.abs(i)==2 || j==-2) pillar(x+i,z+j,1,top-1,GRAY_WOOL);
            }
        }
        void command() {
            // Two-storey command building, x -9..9, z -16..-2, door facing the yard.
            for(int x=-9;x<=9;x++) for(int z=-16;z<=-2;z++) {
                put(x,0,z,POLISHED_DEEPSLATE);
                boolean wall=Math.abs(x)==9 || z==-16 || z==-2;
                if(wall && !(z==-2 && Math.abs(x)<=1)) {
                    pillar(x,z,1,9,x%3==0?POLISHED_BLACKSTONE_BRICKS:STONE_BRICKS);
                    if((x+z)%4==0) { put(x,2,z,IRON_BARS); put(x,7,z,IRON_BARS); }
                } else if(z>-10 || Math.abs(x)>4) put(x,5,z,SPRUCE_PLANKS);
                put(x,10,z,DEEPSLATE_TILES);
            }
            pillar(0,-2,3,4,STONE_BRICKS);
            // Vault: reinforced room at the back, x -4..4, z -16..-10, sealed by the gate.
            for(int x=-4;x<=4;x++) for(int z=-16;z<=GATE_Z;z++) {
                boolean shell=Math.abs(x)==4 || z==GATE_Z || z==-16;
                for(int y=1;y<=4;y++) put(x,y,z,shell?GATE:AIR);
                put(x,0,z,OBSIDIAN);
                put(x,5,z,GATE);
            }
            for(int x=-1;x<=1;x++) for(int y=1;y<=3;y++) put(x,y,GATE_Z,GATE);
            put(0,1,-14,LANTERN);
            chest(-2,1,-14,"hq_vault");
            chest(2,1,-14,"hq_vault");
            // Ground floor command post.
            put(-6,1,-6,LECTERN);
            put(6,1,-6,CARTOGRAPHY_TABLE);
            put(-6,1,-12,SMITHING_TABLE);
            put(6,1,-12,ANVIL);
            put(-7,6,-4,LANTERN);
            put(7,6,-4,LANTERN);
            chest(-7,6,-14,"naval_armory");
            chest(7,6,-14,"field_supplies");
            // Scaffolding to the upper storey (no facing to break under rotation).
            pillar(8,-3,1,5,SCAFFOLDING);
        }
        void build() {
            for(int x=-R;x<=R;x++) for(int z=-R;z<=R;z++) {
                if(!clip.isInside(at(x,0,z))) continue;
                for(int y=-1;y>=-10;y--) {
                    var p=at(x,y,z);
                    if(world.getBlockState(p).isSolidRender(world,p)) break;
                    put(x,y,z,COBBLESTONE);
                }
                put(x,0,z,Math.abs(x)<=1 || Math.abs(z)<=1?GRAVEL:Math.abs(x)+Math.abs(z)<8?STONE_BRICKS:COARSE_DIRT);
                for(int y=1;y<=14;y++) put(x,y,z,AIR);
            }
            // Perimeter wall with a single gate at +Z.
            for(int i=-R;i<=R;i++) for(int side:new int[]{-1,1}) {
                pillar(side*R,i,1,6,STONE_BRICKS);
                put(side*R,7,i,POLISHED_BLACKSTONE_BRICK_WALL);
                if(side<0 || Math.abs(i)>2) {
                    pillar(i,side*R,1,6,STONE_BRICKS);
                    put(i,7,side*R,POLISHED_BLACKSTONE_BRICK_WALL);
                }
            }
            for(int side:new int[]{-1,1}) {
                pillar(side*3,R,1,8,POLISHED_BASALT);
                put(side*3,9,R,banner);
            }
            for(int sx:new int[]{-1,1}) for(int sz:new int[]{-1,1}) tower(sx*(R-3),sz*(R-3));
            // Flag at the centre of the yard.
            pillar(0,4,1,9,SPRUCE_FENCE);
            for(int x=1;x<=3;x++) for(int y=7;y<=9;y++) put(x,y,4,banner);
            // Barracks and supply line along the yard.
            for(int side:new int[]{-1,1}) {
                tent(side*14,6);
                tent(side*14,13);
                chest(side*14,1,10,"field_supplies");
                put(side*11,1,2,SPRUCE_LOG);
                put(side*11,2,2,LANTERN);
            }
            command();
            // Garrison: 12 hostile guards, commander last so the vault is defined.
            guard(-2,1,R-2,MarineRole.HEAVY_GUNNER,3);
            guard(2,1,R-2,MarineRole.HEAVY_GUNNER,2);
            guard(-(R-3),6,R-3,MarineRole.SNIPER,1);
            guard(R-3,6,-(R-3),MarineRole.SNIPER,1);
            guard(-8,1,8,MarineRole.RIFLEMAN,0);
            guard(8,1,8,MarineRole.RIFLEMAN,3);
            guard(-8,1,16,MarineRole.RIFLEMAN,0);
            guard(8,1,16,MarineRole.MARKSMAN,1);
            guard(0,1,0,MarineRole.SCOUT,0);
            guard(-3,1,GATE_Z+2,MarineRole.ELITE_GUARD,2);
            guard(3,1,GATE_Z+2,MarineRole.ELITE_GUARD,2);
            guard(0,1,-6,MarineRole.OFFICER,2);
        }
    }
}
