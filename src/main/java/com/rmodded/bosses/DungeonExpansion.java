package com.rmodded.bosses;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import static net.minecraft.world.level.block.Blocks.*;

/** V4 surrounding districts. The V3 core remains the encounter anchor; each extension
 * has its own circulation, elevation and landscape. Writes are piece/chunk clipped. */
final class DungeonExpansion {
    final DungeonArchitecture a;
    final WorldGenLevel world;
    final BoundingBox bounds, clip;
    final DungeonArchitecture.Anchor anchor;
    DungeonExpansion(WorldGenLevel world, BoundingBox bounds, BoundingBox clip, DungeonArchitecture.Anchor anchor) {
        this.world=world;this.bounds=bounds;this.clip=clip;this.anchor=anchor;
        a=new DungeonArchitecture(world,bounds,clip,anchor);
    }
    void p(int x,int y,int z,Block b){a.p(x,y,z,b);}
    void box(int x1,int y1,int z1,int x2,int y2,int z2,Block b){a.box(x1,y1,z1,x2,y2,z2,b);}
    // Local clear and supported platform rather than flattening the entire bounding rectangle.
    void pad(int x1,int z1,int x2,int z2,int y,int clear,Block top,Block rock){
        for(int x=x1;x<=x2;x++)for(int z=z1;z<=z2;z++){
            var q=anchor.at(x,y,z);if(!bounds.isInside(q)||!clip.isInside(q))continue;
            for(int dy=y-1;dy>=-16;dy--){
                var b=anchor.at(x,dy,z);if(!bounds.isInside(b)||!clip.isInside(b)||world.getBlockState(b).isSolidRender(world,b))break;
                p(x,dy,z,rock);
            }
            p(x,y,z,top);box(x,y+1,z,x,y+clear,z,AIR);
        }
    }
    void hall(int x1,int y,int z1,int x2,int z2,int h,Block wall,Block floor,Block roof,Block trim,Block light){
        if(y==0)pad(x1,z1,x2,z2,y,h+2,floor,wall);
        else box(x1,y+1,z1,x2,y+h+2,z2,AIR);
        a.room(x1,y,z1,x2,y+h,z2,wall,floor,roof);
        for(int x=x1+2;x<=x2-2;x+=4){
            for(int z:new int[]{z1,z2}){
                box(x,y+2,z,x,y+h-2,z,trim);
                p(x,y+h-1,z,light);
            }
        }
        for(int z=z1+2;z<=z2-2;z+=4){
            for(int x:new int[]{x1,x2}){
                box(x,y+2,z,x,y+h-2,z,trim);
                p(x,y+h-1,z,light);
            }
        }
        // Lighting and wall-mounted detail leave the center clear.
        for(int x=x1+2;x<=x2-2;x+=5){p(x,y+1,z1+1,BARREL);p(x,y+2,z1+1,light);}
        for(int z=z1+3;z<=z2-2;z+=5){p(x2-1,y+1,z,CHISELED_BOOKSHELF);p(x2-1,y+2,z,light);}
    }
    void doorX(int x,int y,int z,int width){box(x,y+1,z-width,x,y+4,z+width,AIR);}
    void doorZ(int x,int y,int z,int width){box(x-width,y+1,z,x+width,y+4,z,AIR);}
    void path(int x1,int z1,int x2,int z2,int y,Block floor,Block foundation){
        pad(x1,z1,x2,z2,y,4,floor,foundation);
    }
    // Walk from low to high; stair top at y+i and clear the head space.
    void rise(int x,int z,int y,int steps,int dx,int dz,Block rock,Block stair){
        for(int i=0;i<steps;i++)for(int w=-2;w<=2;w++){
            int xx=x+dx*i+dz*w,zz=z+dz*i+dx*w;
            pad(xx,zz,xx,zz,y+i,4,rock,rock);
            a.stair(xx,y+i,zz,stair,dx,dz);
        }
    }
    void ridge(int x,int z,int rx,int rz,int height,Block rock,Block accent){
        for(int dx=-rx;dx<=rx;dx++)for(int dz=-rz;dz<=rz;dz++){
            double d=Math.sqrt((double)dx*dx/(rx*rx)+(double)dz*dz/(rz*rz));
            if(d>1)continue;
            int h=(int)((1-d)*height)+Math.floorMod(dx*17+dz*7,3);
            if(h>0){box(x+dx,0,z+dz,x+dx,h,z+dz,rock);p(x+dx,h,z+dz,accent);}
        }
    }
    void tree(int x,int z,int y,int height){
        box(x-1,y,z-1,x+1,y+height,z+1,DARK_OAK_LOG);
        for(int s:new int[]{-1,1})for(int i=0;i<7;i++){
            box(x+s*i,y,z-1,x+s*i,y+Math.max(1,5-i),z+1,DARK_OAK_WOOD);
            box(x-1,y,z+s*i,x+1,y+Math.max(1,5-i),z+s*i,DARK_OAK_WOOD);
        }
        for(int dx=-8;dx<=8;dx++)for(int dz=-8;dz<=8;dz++)for(int h=-4;h<=4;h++)
            if(dx*dx+dz*dz+4*h*h<=64+Math.floorMod(dx*13+dz*7,7))a.persistentLeaf(x+dx,y+height+h,z+dz,AZALEA_LEAVES);
    }
    void lamps(int x,int z,int y,int n,int dx,int dz,Block post,Block lamp){
        for(int i=0;i<n;i++){int xx=x+dx*i*7,zz=z+dz*i*7;box(xx,y+1,zz,xx,y+3,zz,post);p(xx,y+4,zz,lamp);}
    }
    void forest(){
        // Off-axis forest processional, tall archive and hilltop overlook.
        path(-19,13,-16,43,0,MOSSY_STONE_BRICKS,COBBLESTONE);
        path(-42,40,-16,43,0,STONE_BRICKS,COBBLESTONE);
        hall(-45,0,23,-24,39,10,MOSSY_STONE_BRICKS,STONE_BRICKS,STONE_BRICKS,CHISELED_STONE_BRICKS,SHROOMLIGHT);
        box(-44,1,26,-38,5,26,CHISELED_BOOKSHELF);box(-44,1,35,-38,5,35,CHISELED_BOOKSHELF);
        for(int z=28;z<=33;z+=5){p(-42,1,z,LECTERN);p(-41,1,z,DECORATED_POT);}
        doorZ(-34,0,39,2);doorX(-24,0,31,2);path(-24,29,-16,33,0,MOSSY_STONE_BRICKS,COBBLESTONE);
        hall(-43,10,24,-26,37,7,STONE_BRICKS,MOSSY_STONE_BRICKS,STONE_BRICK_SLAB,MOSSY_STONE_BRICKS,SHROOMLIGHT);
        for(int i=0;i<5;i++)box(-43+i,17+i,24+i,-26-i,17+i,37-i,MOSSY_STONE_BRICKS);
        for(int z=24;z<=37;z+=3)p(-43,18,z,FERN);
        doorX(-26,10,31,2);path(-25,29,-21,33,10,STONE_BRICKS,STONE_BRICKS);
        rise(-22,42,0,11,0,-1,STONE_BRICKS,STONE_BRICK_STAIRS);
        ridge(32,-33,14,13,14,COBBLESTONE,MOSS_BLOCK);
        tree(34,-33,10,18);tree(-35,-26,1,19);
        path(19,-4,38,0,0,MOSSY_STONE_BRICKS,COBBLESTONE);
        hall(28,0,3,45,18,8,MOSSY_STONE_BRICKS,STONE_BRICKS,MOSSY_STONE_BRICKS,CHISELED_STONE_BRICKS,SHROOMLIGHT);
        for(int i=0;i<4;i++)box(28+i,8+i,3+i,45-i,8+i,18-i,MOSSY_STONE_BRICKS);
        doorZ(36,0,3,2);path(34,0,38,3,0,STONE_BRICKS,COBBLESTONE);
        lamps(-16,20,0,3,0,1,MOSSY_STONE_BRICK_WALL,SHROOMLIGHT);
        for(int x=26;x<=43;x+=3){p(x,1,19,MOSS_BLOCK);p(x,2,19,FERN);}
    }
    void castle(){
        // Long road bends beneath the western curtain and heads into a two-storey great hall.
        path(-4,20,4,54,0,COBBLESTONE,STONE_BRICKS);
        path(-48,42,0,48,0,STONE_BRICKS,COBBLESTONE);
        hall(-54,0,20,-31,40,10,STONE_BRICKS,POLISHED_ANDESITE,STONE_BRICKS,CRACKED_STONE_BRICKS,LANTERN);
        for(int x=-51;x<=-35;x+=4){box(x,1,23,x,8,23,STRIPPED_SPRUCE_LOG);p(x,1,24,SPRUCE_STAIRS);p(x,2,24,LANTERN);}
        box(-51,1,34,-46,4,34,STONE_BRICKS);doorZ(-48,0,34,1);
        doorZ(-42,0,40,2);path(-44,40,-40,48,0,COBBLESTONE,STONE_BRICKS);
        hall(-52,10,22,-33,38,10,STONE_BRICKS,SPRUCE_PLANKS,STONE_BRICKS,CHISELED_STONE_BRICKS,LANTERN);
        doorX(-33,10,30,2);rise(-29,41,0,11,0,-1,STONE_BRICKS,STONE_BRICK_STAIRS);path(-33,29,-28,33,10,STONE_BRICKS,STONE_BRICKS);
        for(int x=-52;x<=-33;x+=2){p(x,21,22,STONE_BRICK_WALL);p(x,21,38,STONE_BRICK_WALL);}
        for(int z=22;z<=38;z+=2){p(-52,21,z,STONE_BRICK_WALL);p(-33,21,z,STONE_BRICK_WALL);}
        for(int x:new int[]{-51,-34})for(int z:new int[]{23,37}){box(x-1,20,z-1,x+1,23,z+1,STONE_BRICKS);p(x,24,z,STONE_BRICK_WALL);}
        path(17,-3,49,3,0,COBBLESTONE,STONE_BRICKS);
        hall(29,0,-28,53,-5,12,STONE_BRICKS,STONE_BRICKS,STONE_BRICKS,IRON_BARS,LANTERN);
        for(int i=0;i<5;i++)box(29+i,12+i,-28+i,53-i,12+i,-5-i,STONE_BRICKS);
        for(int z=-27;z<=-6;z+=4){box(30,3,z,30,8,z,IRON_BARS);box(52,3,z,52,8,z,IRON_BARS);}
        doorZ(41,0,-5,2);path(39,-5,43,3,0,COBBLESTONE,STONE_BRICKS);
        ridge(43,34,15,13,12,STONE,MOSS_BLOCK);ridge(-44,-33,14,14,15,STONE,COBBLESTONE);
        for(int z=-34;z<=34;z+=4){int x=-58+Math.floorMod(z,3);box(x,1,z,x,4,z,CRACKED_STONE_BRICKS);}
        lamps(5,25,0,4,0,1,STONE_BRICK_WALL,LANTERN);
    }
    void ice(){
        // Glacier bridge, flanking crystal cloisters and a second-storey gallery.
        path(-3,17,3,53,0,PACKED_ICE,PACKED_ICE);
        for(int z=23;z<=52;z++){p(-4,1,z,QUARTZ_BLOCK);p(4,1,z,QUARTZ_BLOCK);}
        hall(-47,0,12,-24,35,11,PACKED_ICE,POLISHED_DIORITE,BLUE_ICE,LIGHT_BLUE_STAINED_GLASS,SEA_LANTERN);
        for(int z=16;z<=30;z+=5){box(-44,1,z,-44,6,z,BLUE_ICE);p(-43,1,z,SEA_LANTERN);p(-42,1,z,QUARTZ_STAIRS);}
        for(int i=0;i<5;i++)box(-47+i,11+i,12+i,-24-i,11+i,35-i,BLUE_ICE);
        for(int x:new int[]{-44,-27})for(int z:new int[]{15,32})for(int i=0;i<5;i++){int r=Math.max(0,2-i/2);box(x-r,13+i,z-r,x+r,13+i,z+r,PACKED_ICE);}
        doorX(-24,0,24,2);path(-24,22,-3,26,0,QUARTZ_BLOCK,PACKED_ICE);
        hall(23,0,4,47,28,11,PACKED_ICE,POLISHED_DIORITE,BLUE_ICE,LIGHT_BLUE_STAINED_GLASS,SEA_LANTERN);
        doorX(23,0,17,2);path(3,15,23,19,0,QUARTZ_BLOCK,PACKED_ICE);
        hall(25,11,6,45,26,8,BLUE_ICE,QUARTZ_BLOCK,PACKED_ICE,LIGHT_BLUE_STAINED_GLASS,SEA_LANTERN);
        for(int i=0;i<5;i++)box(25+i,19+i,6+i,45-i,19+i,26-i,BLUE_ICE);
        for(int x:new int[]{27,43}){box(x,19,8,x,25,8,QUARTZ_BLOCK);p(x,26,8,SEA_LANTERN);}
        doorZ(35,11,26,2);path(0,42,35,45,0,QUARTZ_BLOCK,PACKED_ICE);path(33,40,37,45,0,QUARTZ_BLOCK,PACKED_ICE);rise(35,40,0,12,0,-1,PACKED_ICE,QUARTZ_STAIRS);box(33,11,26,37,11,28,QUARTZ_BLOCK);box(33,12,26,37,15,28,AIR);
        for(int x:new int[]{-40,39})for(int z:new int[]{-32,-22})ridge(x,z,8,8,18,PACKED_ICE,BLUE_ICE);
        ridge(-40,44,8,8,18,PACKED_ICE,BLUE_ICE);ridge(50,43,7,7,18,PACKED_ICE,BLUE_ICE);
        lamps(-5,25,0,4,0,1,QUARTZ_BLOCK,SEA_LANTERN);
    }
    void fortress(){
        // Long industrial approach and raised foundry reached by broad stairs.
        path(-3,20,3,55,0,POLISHED_BLACKSTONE_BRICKS,BLACKSTONE);
        path(-46,36,-3,40,0,BASALT,BLACKSTONE);
        hall(-52,0,11,-27,35,11,POLISHED_BLACKSTONE_BRICKS,POLISHED_BLACKSTONE,BLACKSTONE,IRON_BARS,SHROOMLIGHT);
        for(int z=15;z<=30;z+=5){box(-49,1,z,-46,2,z,POLISHED_BASALT);p(-48,3,z,BLAST_FURNACE);p(-46,3,z,ANVIL);}
        box(-44,1,18,-44,5,21,IRON_BARS);
        doorZ(-39,0,35,2);path(-41,35,-37,40,0,BASALT,BLACKSTONE);
        hall(-50,11,13,-29,33,9,POLISHED_BLACKSTONE_BRICKS,POLISHED_BLACKSTONE,BLACKSTONE,GILDED_BLACKSTONE,SHROOMLIGHT);
        doorX(-29,11,23,2);rise(-23,36,0,12,0,-1,BLACKSTONE,POLISHED_BLACKSTONE_BRICK_STAIRS);box(-29,11,23,-21,11,25,POLISHED_BLACKSTONE);box(-29,12,23,-21,15,25,AIR);
        for(int x=-49;x<=-31;x+=6){box(x,21,17,x+2,29,19,POLISHED_BASALT);box(x,30,17,x+2,30,19,MAGMA_BLOCK);}
        path(20,-2,45,2,0,BASALT,BLACKSTONE);
        hall(28,0,-28,53,-8,10,POLISHED_BLACKSTONE_BRICKS,POLISHED_BLACKSTONE,BLACKSTONE,IRON_BARS,SHROOMLIGHT);
        for(int i=0;i<4;i++)box(28+i,10+i,-28+i,53-i,10+i,-8-i,POLISHED_BLACKSTONE_BRICKS);
        box(49,12,-24,51,21,-22,POLISHED_BASALT);box(49,22,-24,51,22,-22,MAGMA_BLOCK);
        doorZ(40,0,-8,2);path(38,-8,42,2,0,BASALT,BLACKSTONE);
        ridge(43,36,14,13,17,BASALT,BLACKSTONE);ridge(-42,-32,13,14,19,BLACKSTONE,POLISHED_BASALT);
        lamps(5,27,0,4,0,1,POLISHED_BLACKSTONE_WALL,SHROOMLIGHT);
    }
    void pyramid(){
        // Processional avenue with a pair of differently sized mortuary buildings.
        path(-3,20,3,50,0,CUT_SANDSTONE,SANDSTONE);
        hall(-47,0,14,-26,35,9,CUT_SANDSTONE,SMOOTH_SANDSTONE,CUT_SANDSTONE,CHISELED_SANDSTONE,LANTERN);
        for(int z=18;z<=30;z+=4){box(-44,1,z,-41,2,z,CUT_SANDSTONE);p(-43,3,z,DECORATED_POT);p(-42,3,z,BLUE_TERRACOTTA);}
        box(-39,1,18,-39,5,21,CHISELED_SANDSTONE);
        for(int i=0;i<4;i++)box(-47+i,9+i,14+i,-26-i,9+i,35-i,CUT_SANDSTONE);
        for(int z:new int[]{17,32}){box(-46,10,z,-44,13,z,CHISELED_SANDSTONE);p(-45,14,z,GOLD_BLOCK);}
        doorX(-26,0,25,2);path(-26,23,-3,27,0,CUT_SANDSTONE,SANDSTONE);
        hall(24,0,21,46,42,8,SMOOTH_SANDSTONE,CUT_SANDSTONE,CUT_SANDSTONE,BLUE_TERRACOTTA,LANTERN);
        doorX(24,0,31,2);path(3,29,24,33,0,CUT_SANDSTONE,SANDSTONE);
        // Raised subsidiary tomb and exterior stair; the roof leaves a real walkable chamber.
        hall(26,8,23,44,40,7,CUT_SANDSTONE,SMOOTH_SANDSTONE,CUT_SANDSTONE,CHISELED_SANDSTONE,LANTERN);
        doorZ(35,8,40,2);path(0,47,35,50,0,CUT_SANDSTONE,SANDSTONE);rise(35,49,0,9,0,-1,SANDSTONE,SANDSTONE_STAIRS);
        for(int i=0;i<6;i++)box(26+i,16+i,23+i,44-i,16+i,40-i,CUT_SANDSTONE);
        ridge(-37,-28,14,12,9,SANDSTONE,SMOOTH_SANDSTONE);ridge(36,-33,12,10,8,SANDSTONE,CUT_SANDSTONE);
        lamps(-5,23,0,4,0,1,CHISELED_SANDSTONE,LANTERN);
    }
    void bunker(){
        path(-4,20,4,49,0,GRAY_CONCRETE,STONE);
        path(-43,35,-4,40,0,GRAY_CONCRETE,STONE);
        hall(-46,0,13,-25,34,7,GRAY_CONCRETE,SMOOTH_STONE,LIGHT_GRAY_CONCRETE,TINTED_GLASS,SEA_LANTERN);
        for(int z=16;z<=29;z+=4){box(-44,1,z,-42,2,z,GRAY_CONCRETE);p(-43,3,z,REDSTONE_LAMP);p(-41,1,z,IRON_TRAPDOOR);}
        for(int x=-44;x<=-27;x+=5){box(x,8,16,x+2,9,18,POLISHED_ANDESITE);box(x,8,29,x+2,8,31,IRON_BARS);}
        doorZ(-35,0,34,2);path(-37,34,-33,40,0,GRAY_CONCRETE,STONE);
        // Below-grade research and stores: separate route descending from the loading apron.
        a.room(-45,-12,-13,-25,-6,10,GRAY_CONCRETE,SMOOTH_STONE,LIGHT_GRAY_CONCRETE);
        a.room(-44,-6,-12,-26,0,9,GRAY_CONCRETE,SMOOTH_STONE,LIGHT_GRAY_CONCRETE);
        box(-37,-5,9,-33,-1,16,AIR);box(-37,-11,9,-33,-7,16,AIR);
        for(int i=0;i<12;i++){
            int y=-12+i,z=13+i;box(-37,y-1,z,-33,y-1,z,GRAY_CONCRETE);box(-37,y,z,-33,y+3,z,AIR);
            for(int x=-37;x<=-33;x++)a.stair(x,y,z,STONE_STAIRS,0,1);
        }
        box(-37,-12,10,-33,-12,12,SMOOTH_STONE);box(-37,-11,10,-33,-8,13,AIR);
        box(-37,-5,9,-33,-2,18,AIR);
        // Open the lower and upper landings; upper stair emerges through the loading hall floor.
        box(-37,0,21,-33,0,23,AIR);box(-37,1,24,-33,4,25,AIR);
        for(int z=-10;z<=6;z+=4){p(-43,-11,z,CRAFTING_TABLE);p(-42,-11,z,CAULDRON);p(-43,-10,z,SEA_LANTERN);}
        path(20,-2,45,2,0,GRAY_CONCRETE,STONE);
        hall(26,0,-24,48,-7,7,GRAY_CONCRETE,SMOOTH_STONE,LIGHT_GRAY_CONCRETE,TINTED_GLASS,SEA_LANTERN);
        box(29,8,-21,45,8,-19,POLISHED_ANDESITE);box(31,9,-21,43,9,-19,IRON_BARS);
        for(int x=30;x<=44;x+=7)box(x,8,-12,x+2,9,-10,LIGHT_GRAY_CONCRETE);
        doorZ(37,0,-7,2);path(35,-7,39,2,0,GRAY_CONCRETE,STONE);
        for(int z=5;z<=44;z++){p(49,1,z,IRON_BARS);p(49,2,z,IRON_BARS);}
        for(int x=26;x<=48;x+=4){p(x,1,8,BROWN_WOOL);p(x,1,9,BROWN_WOOL);}
        ridge(39,32,9,11,6,STONE,MOSS_BLOCK);
        lamps(5,25,0,3,0,1,IRON_BARS,SEA_LANTERN);
    }
    // Sealed underground tunnel or chamber, independent of surface clearance.
    void cave(int x1,int f,int z1,int x2,int z2,int h,Block wall,Block floor){
        a.room(x1,f,z1,x2,f+h,z2,wall,floor,wall);
    }
    void tunnel(int x1,int f,int z1,int x2,int z2,Block wall,Block floor){
        cave(x1,f,z1,x2,z2,5,wall,floor);
        box(x1+1,f+1,z1+1,x2-1,f+4,z2-1,AIR);
    }
    void goblin(){
        int f=HoldPiece.FLOOR;
        cave(-49,f,-17,-22,15,10,DEEPSLATE_BRICKS,COBBLED_DEEPSLATE);
        tunnel(-24,f,-9,-9,-3,DEEPSLATE_BRICKS,COBBLED_DEEPSLATE);
        box(-25,f+1,-8,-7,f+4,-6,AIR);
        box(-8,f+1,-8,-3,f+4,-7,AIR);
        cave(22,f,5,49,30,11,COBBLED_DEEPSLATE,DEEPSLATE_BRICKS);
        tunnel(9,f,6,24,12,DEEPSLATE_BRICKS,COBBLED_DEEPSLATE);
        // Keep east-side seeded cache outside the new connection (z >= 8).
        box(7,f+1,9,25,f+4,10,AIR);
        // Gallery over the hoard chamber, reached by supported stair within its own shell.
        box(-45,f+5,-14,-25,f+5,-10,DARK_OAK_PLANKS);
        for(int x=-44;x<=-26;x++)p(x,f+6,-10,DARK_OAK_FENCE);
        for(int i=0;i<5;i++){int x=-39+i;box(x,f+1,-9,x,f+i,-7,DARK_OAK_PLANKS);for(int z=-9;z<=-7;z++)a.stair(x,f+1+i,z,DARK_OAK_STAIRS,1,0);}
        box(-34,f+5,-10,-34,f+5,-7,DARK_OAK_PLANKS);
        for(int x=-46;x<=-25;x+=5){box(x,f+1,-15,x,f+9,-15,DARK_OAK_LOG);p(x,f+2,-14,LANTERN);}
        for(int x=-47;x<=-24;x+=4){box(x,f+1,-16,x+1,f+3+Math.floorMod(x,4),-15,COBBLED_DEEPSLATE);box(x,f+8,13,x+1,f+9,14,COBBLED_DEEPSLATE);}
        for(int x=-45;x<=-25;x+=5){p(x,f+1,11,RAW_GOLD_BLOCK);p(x+1,f+1,11,GILDED_BLACKSTONE);p(x,f+2,11,LANTERN);}
        for(int x=25;x<=46;x+=6){p(x,f+1,27,BARREL);p(x,f+2,27,LANTERN);}
        // Surface landmark surrounds the original scaffold mouth, without obstructing it.
        ridge(-20,23,10,9,8,COBBLESTONE,MOSS_BLOCK);
    }
    void mine(){
        int f=MinePiece.FLOOR;
        cave(23,f,-20,42,8,10,TUFF,STONE);
        tunnel(10,f,-7,25,-1,STONE,GRAVEL);
        box(4,f+1,-4,26,f+4,-3,AIR);
        box(10,f+1,-6,26,f+4,-2,AIR);
        cave(-42,f,8,-23,36,10,STONE,GRAVEL);
        tunnel(-25,f,8,-10,14,STONE,GRAVEL);
        box(-26,f+1,9,-10,f+4,11,AIR);
        for(int x=12;x<=39;x++)p(x,f+1,-4,RAIL);
        for(int x=-39;x<=-12;x++)p(x,f+1,10,RAIL);
        for(int z=-16;z<=4;z+=5){box(25,f+1,z,25,f+8,z,DARK_OAK_LOG);box(40,f+1,z,40,f+8,z,DARK_OAK_LOG);box(25,f+8,z,40,f+8,z,DARK_OAK_LOG);p(26,f+2,z,LANTERN);}
        // Raised timber walkway lined with webs and mineral clusters.
        box(-35,f+5,17,-26,f+5,21,DARK_OAK_PLANKS);
        for(int i=0;i<5;i++)for(int z=18;z<=20;z++){box(-40+i,f+1,z,-40+i,f+i,z,DARK_OAK_PLANKS);a.stair(-40+i,f+1+i,z,DARK_OAK_STAIRS,1,0);}
        for(int x=-39;x<=-26;x+=3){p(x,f+6,21,DARK_OAK_FENCE);p(x,f+1,33,COBWEB);p(x,f+2,33,COBWEB);}
        for(int z=-18;z<=6;z+=4){box(24,f+1,z,24,f+3+Math.floorMod(z,3),z+1,TUFF);box(41,f+7,z,41,f+9,z+1,DRIPSTONE_BLOCK);}
        for(int z=-17;z<=4;z+=4){p(41,f+2,z,COPPER_ORE);p(41,f+3,z,IRON_ORE);p(40,f+1,z,COBBLED_DEEPSLATE);}
        ridge(19,20,8,9,7,STONE,GRAVEL);
    }
    void ship(){
        // Extend the original deck into a much longer continuous tapered hull.
        for(int x=-41;x<=41;x++){
            int w=Math.min(13,Math.max(1,14-Math.max(0,Math.abs(x)-28)));
            for(int z=-w;z<=w;z++){
                if(Math.abs(x)<=20 && Math.abs(z)<=GhostPiece.beam(x))continue;
                int keel=-5+Math.max(0,Math.abs(z)-8)/2;
                p(x,keel,z,DARK_OAK_PLANKS);
                if(Math.abs(z)==w||Math.abs(x)==41)box(x,keel+1,z,x,3,z,DARK_OAK_PLANKS);
                else box(x,keel+1,z,x,2,z,AIR);
                p(x,3,z,DARK_OAK_PLANKS);
                if(Math.abs(z)==w)p(x,4,z,DARK_OAK_FENCE);
            }
        }
        // Outer hold floor and access from the expanded main deck.
        box(22,-2,-8,36,-2,8,SPRUCE_PLANKS);
        box(25,3,-2,29,3,2,AIR);
        for(int i=0;i<6;i++)for(int z=-1;z<=1;z++){box(25+i,-1+i,z,25+i,2+i,z,AIR);a.stair(25+i,-2+i,z,DARK_OAK_STAIRS,1,0);}
        a.room(-37,3,-8,-23,10,8,DARK_OAK_PLANKS,SPRUCE_PLANKS,DARK_OAK_SLAB);
        doorX(-23,3,0,2);for(int x=-34;x<=-26;x+=4){p(x,4,-6,BARREL);p(x,4,6,BARREL);p(x,5,-6,SOUL_LANTERN);}
        a.room(-35,10,-6,-25,16,6,DARK_OAK_PLANKS,SPRUCE_PLANKS,DARK_OAK_SLAB);
        doorX(-25,10,0,1);
        for(int i=0;i<7;i++)for(int z=-1;z<=1;z++){box(-18-i,5+i,z,-18-i,7+i,z,AIR);a.stair(-18-i,4+i,z,DARK_OAK_STAIRS,-1,0);}
        box(-25,11,-1,-25,14,1,AIR);box(-25,10,-1,-24,10,1,SPRUCE_PLANKS);
        for(int x:new int[]{-27,26}){box(x,4,0,x,23,0,DARK_OAK_LOG);for(int z=-8;z<=8;z++)if(Math.floorMod(z,5)!=0)box(x+1,13,z,x+1,21,z,GRAY_WOOL);p(x,24,0,SOUL_LANTERN);}
        for(int s:new int[]{-1,1}){
            for(int x=-1;x<=1;x++){p(x,2,s*7,DARK_OAK_PLANKS);p(x,1,s*8,DARK_OAK_PLANKS);}
            box(-1,4,s*13,1,4,s*13,AIR);
            for(int i=0;i<3;i++)for(int x=-1;x<=1;x++)p(x,2-i,s*(14+i),DARK_OAK_PLANKS);
            for(int x=-35;x<=35;x+=9)p(x,4,s*10,SOUL_LANTERN);
        }
    }
}
