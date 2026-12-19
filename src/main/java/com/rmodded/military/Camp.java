package com.rmodded.military;

import java.util.UUID;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import static net.minecraft.world.level.block.Blocks.*;
import com.rmodded.RModded;

final class Camp extends StructurePiece {
    final boolean fort;
    final long seed;
    final boolean scenery;
    Camp(BlockPos p,boolean fort,long seed) {
        super(MilitaryModule.PIECE.get(),0,box(p,16));
        this.fort=fort;
        this.seed=seed;
        this.scenery=true;
    }
    private static BoundingBox box(BlockPos p,int r) {
        return new BoundingBox(p.getX()-r,p.getY()-6,p.getZ()-r,p.getX()+r,p.getY()+12,p.getZ()+r);
    }
    Camp(CompoundTag tag) {
        super(MilitaryModule.PIECE.get(),tag);
        fort=tag.getBoolean("Fort");
        seed=tag.getLong("Plan");
        scenery=tag.getBoolean("Scenery");
    }
    @Override protected void addAdditionalSaveData(StructurePieceSerializationContext ctx,CompoundTag tag) {
        tag.putBoolean("Fort",fort);
        tag.putLong("Plan",seed);
        tag.putBoolean("Scenery",scenery);
    }
    @Override public void postProcess(WorldGenLevel world,StructureManager manager,ChunkGenerator generator,
            RandomSource random,BoundingBox clip,ChunkPos chunk,BlockPos origin) {
        new Site(world,clip,random).build();
    }
    private final class Site {
        final WorldGenLevel world;
        final BoundingBox clip;
        final RandomSource random;
        final Marine.Mood mood;
        final Block marker;
        final BlockPos center=boundingBox.getCenter().atY(boundingBox.minY()+6);
        Site(WorldGenLevel world,BoundingBox clip,RandomSource random) {
            this.world=world; this.clip=clip; this.random=random;
            mood=fort?Marine.Mood.HOSTILE:Marine.choose(Math.floorMod(seed>>>2,100),BuiltInRegistries.ITEM.containsKey(Marine.MONEY));
            marker=switch(mood) {
                case FRIENDLY -> GREEN_WOOL;
                case TOLL -> YELLOW_WOOL;
                case HOSTILE -> RED_WOOL;
            };
        }
        BlockPos at(int x,int y,int z) {
            for(int i=0;i<(seed&3);i++) { int a=x; x=-z; z=a; }
            return center.offset(x,y,z);
        }
        void put(int x,int y,int z,Block b) {
            var p=at(x,y,z);
            if(clip.isInside(p)) world.setBlock(p,b.defaultBlockState(),2);
        }
        void pillar(int x,int z,int height,Block b) {
            for(int y=1;y<=height;y++) put(x,y,z,b);
        }
        void chest(int x,int z,String name) {
            createChest(world,clip,random,at(x,1,z),ResourceKey.create(Registries.LOOT_TABLE,RModded.id("chests/"+name)),null);
        }
        void sentry(int x,int z,int role) {
            var p=at(x,1,z);
            if(!clip.isInside(p) || world.getDifficulty()==Difficulty.PEACEFUL ||
                !world.getLevel().getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) return;
            var guard=MilitaryModule.MARINE.get().create(world.getLevel());
            guard.setPos(p.getBottomCenter());
            guard.deploy(new UUID(seed,center.asLong()),mood,null,0,role%4);
            var gun=switch(role%4) {
                case 0 -> com.rmodded.guns.Arsenal.UMP.get();
                case 1 -> com.rmodded.guns.Arsenal.M14.get();
                case 2 -> com.rmodded.guns.Arsenal.M16.get();
                default -> com.rmodded.guns.Arsenal.AK47.get();
            };
            guard.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND,new net.minecraft.world.item.ItemStack(gun));
            guard.reserveUtility(role==2?2:1);
            guard.guard(p);
            world.addFreshEntity(guard);
        }
        void tent(int x,int z) {
            for(int i=-2;i<=2;i++) for(int j=-2;j<=2;j++) {
                int top=4-Math.abs(i);
                put(x+i,0,z+j,SPRUCE_PLANKS);
                put(x+i,top,z+j,Math.floorMod(i*13+j*7+(int)seed,5)==0?BROWN_WOOL:GREEN_WOOL);
                if(Math.abs(i)==2 || j==-2) pillar(x+i,z+j,top-1,Math.floorMod(i+j,3)==0?BROWN_WOOL:GREEN_WOOL);
            }
            put(x-1,1,z-1,CRAFTING_TABLE);
            put(x+1,1,z-1,LANTERN);
        }
        void barracks(int x,int z) {
            for(int a=-2;a<=2;a++) for(int b=-2;b<=2;b++) {
                put(x+a,0,z+b,POLISHED_ANDESITE);
                boolean edge=Math.abs(a)==2 || Math.abs(b)==2;
                if(edge && !(a==0 && b==2)) pillar(x+a,z+b,3,GREEN_TERRACOTTA);
                if(Math.abs(a)==2 && b==0) put(x+a,2,z+b,GLASS);
                put(x+a,4,z+b,GRAY_CONCRETE);
            }
            put(x-1,1,z-1,BARREL);
            put(x+1,1,z-1,WHITE_CARPET);
            put(x,3,z,LANTERN);
        }
        void tower(int x,int z) {
            for(int a=-2;a<=2;a++) for(int b=-2;b<=2;b++) {
                if(Math.abs(a)==2 && Math.abs(b)==2) pillar(x+a,z+b,8,LIGHT_GRAY_CONCRETE);
                put(x+a,5,z+b,GRAY_CONCRETE);
                if(Math.max(Math.abs(a),Math.abs(b))==2) put(x+a,6,z+b,IRON_BARS);
                put(x+a,9,z+b,GRAY_CONCRETE);
            }
            put(x,6,z,LANTERN);
            pillar(x,z,4,STONE_BRICKS);
            put(x,10,z,marker);
            pillar(x+1,z,5,SCAFFOLDING);
        }
        void armory() {
            for(int x=-5;x<=5;x++) for(int z=-13;z<=-6;z++) {
                put(x,0,z,POLISHED_ANDESITE);
                if((Math.abs(x)==5 || z==-13 || z==-6) && !(z==-6 && Math.abs(x)<=1)) {
                    pillar(x,z,4,STONE_BRICKS);
                    if(z==-6 && Math.abs(x)==3) put(x,2,z,IRON_BARS);
                }
                put(x,5,z,DEEPSLATE_TILES);
            }
            put(-2,1,-12,SMITHING_TABLE);
            put(2,1,-12,ANVIL);
            put(0,1,-12,LANTERN);
            chest(-4,-10,"naval_armory");
            chest(4,-10,"naval_armory");
            sentry(0,-8,3);
        }
        void operations() {
            for(int x=-6;x<=6;x++) for(int z=-15;z<=-8;z++) {
                put(x,0,z,POLISHED_ANDESITE);
                if(Math.abs(x)==6 || z==-15 || z==-8) {
                    pillar(x,z,4,Math.abs(x)==6?GREEN_TERRACOTTA:LIGHT_GRAY_CONCRETE);
                    if(z==-8 && Math.abs(x)<=1) pillar(x,z,3,AIR);
                    if(z==-8 && Math.abs(x)>=3 && Math.abs(x)<=4 || Math.abs(x)==6 && z%3==0)
                        put(x,2,z,GLASS);
                }
                put(x,5,z,GRAY_CONCRETE);
                if(Math.abs(x)==6 || z==-15 || z==-8) put(x,6,z,IRON_BARS);
            }
            for(int i=-2;i<=2;i++) put(i,4,-8,GREEN_TERRACOTTA);
            for(int side:new int[]{-1,1}) {
                put(side*2,1,-9,LANTERN);
                put(side*5,1,-14,BARREL);
                put(side*4,1,-14,side<0?CARTOGRAPHY_TABLE:SMITHING_TABLE);
                put(side*3,1,-11,SPRUCE_PLANKS);
                put(side*3,2,-11,LANTERN);
            }
            pillar(4,-13,10,IRON_BARS);
            put(4,11,-13,marker);
            for(int y=1;y<=5;y++) put(-5,y,-14,BOOKSHELF);
            put(0,1,-14,LECTERN);
            chest(-3,-13,"naval_armory");
            chest(3,-13,"field_supplies");
            put(0,2,-15,SEA_LANTERN);
        }
        // All coordinates are local to the camp. Plan selection must match across chunk boundaries.
        void fieldCamp() {
            int plan=(int)((seed>>>8)&3);
            int west=plan==1?-9:-6;
            int east=plan==2?9:6;
            int wz=plan==3?-2:-4;
            int ez=plan==1?-1:-4;
            int aid=plan==1 || plan==3 ? -7 : 7;
            operations();
            barracks(west,wz);
            barracks(east,ez);
            chest(west,wz,"field_supplies");
            tower(-aid,8);
            
            tent(aid,6);
            put(aid,1,5,BARREL);
            put(aid-1,1,6,BREWING_STAND);
            put(aid+1,1,6,WHITE_WOOL);
            put(aid+1,2,6,LANTERN);
            put(aid,1,6,WHITE_CARPET);
            for(int side:new int[]{-1,1}) {
                for(int x=-10;x<=10;x++)
                    if(Math.abs(x)>(side>0?2:6)) pillar(x,11*side,1+(Math.abs(x)%4==0?1:0),SPRUCE_LOG);
                pillar(2*side,11,3,SPRUCE_FENCE);
                put(2*side,4,11,LANTERN);
                put(side*2,1,3,SPRUCE_LOG);
            }
            switch(plan) {
                case 0 -> { // Covered mess with open sides and benches.
                    for(int x=-4;x<=4;x++) for(int z=5;z<=9;z++) {
                        put(x,5,z,x%2==0?GREEN_WOOL:BROWN_WOOL);
                        if(Math.abs(x)==4 && (z==5 || z==9)) pillar(x,z,4,SPRUCE_FENCE);
                        if(Math.abs(x)==3 && z>5 && z<9) put(x,1,z,SPRUCE_SLAB);
                    }
                    put(0,4,7,GLOWSTONE);
                    put(-4,1,7,SMOKER);
                    put(4,1,7,CAULDRON);
                }
                case 1 -> { // Relay yard and map desk.
                    for(int x:new int[]{-12,-8}) pillar(x,-8,10,IRON_BARS);
                    for(int x=-12;x<=-8;x++) put(x,9,-8,IRON_BARS);
                    put(-12,11,-8,REDSTONE_TORCH);
                    put(-8,11,-8,REDSTONE_TORCH);
                    put(-10,1,-7,CARTOGRAPHY_TABLE);
                    put(-11,1,-7,BARREL);
                    put(-11,2,-7,LANTERN);
                }
                case 2 -> { // Second watchtower overlooking the northern approach.
                    tower(-12,-7);
                    
                    for(int x=8;x<=12;x++) pillar(x,3,1,STONE_BRICKS);
                    put(12,2,3,LANTERN);
                }
                default -> { // Freight checkpoint with a clear three-block gate.
                    for(int x=-4;x<=4;x++) {
                        put(x,6,11,STRIPPED_SPRUCE_LOG);
                        put(x,7,11,GREEN_TERRACOTTA);
                        if(Math.abs(x)==4) pillar(x,11,5,STONE_BRICKS);
                        if(Math.abs(x)==3) {
                            put(x,1,8,BARREL);
                            put(x,1,9,COMPOSTER);
                            put(x,2,8,LANTERN);
                        }
                    }
                }
            }
            int count=4+(int)((seed>>>12)%3);
            int[][] posts={{west,wz+3},{east,ez+3},{-2,9},{2,9},{-2,-6},{2,-6}};
            for(int i=0;i<count;i++) sentry(posts[i][0],posts[i][1],i%4);
        }
        // Keep the entrance and existing soldier posts open. New decoration is
        // confined to the reserved footprint; old serialized starts are unchanged.
        void perimeterScenery(boolean enclosed) {
            int inner=enclosed?6:10, outer=enclosed?9:15;
            int front=enclosed?10:12, back=enclosed?13:15;
            int plan=(int)((seed>>>8)&3);
            for(int side:new int[]{-1,1}) {
                for(int x=3;x<=outer;x++) {
                    put(side*x,0,back,Math.floorMod(x+plan,4)==0?COBBLESTONE:GRAVEL);
                }
                for(int x=inner;x<=outer;x++) for(int z=front;z<=back;z++) {
                    put(side*x,0,z,(x+z)%3==0?ANDESITE:COARSE_DIRT);
                    if((x==inner||x==outer)&&(z==front||z==back)) {
                        pillar(side*x,z,3,SPRUCE_FENCE);
                    }
                    if(z<back) put(side*x,4,z,(x+z+plan)%4==0?BROWN_WOOL:GREEN_WOOL);
                }
                // An open rear edge links each shelter to the approach.
                put(side*outer,1,front+1,BARREL);
                put(side*outer,2,front+1,LANTERN);
                boolean repair=(side<0)==((plan&1)==0);
                put(side*(inner+1),1,front,repair?SMITHING_TABLE:CARTOGRAPHY_TABLE);
                put(side*(inner+2),1,front,repair?ANVIL:COMPOSTER);
                put(side*(inner+2),1,back-1,SPRUCE_SLAB);
            }
        }
        void build() {
            int r=boundingBox.getXSpan()/2;
            for(int x=-r;x<=r;x++) for(int z=-r;z<=r;z++) {
                if(!clip.isInside(at(x,0,z))) continue;
                for(int y=-1;y>=-6;y--) {
                    var p=at(x,y,z);
                    if(world.getBlockState(p).isSolidRender(world,p)) break;
                    put(x,y,z,COBBLESTONE);
                }
                boolean street=Math.abs(x)<=1 || Math.abs(z)<=1;
                put(x,0,z,r>=16?(street?GRAY_CONCRETE:Math.abs(x)==2 || Math.abs(z)==2?SMOOTH_STONE:COARSE_DIRT)
                        :street?GRAVEL:COARSE_DIRT);
                for(int y=1;y<=12;y++) put(x,y,z,AIR);
            }
            put(0,1,0,CAMPFIRE);
            if(!fort && r>=16) { fieldCamp(); if(scenery) perimeterScenery(false); return; }
            for(int side:new int[]{-1,1}) {
                int layout=(int)((seed>>>8)&3);
                int x=side*(fort?9:4+(layout&1));
                int tentZ=fort?-3:(layout>=2?0:-3);
                tent(x,tentZ);
                sentry(x,1,side<0?0:1);
                put(side*2,1,3,SPRUCE_LOG);
            }
            chest(fort?-9:-4,-3,"field_supplies");
            if(!fort) {
                if(r<12) return;
                tower(-8,8);
                
                int layout=(int)((seed>>>8)&3);
                int fieldTentX=layout%2==0?7:6;
                tent(fieldTentX,6);
                put(7,1,5,BARREL);
                put(6,1,5,BREWING_STAND);
                put(8,1,5,WHITE_WOOL);
                put(8,2,5,LANTERN);
                put(7,1,6,WHITE_CARPET);
                for(int side:new int[]{-1,1}) {
                    for(int i=-10;i<=10;i++)
                        if((side>0 || r<16 || Math.abs(i)>6) && Math.abs(i)>2) pillar(i,11*side,1+(Math.abs(i)%4==0?1:0),SPRUCE_LOG);
                    pillar(2*side,11,3,SPRUCE_FENCE);
                    put(2*side,4,11,LANTERN);
                    if(r<16) for(int i=4;i<=8;i++) put(side*i,1,-9,i%2==0?BARREL:SPRUCE_PLANKS);
                    if(r<16) put(side*6,2,-9,BROWN_WOOL);
                }
                put(-4,1,4,SMOKER);
                put(-5,1,4,CAULDRON);
                return;
            }
            for(int i=-15;i<=15;i++) {
                int h=4+(i&1);
                for(int side:new int[]{-1,1}) {
                    pillar(side*15,i,h,STONE_BRICKS);
                    if(side<0 || Math.abs(i)>2) pillar(i,side*15,h,STONE_BRICKS);
                }
            }
            for(int side:new int[]{-1,1}) {
                tower(side*13,13);
                tower(side*13,-13);
                tent(side*8,6);
                chest(side*8,6,"field_supplies");
                sentry(side*2,12,side<0?2:3);
                sentry(side*5,3,side<0?1:0);
                pillar(side*3,15,6,POLISHED_BASALT);
            }
            for(int x=-3;x<=3;x++) put(x,7,15,GREEN_TERRACOTTA);
            armory();
            if(scenery && r>=16) perimeterScenery(true);
        }
    }
}

