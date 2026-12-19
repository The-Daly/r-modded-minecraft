package com.rmodded.bosses;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import static net.minecraft.world.level.block.Blocks.*;

/** Concept A is the production architectural direction. All accents are local, deterministic
 * and clipped to the saved piece AND current chunk. No entity or loot work here. */
final class DungeonArchitecture {
    @FunctionalInterface interface Anchor { BlockPos at(int x,int y,int z); }
    private final WorldGenLevel world;
    private final BoundingBox bounds,clip;
    private final Anchor anchor;
    DungeonArchitecture(WorldGenLevel world, BoundingBox bounds, BoundingBox clip, Anchor anchor) {
        this.world=world;this.bounds=bounds;this.clip=clip;this.anchor=anchor;
    }
    void p(int x,int y,int z,Block b) { state(x,y,z,b.defaultBlockState()); }
    private void state(int x,int y,int z,BlockState s) {
        var pos=anchor.at(x,y,z);
        if(bounds.isInside(pos)&&clip.isInside(pos)) world.setBlock(pos,s,2);
    }
    void box(int x1,int y1,int z1,int x2,int y2,int z2,Block b) {
        for(int x=x1;x<=x2;x++) for(int z=z1;z<=z2;z++) {
            var q=anchor.at(x,y1,z);
            if(q.getX()<clip.minX()||q.getX()>clip.maxX()||q.getZ()<clip.minZ()||q.getZ()>clip.maxZ())continue;
            for(int y=y1;y<=y2;y++) p(x,y,z,b);
        }
    }
    void persistentLeaf(int x,int y,int z,Block block) { state(x,y,z,block.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT,true)); }
    void stair(int x,int y,int z,Block block,int dx,int dz) {
        var a=anchor.at(0,0,0);var b=anchor.at(dx,0,dz);
        Direction facing=b.getX()>a.getX()?Direction.EAST:b.getX()<a.getX()?Direction.WEST:b.getZ()>a.getZ()?Direction.SOUTH:Direction.NORTH;
        state(x,y,z,block.defaultBlockState().setValue(StairBlock.FACING,facing));
    }
    void pillar(int x,int z,int floor,int top,Block base,Block shaft,Block cap) {
        p(x,floor,z,base);for(int y=floor+1;y<top;y++)p(x,y,z,shaft);p(x,top,z,cap);
    }
    // Rooted ruin: layered gateway, side colonnades, roofed rear sanctuary, monumental roots.
    void forest() {
        for(int z=9;z<=13;z++)for(int x=-2;x<=2;x++)p(x,0,z,(x==0?CHISELED_STONE_BRICKS:MOSSY_STONE_BRICKS));
        for(int s:new int[]{-1,1}) {
            box(s*4-1,1,8,s*4+1,7,10,MOSSY_STONE_BRICKS);
            pillar(s*4,11,1,8,STONE_BRICKS,CHISELED_STONE_BRICKS,STONE_BRICK_SLAB);
            for(int z=-6;z<=6;z+=4) {
                pillar(s*8,z,1,7,CHISELED_STONE_BRICKS,MOSSY_STONE_BRICKS,STONE_BRICK_SLAB);
                p(s*7,6,z,SHROOMLIGHT);
            }
            box(s*9-1,8,-7,s*9+1,8,7,MOSSY_STONE_BRICKS);
            box(s*9,9,-7,s*9,9,7,STONE_BRICK_SLAB);
        }
        box(-4,8,8,4,8,10,STONE_BRICKS);box(-3,9,8,3,9,10,MOSSY_STONE_BRICKS);
        box(-2,10,9,2,10,9,CHISELED_STONE_BRICKS);p(0,11,9,STONE_BRICK_WALL);
        // Roofed rear gallery: open face and preserved central arena.
        for(int x=-6;x<=6;x+=4)pillar(x,-7,1,7,CHISELED_STONE_BRICKS,STONE_BRICKS,STONE_BRICK_SLAB);
        box(-7,8,-9,7,8,-6,MOSSY_STONE_BRICKS);
        box(-5,9,-9,5,9,-7,STONE_BRICKS);box(-3,10,-9,3,10,-8,MOSSY_STONE_BRICKS);
        // A sculpted ancient tree behind the sanctuary with exposed roots.
        box(8,1,-12,10,10,-10,DARK_OAK_LOG);
        for(int i=0;i<5;i++){box(8-i,1,-11,9-i,Math.max(1,4-i),-11,DARK_OAK_WOOD);box(10,1,-11+i,10,Math.max(1,4-i),-10+i,DARK_OAK_WOOD);}
        for(int x=5;x<=13;x++)for(int z=-13;z<=-7;z++)for(int y=10;y<=14;y++)
            if(Math.abs(x-9)+Math.abs(z+10)+Math.abs(y-12)<=7)p(x,y,z,AZALEA_LEAVES);
        for(int z=-6;z<=6;z++)if(z%2==0){p(-10,1,z,MOSS_BLOCK);p(10,1,z,FERN);}
        for(int s:new int[]{-1,1}){p(s*3,1,-4,MOSSY_STONE_BRICK_WALL);p(s*3,2,-4,SHROOMLIGHT);}
    }
    // Underground citadel: timber balconies, warm lanterns, hoard facade and surface cave portal.
    void goblin() {
        final int f=HoldPiece.FLOOR,c=HoldPiece.CEILING,z0=HoldPiece.SHAFT_Z;
        for(int s:new int[]{-1,1}) {
            for(int z=-8;z<=4;z+=4) {
                pillar(s*9,z,f+1,c-1,COBBLED_DEEPSLATE,STRIPPED_DARK_OAK_LOG,DARK_OAK_PLANKS);
                p(s*8,c-2,z,LANTERN);
            }
            box(s*8-1,f+4,-8,s*8+1,f+4,4,DARK_OAK_PLANKS);
            box(s*7,f+5,-8,s*7,f+5,4,DARK_OAK_FENCE);
            for(int i=0;i<4;i++)stair(s*8,f+1+i,5-i,DARK_OAK_STAIRS,0,-1);
            for(int z=-6;z<=2;z+=4){p(s*10,f+1,z,BARREL);p(s*10,f+2,z,DARK_OAK_PLANKS);}
            pillar(s*3,-9,f+1,c-1,GILDED_BLACKSTONE,DEEPSLATE_BRICKS,GOLD_BLOCK);
            p(s*4,f+1,-9,RAW_GOLD_BLOCK);
        }
        box(-3,c-2,-9,3,c-2,-9,GILDED_BLACKSTONE);
        box(-5,1,z0+2,-3,4,z0+4,COBBLED_DEEPSLATE);
        box(3,1,z0+2,5,4,z0+4,COBBLED_DEEPSLATE);
        box(-4,5,z0+2,4,5,z0+3,DARK_OAK_LOG);
        // Open portal to the existing scaffold shaft.
        box(-1,1,z0+3,1,3,z0+3,AIR);
        p(-2,3,z0+3,LANTERN);p(2,3,z0+3,LANTERN);
    }
    // Sandstone royal facade, processional approach and upper cornices, blue/gold interior.
    void pyramid() {
        for(int s:new int[]{-1,1}){
            box(s*4-1,1,10,s*4+1,5,12,CUT_SANDSTONE);
            pillar(s*4,13,1,6,CHISELED_SANDSTONE,CUT_SANDSTONE,GOLD_BLOCK);
            box(s*5-1,1,12,s*5+1,2,13,SMOOTH_SANDSTONE);
            for(int z=-5;z<=5;z+=5){
                pillar(s*5,z,1,5,CHISELED_SANDSTONE,CUT_SANDSTONE,GOLD_BLOCK);
                p(s*5,3,z,BLUE_TERRACOTTA);
            }
            for(int z=8;z<=14;z++){p(s*2,0,z,CUT_SANDSTONE);p(s*3,0,z,BLUE_TERRACOTTA);}
            for(int x=7;x<=12;x+=3){int y=14-x;p(s*x,y+1,0,CHISELED_SANDSTONE);}
        }
        box(-4,6,10,4,6,12,CUT_SANDSTONE);box(-3,7,10,3,7,11,SMOOTH_SANDSTONE);p(0,8,10,GOLD_BLOCK);
        for(int z=-4;z<=4;z++)for(int x=-2;x<=2;x++)if(Math.abs(x)==2||Math.abs(z)==4)p(x,0,z,BLUE_TERRACOTTA);
        for(int x=-3;x<=3;x++)for(int z=-5;z<=5;z++)if(Math.abs(x)==3||Math.abs(z)==5)p(x,0,z,CUT_SANDSTONE);
    }
    // Castle: prominent gatehouse, tall broken towers, arrow windows, great-hall arches.
    void castle() {
        for(int s:new int[]{-1,1}) {
            for(int side:new int[]{-1,1}){
                int x=s*14,z=side*14;
                for(int a=-2;a<=2;a++)for(int b=-2;b<=2;b++){
                    int edge=Math.max(Math.abs(a),Math.abs(b));
                    if(edge==2)for(int y=7;y<=13;y++)p(x+a,y,z+b,(a+b+y)%5==0?CRACKED_STONE_BRICKS:STONE_BRICKS);
                    if(edge==2&&(a+b)%2==0)p(x+a,14,z+b,STONE_BRICK_WALL);
                    if(edge<2)p(x+a,11,z+b,SPRUCE_PLANKS);
                }
                p(x,9,z-side*2,IRON_BARS);p(x,10,z-side*2,IRON_BARS);
            }
            box(s*4-1,1,12,s*4+1,10,14,STONE_BRICKS);
            pillar(s*4,15,1,11,COBBLESTONE,STONE_BRICKS,STONE_BRICK_SLAB);
            for(int z=-11;z<=-5;z+=3){
                pillar(s*5,z,1,9,CHISELED_STONE_BRICKS,STONE_BRICKS,STONE_BRICK_SLAB);
                p(s*6,4,z,IRON_BARS);p(s*6,5,z,IRON_BARS);
            }
            box(s*5,10,-12,s*5,10,-4,STONE_BRICKS);
            for(int y=4;y<=7;y++)p(s*5,y,-4,RED_WOOL);
        }
        box(-4,10,12,4,10,14,STONE_BRICKS);for(int x=-4;x<=4;x+=2)p(x,11,14,STONE_BRICK_WALL);
        box(-5,11,-12,5,11,-11,STONE_BRICKS);
        for(int x=-2;x<=2;x++)for(int z=-5;z<=9;z++)p(x,0,z,POLISHED_ANDESITE);
        for(int z=-6;z<=-4;z++)p(0,0,z,RED_WOOL);
    }
    // Crystal palace: pointed spires, white tracery, frozen processional path and crystal vault.
    void ice() {
        for(int s:new int[]{-1,1}){
            for(int z=-8;z<=8;z+=4){
                pillar(s*9,z,1,10,QUARTZ_BLOCK,BLUE_ICE,QUARTZ_BLOCK);
                p(s*10,5,z,LIGHT_BLUE_STAINED_GLASS);p(s*10,6,z,LIGHT_BLUE_STAINED_GLASS);
            }
            box(s*4-1,1,10,s*4+1,11,11,PACKED_ICE);
            pillar(s*4,12,1,12,QUARTZ_BLOCK,BLUE_ICE,SEA_LANTERN);
            for(int i=0;i<3;i++){box(s*4-1+i/2,13+i,10,s*4+1-i/2,13+i,11,BLUE_ICE);}
            for(int z=-4;z<=8;z+=4)p(s*7,1,z,SEA_LANTERN);
            for(int z=10;z<=15;z++)p(s*3,0,z,BLUE_ICE);
        }
        for(int i=0;i<5;i++){int w=4-i;box(-w,12+i,10,w,12+i,10,QUARTZ_BLOCK);}
        for(int x=-2;x<=2;x++)for(int z=10;z<=15;z++)p(x,0,z,POLISHED_DIORITE);
        for(int x=-4;x<=4;x+=2){int h=7-Math.abs(x);for(int y=1;y<=h;y++)p(x,y,-9,BLUE_ICE);p(x,h+1,-9,SEA_LANTERN);}
        box(-3,12,-10,3,12,-9,PACKED_ICE);box(-2,13,-10,2,14,-10,BLUE_ICE);p(0,15,-10,SEA_LANTERN);
    }
    // Mine: stacked walkways and timber headframe; nest sculpt never blocks the spawn or shaft.
    void mine() {
        final int f=MinePiece.FLOOR,c=MinePiece.CEILING,z0=MinePiece.SHAFT_Z;
        for(int s:new int[]{-1,1}){
            box(s*9-1,f+4,-8,s*9+1,f+4,4,SPRUCE_PLANKS);
            box(s*8,f+5,-8,s*8,f+5,4,DARK_OAK_FENCE);
            for(int z=-8;z<=4;z+=4){
                pillar(s*10,z,f+1,c-1,COBBLED_DEEPSLATE,DARK_OAK_LOG,DARK_OAK_PLANKS);
                p(s*9,c-2,z,LANTERN);p(s*10,f+1,z,COBWEB);
            }
            for(int i=0;i<4;i++)stair(s*9,f+1+i,5-i,SPRUCE_STAIRS,0,-1);
            for(int z=-9;z<=-6;z++) {p(s*3,f+1,z,CALCITE);if((z&1)==0)p(s*3,f+2,z,COBWEB);}
            box(s*4-1,1,z0-3,s*4+1,4,z0-1,STRIPPED_DARK_OAK_LOG);
            p(s*4,5,z0-2,LANTERN);
        }
        box(-4,5,z0-3,4,5,z0-1,DARK_OAK_PLANKS);
        box(-2,6,z0-3,2,6,z0-1,DARK_OAK_SLAB);
        for(int z=z0-5;z<=z0-3;z++)p(0,1,z,RAIL);
        for(int x=-4;x<=4;x+=2){p(x,c-2,-9,COBWEB);p(x,c-1,-9,COBWEB);}
    }
    // Infernal forge keep: stepped towers, glowing channels with solid magma rather than flowing lava.
    void fortress() {
        for(int s:new int[]{-1,1}) {
            for(int side:new int[]{-1,1}) {
                int x=s*14,z=side*14;
                box(x-2,14,z-2,x+2,14,z+2,POLISHED_BLACKSTONE_BRICKS);
                box(x-1,15,z-1,x+1,18,z+1,POLISHED_BASALT);
                p(x,18,z,MAGMA_BLOCK);p(x,19,z,SHROOMLIGHT);
                for(int y=15;y<=17;y++)p(x,y,z-side,ORANGE_STAINED_GLASS);
            }
            box(s*4-1,1,13,s*4+1,12,15,POLISHED_BLACKSTONE_BRICKS);
            for(int y=3;y<=11;y++)p(s*4,y,15,MAGMA_BLOCK);
            for(int z=-10;z<=-3;z+=4) {
                pillar(s*5,z,1,10,CHISELED_POLISHED_BLACKSTONE,POLISHED_BASALT,SHROOMLIGHT);
            }
            box(s*5,11,-11,s*5,11,-3,POLISHED_BLACKSTONE_BRICKS);
            for(int z=-10;z<=10;z++)p(s*11,0,z,(z%3==0?MAGMA_BLOCK:BLACKSTONE));
        }
        box(-4,12,13,4,12,15,POLISHED_BLACKSTONE_BRICKS);
        box(-3,13,14,3,13,14,CHISELED_POLISHED_BLACKSTONE);p(0,14,14,SHROOMLIGHT);
        for(int x=-5;x<=5;x++)for(int z=-10;z<=-8;z++)p(x,12,z,POLISHED_BLACKSTONE_BRICKS);
        for(int x=-2;x<=2;x++)for(int z=9;z<=16;z++)p(x,0,z,POLISHED_BLACKSTONE_BRICKS);
    }
    // Haunted galleon: raised stern gallery, ribbed hull, torn teal-grey sails and lanterns.
    void ship() {
        int d=GhostPiece.DECK;
        for(int s:new int[]{-1,1}){
            for(int x=-18;x<=14;x+=4){
                int w=GhostPiece.beam(x);
                for(int y=0;y<=d;y++)p(x,y,s*Math.max(0,w-Math.max(0,1-y)),STRIPPED_DARK_OAK_LOG);
                p(x,d+2,s*w,DARK_OAK_FENCE);if(x%8==2)p(x,d+3,s*w,SOUL_LANTERN);
            }
            box(-19,d+1,s*5,-15,d+4,s*5,DARK_OAK_PLANKS);
            for(int x=-18;x<=-15;x+=2){p(x,d+2,s*5,CYAN_STAINED_GLASS);p(x,d+3,s*5,CYAN_STAINED_GLASS);}
            for(int x=-18;x<=-15;x++)p(x,d+6,s*5,DARK_OAK_FENCE);
            for(int i=0;i<4;i++)stair(-14-i,d+1+i,s*3,SPRUCE_STAIRS,-1,0);
            for(int x=-19;x<=-15;x++)p(x,d+5,s*4,STRIPPED_DARK_OAK_LOG);
            p(-18,d+7,s*5,SOUL_LANTERN);
        }
        box(-19,d+1,-4,-19,d+4,4,DARK_OAK_PLANKS);
        for(int z=-3;z<=3;z+=2)p(-19,d+3,z,CYAN_STAINED_GLASS);
        box(-19,d+5,-5,-15,d+5,5,SPRUCE_PLANKS);
        for(int x:new int[]{-4,8}) {
            for(int z=-5;z<=5;z++)p(x,d+13,z,STRIPPED_DARK_OAK_LOG);
            for(int z=-5;z<=5;z++)for(int y=d+7;y<=d+12;y++)
                if((z*z+y*3+x)%7!=0 && (Math.abs(z)<5||y>=d+10))p(x+1,y,z,(y+z)%5==0?CYAN_WOOL:GRAY_WOOL);
        }
        for(int x=16;x<=20;x++)p(x,d+2,0,DARK_OAK_FENCE);
    }
    // Bunker: weathered concrete facade, raised command-room silhouette, antenna and muted screens.
    void bunker() {
        for(int s:new int[]{-1,1}){
            box(s*4-1,1,12,s*4+1,7,14,GRAY_CONCRETE);
            for(int z:new int[]{-12,12}){
                int x=s*12;
                box(x-1,7,z-1,x+1,7,z+1,GRAY_CONCRETE);
                for(int a=-1;a<=1;a+=2)for(int b=-1;b<=1;b+=2)box(x+a,8,z+b,x+a,10,z+b,IRON_BARS);
                box(x-1,11,z-1,x+1,11,z+1,SMOOTH_STONE);
                p(x,10,z,SEA_LANTERN);
            }
            for(int z=-12;z<=-6;z++)for(int y=6;y<=8;y++)p(s*6,y,z,GRAY_CONCRETE);
            for(int z=-11;z<=-7;z+=2)p(s*6,7,z,TINTED_GLASS);
        }
        box(-4,7,12,4,7,14,LIGHT_GRAY_CONCRETE);box(-3,8,13,3,8,13,POLISHED_ANDESITE);
        for(int x=-5;x<=5;x++)for(int z=-12;z<=-6;z++)if(z==-12||z==-6)p(x,6,z,GRAY_CONCRETE);
        box(-6,9,-12,6,9,-6,SMOOTH_STONE);
        for(int x=-4;x<=4;x++){p(x,7,-6,TINTED_GLASS);p(x,7,-12,GRAY_CONCRETE);}
        for(int x=-3;x<=3;x++)p(x,6,-11,LIME_STAINED_GLASS);
        for(int y=10;y<=14;y++)p(4,y,-9,IRON_BARS);
        for(int x=2;x<=6;x++)p(x,13,-9,IRON_BARS);
        for(int x=-6;x<=6;x++)for(int z=-12;z<=-6;z++)
            if((x*11+z*7)%5==0)p(x,10,z,MOSS_CARPET);
        for(int x=-2;x<=2;x++)for(int z=10;z<=15;z++)p(x,0,z,GRAY_CONCRETE);
    }

    /** Larger rooms and approach surfaces. Only this feature's bounded footprint is touched. */
    void terrace(int x1,int z1,int x2,int z2,Block floor,Block foundation) {
        for(int x=x1;x<=x2;x++)for(int z=z1;z<=z2;z++){
            p(x,0,z,floor);
            for(int y=-1;y>=-8;y--){
                var pos=anchor.at(x,y,z);
                if(!clip.isInside(pos)||!bounds.isInside(pos)||world.getBlockState(pos).isSolidRender(world,pos))break;
                p(x,y,z,foundation);
            }
        }
    }
    void room(int x1,int y1,int z1,int x2,int y2,int z2,Block wall,Block floor,Block rim) {
        for(int x=x1;x<=x2;x++)for(int z=z1;z<=z2;z++){
            var q=anchor.at(x,y1,z);
            if(q.getX()<clip.minX()||q.getX()>clip.maxX()||q.getZ()<clip.minZ()||q.getZ()>clip.maxZ())continue;
            boolean edge=x==x1||x==x2||z==z1||z==z2;
            for(int y=y1;y<=y2;y++)p(x,y,z,y==y1?floor:y==y2?rim:edge?wall:AIR);
        }
    }
    void forestGrand() {
        terrace(-20,-20,-14,20,MOSS_BLOCK,MOSSY_COBBLESTONE); terrace(14,-20,20,20,MOSS_BLOCK,MOSSY_COBBLESTONE); terrace(-13,-20,13,-14,MOSS_BLOCK,MOSSY_COBBLESTONE); terrace(-13,14,13,20,MOSS_BLOCK,MOSSY_COBBLESTONE);
        for(int x=-3;x<=3;x++)for(int z=10;z<=20;z++)p(x,0,z,STONE_BRICKS);
        for(int s:new int[]{-1,1}){
            int x=s*16;
            room(x-4,0,-9,x+4,8,8,MOSSY_STONE_BRICKS,STONE_BRICKS,STONE_BRICK_SLAB);
            box(x-1,1,8,x+1,4,8,AIR);p(x-2,1,-7,DECORATED_POT);p(x+2,1,-7,SEA_LANTERN);
            for(int z=-6;z<=5;z+=4){int wx=s*12;box(wx,3,z,wx,5,z+1,AIR);pillar(s*20,z,1,8,STONE_BRICKS,MOSSY_STONE_BRICKS,STONE_BRICK_SLAB);p(x,1,z,LANTERN);p(x+1,1,z,CHISELED_BOOKSHELF);}
            for(int a=0;a<4;a++)box(x-3+a,9+a,-8,x+3-a,9+a,7,MOSSY_STONE_BRICKS);
            pillar(s*5,17,1,10,CHISELED_STONE_BRICKS,MOSSY_STONE_BRICKS,SHROOMLIGHT);
        }
        room(-8,0,-20,8,11,-11,MOSSY_STONE_BRICKS,STONE_BRICKS,STONE_BRICKS);
        box(-2,1,-11,2,5,-11,AIR);box(-2,1,-9,2,5,-9,AIR);
        for(int s:new int[]{-1,1})for(int z=-18;z<=-13;z+=4)pillar(s*5,z,1,9,CHISELED_STONE_BRICKS,MOSSY_STONE_BRICKS,SHROOMLIGHT);
        for(int a=0;a<6;a++)box(-7+a,12+a,-19+a/2,7-a,12+a,-12-a/2,MOSSY_STONE_BRICKS);
        p(0,18,-16,SHROOMLIGHT);box(-5,10,17,5,10,17,STONE_BRICKS);box(-4,11,17,4,11,17,MOSSY_STONE_BRICKS);
    }
    void goblinGrand() {
        // Upper galleries remain enclosed; carve a staircase on the west side.
        room(-10,-10,-10,10,-2,3,DEEPSLATE_BRICKS,DARK_OAK_PLANKS,COBBLED_DEEPSLATE);
        for(int z=-8;z<=1;z+=3)for(int s:new int[]{-1,1}){
            pillar(s*9,z,-9,-3,DARK_OAK_PLANKS,STRIPPED_DARK_OAK_LOG,DARK_OAK_PLANKS);
            p(s*8,-4,z,LANTERN);p(s*9,-9,z,BARREL);p(s*10,-9,z,DARK_OAK_TRAPDOOR);
        }
        for(int i=0;i<8;i++){
            int z=5-i,y=-17+i;
            stair(-7,y,z,DARK_OAK_STAIRS,0,-1);
            box(-7,y+1,z,-7,y+3,z,AIR);
        }
        box(-8,-10,-3,-6,-10,-2,AIR);
        // Surface guard lodge and weathered cave-mouth facade.
        room(-8,0,4,-4,5,10,COBBLED_DEEPSLATE,DARK_OAK_PLANKS,DARK_OAK_SLAB);
        box(-6,1,10,-6,3,10,AIR);
        room(4,0,4,8,5,10,COBBLED_DEEPSLATE,DARK_OAK_PLANKS,DARK_OAK_SLAB);
        box(6,1,10,6,3,10,AIR);
    }
    void pyramidGrand() {
        for(int s:new int[]{-1,1}){
            int x=s*18;
            terrace(x-3,1,x+3,18,CUT_SANDSTONE,SANDSTONE);
            room(x-3,0,2,x+3,7,12,CUT_SANDSTONE,SMOOTH_SANDSTONE,SMOOTH_SANDSTONE);
            box(x-1,1,12,x+1,4,12,AIR);p(x-2,1,3,DECORATED_POT);p(x+2,1,3,DECORATED_POT);
            for(int z=4;z<=10;z+=3)pillar(x,z,1,6,CHISELED_SANDSTONE,CUT_SANDSTONE,GOLD_BLOCK);
            for(int z=13;z<=19;z+=3) {pillar(x,z,1,5,CUT_SANDSTONE,CHISELED_SANDSTONE,GOLD_BLOCK);p(x,6,z,ORANGE_TERRACOTTA);}
            for(int y=0;y<=4;y++)box(s*15-1,y,-13+y,s*15+1,y,10-y,SMOOTH_SANDSTONE);
        }
        terrace(-12,15,12,21,SMOOTH_SANDSTONE,SANDSTONE);
        for(int x=-2;x<=2;x++)for(int z=15;z<=21;z++)p(x,0,z,BLUE_TERRACOTTA);
        for(int s:new int[]{-1,1}){box(s*5-1,1,17,s*5+1,9,19,CUT_SANDSTONE);p(s*5,10,18,GOLD_BLOCK);}
        box(-5,9,18,5,9,19,CHISELED_SANDSTONE);box(-4,10,18,4,10,18,CUT_SANDSTONE);
    }
    void castleGrand(){
        for(int s:new int[]{-1,1}){
            int x=s*19;
            terrace(x-2,-8,x+2,11,COBBLESTONE,COBBLESTONE);
            room(x-2,0,-8,x+2,7,1,STONE_BRICKS,SPRUCE_PLANKS,STONE_BRICKS);
            box(x-1,1,1,x+1,3,1,AIR);p(x-1,1,-6,BARREL);p(x+1,1,-6,LECTERN);
            room(x-2,0,4,x+2,6,11,MOSSY_STONE_BRICKS,SPRUCE_PLANKS,STONE_BRICKS);
            box(x-1,1,11,x+1,3,11,AIR);
            for(int z=-6;z<=0;z+=4){p(x,4,z,IRON_BARS);p(x,5,z,IRON_BARS);}
            for(int side:new int[]{-1,1}){
                int tx=s*14,tz=side*14;
                for(int a=-2;a<=2;a++)for(int b=-2;b<=2;b++)if(Math.max(Math.abs(a),Math.abs(b))==2)
                    for(int y=14;y<=19;y++)if(side!=1||y<17||a+b>0)p(tx+a,y,tz+b,STONE_BRICKS);
                box(tx-1,18,tz-1,tx+1,18,tz+1,SPRUCE_PLANKS);
                for(int a=-2;a<=2;a+=2){p(tx+a,20,tz-2,STONE_BRICK_WALL);p(tx+a,20,tz+2,STONE_BRICK_WALL);}
            }
        }
        // Roofed high great hall with a pointed roof and open arena approach.
        for(int s:new int[]{-1,1})box(s*6,8,-12,s*6,14,-4,STONE_BRICKS);
        for(int a=0;a<=6;a++){
            box(-6+a,15+a,-12,-6+a,15+a,-4,DEEPSLATE_TILES);
            box(6-a,15+a,-12,6-a,15+a,-4,DEEPSLATE_TILES);
        }
        for(int x=-2;x<=2;x++)for(int z=14;z<=21;z++)p(x,0,z,STONE_BRICKS);
        terrace(-4,17,4,21,COBBLESTONE,COBBLESTONE);
    }
    void iceGrand(){
        for(int s:new int[]{-1,1}){
            int x=s*18;
            terrace(x-3,-10,x+3,8,PACKED_ICE,PACKED_ICE);
            room(x-3,0,-10,x+3,9,8,PACKED_ICE,POLISHED_DIORITE,QUARTZ_BLOCK);
            box(x-1,1,8,x+1,4,8,AIR);p(x-2,1,-7,DECORATED_POT);p(x+2,1,-7,SEA_LANTERN);
            for(int z=-8;z<=5;z+=4){pillar(x,z,1,8,QUARTZ_BLOCK,BLUE_ICE,SEA_LANTERN);p(s*21,5,z,LIGHT_BLUE_STAINED_GLASS);}
            for(int a=0;a<4;a++)box(x-3+a,10+a,-9,x+3-a,10+a,7,BLUE_ICE);
            for(int z:new int[]{-12,12}){box(s*12-1,21,z-1,s*12+1,23,z+1,BLUE_ICE);p(s*12,24,z,PACKED_ICE);p(s*12,25,z,SEA_LANTERN);}
        }
        for(int a=0;a<=7;a++){box(-7+a,12+a,-10,-7+a,12+a,1,QUARTZ_BLOCK);box(7-a,12+a,-10,7-a,12+a,1,BLUE_ICE);}
        for(int y=20;y<=26;y++)p(0,y,-6,BLUE_ICE);p(0,27,-6,SEA_LANTERN);
        terrace(-4,16,4,21,POLISHED_DIORITE,PACKED_ICE);
        for(int z=16;z<=21;z++)for(int s:new int[]{-1,1})p(s*4,1,z,BLUE_ICE);
    }
    void mineGrand(){
        room(-11,-14,-11,11,-6,4,STONE,SPRUCE_PLANKS,COBBLED_DEEPSLATE);
        for(int z=-9;z<=3;z+=4)for(int side:new int[]{-1,1}){
            pillar(side*9,z,-13,-7,STONE,DARK_OAK_LOG,SPRUCE_PLANKS);
            p(side*8,-8,z,LANTERN);p(side*10,-13,z,BARREL);
        }
        for(int z=-9;z<=3;z++)p(0,-13,z,RAIL);
        for(int i=0;i<8;i++){int z=5-i,y=-21+i;stair(-7,y,z,SPRUCE_STAIRS,0,-1);box(-7,y+1,z,-7,y+3,z,AIR);}
        box(-8,-14,-3,-6,-14,-2,AIR);
        room(-8,0,4,-4,5,11,STRIPPED_DARK_OAK_LOG,SPRUCE_PLANKS,DARK_OAK_PLANKS);box(-6,1,11,-6,3,11,AIR);
        room(4,0,4,8,5,11,STRIPPED_DARK_OAK_LOG,SPRUCE_PLANKS,DARK_OAK_PLANKS);box(6,1,11,6,3,11,AIR);
        for(int s:new int[]{-1,1}){box(s*2,1,7,s*2,9,11,STRIPPED_DARK_OAK_LOG);p(s*2,10,9,LANTERN);}
        box(-2,10,7,2,10,11,SPRUCE_PLANKS);
    }
    void fortressGrand(){
        for(int s:new int[]{-1,1}){
            int x=s*19;
            terrace(x-2,-10,x+2,11,BLACKSTONE,BLACKSTONE);
            room(x-2,0,-10,x+2,9,3,POLISHED_BLACKSTONE_BRICKS,POLISHED_BLACKSTONE,POLISHED_BLACKSTONE_BRICKS);
            box(x-1,1,3,x+1,4,3,AIR);
            for(int z=-8;z<=1;z+=3){pillar(x,z,1,8,CHISELED_POLISHED_BLACKSTONE,POLISHED_BASALT,SHROOMLIGHT);p(x,1,z-1,BLAST_FURNACE);p(x,1,z+1,ANVIL);}
            for(int side:new int[]{-1,1}) {
                int tx=s*14,tz=side*14;
                box(tx-1,19,tz-1,tx+1,23,tz+1,POLISHED_BASALT);
                for(int y=20;y<=22;y++)p(tx,y,tz-side,MAGMA_BLOCK);
                p(tx,24,tz,SHROOMLIGHT);p(tx,25,tz,POLISHED_BLACKSTONE_WALL);
            }
        }
        for(int s:new int[]{-1,1})box(s*5,11,-12,s*5,18,-4,POLISHED_BLACKSTONE_BRICKS);
        for(int a=0;a<=5;a++){box(-5+a,19+a,-12,-5+a,19+a,-4,POLISHED_BLACKSTONE_BRICKS);box(5-a,19+a,-12,5-a,19+a,-4,POLISHED_BLACKSTONE_BRICKS);}
        terrace(-4,16,4,21,POLISHED_BLACKSTONE_BRICKS,BLACKSTONE);
        for(int z=16;z<=21;z++)for(int s:new int[]{-1,1})p(s*4,0,z,MAGMA_BLOCK);
    }
    void shipGrand(){
        final int d=GhostPiece.DECK;
        // stern captain's gallery. open route to the original quarterdeck.
        room(-19,d+5,-5,-15,d+10,5,DARK_OAK_PLANKS,SPRUCE_PLANKS,DARK_OAK_SLAB);
        box(-15,d+6,-1,-15,d+8,1,AIR);p(-18,d+6,0,LECTERN);p(-18,d+6,-3,BARREL);p(-18,d+6,3,CHISELED_BOOKSHELF);
        for(int s:new int[]{-1,1}){
            for(int x=-18;x<=-16;x++){p(x,d+7,s*5,CYAN_STAINED_GLASS);p(x,d+8,s*5,CYAN_STAINED_GLASS);}
            for(int y=d+1;y<=d+4;y++)p(-17,y,s*6,STRIPPED_DARK_OAK_LOG);
            for(int i=0;i<4;i++)stair(-11-i,d+2+i,s*4,SPRUCE_STAIRS,-1,0);
            p(-18,d+11,s*4,SOUL_LANTERN);
        }
        for(int y=d+1;y<=d+10;y++)p(16,y,0,DARK_OAK_LOG);
        for(int z=-3;z<=3;z++)for(int y=d+5;y<=d+9;y++)if((z+y)%4!=0)p(17,y,z,GRAY_WOOL);
        for(int z=-3;z<=3;z++)p(16,d+10,z,STRIPPED_DARK_OAK_LOG);
    }
    void bunkerGrand(){
        for(int s:new int[]{-1,1}){
            int x=s*18;
            terrace(x-3,-10,x+3,11,GRAY_CONCRETE,STONE);
            room(x-3,0,-10,x+3,6,1,GRAY_CONCRETE,SMOOTH_STONE,SMOOTH_STONE);
            box(x-1,1,1,x+1,4,1,AIR);
            room(x-3,0,4,x+3,5,11,LIGHT_GRAY_CONCRETE,SMOOTH_STONE,POLISHED_ANDESITE);
            box(x-1,1,11,x+1,3,11,AIR);
            for(int z=-8;z<=-2;z+=3){p(x,1,z,BARREL);p(s*21,3,z,TINTED_GLASS);}
            for(int z=5;z<=9;z+=3)p(x,1,z,CRAFTING_TABLE);
            for(int i=0;i<9;i++){stair(s*7,1+i,-i,POLISHED_ANDESITE_STAIRS,0,-1);box(s*7,2+i,-i,s*7,4+i,-i,AIR);}
        }
        room(-6,9,-12,6,14,-6,GRAY_CONCRETE,SMOOTH_STONE,SMOOTH_STONE);
        box(-1,10,-6,1,12,-6,AIR); for(int sign:new int[]{-1,1}){box(sign*6,10,-8,sign*6,12,-8,AIR);p(sign*7,9,-8,SMOOTH_STONE);}
        for(int x=-4;x<=4;x++){p(x,11,-6,TINTED_GLASS);p(x,11,-12,TINTED_GLASS);}
        p(0,10,-11,CARTOGRAPHY_TABLE); for(int x=-3;x<=3;x++){p(x,10,-10,POLISHED_ANDESITE);p(x,11,-10,DARK_OAK_TRAPDOOR);} p(-4,10,-11,LECTERN);p(4,10,-11,BARREL); for(int y=15;y<=18;y++)p(4,y,-9,IRON_BARS);
        terrace(-4,16,4,21,GRAY_CONCRETE,STONE);
        for(int s:new int[]{-1,1})for(int z=16;z<=21;z++)p(s*3,0,z,WHITE_CONCRETE);
    }
    // Layout V3: geometry and route topology are independent per dungeon.
    // Keep the saved piece bounds, rotation, boss anchor and loot contract.
    private void ground(int x1,int z1,int x2,int z2,int depth,int height,Block top,Block base) {
        for(int x=x1;x<=x2;x++)for(int z=z1;z<=z2;z++){
            var p0=anchor.at(x,0,z);if(!bounds.isInside(p0)||!clip.isInside(p0))continue;
            for(int y=-1;y>=-depth;y--){
                var q=anchor.at(x,y,z);
                if(world.getBlockState(q).isSolidRender(world,q))break;
                p(x,y,z,base);
            }
            p(x,0,z,top);box(x,1,z,x,height,z,AIR);
        }
    }
    private void chamberV3(int x1,int y,int z1,int x2,int h,int z2,Block wall,Block floor,Block roof){
        box(x1,y,z1,x2,y+h,z2,wall);
        box(x1+1,y+1,z1+1,x2-1,y+h-1,z2-1,AIR);
        box(x1,y,z1,x2,y,z2,floor);
        box(x1,y+h,z1,x2,y+h,z2,roof);
    }
    private void stepsZ(int x1,int x2,int y,int z,int n,Block b,Block stairBlock){
        for(int i=0;i<n;i++)for(int x=x1;x<=x2;x++){
            if(i>0)box(x,y,z-i,x,y+i-1,z-i,b);
            stair(x,y+i,z-i,stairBlock,0,-1);
        }
    }
    private void tower(int x,int z,int r,int h,Block shell,Block trim,Block roof){
        for(int a=-r;a<=r;a++)for(int b=-r;b<=r;b++){
            int d=Math.abs(a)+Math.abs(b);
            if(d>r*2-1)continue;
            for(int y=1;y<=h;y++){
                boolean edge=Math.abs(a)==r||Math.abs(b)==r||d==r*2-1;
                if(edge||y==h)p(x+a,y,z+b,y%5==0?trim:shell);
            }
            if(d<=r*2-1)p(x+a,h+1,z+b,roof);
            if(d==r*2-1)p(x+a,h+2,z+b,trim);
        }
    }
    void forestV3(){
        ground(-19,-19,19,19,8,19,GRASS_BLOCK,COBBLESTONE);
        // Approach bends under a root arch and reaches the circular open-air shrine.
        box(-18,0,13,-6,0,16,MOSSY_STONE_BRICKS);
        box(-8,0,4,-5,0,14,MOSSY_STONE_BRICKS);
        box(-7,0,3,1,0,6,CHISELED_STONE_BRICKS);
        for(int x=-9;x<=9;x++)for(int z=-9;z<=9;z++){
            int d=x*x+z*z;
            if(d<=81)p(x,0,z,d>=61?MOSSY_STONE_BRICKS:POLISHED_ANDESITE);
            if(d>=61&&d<=81&&(x>3||z<-3)){
                int h=3+Math.floorMod(x*3+z,4);
                box(x,1,z,x,h,z,MOSSY_STONE_BRICKS);
                if((x+z)%3==0)p(x,h+1,z,MOSSY_STONE_BRICK_WALL);
            }
        }
        // A terraced sanctuary on the north-west, its roof climbs towards a tree.
        chamberV3(-17,0,-16,-6,7,-6,MOSSY_STONE_BRICKS,STONE_BRICKS,CHISELED_STONE_BRICKS);
        box(-10,1,-6,-8,4,-6,AIR);box(-14,1,-16,-12,4,-16,AIR);
        for(int i=0;i<4;i++)box(-17+i,8+i,-16+i,-6-i,8+i,-6-i,MOSSY_STONE_BRICKS);
        chamberV3(6,0,8,15,5,17,STONE_BRICKS,MOSSY_STONE_BRICKS,MOSSY_STONE_BRICKS);
        box(6,1,11,6,3,13,AIR);box(8,6,10,13,6,15,MOSS_BLOCK);
        // Giant tree as the landmark; roots hug a separate ruin instead of repeating towers.
        box(11,1,-15,14,15,-12,DARK_OAK_LOG);
        for(int i=0;i<7;i++){box(11-i,1,-14,12-i,Math.max(1,6-i),-13,DARK_OAK_WOOD);box(13,1,-12+i,14,Math.max(1,6-i),-11+i,DARK_OAK_WOOD);}
        for(int x=5;x<=19;x++)for(int z=-19;z<=-6;z++)for(int y=12;y<=22;y++)
            if(Math.abs(x-12)+Math.abs(z+13)+Math.abs(y-17)<=12)p(x,y,z,AZALEA_LEAVES);
        for(int i=0;i<4;i++){pillar(-17+i*3,13,1,6,CHISELED_STONE_BRICKS,MOSSY_STONE_BRICKS,SHROOMLIGHT);p(-17+i*3,0,12,MOSS_BLOCK);}
        box(-8,1,5,-8,4,5,DARK_OAK_LOG);box(-5,1,5,-5,4,5,DARK_OAK_LOG);box(-8,5,5,-5,5,5,DARK_OAK_WOOD);
        p(-12,1,-12,LANTERN);p(12,1,13,LANTERN);
        for(int x=-16;x<=-7;x+=3){
            pillar(x,-5,1,6,CHISELED_STONE_BRICKS,MOSSY_STONE_BRICKS,STONE_BRICK_SLAB);
            if(x!=-10) box(x,3,-16,x,5,-16,IRON_BARS);
        }
        for(int z=-15;z<=-7;z+=3){
            box(-17,3,z,-17,5,z,IRON_BARS);p(-17,6,z,CHISELED_STONE_BRICKS);
        }
        for(int z=10;z<=15;z+=2){box(15,2,z,15,3,z,IRON_BARS);p(15,4,z,CHISELED_STONE_BRICKS);}
        for(int x=7;x<=14;x+=2)p(x,6,8,MOSSY_STONE_BRICK_WALL);
        for(int i=0;i<5;i++){p(9-i,1,-11+i,MOSS_BLOCK);p(15+i,1,-10+i,MOSS_BLOCK);}
        for(int x=-5;x<=5;x++)if(x%2==0)p(x,0,7,MOSS_BLOCK);
        // Arena and buried cache corners remain reachable.
        box(-3,1,-3,3,4,3,AIR);
        for(int x:new int[]{-6,6})for(int z:new int[]{-6,6})box(x,1,z,x,3,z,AIR);
    }
    void castleV3(){
        ground(-20,-20,20,20,8,23,GRASS_BLOCK,COBBLESTONE);
        // Long approach, isolated gatehouse, then asymmetric keep and linked western wing.
        box(-2,0,-7,2,0,20,COBBLESTONE);
        chamberV3(-5,0,11,5,8,16,STONE_BRICKS,COBBLESTONE,STONE_BRICKS);
        box(-2,1,11,2,4,16,AIR);
        chamberV3(-8,0,-15,8,12,3,STONE_BRICKS,POLISHED_ANDESITE,STONE_BRICKS);
        box(-3,1,3,3,5,3,AIR);
        for(int i=0;i<4;i++)box(-8+i,13+i,-15+i,8-i,13+i,3-i,STONE_BRICKS);
        tower(-13,-10,5,19,STONE_BRICKS,CRACKED_STONE_BRICKS,STONE_BRICKS);
        tower(11,-14,4,14,STONE_BRICKS,MOSSY_STONE_BRICKS,STONE_BRICKS);
        chamberV3(-18,0,-4,-9,6,9,MOSSY_STONE_BRICKS,COBBLESTONE,STONE_BRICKS);
        box(-9,1,1,-8,4,3,AIR);
        box(-8,1,-10,-7,5,-8,AIR);box(-9,1,-10,-9,5,-8,AIR);
        // Walkable upper gallery, external staircase and ragged curtain only on one flank.
        box(-17,4,-5,-8,4,-2,STONE_BRICKS);
        for(int i=0;i<4;i++)stair(-16,1+i,-1-i,STONE_BRICK_STAIRS,0,-1);
        for(int z=4;z<=19;z++)box(16,1,z,16,3+Math.floorMod(z,3),z,CRACKED_STONE_BRICKS);
        for(int x=-7;x<=7;x+=3){p(x,17,-12,STONE_BRICK_WALL);p(x,1,-12,LANTERN);}
        box(-2,1,-8,2,4,-4,AIR);box(-2,0,-8,2,0,-4,CHISELED_STONE_BRICKS);
        // Accessible keep hallway and cache pedestals.
        box(-2,1,-3,2,4,10,AIR);
        // Tall Gothic window recesses, ruined roofline and traversable round tower doors.
        for(int z=-12;z<=0;z+=4)for(int sign:new int[]{-1,1}){
            box(sign*8,3,z,sign*8,8,z+1,IRON_BARS);
            box(sign*8,9,z,sign*8,9,z+1,CHISELED_STONE_BRICKS);
            pillar(sign*9,z,1,11,STONE_BRICKS,POLISHED_ANDESITE,STONE_BRICK_SLAB);
        }
        for(int x=-7;x<=7;x+=2){p(x,12,3,STONE_BRICK_WALL);p(x,12,-15,STONE_BRICK_WALL);}
        for(int x=-5;x<=5;x+=2){p(x,9,11,STONE_BRICK_WALL);p(x,9,16,STONE_BRICK_WALL);}
        for(int y=4;y<=17;y+=5){box(-13,y,-15,-13,y+2,-15,IRON_BARS);box(-18,y,-10,-18,y+2,-10,IRON_BARS);}
        for(int y=4;y<=12;y+=4){box(11,y,-18,11,y+2,-18,IRON_BARS);box(15,y,-14,15,y+2,-14,IRON_BARS);}
        box(-13,1,-5,-12,4,-5,AIR);box(10,1,-10,12,4,-10,AIR);
        for(int i=0;i<4;i++){box(-14,1+i,-4-i,-14,3+i,-4-i,AIR);stair(-14,1+i,-4-i,STONE_BRICK_STAIRS,0,-1);}
        for(int x=-17;x<=-10;x+=3){box(x,2,9,x+1,4,9,IRON_BARS);p(x,6,9,STONE_BRICK_WALL);}
        for(int x=-5;x<=5;x+=2)p(x,0,-6,RED_TERRACOTTA);
        for(int s:new int[]{-1,1})for(int t:new int[]{-1,1}){
            box(s*14-2,0,t*14-2,s*14+2,0,t*14+2,STONE_BRICKS);
        }
    }
    void iceV3(){
        ground(-20,-20,20,20,8,30,SNOW_BLOCK,PACKED_ICE);
        // Cathedral plan: a long nave, a cross-shaped transept, and one dominant spire.
        chamberV3(-6,0,-17,6,12,16,PACKED_ICE,POLISHED_DIORITE,QUARTZ_BLOCK);
        chamberV3(-18,0,-8,18,8,2,PACKED_ICE,POLISHED_DIORITE,BLUE_ICE);
        box(-5,1,-8,5,7,2,AIR);
        box(-2,1,16,2,6,16,AIR);
        for(int z=-14;z<=14;z+=4)for(int s:new int[]{-1,1}){
            box(s*6,3,z,s*6,9,z+1,LIGHT_BLUE_STAINED_GLASS);
            pillar(s*7,z,1,12,QUARTZ_BLOCK,BLUE_ICE,SEA_LANTERN);
        }
        for(int i=0;i<6;i++)box(-6+i,13+i,-17,6-i,13+i,16,BLUE_ICE);
        for(int y=13;y<=28;y++){
            int r=Math.max(0,5-(y-13)/3);
            for(int x=-r;x<=r;x++)for(int z=-r;z<=r;z++)
                if(Math.abs(x)==r||Math.abs(z)==r||y==28)p(x,y,z-6,y%4==0?QUARTZ_BLOCK:BLUE_ICE);
        }
        p(0,29,-6,SEA_LANTERN);
        for(int x=-17;x<=17;x+=3)if(Math.abs(x)>7)pillar(x,-8,1,10,QUARTZ_BLOCK,PACKED_ICE,SEA_LANTERN);
        box(-2,0,-14,2,0,20,LIGHT_BLUE_GLAZED_TERRACOTTA);
        box(-3,1,-7,3,6,-3,AIR);
        for(int x=-5;x<=5;x+=2){box(x,7,16,x,10,16,LIGHT_BLUE_STAINED_GLASS);p(x,11,16,QUARTZ_BLOCK);}
        for(int i=0;i<5;i++)for(int sign:new int[]{-1,1}){
            int x=sign*(5-i);p(x,7+i,17,QUARTZ_BLOCK);
            stair(x,8+i,17,QUARTZ_STAIRS,-sign,0);
        }
        for(int z=-16;z<=15;z+=4)for(int sign:new int[]{-1,1}){
            p(sign*7,13,z,QUARTZ_BLOCK);p(sign*7,14,z,BLUE_ICE);
        }
        for(int x=-17;x<=17;x+=4)if(Math.abs(x)>7){box(x,3,2,x+1,6,2,LIGHT_BLUE_STAINED_GLASS);p(x,8,2,QUARTZ_BLOCK);}
        for(int x:new int[]{-12,12}){box(x-1,1,2,x+1,4,2,AIR);box(x-1,0,3,x+1,0,8,BLUE_ICE);}
        for(int z=-12;z<=12;z+=5){p(-4,1,z,SEA_LANTERN);p(4,1,z,SEA_LANTERN);}
        // Four small relic alcoves blend into the transept buttresses.
        for(int s:new int[]{-1,1})for(int t:new int[]{-1,1})box(s*12-2,0,t*12-2,s*12+2,0,t*12+2,PACKED_ICE);
    }
    void fortressV3(){
        ground(-20,-20,20,20,9,28,BLACKSTONE,BLACKSTONE);
        // An industrial forge complex: wide low smelter, stepped flanks and a tall chimney.
        chamberV3(-10,0,-14,10,10,1,POLISHED_BLACKSTONE_BRICKS,BASALT,POLISHED_BLACKSTONE_BRICKS);
        box(-3,1,1,3,5,1,AIR);
        box(-2,0,2,2,0,20,POLISHED_BLACKSTONE);
        chamberV3(-18,0,3,-7,5,15,POLISHED_BASALT,POLISHED_BLACKSTONE,POLISHED_BLACKSTONE_BRICKS);
        box(-7,1,7,-7,4,10,AIR);
        chamberV3(6,0,4,18,7,17,POLISHED_BLACKSTONE_BRICKS,POLISHED_BLACKSTONE,POLISHED_BLACKSTONE_BRICKS);
        box(6,1,7,6,4,10,AIR);
        for(int i=0;i<6;i++)box(-10+i,11+i,-14+i,10-i,11+i,1-i,POLISHED_BLACKSTONE_BRICKS);
        tower(13,-11,4,24,POLISHED_BASALT,CRACKED_POLISHED_BLACKSTONE_BRICKS,POLISHED_BLACKSTONE_BRICKS);
        for(int x=11;x<=15;x++)for(int z=-13;z<=-9;z++)p(x,27,z,MAGMA_BLOCK);
        for(int i=0;i<5;i++){stair(-15,1+i,14-i,POLISHED_BLACKSTONE_BRICK_STAIRS,0,-1);box(-15,2+i,14-i,-15,4+i,14-i,AIR);}
        box(-16,6,5,-8,6,10,POLISHED_BLACKSTONE_BRICKS);
        // Four fully enclosed lava viewports; solid tops and sides stop flow.
        for(int x:new int[]{-7,7})for(int z:new int[]{-10,-3}){
            box(x-1,0,z-1,x+1,2,z+1,POLISHED_BLACKSTONE_BRICKS);
            p(x,1,z,LAVA);p(x,2,z,MAGMA_BLOCK);
        }
        box(-3,1,-7,3,5,-3,AIR);box(-2,0,-7,2,0,-3,GILDED_BLACKSTONE);
        for(int x=-8;x<=8;x+=4){p(x,9,-14,SHROOMLIGHT);p(x,9,1,SHROOMLIGHT);}
        for(int z=-13;z<=0;z+=4)for(int sign:new int[]{-1,1}){
            pillar(sign*11,z,1,10,POLISHED_BLACKSTONE_BRICKS,POLISHED_BASALT,SHROOMLIGHT);
            box(sign*10,4,z,sign*10,7,z+1,IRON_BARS);
        }
        for(int x=-18;x<=-7;x+=2)p(x,6,15,POLISHED_BLACKSTONE_WALL);
        for(int x=6;x<=18;x+=2)p(x,8,17,POLISHED_BLACKSTONE_WALL);
        for(int x=-8;x<=8;x+=4){box(x,4,1,x+1,7,1,IRON_BARS);p(x,8,1,GILDED_BLACKSTONE);}
        // Reinstate the entrance through the patterned facade.
        box(-2,1,1,2,5,1,AIR);
        for(int y=5;y<=23;y+=6){box(16,y,-11,17,y+2,-11,ORANGE_STAINED_GLASS);p(17,y+3,-11,SHROOMLIGHT);}
        box(12,1,-7,14,4,-7,AIR);
    }
    void bunkerV3(){
        ground(-20,-20,20,20,8,20,COARSE_DIRT,STONE);
        // L-shaped concrete operations block with a loading yard and a sunken service corridor.
        chamberV3(-14,0,-13,12,6,0,GRAY_CONCRETE,SMOOTH_STONE,LIGHT_GRAY_CONCRETE);
        chamberV3(-14,0,-1,-5,6,15,GRAY_CONCRETE,SMOOTH_STONE,LIGHT_GRAY_CONCRETE);
        box(-13,1,-1,-6,5,0,AIR);box(-2,1,0,2,4,0,AIR);
        box(-3,0,1,3,0,20,GRAY_CONCRETE);
        chamberV3(7,0,5,18,5,16,LIGHT_GRAY_CONCRETE,SMOOTH_STONE,GRAY_CONCRETE);
        box(7,1,8,7,3,12,AIR);
        // A small underground service wing with a continuous descending stair.
        box(-12,-7,3,-7,-1,12,GRAY_CONCRETE);
        box(-11,-6,4,-8,-2,11,AIR);
        box(-11,-1,8,-8,2,14,AIR);
        for(int i=0;i<5;i++) {
            box(-10,-1-i,13-i,-9,2-i,13-i,AIR);
            stair(-10,-i-1,13-i,STONE_STAIRS,0,1);
            stair(-9,-i-1,13-i,STONE_STAIRS,0,1);
        }
        for(int x=-12;x<=10;x+=4){box(x,2,-13,x+1,3,-13,IRON_BARS);p(x,5,-6,SEA_LANTERN);}
        // Roof ventilation and radio mast, not castle crenellations.
        box(-12,7,-11,-8,8,-8,POLISHED_ANDESITE);
        box(-2,7,-11,2,8,-8,POLISHED_ANDESITE);
        box(4,7,-9,4,18,-9,IRON_BARS);box(2,16,-9,6,16,-9,IRON_BARS);
        for(int x:new int[]{-5,5})for(int z:new int[]{3,11})box(x-1,1,z,x+1,2,z,BROWN_WOOL);
        box(-3,1,-4,3,4,-1,AIR);
        // Recessed service windows, roof coping, vents and warehouse shutters.
        for(int z=3;z<=13;z+=3){box(-14,2,z,-14,3,z+1,TINTED_GLASS);p(-14,4,z,POLISHED_ANDESITE);}
        for(int x=-12;x<=10;x+=4){box(x,2,0,x+1,3,0,TINTED_GLASS);p(x,6,0,SMOOTH_STONE_SLAB);}
        box(-2,1,0,2,4,0,AIR);
        for(int z=6;z<=15;z+=3)box(18,2,z,18,3,z+1,IRON_BARS);
        for(int x=8;x<=17;x++)p(x,6,16,GRAY_CONCRETE);
        for(int x=8;x<=17;x+=3){p(x,5,16,POLISHED_ANDESITE);p(x,1,16,POLISHED_ANDESITE);}
        box(10,1,16,14,3,16,AIR);
        for(int x=-12;x<=10;x+=3)p(x,7,-13,SMOOTH_STONE_SLAB);
        for(int z=-9;z<=-2;z+=3){p(-11,1,z,CRAFTING_TABLE);p(9,1,z,BARREL);}
        for(int x=-4;x<=4;x+=2)p(x,0,18,WHITE_CONCRETE);
    }
    void goblinV3(){
        goblin();
        int f=HoldPiece.FLOOR;
        // Solid rock ribs split the original chamber into a winding route and two hoard pockets.
        box(-10,f+1,2,-3,f+6,3,DEEPSLATE_BRICKS);
        box(2,f+1,-2,10,f+6,-1,DEEPSLATE_BRICKS);
        box(-10,f+1,-5,-6,f+6,-4,DEEPSLATE_BRICKS);
        box(-5,f+1,-10,-4,f+6,-5,DEEPSLATE_BRICKS);
        box(6,f+1,3,6,f+6,9,DEEPSLATE_BRICKS);
        box(6,f+1,5,6,f+3,6,AIR);
        box(-9,f+4,4,-5,f+4,8,DARK_OAK_PLANKS);
        for(int i=0;i<4;i++)stair(-8,f+1+i,8-i,DARK_OAK_STAIRS,0,-1);
        p(-8,f+5,4,LANTERN);p(8,f+1,7,BARREL);
        box(-2,f+1,-8,2,f+4,-4,AIR);
    }
    void mineV3(){
        mine();
        int f=MinePiece.FLOOR;
        // Branching mine: timbered main track, side workings and irregular brood chamber.
        box(-11,f+1,1,-4,f+6,3,TUFF);
        box(4,f+1,0,11,f+6,2,STONE);
        box(-11,f+1,-6,-7,f+6,-4,TUFF);
        box(7,f+1,-10,11,f+6,-7,ANDESITE);
        box(4,f+1,-5,5,f+6,-2,STONE);
        box(-11,f+1,5,11,f+2,5,AIR);
        for(int x=-10;x<=10;x++)p(x,f+1,5,RAIL);
        for(int z=-9;z<=4;z++)p(-3,f+1,z,RAIL);
        for(int x=-5;x<=5;x++)for(int z=-9;z<=-3;z++){
            if(Math.abs(x)+Math.abs(z+6)>=7)p(x,f+1,z,COBWEB);
        }
        box(-2,f+1,-6,2,f+4,-2,AIR);
        p(7,f+1,6,LANTERN);p(-8,f+1,7,LANTERN);
    }
    void pyramidV3(){
        pyramid();
        // Split processional temple into offset chambers with side passages.
        chamberV3(-18,0,12,-7,5,19,CUT_SANDSTONE,SMOOTH_SANDSTONE,CUT_SANDSTONE);
        chamberV3(7,0,14,18,6,19,CHISELED_SANDSTONE,SMOOTH_SANDSTONE,CUT_SANDSTONE);
        box(-7,1,15,-7,3,17,AIR);box(7,1,15,7,3,17,AIR);
        for(int x=-12;x<=12;x++)box(x,0,16,x,0,18,CUT_SANDSTONE);
        box(-2,0,14,2,0,21,CUT_SANDSTONE);box(-2,1,15,2,3,21,AIR);
        box(-6,1,2,-3,4,3,SANDSTONE);box(3,1,-1,6,4,0,SANDSTONE);
        box(-6,1,-1,-4,4,1,SANDSTONE);box(4,1,3,6,4,5,SANDSTONE);
        box(-1,1,-4,1,4,14,AIR);
        // Twin tapered pylons frame a broad processional approach.
        for(int s:new int[]{-1,1})for(int y=1;y<=9;y++){
            int r=y<5?2:1;
            box(s*5-r,y,18-r,s*5+r,y,18+r,y==9?GOLD_BLOCK:CUT_SANDSTONE);
        }
        box(-9,0,15,9,0,15,CUT_SANDSTONE);
        box(-9,1,15,9,3,15,AIR);
        p(-10,1,16,LANTERN);p(10,1,16,LANTERN);
    }
    void shipV3(){
        ship();shipGrand();
        // A distinct stepped sterncastle and deckhouse with side promenades.
        chamberV3(-18,3,-3,-10,6,3,DARK_OAK_PLANKS,SPRUCE_PLANKS,DARK_OAK_PLANKS);
        box(-10,4,-1,-10,6,1,AIR);box(-15,4,-3,-13,6,-3,CYAN_STAINED_GLASS);
        box(-15,4,3,-13,6,3,CYAN_STAINED_GLASS);
        for(int i=0;i<5;i++)stair(-6-i,4+i,4,DARK_OAK_STAIRS,-1,0);
        box(-18,10,-3,-11,10,3,DARK_OAK_FENCE);box(-17,10,-2,-12,10,2,AIR);
        chamberV3(11,3,-3,16,4,3,DARK_OAK_PLANKS,SPRUCE_PLANKS,DARK_OAK_PLANKS);
        box(11,4,-1,11,6,1,AIR);
        // Keep boarding and admiral's original anchor clear.
        box(-13,4,-1,-11,6,1,AIR);
        box(0,4,-6,0,4,6,AIR);
    }
}
