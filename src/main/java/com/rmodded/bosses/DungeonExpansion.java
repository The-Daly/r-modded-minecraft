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
    final boolean grounded;
    DungeonExpansion(WorldGenLevel world, BoundingBox bounds, BoundingBox clip, DungeonArchitecture.Anchor anchor, boolean grounded) {
        this.world=world;this.bounds=bounds;this.clip=clip;this.anchor=anchor;this.grounded=grounded;
        a=new DungeonArchitecture(world,bounds,clip,anchor);
    }
    void p(int x,int y,int z,Block b){a.p(x,y,z,b);}
    void box(int x1,int y1,int z1,int x2,int y2,int z2,Block b){a.box(x1,y1,z1,x2,y2,z2,b);}
    // For new starts reach the real foundation inside the reserved piece. Stop
    // at terrain; never edit outside the piece or the current chunk.
    void footing(int x,int y,int z,Block rock){
        int bottom=grounded?bounds.minY()-anchor.at(0,0,0).getY():-16;
        for(int dy=y-1;dy>=bottom;dy--){
            var b=anchor.at(x,dy,z);
            if(!bounds.isInside(b)||!clip.isInside(b)||world.getBlockState(b).isSolidRender(world,b))break;
            p(x,dy,z,rock);
        }
    }
    // Local clear and supported platform rather than flattening the entire bounding rectangle.
    void pad(int x1,int z1,int x2,int z2,int y,int clear,Block top,Block rock){
        for(int x=x1;x<=x2;x++)for(int z=z1;z<=z2;z++){
            var q=anchor.at(x,y,z);if(!bounds.isInside(q)||!clip.isInside(q))continue;
            footing(x,y,z,rock);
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
            if(h>0){if(grounded)footing(x+dx,0,z+dz,rock);box(x+dx,0,z+dz,x+dx,h,z+dz,rock);p(x+dx,h,z+dz,accent);}
        }
    }
    void tree(int x,int z,int y,int height){
        if(grounded)for(int dx=-1;dx<=1;dx++)for(int dz=-1;dz<=1;dz++)footing(x+dx,y,z+dz,ROOTED_DIRT);
        box(x-1,y,z-1,x+1,y+height,z+1,DARK_OAK_LOG);
        for(int s:new int[]{-1,1})for(int i=0;i<7;i++){
            if(grounded)for(int w=-1;w<=1;w++){
                footing(x+s*i,y,z+w,ROOTED_DIRT);footing(x+w,y,z+s*i,ROOTED_DIRT);
            }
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
    // V5: small destinations along the routes, not interchangeable rooms. Every
    // decoration is local to the reserved footprint, deterministic and chunk clipped.
    void trail(int x1,int z1,int x2,int z2,Block base,Block worn,Block edge,Block rock){
        path(x1,z1,x2,z2,0,base,rock);
        for(int x=x1;x<=x2;x++)for(int z=z1;z<=z2;z++){
            int h=Math.floorMod(x*73+z*37+x*z*3,17);
            boolean rim=x==x1||x==x2||z==z1||z==z2;
            if(h<4)p(x,0,z,worn);
            else if(rim&&h<10)p(x,0,z,edge);
        }
    }
    void lowWall(int x,int z,int dx,int dz,int length,Block base,Block cap){
        for(int i=0;i<length;i++){
            if(i%7==5)continue;
            int xx=x+i*dx,zz=z+i*dz;
            p(xx,1,zz,base);
            if(i%4==0)p(xx,2,zz,cap);
        }
    }
    void bench(int x,int z,Block seat,Block end){
        box(x,1,z,x+2,1,z,seat);p(x-1,1,z,end);p(x+3,1,z,end);
    }
    void garden(int x,int z,int rx,int rz){
        for(int dx=-rx;dx<=rx;dx++)for(int dz=-rz;dz<=rz;dz++){
            int h=Math.floorMod(dx*31+dz*17+dx*dz,9);
            if(dx*dx*rz*rz+dz*dz*rx*rx>rx*rx*rz*rz || h==0)continue;
            pad(x+dx,z+dz,x+dx,z+dz,0,2,h<3?ROOTED_DIRT:MOSS_BLOCK,DIRT);
            if(h==2)p(x+dx,1,z+dz,FERN);
            if(h==4)p(x+dx,1,z+dz,AZALEA);
            if(h==6)p(x+dx,1,z+dz,MOSS_CARPET);
        }
    }
    void forestScenery(){
        // A pilgrim used to leave offerings midway up this processional.
        trail(-16,40,12,43,MOSSY_STONE_BRICKS,MOSSY_COBBLESTONE,COARSE_DIRT,COBBLESTONE);
        trail(10,36,14,42,STONE_BRICKS,MOSSY_STONE_BRICKS,MOSS_BLOCK,COBBLESTONE);
        pad(7,27,19,36,0,8,MOSSY_STONE_BRICKS,COBBLESTONE);
        for(int x:new int[]{8,18})for(int z:new int[]{28,35}){
            box(x,1,z,x,4,z,MOSSY_STONE_BRICKS);p(x,5,z,CHISELED_STONE_BRICKS);
        }
        box(8,5,28,18,5,28,STONE_BRICKS);box(10,6,28,16,6,28,MOSSY_STONE_BRICKS);
        box(12,7,28,14,7,28,STONE_BRICKS);
        box(10,1,29,16,1,29,MOSSY_STONE_BRICKS);
        p(11,2,29,DECORATED_POT);p(15,2,29,DECORATED_POT);p(13,2,29,SHROOMLIGHT);
        lowWall(7,30,0,1,6,MOSSY_COBBLESTONE,MOSSY_COBBLESTONE_WALL);
        bench(8,33,STONE_BRICK_SLAB,MOSSY_STONE_BRICK_WALL);
        garden(25,31,5,6);garden(-8,33,5,4);
        garden(35,37,7,7);tree(35,37,1,12);
        // Smaller tree has exposed roots; do not plant across the walkway.
        lowWall(-13,45,1,0,22,MOSSY_COBBLESTONE,MOSSY_COBBLESTONE_WALL);
    }
    void castleScenery(){
        // Stable ruins and a detached lookout; small things imply a former settlement.
        trail(4,29,14,33,COBBLESTONE,GRAVEL,COARSE_DIRT,STONE);
        pad(14,23,25,35,0,7,COARSE_DIRT,COBBLESTONE);
        box(14,1,23,25,2,23,STONE_BRICKS);box(25,1,23,25,2,35,CRACKED_STONE_BRICKS);
        for(int x:new int[]{15,19,24}){box(x,1,24,x,5,24,SPRUCE_LOG);box(x,1,34,x,4,34,SPRUCE_LOG);}
        for(int i=0;i<4;i++)box(15+i,5+i,24,15+i,5+i,30,SPRUCE_PLANKS);
        box(24,5,24,24,5,30,SPRUCE_PLANKS);box(23,6,24,23,6,30,SPRUCE_PLANKS);
        for(int z=25;z<=33;z+=4){p(24,1,z,HAY_BLOCK);p(23,1,z,CAULDRON);}
        p(16,1,25,COMPOSTER);p(17,1,25,LANTERN);
        trail(4,50,12,54,COBBLESTONE,MOSSY_COBBLESTONE,GRAVEL,STONE);
        rise(12,52,0,7,1,0,STONE_BRICKS,STONE_BRICK_STAIRS);
        box(19,6,48,25,6,55,STONE_BRICKS);
        for(int x:new int[]{19,25})for(int z:new int[]{48,55})box(x,1,z,x,8,z,STONE_BRICKS);
        lowWall(25,49,0,1,6,STONE_BRICKS,STONE_BRICK_WALL);
        for(int i=20;i<=24;i+=2){p(i,7,48,STONE_BRICK_WALL);p(i,7,55,STONE_BRICK_WALL);}
        p(24,7,53,LANTERN);p(23,7,49,LECTERN);
        garden(-10,31,5,5);garden(12,39,5,4);
    }
    void iceScenery(){
        // Rest shelter used by a travelling expedition, with broken frost pillars.
        trail(3,28,13,32,POLISHED_DIORITE,PACKED_ICE,SNOW_BLOCK,PACKED_ICE);
        pad(13,25,21,35,0,7,QUARTZ_BLOCK,PACKED_ICE);
        box(13,1,25,21,3,25,PACKED_ICE);box(21,1,25,21,3,35,BLUE_ICE);
        for(int x:new int[]{13,21})for(int z:new int[]{25,35})box(x,1,z,x,5,z,QUARTZ_PILLAR);
        for(int i=0;i<4;i++)box(13+i,5+i,25,21-i,5+i,35,PACKED_ICE);
        p(20,1,27,WHITE_WOOL);p(20,1,28,WHITE_CARPET);p(19,1,26,BARREL);
        p(14,1,26,SOUL_LANTERN);p(20,1,34,CAULDRON);
        for(int z=28;z<=37;z+=4){p(-7,1,z,SNOW_BLOCK);box(-8,1,z,-8,2+Math.floorMod(z,4),z,BLUE_ICE);}
        trail(-15,30,-3,33,QUARTZ_BLOCK,PACKED_ICE,SNOW_BLOCK,PACKED_ICE);
        pad(-20,34,-12,39,0,6,PACKED_ICE,PACKED_ICE);
        for(int x=-19;x<=-13;x+=3){box(x,1,39,x,4,39,BLUE_ICE);p(x,5,39,SEA_LANTERN);}
        box(-20,1,34,-12,1,34,QUARTZ_SLAB);p(-16,1,37,DECORATED_POT);
    }
    void fortressScenery(){
        // Open-sided ore sorting yard, handcart and abandoned work stations.
        trail(4,43,12,47,BASALT,POLISHED_BLACKSTONE,BLACKSTONE,BLACKSTONE);
        pad(12,39,25,50,0,8,POLISHED_BLACKSTONE,BLACKSTONE);
        for(int x:new int[]{12,19,25})for(int z:new int[]{40,49})box(x,1,z,x,5,z,POLISHED_BASALT);
        box(12,5,39,25,5,43,POLISHED_BLACKSTONE_BRICKS);
        box(13,6,40,24,6,42,BLACKSTONE);
        for(int x=13;x<=22;x+=4){p(x,1,40,BLAST_FURNACE);p(x+1,1,40,BLACKSTONE);p(x+1,2,40,RAW_IRON_BLOCK);}
        p(24,1,48,ANVIL);p(22,1,48,CAULDRON);p(14,1,48,SHROOMLIGHT);
        box(16,1,45,20,1,46,DARK_OAK_PLANKS);for(int x:new int[]{16,20})p(x,1,47,BLACKSTONE);
        box(17,2,45,19,2,46,RAW_IRON_BLOCK);
        trail(4,27,19,30,POLISHED_BLACKSTONE,BASALT,BLACKSTONE,BLACKSTONE);
        ridge(19,19,5,5,5,BASALT,BLACKSTONE);
        for(int z=24;z<=33;z+=3)p(8,1,z,BLACKSTONE_WALL);
    }
    void pyramidScenery(){
        // Archaeological shelter, pots and a dry well near the old road.
        trail(4,38,10,42,CUT_SANDSTONE,SANDSTONE,SMOOTH_SANDSTONE,SANDSTONE);
        pad(10,36,20,45,0,6,CUT_SANDSTONE,SANDSTONE);
        box(10,1,36,20,2,36,SMOOTH_SANDSTONE);
        for(int x:new int[]{11,19})for(int z:new int[]{37,44})box(x,1,z,x,4,z,STRIPPED_ACACIA_LOG);
        for(int x=10;x<=20;x++)box(x,4,37,x,4,44,x%3==0?WHITE_WOOL:ORANGE_WOOL);
        p(11,1,38,DECORATED_POT);p(12,1,38,CHISELED_SANDSTONE);
        p(19,1,37,CRAFTING_TABLE);p(19,1,38,BARREL);p(19,1,44,LANTERN);
        trail(-13,38,-4,42,CUT_SANDSTONE,SMOOTH_SANDSTONE,SANDSTONE,SANDSTONE);
        pad(-17,35,-10,44,0,5,SANDSTONE,SANDSTONE);
        for(int x=-16;x<=-11;x++)for(int z=37;z<=42;z++)
            if(x==-16||x==-11||z==37||z==42)p(x,1,z,CHISELED_SANDSTONE);
        box(-15,0,38,-12,0,41,CUT_SANDSTONE);
        p(-16,2,37,LANTERN);p(-11,2,42,DECORATED_POT);
        for(int i=0;i<4;i++){p(-9,1+i,34,CHISELED_SANDSTONE);p(8,1+i,23,CUT_SANDSTONE);}
    }
    void bunkerScenery(){
        // Civilian evacuation/recovery point outside the operations buildings.
        trail(4,30,13,34,GRAY_CONCRETE,GRAVEL,COARSE_DIRT,STONE);
        pad(13,20,24,34,0,7,GRAY_CONCRETE,STONE);
        for(int x:new int[]{13,24})for(int z:new int[]{20,34})box(x,1,z,x,4,z,STRIPPED_SPRUCE_LOG);
        for(int x=13;x<=24;x++)box(x,5,20,x,5,25,x%4==0?BROWN_WOOL:GREEN_WOOL);
        box(13,1,21,16,1,23,SMOOTH_STONE);p(14,2,22,WHITE_CARPET);p(15,2,22,CAULDRON);
        p(23,1,21,BARREL);p(23,1,23,CRAFTING_TABLE);p(23,1,24,LANTERN);
        box(19,1,31,23,1,32,GRAY_CONCRETE);p(20,2,31,BARREL);p(22,2,31,BARREL);
        // Weathered barriers and a public notice plinth, not a second armed encounter.
        for(int z=24;z<=43;z+=4){p(8,1,z,SMOOTH_STONE);p(8,2,z,IRON_BARS);}
        trail(4,42,11,44,GRAY_CONCRETE,GRAVEL,COARSE_DIRT,STONE);pad(11,39,22,46,0,5,COARSE_DIRT,STONE);
        lowWall(11,39,1,0,12,STONE_BRICKS,STONE_BRICK_WALL);
        bench(14,42,SPRUCE_SLAB,STONE_BRICK_WALL);p(21,1,44,LECTERN);p(20,1,44,LANTERN);
    }
    void goblinScenery(){
        // Broken surface caravan station and a continuous approach to the scaffold.
        trail(-2,12,2,31,COBBLESTONE,COARSE_DIRT,GRAVEL,COBBLESTONE);
        box(-1,1,11,1,4,11,AIR);box(-1,0,11,1,0,11,COBBLESTONE);p(0,0,9,COBBLESTONE);
        trail(2,22,10,26,COBBLESTONE,MOSSY_COBBLESTONE,COARSE_DIRT,COBBLESTONE);
        pad(10,18,19,30,0,7,COARSE_DIRT,COBBLESTONE);
        for(int x:new int[]{10,19})for(int z:new int[]{18,30})box(x,1,z,x,4,z,DARK_OAK_LOG);
        box(10,4,18,19,4,22,DARK_OAK_PLANKS);box(11,5,19,18,5,21,DARK_OAK_SLAB);
        p(18,1,20,BARREL);p(17,1,20,HAY_BLOCK);p(18,1,29,LANTERN);
        lowWall(10,28,1,0,8,MOSSY_COBBLESTONE,COBBLESTONE_WALL);
        garden(8,34,5,4);
        // A small abandoned craftsman's niche inside the eastern hall.
        int f=HoldPiece.FLOOR;
        box(25,f+1,20,25,f+4,25,DEEPSLATE_BRICKS);
        p(26,f+1,22,CRAFTING_TABLE);p(26,f+1,23,ANVIL);p(25,f+5,22,LANTERN);
    }
    void mineScenery(){
        // Surface workshop and rails lead toward the mine entrance.
        trail(-2,13,2,29,GRAVEL,COARSE_DIRT,COBBLESTONE,STONE);
        box(-1,0,12,1,0,12,GRAVEL);p(0,0,10,GRAVEL);box(-1,1,12,1,3,12,AIR);
        trail(-16,23,-2,26,GRAVEL,COARSE_DIRT,COBBLESTONE,STONE);
        pad(-26,18,-16,30,0,8,SPRUCE_PLANKS,STONE);
        for(int x:new int[]{-26,-16})for(int z:new int[]{18,30})box(x,1,z,x,5,z,SPRUCE_LOG);
        box(-26,5,18,-16,5,30,SPRUCE_PLANKS);
        for(int i=1;i<=4;i++)box(-26+i,5+i,18,-16-i,5+i,30,SPRUCE_PLANKS);
        box(-26,1,18,-26,3,30,SPRUCE_PLANKS);box(-25,1,18,-17,3,18,SPRUCE_PLANKS);
        p(-25,1,20,FURNACE);p(-24,1,20,CRAFTING_TABLE);p(-25,1,28,BARREL);p(-24,1,28,LANTERN);
        for(int x=-14;x<=-3;x++)p(x,1,24,RAIL);
        p(-13,1,21,RAW_COPPER_BLOCK);p(-12,1,21,RAW_IRON_BLOCK);
        garden(-29,33,4,4);
        int f=MinePiece.FLOOR;
        for(int z=-17;z<=-9;z+=4){p(35,f+1,z,RAW_COPPER_BLOCK);p(36,f+1,z,RAW_IRON_BLOCK);p(37,f+2,z,LANTERN);}
    }
    void shipScenery(){
        // A damaged tender lashed to the deck and a short gangway. The hull
        // floats at the existing waterline, no artificial terrain in oceans.
        box(-20,3,7,-16,3,16,DARK_OAK_PLANKS);
        box(-20,4,11,-20,4,16,DARK_OAK_FENCE);box(-16,4,11,-16,4,16,DARK_OAK_FENCE);
        box(-19,4,12,-17,4,13,AIR);
        for(int x=-23;x<=-13;x++)for(int z=17;z<=23;z++){
            if((x==-23||x==-13)&&(z==17||z==23))continue;
            p(x,1,z,DARK_OAK_PLANKS);p(x,2,z,SPRUCE_PLANKS);p(x,3,z,SPRUCE_PLANKS);
            if(x>-23&&x<-13&&z>17&&z<23)p(x,0,z,DARK_OAK_PLANKS);
            if(x>-22&&x<-14&&z>18&&z<22)p(x,-1,z,DARK_OAK_PLANKS);
            if(x==-23||x==-13||z==23||z==17&&Math.abs(x+18)>2)p(x,4,z,DARK_OAK_FENCE);
        }
        p(-22,4,20,BARREL);p(-21,4,20,SOUL_LANTERN);
        box(-15,4,21,-14,4,22,DARK_OAK_SLAB);
        p(-18,4,23,CHAIN);
        // Rope and salvage scenery on deck.
        p(32,4,-5,BARREL);p(33,4,-5,BARREL);p(32,5,-5,CHAIN);
    }
    // V6: purpose-built rooms in the existing expanded districts. Place furnishings
    // away from loot, entrances, stairs and the primary boss encounter. Fixed local
    // coordinates preserve deterministic generation across chunk boundaries.
    void table(int x,int y,int z,int length,Block top,Block support){
        for(int i=0;i<length;i++){p(x+i,y,z,top);if(i==0||i==length-1)p(x+i,y,z-1,support);}
    }
    void rug(int x1,int y,int z1,int x2,int z2,Block center,Block edge){
        for(int x=x1;x<=x2;x++)for(int z=z1;z<=z2;z++)
            p(x,y,z,x==x1||x==x2||z==z1||z==z2?edge:center);
    }
    void partitionX(int x,int y,int z1,int z2,int h,int opening,Block wall,Block arch){
        for(int z=z1;z<=z2;z++){
            if(Math.abs(z-opening)>1)for(int dy=1;dy<=h;dy++)p(x,y+dy,z,wall);
            else p(x,y+h,z,arch);
        }
        p(x,y+h+1,opening,arch);
    }
    void forestInterior(){
        // Archive reading bays, long continuous aisle and elevated collection.
        for(int z:new int[]{27,34}){
            table(-32,1,z,4,SPRUCE_PLANKS,SPRUCE_FENCE);
            p(-31,2,z,DECORATED_POT);p(-29,2,z,LANTERN);
        }
        for(int z=26;z<=35;z++)p(-39,11,z,CHISELED_BOOKSHELF);
        p(-38,11,30,LECTERN);p(-38,12,30,SHROOMLIGHT);
        rug(-41,10,27,-37,35,MOSSY_STONE_BRICKS,MOSS_BLOCK);
        // Separate restoration room, with plant specimens and work tables.
        partitionX(39,0,5,16,5,11,MOSSY_STONE_BRICKS,CHISELED_STONE_BRICKS);
        table(30,1,7,4,SPRUCE_PLANKS,SPRUCE_FENCE);
        p(30,2,7,DECORATED_POT);p(33,2,7,POTTED_FERN);
        p(43,1,7,CRAFTING_TABLE);p(43,2,7,LANTERN);
    }
    void castleInterior(){
        // Banquet hall: broken long trestles, seats, hearth and a service alcove.
        table(-49,1,30,7,SPRUCE_PLANKS,SPRUCE_FENCE);
        for(int x=-49;x<=-43;x+=2)p(x,1,31,SPRUCE_STAIRS);
        p(-46,2,30,DECORATED_POT);p(-44,2,30,LANTERN);
        box(-52,1,37,-49,2,37,STONE_BRICKS);p(-51,3,37,SMOKER);
        rug(-48,10,26,-42,34,SPRUCE_PLANKS,POLISHED_ANDESITE);
        table(-48,11,26,5,SPRUCE_PLANKS,SPRUCE_FENCE);
        p(-47,12,26,LECTERN);p(-43,11,35,BOOKSHELF);
        // East barracks split into a sleeping bay and store via an arch.
        partitionX(38,0,-26,-8,6,-18,STONE_BRICKS,CHISELED_STONE_BRICKS);
        for(int z=-24;z<=-21;z++){p(32,1,z,SPRUCE_PLANKS);p(33,1,z,GRAY_CARPET);}
        for(int z=-24;z<=-20;z+=2)p(48,1,z,BARREL);
        p(49,1,-23,CRAFTING_TABLE);p(49,2,-23,LANTERN);
    }
    void iceInterior(){
        // Carved exhibition plinths and frost-blue floor inlay.
        rug(-40,0,18,-30,29,POLISHED_DIORITE,BLUE_ICE);
        for(int z:new int[]{18,27}){
            box(-39,1,z,-37,1,z,QUARTZ_BLOCK);p(-38,2,z,BLUE_ICE);p(-37,2,z,SEA_LANTERN);
        }
        // Glazed dividing arch between lower cloister and exhibit.
        partitionX(40,0,6,25,7,17,PACKED_ICE,QUARTZ_PILLAR);
        for(int z:new int[]{8,11,23}){p(44,1,z,QUARTZ_BLOCK);p(44,2,z,BLUE_ICE);}
        // Upstairs observation benches and an illuminated crystalline display.
        rug(29,11,9,37,13,QUARTZ_BLOCK,BLUE_ICE);
        box(30,12,10,32,12,10,QUARTZ_BLOCK);p(31,13,10,SEA_LANTERN);
        box(28,12,20,31,12,20,QUARTZ_STAIRS);p(28,13,20,BLUE_ICE);
    }
    void fortressInterior(){
        // A forge hall, foundry control balcony and cooling chamber.
        for(int z:new int[]{17,23,29}){
            p(-33,1,z,SMITHING_TABLE);p(-32,1,z,ANVIL);p(-33,2,z,SHROOMLIGHT);
        }
        table(-46,12,18,8,POLISHED_BLACKSTONE_BRICKS,POLISHED_BASALT);
        p(-44,13,18,RAW_IRON_BLOCK);p(-39,13,18,SHROOMLIGHT);
        partitionX(37,0,-26,-10,6,-18,POLISHED_BLACKSTONE_BRICKS,GILDED_BLACKSTONE);
        for(int z=-25;z<=-21;z+=2){
            p(32,1,z,CAULDRON);p(33,1,z,BLAST_FURNACE);p(33,2,z,SHROOMLIGHT);
        }
        box(48,1,-25,50,2,-23,POLISHED_BASALT);p(49,3,-24,RAW_COPPER_BLOCK);
    }
    void pyramidInterior(){
        // Offering galleries and a subsidiary burial chamber.
        rug(-38,0,17,-29,22,SMOOTH_SANDSTONE,BLUE_TERRACOTTA);
        for(int z:new int[]{17,20}){p(-31,1,z,CHISELED_SANDSTONE);p(-31,2,z,DECORATED_POT);}
        partitionX(39,0,23,39,5,31,CUT_SANDSTONE,CHISELED_SANDSTONE);
        box(41,1,24,43,1,28,CHISELED_SANDSTONE);box(42,2,25,42,2,27,BLUE_TERRACOTTA);
        p(42,3,26,GOLD_BLOCK);p(44,1,28,LANTERN);
        rug(30,8,25,39,30,SMOOTH_SANDSTONE,BLUE_TERRACOTTA);
        for(int z:new int[]{32,36}){p(29,9,z,CHISELED_SANDSTONE);p(29,10,z,DECORATED_POT);}
    }
    void bunkerInterior(){
        // Surface dispatch room with a medical observation bay.
        partitionX(40,0,-22,-10,5,-16,LIGHT_GRAY_CONCRETE,TINTED_GLASS);
        for(int z:new int[]{-21,-19}){table(29,1,z,4,SMOOTH_STONE,IRON_BLOCK);p(30,2,z,CARTOGRAPHY_TABLE);}
        for(int z:new int[]{-22,-19}){box(44,1,z,46,1,z,WHITE_WOOL);p(46,2,z,WHITE_CARPET);}
        // Below-grade benches for abandoned experiments, away from the descending stair.
        for(int z:new int[]{-9,-3,3}){
            table(-31,-11,z,3,GRAY_CONCRETE,IRON_BLOCK);
            p(-30,-10,z,BREWING_STAND);p(-29,-10,z,SEA_LANTERN);
        }
        // Low guard rail at the shaft edge; the bottom and upper landings remain open.
        for(int z=21;z<=23;z++){if(z!=23)p(-38,1,z,IRON_BARS);p(-32,1,z,IRON_BARS);}
        for(int x=-44;x<=-41;x++)p(x,1,32,BARREL);
    }
    void goblinInterior(){
        int f=HoldPiece.FLOOR;
        // A disordered communal mess and treasure sorting room.
        table(-44,f+1,3,7,DARK_OAK_PLANKS,DARK_OAK_FENCE);
        for(int x=-44;x<=-38;x+=2)p(x,f+1,4,DARK_OAK_STAIRS);
        p(-42,f+2,3,DECORATED_POT);p(-39,f+2,3,LANTERN);
        box(-46,f+1,6,-44,f+2,8,COBBLED_DEEPSLATE);p(-45,f+3,7,SMOKER);
        partitionX(39,f,7,25,6,16,COBBLED_DEEPSLATE,DEEPSLATE_BRICKS);
        for(int z:new int[]{8,11,19}){p(44,f+1,z,RAW_GOLD_BLOCK);p(45,f+1,z,BARREL);}
        p(44,f+2,11,LANTERN);
    }
    void mineInterior(){
        int f=MinePiece.FLOOR;
        // Foreman's desk, timber stock, broken equipment and a quiet side alcove.
        table(29,f+1,-15,4,SPRUCE_PLANKS,DARK_OAK_FENCE);
        p(30,f+2,-15,CARTOGRAPHY_TABLE);p(32,f+2,-15,LANTERN);
        for(int z=-18;z<=-12;z+=2)p(38,f+1,z,DARK_OAK_LOG);
        partitionX(-31,f,24,34,5,27,STONE,STRIPPED_DARK_OAK_LOG);
        for(int z:new int[]{25,31}){p(-38,f+1,z,CRAFTING_TABLE);p(-37,f+1,z,BARREL);p(-38,f+2,z,LANTERN);}
        box(-27,f+1,32,-25,f+1,32,RAW_COPPER_BLOCK);
    }
    void shipInterior(){
        // Lower mess and captain's chart room; preserve original deck stairs and holds.
        table(-34,4,-3,5,DARK_OAK_PLANKS,DARK_OAK_FENCE);
        for(int x=-34;x<=-30;x+=2)p(x,4,-2,DARK_OAK_STAIRS);
        p(-33,5,-3,DECORATED_POT);p(-30,5,-3,SOUL_LANTERN);
        table(-33,11,-3,4,SPRUCE_PLANKS,DARK_OAK_FENCE);
        p(-32,12,-3,CARTOGRAPHY_TABLE);p(-30,12,-3,SOUL_LANTERN);
        for(int z=-5;z<=-3;z++)p(-28,11,z,BOOKSHELF);
        for(int z:new int[]{-5,5}){
            p(34,-1,z,BARREL);p(35,-1,z,SPRUCE_PLANKS);
            p(34,0,z,SOUL_LANTERN);
        }
    }
    // V8: exterior craftsmanship. Each element is attached to a specific
    // building already in the estate. Do not alter its existing door openings.
    void insetX(int x,int z,int y,Block glass,Block frame){
        box(x,y,z-1,x,y+3,z+1,glass);
        box(x,y-1,z-2,x,y-1,z+2,frame);
        box(x,y+4,z-2,x,y+4,z+2,frame);
        box(x,y,z-2,x,y+3,z-2,frame);
        box(x,y,z+2,x,y+3,z+2,frame);
    }
    void insetZ(int x,int z,int y,Block glass,Block frame){
        box(x-1,y,z,x+1,y+3,z,glass);
        box(x-2,y-1,z,x+2,y-1,z,frame);
        box(x-2,y+4,z,x+2,y+4,z,frame);
        box(x-2,y,z,x-2,y+3,z,frame);
        box(x+2,y,z,x+2,y+3,z,frame);
    }
    void forestFacade(){
        // Archive: weathered mullions, stone lintels and overhanging mossy cornice.
        for(int z:new int[]{26,32,37}){
            if(z<37)insetX(-45,z,3,GREEN_STAINED_GLASS,MOSSY_STONE_BRICKS);
            footing(-46,1,z+2,COBBLESTONE);box(-46,1,z+2,-46,6,z+2,MOSSY_COBBLESTONE);
            p(-46,7,z+2,STONE_BRICK_SLAB);
        }
        box(-46,9,23,-45,9,39,MOSSY_STONE_BRICK_SLAB);
        for(int z:new int[]{27,34})insetX(-43,z,12,LIGHT_GRAY_STAINED_GLASS,CHISELED_STONE_BRICKS);
        for(int x:new int[]{31,39,43}){
            footing(x,1,19,COBBLESTONE);box(x,1,19,x,5,19,MOSSY_STONE_BRICKS);
            p(x,6,19,SHROOMLIGHT);
        }
        insetZ(35,18,3,GREEN_STAINED_GLASS,CHISELED_STONE_BRICKS);
        box(28,7,19,45,7,19,MOSSY_STONE_BRICK_SLAB);
        // Shrine pediment, flanking pots and asymmetric greenery at the path.
        for(int x:new int[]{8,18}){p(x,6,28,MOSSY_STONE_BRICK_WALL);p(x,7,28,SHROOMLIGHT);}
        p(9,1,35,DECORATED_POT);p(19,1,35,FERN);
    }
    void castleFacade(){
        // Northern wall gets tall arched glazing framed in worn stone.
        for(int z:new int[]{24,30,36}){
            insetX(-54,z,3,GRAY_STAINED_GLASS,CRACKED_STONE_BRICKS);
            p(-54,7,z,STONE_BRICKS);
        }
        // Deep arched portal, decorative pilasters and shaded entry lamps.
        for(int x:new int[]{-46,-38}){
            footing(x,1,41,STONE_BRICKS);box(x,1,41,x,5,41,STONE_BRICKS);p(x,6,41,CHISELED_STONE_BRICKS);
            p(x,3,42,STONE_BRICKS);p(x,4,42,LANTERN);
        }
        box(-46,6,40,-38,6,41,STONE_BRICK_SLAB);
        box(-44,7,40,-40,7,40,STONE_BRICKS);p(-42,8,40,CHISELED_STONE_BRICKS);
        for(int z:new int[]{25,35})insetX(-52,z,13,GRAY_STAINED_GLASS,STONE_BRICKS);
        // Chapel rose window and pointed ribs; keep its central entry underneath.
        for(int dx=-2;dx<=2;dx++)for(int dy=-2;dy<=2;dy++){
            int d=Math.abs(dx)+Math.abs(dy);
            if(d<=2)p(41+dx,8+dy,-5,RED_STAINED_GLASS);
            else if(d==3)p(41+dx,8+dy,-5,CHISELED_STONE_BRICKS);
        }
        for(int z:new int[]{-23,-16,-9}){
            footing(54,1,z,STONE_BRICKS);box(54,1,z,54,7,z,STONE_BRICKS);p(54,8,z,STONE_BRICK_SLAB);
        }
        box(29,11,-29,53,11,-29,STONE_BRICK_SLAB);
    }
    void iceFacade(){
        // Crystal ribs, colored window panels and stepped buttress feet.
        for(int z:new int[]{17,25,31}){
            insetX(-47,z,3,LIGHT_BLUE_STAINED_GLASS,QUARTZ_PILLAR);
            footing(-48,1,z+2,PACKED_ICE);footing(-49,1,z+2,PACKED_ICE);box(-48,1,z+2,-48,6,z+2,PACKED_ICE);box(-49,1,z+2,-49,3,z+2,PACKED_ICE);
            p(-48,7,z+2,SEA_LANTERN);
        }
        box(-48,10,12,-47,10,35,QUARTZ_SLAB);
        for(int z:new int[]{9,16,23}){
            insetX(47,z,3,LIGHT_BLUE_STAINED_GLASS,QUARTZ_PILLAR);
            footing(48,1,z+2,PACKED_ICE);box(48,1,z+2,48,6,z+2,BLUE_ICE);p(48,7,z+2,SEA_LANTERN);
        }
        for(int x:new int[]{29,41}){
            insetZ(x,26,14,CYAN_STAINED_GLASS,QUARTZ_PILLAR);
            box(x-1,20,26,x+1,22,26,PACKED_ICE);p(x,23,26,SEA_LANTERN);
        }
        box(25,18,27,45,18,27,QUARTZ_SLAB);
    }
    void fortressFacade(){
        // Dark basalt piers and recessed grilles on the industrial wings.
        for(int z:new int[]{16,23,30}){
            insetX(-52,z,4,IRON_BARS,POLISHED_BLACKSTONE_BRICKS);
            footing(-53,1,z+2,BLACKSTONE);box(-53,1,z+2,-53,8,z+2,POLISHED_BASALT);p(-53,9,z+2,SHROOMLIGHT);
        }
        for(int x=-50;x<=-29;x+=5){
            footing(x,1,10,BLACKSTONE);box(x,1,10,x,7,10,POLISHED_BASALT);
            p(x,8,10,POLISHED_BLACKSTONE_BRICK_SLAB);
        }
        box(-52,10,10,-27,10,10,POLISHED_BLACKSTONE_BRICK_SLAB);
        for(int z:new int[]{-23,-16,-11}){
            insetX(53,z,3,IRON_BARS,POLISHED_BLACKSTONE_BRICKS);
            footing(54,1,z+2,BLACKSTONE);box(54,1,z+2,54,6,z+2,POLISHED_BASALT);
        }
        // Raised ridge of sealed forge chimneys, no liquid lava on walkways.
        for(int x:new int[]{32,39,46}){
            box(x-1,13,-21,x+1,13,-19,POLISHED_BLACKSTONE_BRICKS);
            box(x,14,-20,x,18,-20,POLISHED_BASALT);p(x,19,-20,MAGMA_BLOCK);
        }
        for(int x:new int[]{36,44}){
            footing(x,1,-7,BLACKSTONE);box(x,1,-7,x,5,-7,CHISELED_POLISHED_BLACKSTONE);
            p(x,6,-7,SHROOMLIGHT);
        }
    }
    void pyramidFacade(){
        // Carved false doors and blue/gold bands on mortuary walls.
        for(int z:new int[]{18,25,31}){
            box(-47,2,z-1,-47,5,z+1,CHISELED_SANDSTONE);
            p(-47,6,z,BLUE_TERRACOTTA);p(-47,7,z,GOLD_BLOCK);
        }
        for(int x=-44;x<=-29;x++)p(x,8,14,x%4==0?BLUE_TERRACOTTA:CUT_SANDSTONE);
        box(-48,8,14,-48,8,35,SANDSTONE_SLAB);
        for(int z:new int[]{24,36}){
            footing(47,1,z,SANDSTONE);box(47,1,z,47,4,z,CHISELED_SANDSTONE);
            p(47,5,z,BLUE_TERRACOTTA);p(47,6,z,GOLD_BLOCK);
        }
        box(26,7,42,45,7,42,CUT_SANDSTONE);
        for(int x:new int[]{30,40}){
            box(x,9,40,x,13,40,CHISELED_SANDSTONE);
            p(x,14,40,BLUE_TERRACOTTA);
        }
        for(int x:new int[]{14,19})p(x,5,44,SANDSTONE_SLAB);
    }
    void bunkerFacade(){
        // Concrete columns, smoked observation windows and low roof vents.
        for(int z:new int[]{18,25,30})insetX(-46,z,2,TINTED_GLASS,LIGHT_GRAY_CONCRETE);
        for(int x:new int[]{-43,-28}){
            footing(x,1,35,STONE);box(x,1,35,x,5,35,GRAY_CONCRETE);
            p(x,6,35,LIGHT_GRAY_CONCRETE);p(x,3,36,GRAY_CONCRETE);p(x,4,36,SEA_LANTERN);
        }
        box(-45,6,34,-26,6,35,POLISHED_ANDESITE_SLAB);
        for(int x:new int[]{30,42}){
            insetZ(x,-7,2,TINTED_GLASS,LIGHT_GRAY_CONCRETE);
            box(x-2,6,-7,x+2,6,-6,SMOOTH_STONE_SLAB);
        }
        for(int x:new int[]{30,42}){
            box(x-1,8,-17,x+1,8,-15,GRAY_CONCRETE);
            box(x-1,9,-17,x+1,9,-15,IRON_BARS);
            box(x-1,10,-17,x+1,10,-15,SMOOTH_STONE_SLAB);
        }
    }
    void goblinFacade(){
        // Timber caravan shelter with layered eaves and a rough stone chimney.
        box(9,4,18,20,4,18,DARK_OAK_SLAB);
        box(9,4,22,20,4,22,DARK_OAK_SLAB);
        for(int x:new int[]{10,19}){
            p(x,3,19,DARK_OAK_FENCE);p(x,4,19,STRIPPED_DARK_OAK_LOG);
        }
        box(18,1,18,18,6,18,COBBLED_DEEPSLATE);
        p(18,7,18,DEEPSLATE_BRICK_SLAB);
        // Underground lintel and sconces at the side-hall threshold.
        int f=HoldPiece.FLOOR;
        for(int z:new int[]{7,12}){box(22,f+1,z,22,f+4,z,DARK_OAK_LOG);p(23,f+4,z,LANTERN);}
        box(22,f+5,7,22,f+5,12,STRIPPED_DARK_OAK_LOG);
    }
    void mineFacade(){
        // Stepped timber gable, exposed crossbeam and furnace chimney.
        for(int i=0;i<5;i++){
            box(-27+i,5+i,17,-15-i,5+i,17,SPRUCE_PLANKS);
            box(-27+i,5+i,31,-15-i,5+i,31,SPRUCE_PLANKS);
        }
        box(-27,4,17,-15,4,17,STRIPPED_SPRUCE_LOG);
        box(-25,1,18,-25,7,18,COBBLESTONE);p(-25,8,18,STONE_BRICK_WALL);
        box(-16,4,18,-16,4,30,SPRUCE_SLAB);
        for(int z:new int[]{22,28}){p(-16,3,z,STRIPPED_SPRUCE_LOG);p(-17,3,z,LANTERN);}
        // Stone and timber lintel at the mine's distant underground rail junction.
        int f=MinePiece.FLOOR;
        for(int z:new int[]{-6,-2})box(23,f+1,z,23,f+4,z,DARK_OAK_LOG);
        box(23,f+5,-6,23,f+5,-2,DARK_OAK_LOG);
    }
    void shipFacade(){
        // The raised captain's cabin gets tall glazed stern windows and molding.
        for(int z:new int[]{-4,0,4})p(-35,13,z,GRAY_STAINED_GLASS);
        box(-35,12,-6,-35,12,6,STRIPPED_DARK_OAK_LOG);
        box(-36,16,-6,-35,16,6,DARK_OAK_SLAB);
        for(int x:new int[]{-34,-30,-26}){
            p(x,6,-8,GRAY_STAINED_GLASS);p(x,7,-8,GRAY_STAINED_GLASS);
            p(x,5,-9,DARK_OAK_SLAB);
        }
        for(int x:new int[]{-36,-24}){p(x,11,-8,DARK_OAK_FENCE);p(x,12,-8,SOUL_LANTERN);}
        // Mooring posts at the salvage boat, no new collision across the gangway.
        for(int x:new int[]{-22,-14}){
            p(x,4,22,STRIPPED_DARK_OAK_LOG);p(x,5,22,DARK_OAK_FENCE);
        }
    }
    // V9: new points of interest in previously unused areas of each estate.
    // Keep paths/footings chunk-local, leave the rest of the biome untouched.
    void brokenEdge(int x,int z,int dx,int dz,int n,Block stone,Block weathered,Block cap){
        for(int i=0;i<n;i++){
            int xx=x+i*dx,zz=z+i*dz;
            int h=Math.floorMod(i*17+x*3+z,7);
            if(h==0)continue;
            footing(xx,0,zz,stone);p(xx,0,zz,stone);
            p(xx,1,zz,h<3?weathered:stone);
            if(h>=4)p(xx,2,zz,cap);
        }
    }
    // Scattered patches taper outward instead of a rectangular carpet.
    void rubble(int x,int z,int rx,int rz,Block base,Block worn,Block fragment){
        for(int dx=-rx;dx<=rx;dx++)for(int dz=-rz;dz<=rz;dz++){
            if(dx*dx*rz*rz+dz*dz*rx*rx>rx*rx*rz*rz)continue;
            int h=Math.floorMod(dx*37+dz*13+dx*dz*5+x*7+z,17);
            if(h>10)continue;
            int xx=x+dx,zz=z+dz;
            footing(xx,0,zz,base);p(xx,0,zz,h<5?worn:base);
            if(h==2||h==6)p(xx,1,zz,fragment);
        }
    }
    // Small asymmetrical trees at the edge of the constructed area; leafy states
    // are persistent so a neighbouring chunk does not need to load to retain them.
    void vergeTree(int x,int z,int height,Block log,Block leaves){
        footing(x,0,z,ROOTED_DIRT);p(x,0,z,ROOTED_DIRT);
        box(x,1,z,x,height,z,log);
        for(int[] d:new int[][]{{1,0},{-1,0},{0,1},{0,-1}}){
            int xx=x+d[0],zz=z+d[1];
            footing(xx,0,zz,ROOTED_DIRT);p(xx,0,zz,ROOTED_DIRT);
            p(xx,1,zz,log);
        }
        int bend=Math.floorMod(x+z,2)==0?1:-1;
        p(x+bend,height-1,z,log);p(x+bend,height,z,log);
        for(int dx=-3;dx<=3;dx++)for(int dz=-3;dz<=3;dz++)
            for(int dy=-2;dy<=2;dy++)
                if(dx*dx+dz*dz+dy*dy*2<=10+Math.floorMod(dx*13+dz*7,3)
                    && !(dx==0&&dz==0&&dy<=0)&&!(dx==bend&&dz==0&&dy<=0))
                    a.persistentLeaf(x+dx,height+dy,z+dz,leaves);
    }
    void stoneSpire(int x,int z,int height,Block core,Block accents,Block cap){
        pad(x-1,z-1,x+1,z+1,0,height+1,core,core);
        box(x-1,1,z-1,x+1,1,z+1,accents);
        box(x,2,z,x,height-1,z,core);p(x,height,z,cap);
    }
    void forestLandscape(){
        // An abandoned aqueduct arcade separates the archive from the woodland.
        trail(-19,17,-17,23,MOSSY_STONE_BRICKS,COARSE_DIRT,MOSS_BLOCK,COBBLESTONE);
        trail(-39,17,-19,19,MOSSY_STONE_BRICKS,MOSSY_COBBLESTONE,COARSE_DIRT,COBBLESTONE);
        pad(-45,12,-39,20,0,8,MOSSY_STONE_BRICKS,COBBLESTONE);
        for(int z:new int[]{12,19}){
            box(-45,1,z,-44,5,z,MOSSY_STONE_BRICKS);
            box(-40,1,z,-39,4,z,STONE_BRICKS);
            box(-43,5,z,-41,5,z,MOSSY_STONE_BRICKS);
            p(-42,6,z,CHISELED_STONE_BRICKS);
        }
        box(-45,6,13,-44,6,18,MOSSY_STONE_BRICKS);
        box(-45,5,13,-45,5,17,MOSSY_STONE_BRICK_SLAB);
        p(-44,4,15,SHROOMLIGHT);p(-40,1,13,DECORATED_POT);
        brokenEdge(-37,12,1,0,10,MOSSY_COBBLESTONE,COBBLESTONE,MOSSY_COBBLESTONE_WALL);
        garden(-32,14,3,2);
        // South arrival: low, irregular ruins and a weathered entry arch.
        trail(-19,43,-16,49,MOSSY_STONE_BRICKS,MOSSY_COBBLESTONE,COARSE_DIRT,COBBLESTONE);
        for(int x:new int[]{-20,-15}){
            footing(x,0,47,COBBLESTONE);box(x,0,47,x,5,47,MOSSY_STONE_BRICKS);
            p(x,6,47,CHISELED_STONE_BRICKS);
        }
        box(-19,5,47,-16,5,47,STONE_BRICKS);
        box(-18,6,47,-17,6,47,MOSSY_STONE_BRICKS);
        garden(-10,48,3,2);garden(7,48,3,2);
        vergeTree(-44,5,7,DARK_OAK_LOG,AZALEA_LEAVES);
        vergeTree(-34,7,9,DARK_OAK_LOG,DARK_OAK_LEAVES);
        garden(-39,8,3,2);garden(-30,10,2,2);
        // Mossy roots break up the straight silhouette of the ruined arcade.
        p(-45,3,16,MOSSY_COBBLESTONE_WALL);p(-45,4,17,MOSS_CARPET);
        p(-42,1,12,FERN);p(-43,1,20,AZALEA);
    }
    void castleLandscape(){
        // A fallen gatehouse and a little roadside smith's court, not another keep.
        trail(-4,54,2,59,COBBLESTONE,GRAVEL,COARSE_DIRT,STONE);
        trail(-21,56,-4,58,COBBLESTONE,MOSSY_COBBLESTONE,GRAVEL,STONE);
        pad(-24,55,-16,63,0,7,COBBLESTONE,STONE);
        box(-24,1,55,-24,4,63,CRACKED_STONE_BRICKS);
        box(-23,1,63,-16,3,63,STONE_BRICKS);
        for(int x:new int[]{-23,-17})box(x,1,60,x,5,60,SPRUCE_LOG);
        for(int i=0;i<4;i++)box(-23+i,5+i,60,-23+i,5+i,63,SPRUCE_PLANKS);
        box(-17,5,60,-17,5,63,SPRUCE_PLANKS);
        p(-23,1,62,FURNACE);p(-22,1,62,ANVIL);p(-18,1,62,CAULDRON);
        p(-23,4,60,LANTERN);
        brokenEdge(-14,62,1,0,10,STONE_BRICKS,CRACKED_STONE_BRICKS,STONE_BRICK_WALL);
        rubble(-10,61,3,2,COBBLESTONE,MOSSY_COBBLESTONE,COBBLESTONE_WALL);
        for(int x:new int[]{-5,5}){footing(x,0,59,STONE);box(x,0,59,x,5,59,STONE_BRICKS);p(x,6,59,STONE_BRICK_WALL);}
        box(-4,5,59,0,5,59,CRACKED_STONE_BRICKS);
        box(2,5,59,4,5,59,STONE_BRICKS);
        vergeTree(-30,58,7,SPRUCE_LOG,OAK_LEAVES);
        garden(-34,60,3,3);
        p(-24,4,61,STONE_BRICK_WALL);p(-24,5,62,CRACKED_STONE_BRICKS);
        // Timber braces and an exposed chimney on the ruined smithy.
        box(-24,1,62,-24,7,62,COBBLESTONE);p(-24,8,62,STONE_BRICK_WALL);
        p(-22,4,61,SPRUCE_STAIRS);p(-22,3,61,STRIPPED_SPRUCE_LOG);
    }
    void iceLandscape(){
        // Frozen expedition monument with clustered crystal outcrops and retaining walls.
        trail(-3,53,3,58,QUARTZ_BLOCK,PACKED_ICE,SNOW_BLOCK,PACKED_ICE);
        trail(-19,54,-3,56,POLISHED_DIORITE,PACKED_ICE,SNOW_BLOCK,PACKED_ICE);
        pad(-24,53,-19,59,0,10,QUARTZ_BLOCK,PACKED_ICE);
        for(int x:new int[]{-24,-19})for(int z:new int[]{53,59}){
            box(x,1,z,x,3,z,QUARTZ_PILLAR);p(x,4,z,SEA_LANTERN);
        }
        box(-23,1,57,-20,1,59,PACKED_ICE);box(-22,2,58,-21,5,58,BLUE_ICE);
        p(-22,6,58,LIGHT_BLUE_STAINED_GLASS);
        for(int[] c:new int[][]{{-15,58,4},{-9,58,6},{10,55,5},{16,57,7},{22,54,4}}){
            footing(c[0],0,c[1],PACKED_ICE);
            box(c[0],0,c[1],c[0],c[2],c[1],BLUE_ICE);
            p(c[0],c[2]+1,c[1],LIGHT_BLUE_STAINED_GLASS);
            rubble(c[0],c[1],2,1,PACKED_ICE,SNOW_BLOCK,BLUE_ICE);
        }
        ridge(-32,55,5,4,6,PACKED_ICE,SNOW_BLOCK);
        stoneSpire(-32,55,9,BLUE_ICE,PACKED_ICE,LIGHT_BLUE_STAINED_GLASS);
        stoneSpire(-37,55,5,PACKED_ICE,BLUE_ICE,SEA_LANTERN);
        p(-23,1,53,QUARTZ_SLAB);p(-20,1,53,QUARTZ_SLAB);
    }
    void fortressLandscape(){
        // An open-air basalt foundry ruin, with a split chimney and raised observation ledge.
        trail(33,2,37,8,BASALT,POLISHED_BLACKSTONE,BLACKSTONE,BLACKSTONE);
        pad(28,8,45,19,0,8,POLISHED_BLACKSTONE,BLACKSTONE);
        for(int x:new int[]{29,43}){
            box(x,1,9,x+1,7,10,POLISHED_BASALT);
            box(x,1,17,x+1,6,18,POLISHED_BASALT);
            box(x,7,10,x+1,7,14,BLACKSTONE);
        }
        box(29,1,17,43,2,18,BLACKSTONE);p(30,3,17,BLAST_FURNACE);p(31,3,17,ANVIL);
        box(40,3,17,42,10,18,POLISHED_BASALT);p(41,11,17,SHROOMLIGHT);
        p(39,1,16,CAULDRON);p(43,1,15,RAW_IRON_BLOCK);
        brokenEdge(28,8,0,1,10,BLACKSTONE,CRACKED_POLISHED_BLACKSTONE_BRICKS,BLACKSTONE_WALL);
        rubble(47,14,4,4,BASALT,BLACKSTONE,BLACKSTONE_WALL);
        ridge(51,9,4,4,7,BASALT,BLACKSTONE);
        for(int x=30;x<=42;x+=4){
            p(x,3,18,IRON_BARS);p(x,4,18,IRON_BARS);
            p(x,5,18,POLISHED_BLACKSTONE_BRICK_SLAB);
        }
        for(int z=12;z<=16;z+=2){p(43,7,z,POLISHED_BLACKSTONE_BRICKS);p(43,8,z,IRON_BARS);}
        // Solid glowing mineral inclusions, never fluid sources.
        for(int[] c:new int[][]{{49,9},{53,9},{51,11}})p(c[0],2,c[1],MAGMA_BLOCK);
    }
    void pyramidLandscape(){
        // Wind-eroded avenue, small column court and an unfinished relief.
        trail(-24,27,-21,43,CUT_SANDSTONE,SMOOTH_SANDSTONE,SANDSTONE,SANDSTONE);
        trail(-30,42,-20,44,CUT_SANDSTONE,SMOOTH_SANDSTONE,SANDSTONE,SANDSTONE);
        pad(-44,39,-32,47,0,8,SMOOTH_SANDSTONE,SANDSTONE);
        trail(-32,42,-30,44,CUT_SANDSTONE,SMOOTH_SANDSTONE,SANDSTONE,SANDSTONE);
        for(int x:new int[]{-43,-38,-33})for(int z:new int[]{40,46}){
            int h=z==40?5:(x==-38?2:4);
            box(x,1,z,x,h,z,CUT_SANDSTONE);p(x,h+1,z,CHISELED_SANDSTONE);
        }
        box(-43,6,40,-33,6,40,SMOOTH_SANDSTONE);
        box(-40,7,40,-36,7,40,CUT_SANDSTONE);
        for(int x=-43;x<=-33;x+=2)p(x,5,40,BLUE_TERRACOTTA);
        p(-42,1,45,DECORATED_POT);p(-34,1,45,DECORATED_POT);
        rubble(-47,44,3,4,SANDSTONE,SMOOTH_SANDSTONE,CUT_SANDSTONE_SLAB);
        ridge(-25,49,5,4,4,SANDSTONE,SMOOTH_SANDSTONE);
        stoneSpire(-45,49,6,CUT_SANDSTONE,CHISELED_SANDSTONE,SMOOTH_SANDSTONE_SLAB);
        stoneSpire(-34,50,9,SMOOTH_SANDSTONE,CHISELED_SANDSTONE,CUT_SANDSTONE_SLAB);
        for(int x=-42;x<=-34;x+=4){p(x,1,39,CHISELED_SANDSTONE);p(x,2,39,CUT_SANDSTONE_SLAB);}
        p(-43,4,41,BLUE_TERRACOTTA);p(-33,4,41,BLUE_TERRACOTTA);
    }
    void bunkerLandscape(){
        // Abandoned civil works shelter and service yard: faded concrete, not bright faction colours.
        trail(-36,39,-32,46,GRAY_CONCRETE,GRAVEL,COARSE_DIRT,STONE);
        pad(-44,46,-25,53,0,8,GRAY_CONCRETE,STONE);
        for(int x:new int[]{-44,-25})for(int z:new int[]{46,53})box(x,1,z,x,4,z,POLISHED_ANDESITE);
        box(-44,5,46,-25,5,50,LIGHT_GRAY_CONCRETE);
        box(-43,6,47,-26,6,49,SMOOTH_STONE_SLAB);
        box(-44,1,53,-25,2,53,GRAY_CONCRETE);
        box(-43,3,53,-26,3,53,IRON_BARS);
        box(-43,1,47,-41,2,49,GRAY_CONCRETE);
        p(-42,3,48,CRAFTING_TABLE);p(-26,1,48,BARREL);p(-27,1,48,FURNACE);
        p(-43,4,46,SEA_LANTERN);p(-26,4,46,SEA_LANTERN);
        // Patchy verges and low bollards; leave the service approach open.
        for(int z=42;z<=44;z+=2){p(-38,1,z,STONE_BRICK_WALL);p(-30,1,z,STONE_BRICK_WALL);}
        rubble(-21,50,3,3,GRAVEL,COARSE_DIRT,ANDESITE_SLAB);
        // Vented service canopy roof with an original utility mast.
        for(int x=-42;x<=-27;x+=5){box(x,6,47,x+1,6,48,POLISHED_ANDESITE);p(x,7,47,IRON_TRAPDOOR);}
        footing(-23,0,46,STONE);box(-23,0,46,-23,6,46,ANDESITE_WALL);
        box(-25,5,46,-22,5,46,IRON_BARS);p(-22,5,46,SEA_LANTERN);
        brokenEdge(-45,47,0,1,7,GRAY_CONCRETE,ANDESITE,IRON_BARS);
    }
    void goblinLandscape(){
        // A collapsed wagon stop out in the forest, with crooked fence remnants and a small shelter.
        trail(-2,30,2,35,COBBLESTONE,COARSE_DIRT,GRAVEL,COBBLESTONE);
        trail(-12,33,-2,35,COBBLESTONE,COARSE_DIRT,GRAVEL,COBBLESTONE);
        pad(-14,36,-4,44,0,7,COARSE_DIRT,COBBLESTONE);
        for(int x:new int[]{-14,-4})box(x,1,44,x,4,44,DARK_OAK_LOG);
        box(-14,4,41,-4,4,44,DARK_OAK_PLANKS);
        box(-13,5,42,-5,5,44,DARK_OAK_SLAB);
        box(-14,1,44,-4,2,44,MOSSY_COBBLESTONE);
        box(-13,1,38,-10,1,40,DARK_OAK_PLANKS);
        for(int x:new int[]{-13,-10}){p(x,1,37,DARK_OAK_STAIRS);p(x,1,41,DARK_OAK_STAIRS);}
        p(-12,2,39,HAY_BLOCK);p(-11,2,39,BARREL);p(-13,3,43,LANTERN);
        brokenEdge(-14,36,1,0,7,COBBLESTONE,MOSSY_COBBLESTONE,COBBLESTONE_WALL);
        garden(-18,38,3,4);garden(-5,47,4,3);
        vergeTree(-20,44,6,DARK_OAK_LOG,DARK_OAK_LEAVES);
        vergeTree(-13,48,7,OAK_LOG,OAK_LEAVES);
        for(int z=38;z<=43;z+=2){p(-14,2,z,DARK_OAK_FENCE);p(-14,3,z,DARK_OAK_FENCE);}
        p(-12,4,42,COBWEB);p(-4,3,43,COBWEB);
    }
    void mineLandscape(){
        // Loading platform and short elevated timber ore trestle, a distinct industrial silhouette.
        trail(-2,29,2,36,GRAVEL,COARSE_DIRT,COBBLESTONE,STONE);
        trail(2,34,6,36,GRAVEL,COARSE_DIRT,COBBLESTONE,STONE);
        pad(6,33,13,42,0,7,GRAVEL,STONE);
        for(int x:new int[]{6,13})for(int z:new int[]{33,41})box(x,1,z,x,4,z,SPRUCE_LOG);
        box(6,4,33,13,4,41,SPRUCE_PLANKS);
        for(int z=33;z<=41;z++)p(10,5,z,RAIL);
        for(int z=34;z<=40;z+=2){p(6,5,z,SPRUCE_FENCE);p(13,5,z,SPRUCE_FENCE);}
        for(int z=34;z<=39;z++)if(z%2==0)box(7,1,z,8,1,z,RAW_COPPER_BLOCK);
        p(12,1,41,BARREL);p(12,2,40,LANTERN);p(6,3,34,LANTERN);
        rise(-5,35,0,5,1,0,STONE,SPRUCE_STAIRS);
        box(0,4,33,5,4,37,SPRUCE_PLANKS);
        box(5,4,35,6,4,36,SPRUCE_PLANKS);
        for(int x:new int[]{0,4})for(int z:new int[]{33,37}){
            footing(x,0,z,STONE);box(x,0,z,x,3,z,SPRUCE_LOG);
        }
        for(int x=0;x<=5;x++){p(x,5,33,SPRUCE_FENCE);p(x,5,37,SPRUCE_FENCE);}
        for(int z=33;z<=41;z+=4){p(9,5,z,SPRUCE_SLAB);p(11,5,z,SPRUCE_SLAB);}
        vergeTree(-12,39,7,SPRUCE_LOG,SPRUCE_LEAVES);
        rubble(-8,41,4,3,STONE,GRAVEL,COBBLESTONE_WALL);
    }
    void shipLandscape(){
        // Weathered foredeck cargo gear and a broken crane, entirely on the floating hull.
        for(int x:new int[]{34,36}){
            p(x,4,-3,DARK_OAK_FENCE);p(x,5,-3,DARK_OAK_FENCE);p(x,6,-3,DARK_OAK_FENCE);
        }
        box(34,7,-3,36,7,-3,DARK_OAK_LOG);
        box(36,7,-3,36,7,1,DARK_OAK_LOG);
        p(36,6,1,CHAIN);p(36,5,1,CHAIN);
        p(34,4,-2,BARREL);p(35,4,-2,BARREL);
        p(38,4,-2,DARK_OAK_FENCE);p(38,5,-2,SOUL_LANTERN);
        p(34,6,-2,DARK_OAK_FENCE);p(35,7,-2,DARK_OAK_FENCE);
        p(36,8,-3,DARK_OAK_FENCE);p(36,8,-2,DARK_OAK_FENCE);
        p(33,4,-4,DARK_OAK_SLAB);p(35,4,-4,DARK_OAK_SLAB);
        p(35,4,-3,DARK_OAK_FENCE);
        for(int x:new int[]{29,31,33}){
            p(x,4,5,DARK_OAK_SLAB);p(x,4,6,DARK_OAK_FENCE);
        }
    }
    // V10 landmark crowns: high silhouettes on core buildings, rather than
    // identical roof boxes. Additions stay outside the encounter circulation.
    void forestCrown(){
        // The elder tree gains persistent, asymmetric foliage and exposed
        // secondary branches. Its footprint stays within the original clearing.
        for(int x=5;x<=19;x++)for(int z=-19;z<=-6;z++)for(int y=12;y<=22;y++)
            if(Math.abs(x-12)+Math.abs(z+13)+Math.abs(y-17)<=12)
                a.persistentLeaf(x,y,z,AZALEA_LEAVES);
        box(12,14,-13,18,15,-12,DARK_OAK_LOG);
        box(17,15,-13,18,19,-12,DARK_OAK_WOOD);
        box(7,14,-16,12,15,-15,DARK_OAK_LOG);
        box(7,15,-16,8,20,-15,DARK_OAK_WOOD);
        for(int[] c:new int[][]{{18,19,-13},{7,21,-16},{12,23,-13}})
            for(int dx=-4;dx<=4;dx++)for(int dz=-4;dz<=4;dz++)for(int dy=-2;dy<=2;dy++)
                if(dx*dx+dz*dz+dy*dy*3<=16 && !(dx==0 && dz==0 && dy<=0))
                    a.persistentLeaf(c[0]+dx,c[1]+dy,c[2]+dz,AZALEA_LEAVES);
        // Worn layered eaves on the sanctuary; no blockage around the boss dais.
        for(int z=-16;z<=-6;z++){
            a.stair(-18,7,z,MOSSY_STONE_BRICK_STAIRS,1,0);
            a.stair(-5,7,z,MOSSY_STONE_BRICK_STAIRS,-1,0);
        }
        for(int x=-17;x<=-6;x++){
            a.stair(x,7,-17,MOSSY_STONE_BRICK_STAIRS,0,1);
            a.stair(x,7,-5,MOSSY_STONE_BRICK_STAIRS,0,-1);
        }
        for(int x=-16;x<=-7;x+=3)p(x,8,-17,MOSSY_STONE_BRICK_WALL);
        p(-12,12,-11,CHISELED_STONE_BRICKS);p(-12,13,-11,SHROOMLIGHT);
    }
    void castleCrown(){
        // A steep pointed roof on the smaller round tower contrasts with the
        // tall older tower's broken battlements.
        for(int i=0;i<5;i++){
            int r=4-i;
            for(int x=-r;x<=r;x++)for(int z=-r;z<=r;z++){
                if(Math.abs(x)+Math.abs(z)>2*r-1 && r>0)continue;
                int xx=11+x,zz=-14+z,y=16+i;
                if(x==-r&&r>0)a.stair(xx,y,zz,DARK_OAK_STAIRS,1,0);
                else if(x==r&&r>0)a.stair(xx,y,zz,DARK_OAK_STAIRS,-1,0);
                else if(z==-r&&r>0)a.stair(xx,y,zz,DARK_OAK_STAIRS,0,1);
                else if(z==r&&r>0)a.stair(xx,y,zz,DARK_OAK_STAIRS,0,-1);
                else p(xx,y,zz,DARK_OAK_PLANKS);
            }
        }
        p(11,21,-14,STONE_BRICK_WALL);p(11,22,-14,LANTERN);
        for(int dx=-5;dx<=5;dx++)for(int dz=-5;dz<=5;dz++){
            if(Math.abs(dx)+Math.abs(dz)>9||Math.max(Math.abs(dx),Math.abs(dz))!=5)continue;
            if(Math.floorMod(dx*7+dz*3,5)==0)continue;
            p(-13+dx,22,-10+dz,STONE_BRICKS);
            if(Math.floorMod(dx+dz,2)==0)p(-13+dx,23,-10+dz,STONE_BRICK_WALL);
        }
        for(int i=0;i<3;i++){
            box(-17+i,21+i,-13,-15+i,21+i,-12,CRACKED_STONE_BRICKS);
            p(-17+i,22+i,-13,STONE_BRICK_WALL);
        }
        // Stone gable finials and a narrow raised roof ridge above the keep.
        box(-1,17,-12,1,17,0,STONE_BRICKS);
        for(int z=-12;z<=0;z+=3)p(0,18,z,STONE_BRICK_WALL);
    }
    void iceCrown(){
        // Distinct wing pinnacles, curved crystalline roof ribs and a slender
        // central crown. This stays entirely above the cathedral's rooms.
        for(int sign:new int[]{-1,1}){
            int x=sign*14;
            for(int i=0;i<9;i++){
                int r=i<3?3:i<6?2:i<8?1:0;
                for(int dx=-r;dx<=r;dx++)for(int dz=-r;dz<=r;dz++)
                    if(dx*dx+dz*dz<=r*r+1)p(x+dx,9+i,-3+dz,i==3?QUARTZ_PILLAR:BLUE_ICE);
            }
            p(x,18,-3,SEA_LANTERN);p(x,19,-3,LIGHT_BLUE_STAINED_GLASS);
            for(int z=-16;z<=14;z+=5){
                for(int i=0;i<5;i++){
                    int xx=sign*(6-i);
                    p(xx,13+i,z,PACKED_ICE);
                    if(i==0||i==4)p(xx,14+i,z,QUARTZ_SLAB);
                }
            }
        }
        box(0,29,-6,0,35,-6,BLUE_ICE);p(0,36,-6,SEA_LANTERN);
        for(int sign:new int[]{-1,1}){
            p(sign,30,-6,QUARTZ_BLOCK);p(sign,31,-6,BLUE_ICE);
            p(0,30,-6+sign,QUARTZ_BLOCK);p(0,31,-6+sign,BLUE_ICE);
        }
    }
    void fortressCrown(){
        // The tower reads as a sculpted volcanic chimney with flared corbels
        // and a dark crown. No exposed fluid is introduced.
        for(int dx=-4;dx<=4;dx++)for(int dz=-4;dz<=4;dz++){
            if(Math.abs(dx)+Math.abs(dz)>7)continue;
            boolean edge=Math.max(Math.abs(dx),Math.abs(dz))==4||Math.abs(dx)+Math.abs(dz)==7;
            if(edge){
                p(13+dx,27,-11+dz,POLISHED_BLACKSTONE_BRICKS);
                p(13+dx,28,-11+dz,POLISHED_BASALT);
                if((dx+dz)%2==0)p(13+dx,29,-11+dz,POLISHED_BLACKSTONE_WALL);
            }
        }
        for(int i=0;i<3;i++){
            int r=2-i;
            for(int dx=-r;dx<=r;dx++)for(int dz=-r;dz<=r;dz++)
                p(13+dx,28+i,-11+dz,POLISHED_BASALT);
        }
        p(13,31,-11,SHROOMLIGHT);
        for(int z=-12;z<=-3;z+=3){
            box(-1,17,z,1,17,z,POLISHED_BLACKSTONE_BRICKS);
            p(0,18,z,IRON_BARS);p(0,19,z,SHROOMLIGHT);
        }
        for(int x:new int[]{-17,17})for(int z:new int[]{5,14}){
            box(x,x<0?6:8,z,x,12,z,POLISHED_BASALT);p(x,13,z,SHROOMLIGHT);
        }
    }
    void pyramidCrown(){
        // Original terraced pyramid with distinct carved edge courses and an
        // inset capstone. Use solid stone on the existing roof; no hollowing.
        for(int ring:new int[]{4,7,10,12}){
            int y=14-ring;
            for(int i=-ring+1;i<=ring-1;i+=2){
                if(ring!=12||Math.abs(i)>2)p(i,y,ring,CHISELED_SANDSTONE);
                p(i,y,-ring,CHISELED_SANDSTONE);
                p(ring,y,i,CHISELED_SANDSTONE);
                p(-ring,y,i,CHISELED_SANDSTONE);
            }
        }
        for(int s:new int[]{-1,1}){
            for(int z=8;z<=11;z++)p(s*3,14-Math.max(3,z)+1,z,CUT_SANDSTONE_SLAB);
            for(int y=10;y<=12;y++)p(s*5,y,18,CUT_SANDSTONE);
            p(s*5,13,18,CHISELED_SANDSTONE);
        }
        box(-1,15,-1,1,15,1,CUT_SANDSTONE);
        p(0,16,0,GOLD_BLOCK);
    }
    void bunkerCrown(){
        // Low modern roofline: ventilation housings, utility conduits and
        // service-room glazing rather than medieval battlements.
        for(int x:new int[]{-10,-3,7}){
            box(x,7,-5,x+2,8,-2,POLISHED_ANDESITE);
            box(x,9,-5,x+2,9,-2,SMOOTH_STONE_SLAB);
            for(int z=-4;z<=-3;z++){p(x,8,z,IRON_BARS);p(x+2,8,z,IRON_BARS);}
            p(x+1,8,-5,IRON_TRAPDOOR);
        }
        box(-12,7,-1,11,7,-1,SMOOTH_STONE_SLAB);
        for(int x=-12;x<=11;x+=4)p(x,8,-1,IRON_BARS);
        for(int x=9;x<=17;x++)p(x,6,5,SMOOTH_STONE_SLAB);
        for(int x:new int[]{9,16}){
            box(x,6,6,x+1,7,7,POLISHED_ANDESITE);p(x,8,6,IRON_TRAPDOOR);
        }
    }
    void goblinCrown(){
        // A visible cliff-like shaft head, offset craggy cheeks and an overhead
        // lintel. The original shaft and front approach retain free headroom.
        ridge(-7,5,3,4,8,COBBLED_DEEPSLATE,MOSSY_COBBLESTONE);
        ridge(7,5,3,4,6,COBBLED_DEEPSLATE,MOSS_BLOCK);
        for(int x:new int[]{-4,4}){
            footing(x,0,9,COBBLED_DEEPSLATE);
            box(x,0,9,x,6,9,COBBLED_DEEPSLATE);p(x,7,9,CHISELED_DEEPSLATE);
        }
        box(-4,6,9,4,6,9,DARK_OAK_LOG);
        box(-3,7,9,3,7,9,COBBLED_DEEPSLATE);
        box(-2,8,9,1,8,9,DEEPSLATE_BRICKS);
        p(-3,5,9,LANTERN);p(3,5,9,LANTERN);
        p(-4,7,10,MOSS_BLOCK);p(4,7,10,MOSS_BLOCK);
    }
    void mineCrown(){
        // Tall timber headframe and suspended decorative winch above the
        // shaft. The original scaffold is unchanged below the upper portal.
        for(int x:new int[]{-3,3})for(int z:new int[]{6,12}){
            footing(x,0,z,STONE);box(x,0,z,x,9,z,STRIPPED_SPRUCE_LOG);
            p(x,3,z,DARK_OAK_PLANKS);p(x,7,z,DARK_OAK_PLANKS);
        }
        for(int z:new int[]{6,12})box(-3,9,z,3,9,z,DARK_OAK_LOG);
        for(int i=0;i<=3;i++)for(int sign:new int[]{-1,1})
            for(int z=5;z<=13;z++)
                a.stair(sign*(3-i),10+i,z,SPRUCE_STAIRS,-sign,0);
        box(0,11,7,0,11,11,DARK_OAK_LOG);
        for(int z=8;z<=10;z++)p(0,10,z,IRON_BARS);
        box(0,7,9,0,9,9,CHAIN);
        p(-3,8,12,LANTERN);p(3,8,12,LANTERN);
    }
    void shipCrown(){
        // Layered ragged sails and overhead spars on the already-existing
        // fore and aft masts. No change to hull waterline or boarding.
        for(int mx:new int[]{-27,26}){
            box(mx,22,-9,mx,22,9,STRIPPED_DARK_OAK_LOG);
            box(mx,17,-7,mx,17,7,DARK_OAK_LOG);
            for(int z=-7;z<=7;z++)for(int y=18;y<=21;y++)
                if(Math.floorMod(z*5+y*7+mx,9)>2)
                    p(mx+2,y,z,(z+y)%4==0?LIGHT_GRAY_WOOL:GRAY_WOOL);
            for(int sign:new int[]{-1,1}){
                for(int i=0;i<=5;i++)p(mx,22-i,sign*(9-i),DARK_OAK_FENCE);
                p(mx,16,sign*3,SOUL_LANTERN);
            }
        }
        box(41,4,0,44,4,0,STRIPPED_DARK_OAK_LOG);
        p(44,5,0,DARK_OAK_FENCE);
        p(42,5,0,DARK_OAK_FENCE);
    }
}
