package com.rmodded.towns;

import com.rmodded.RModded;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import static net.minecraft.world.level.block.Blocks.*;

final class District extends StructurePiece {
    enum Style {
        ORCHARD(OAK_LOG,BIRCH_PLANKS,BRICKS,COARSE_DIRT,COMPOSTER,VillagerProfession.FARMER),
        TIMBER(SPRUCE_LOG,SPRUCE_PLANKS,DARK_OAK_PLANKS,GRAVEL,FLETCHING_TABLE,VillagerProfession.FLETCHER),
        FORGE(POLISHED_BASALT,STONE_BRICKS,DEEPSLATE_TILES,POLISHED_ANDESITE,BLAST_FURNACE,VillagerProfession.ARMORER),
        ARCHIVE(QUARTZ_PILLAR,CALCITE,OXIDIZED_CUT_COPPER,SMOOTH_STONE,LECTERN,VillagerProfession.LIBRARIAN);
        final Block post,wall,roof,road,station;
        final VillagerProfession job;
        Style(Block post,Block wall,Block roof,Block road,Block station,VillagerProfession job) {
            this.post=post; this.wall=wall; this.roof=roof; this.road=road; this.station=station; this.job=job;
        }
    }
    static Style choose(int roll) {
        return roll<45?Style.ORCHARD:roll<80?Style.TIMBER:roll<95?Style.FORGE:Style.ARCHIVE;
    }
    final Style style;
    final int variant;
    final int layoutVersion;
    final int[] approaches;
    District(BlockPos p,Style style,int variant) { this(p,style,variant,new int[4]); }
    District(BlockPos p,Style style,int variant,int[] approaches) {
        this(p,style,variant,approaches,30);
    }
    District(BlockPos p,Style style,int variant,int[] approaches,int radius) {
        this(p,style,variant,approaches,radius,5);
    }
    District(BlockPos p,Style style,int variant,int[] approaches,int radius,int version) {
        super(TownsModule.PIECE.get(),0,new BoundingBox(p.getX()-radius,p.getY()-6,p.getZ()-radius,
            p.getX()+radius,p.getY()+64,p.getZ()+radius));
        this.style=style;
        this.variant=variant;
        this.layoutVersion=version;
        this.approaches=approaches.clone();
    }
    District(CompoundTag tag) {
        super(TownsModule.PIECE.get(),tag);
        style=Style.valueOf(tag.getString("Style"));
        variant=tag.getInt("Variant");
        layoutVersion=tag.getInt("LayoutVersion");
        approaches=tag.getIntArray("Approaches");
    }
    @Override protected void addAdditionalSaveData(StructurePieceSerializationContext ctx,CompoundTag tag) {
        tag.putString("Style",style.name());
        tag.putInt("Variant",variant);
        tag.putInt("LayoutVersion",layoutVersion);
        tag.putIntArray("Approaches",approaches);
    }
    @Override public void postProcess(WorldGenLevel world,StructureManager manager,ChunkGenerator generator,
            RandomSource random,BoundingBox clip,ChunkPos chunk,BlockPos origin) {
        new Build(world,clip,random).place();
    }

    // All chunks replay the same plan. Only the owning chunk writes each block or resident.
    private final class Build {
        final WorldGenLevel world;
        final BoundingBox clip;
        final RandomSource random;
        Build(WorldGenLevel world,BoundingBox clip,RandomSource random) {
            this.world=world; this.clip=clip; this.random=random;
        }
        BlockPos pos(int x,int y,int z) {
            if((variant&4)!=0) x=-x;
            for(int i=0;i<(variant&3);i++) { int t=x; x=-z; z=t; }
            return new BlockPos(boundingBox.getCenter().getX()+x,boundingBox.minY()+6+y,boundingBox.getCenter().getZ()+z);
        }
        void put(int x,int y,int z,Block b) {
            var p=pos(x,y,z);
            if(clip.isInside(p)) world.setBlock(p,b.defaultBlockState(),2);
        }
        void putState(int x,int y,int z,net.minecraft.world.level.block.state.BlockState state) {
            var p=pos(x,y,z);
            if(clip.isInside(p)) world.setBlock(p,state,2);
        }
        void column(int x,int z,int low,int high,Block b) {
            for(int y=low;y<=high;y++) put(x,y,z,b);
        }
        void house(int x,int z,int w,int height,boolean cache) {
            house(x,z,w,height,cache,0);
        }
        void house(int x,int z,int w,int height,boolean cache,int laneZ) {
            int front=z<laneZ?1:-1;
            for(int a=-w-1;a<=w+1;a++) for(int b=-4;b<=4;b++) {
                int u=x+a,v=z+b;
                if(Math.abs(a)<=w && Math.abs(b)<=3) {
                    put(u,0,v,style.wall);
                    if(Math.abs(a)==w || Math.abs(b)==3) {
                        boolean corner=Math.abs(a)==w && Math.abs(b)==3;
                        column(u,v,1,height,corner?style.post:style.wall);
                        if(!corner && (a+b)%2==0) put(u,2,v,GLASS);
                        if(a==0 && b==front*3) column(u,v,1,2,AIR);
                        if(Math.abs(b)==3 && style!=Style.FORGE)
                            column(u,v,height+1,height+w-Math.abs(a),style.wall);
                    }
                }
                int rise=style==Style.FORGE?0:w+1-Math.abs(a);
                put(u,height+1+rise,v,style.roof);
                if(style==Style.FORGE && Math.abs(a)==w+1 && b%2==0) put(u,height+2,v,STONE_BRICKS);
            }
            // Connect every front door to the central lane.
            for(int step=4;step<Math.abs(z-laneZ)-1;step++)
                for(int a=-1;a<=1;a++) put(x+a,0,z+front*step,style.road);
            put(x-2,1,z+4*front,style.post);
            put(x-2,2,z+4*front,LANTERN);
            put(x+2,1,z+4*front,(variant&8)==0?FLOWER_POT:CAULDRON);
            VillagerProfession residentJob=style.job;
            Block workstation=style.station;
            if(layoutVersion>=5) {
                int household=Math.floorMod(x*31+z*17+variant,7);
                switch(household) {
                    case 0 -> {residentJob=VillagerProfession.NONE; workstation=BARREL;}
                    case 1 -> {residentJob=VillagerProfession.NITWIT; workstation=CRAFTING_TABLE;}
                    case 2 -> {residentJob=VillagerProfession.CLERIC; workstation=BREWING_STAND;}
                    case 3 -> {residentJob=VillagerProfession.FARMER; workstation=COMPOSTER;}
                    case 4 -> {residentJob=VillagerProfession.TOOLSMITH; workstation=SMITHING_TABLE;}
                    default -> {}
                }
                // Furnished homes, with different interior colors and a small rear window.
                put(x,1,z-front,household%2==0?BROWN_CARPET:LIGHT_GRAY_CARPET);
                put(x-w+1,1,z-front*2,BARREL);
                put(x,2,z-front*3,GLASS_PANE);
                Block bed=household%2==0?BROWN_BED:GRAY_BED;
                Direction facing=front>0?Direction.NORTH:Direction.SOUTH;
                for(int turn=0;turn<(variant&3);turn++) facing=facing.getClockWise();
                var foot=bed.defaultBlockState().setValue(BedBlock.FACING,facing);
                putState(x+w-1,1,z-front,foot.setValue(BedBlock.PART,net.minecraft.world.level.block.state.properties.BedPart.FOOT));
                putState(x+w-1,1,z-front*2,foot.setValue(BedBlock.PART,net.minecraft.world.level.block.state.properties.BedPart.HEAD));
            }
            put(x-w+1,1,z,workstation);
            put(x,1,z-2*front,LANTERN);
            if(style==Style.ARCHIVE) column(x-1,z-2*front,1,3,BOOKSHELF);
            if(cache) {
                var p=pos(x+w-1,1,z);
                createChest(world,clip,random,p,ResourceKey.create(Registries.LOOT_TABLE,
                    RModded.id("chests/"+style.name().toLowerCase(java.util.Locale.ROOT))),null);
            }
            var spawn=pos(x,1,z);
            if(clip.isInside(spawn)) {
                var villager=EntityType.VILLAGER.create(world.getLevel());
                villager.setVillagerData(villager.getVillagerData().setProfession(residentJob));
                villager.setPos(spawn.getBottomCenter());
                world.addFreshEntity(villager);
            }
        }
        void booth(int side,Block stripe) {
            int x=side*15;
            for(int a=-1;a<=1;a++) for(int b=-2;b<=2;b++) {
                put(x+a,3,b,b%2==0?stripe:WHITE_WOOL);
                if(Math.abs(b)==2 && a!=0) column(x+a,b,1,2,style.post);
            }
            for(int b=-1;b<=1;b++) {
                put(x-side,1,b,style.wall);
                put(x+side,1,b,style.post);
            }
            put(x-side,2,-1,LANTERN);
            put(x+side,2,0,side<0?COMPOSTER:style.station);
            for(int b:new int[]{-1,1}) put(x,1,b,OAK_FENCE);
            var spawn=pos(x,1,0);
            if(!clip.isInside(spawn)) return;
            var vendor=EntityType.VILLAGER.create(world.getLevel());
            Market.assign(vendor,style,side<0);
            var facing=pos(x-side,1,0).subtract(spawn);
            float yaw=(float)Math.toDegrees(Math.atan2(-facing.getX(),facing.getZ()));
            vendor.moveTo(spawn.getX()+0.5,spawn.getY(),spawn.getZ()+0.5,yaw,0);
            vendor.setYHeadRot(yaw);
            vendor.setYBodyRot(yaw);
            world.addFreshEntity(vendor);
        }

        // The new quarter uses narrow shops, a planted square and covered walks.
        // These have different massing from the residential house template.
        void shop(int x,int z,int w,boolean taller) {
            shop(x,z,w,taller,z<0?-19:19);
        }
        void shop(int x,int z,int w,boolean taller,int laneZ) {
            int front=z<laneZ?1:-1;
            int h=taller?6:4;
            for(int a=-w;a<=w;a++) for(int b=-3;b<=3;b++) {
                put(x+a,0,z+b,style.wall);
                boolean outer=Math.abs(a)==w || Math.abs(b)==3;
                if(outer) {
                    column(x+a,z+b,1,h,Math.abs(a)==w && Math.abs(b)==3?style.post:style.wall);
                    if(Math.abs(a)<w && b==front*3) {
                        put(x+a,2,z+b,GLASS_PANE);
                        if(taller) put(x+a,5,z+b,GLASS_PANE);
                    }
                }
                if(a==0 && b==front*3) column(x+a,z+b,1,2,AIR);
                put(x+a,h+1,z+b,style.roof);
                if(taller && Math.abs(a)==w) put(x+a,h+2,z+b,style.roof);
            }
            for(int a=-w-1;a<=w+1;a++) {
                put(x+a,3,z+front*4,a%3==0?style.roof:WHITE_WOOL);
                if(Math.abs(a)==w+1) column(x+a,z+front*4,1,2,OAK_FENCE);
                put(x+a,0,z+front*4,POLISHED_ANDESITE);
            }
            put(x-w+1,1,z,style.station);
            put(x+w-1,1,z,BARREL);
            put(x,1,z-front*2,LANTERN);
            put(x,2,z+front*4,LANTERN);
            if(taller) {
                for(int a=-w;a<=w;a++) put(x+a,h+2,z-front*2,style.post);
                put(x,h+3,z-front*2,style.roof);
            }
            if(layoutVersion>=5) {
                var spawn=pos(x,1,z);
                if(clip.isInside(spawn)) {
                    var villager=EntityType.VILLAGER.create(world.getLevel());
                    if(villager!=null) {
                        villager.setVillagerData(villager.getVillagerData().setProfession(style.job));
                        villager.setPos(spawn.getBottomCenter());
                        world.addFreshEntity(villager);
                    }
                }
            }
            for(int step=5;step<(layoutVersion>=5?Math.abs(z-laneZ)-1:Math.abs(z)-19);step++)
                for(int a=-1;a<=1;a++) put(x+a,0,z+front*step,style.road);
        }

        void square(int x,int z) {
            for(int a=-3;a<=3;a++) for(int b=-3;b<=3;b++) {
                int edge=Math.max(Math.abs(a),Math.abs(b));
                put(x+a,0,z+b,edge==3?POLISHED_ANDESITE:style.road);
                if(edge==3 && (Math.abs(a)+Math.abs(b))%3==0)
                    put(x+a,1,z+b,(a+b)%2==0?FLOWER_POT:OAK_LEAVES);
            }
            switch(style) {
                case ORCHARD -> {
                    column(x,z,1,3,OAK_LOG);
                    for(int a=-2;a<=2;a++) for(int b=-2;b<=2;b++)
                        if(Math.abs(a)+Math.abs(b)<4) put(x+a,4,z+b,OAK_LEAVES);
                    put(x,5,z,OAK_LEAVES);
                }
                case TIMBER -> {
                    for(int a=-1;a<=1;a++) for(int b=-1;b<=1;b++)
                        put(x+a,1,z+b,a==0 && b==0?CAMPFIRE:SPRUCE_SLAB);
                    for(int a:new int[]{-2,2}) column(x+a,z,1,3,SPRUCE_FENCE);
                    put(x-2,4,z,LANTERN);
                }
                case FORGE -> {
                    for(int a=-1;a<=1;a++) for(int b=-1;b<=1;b++)
                        put(x+a,1,z+b,POLISHED_BLACKSTONE_BRICKS);
                    column(x,z,2,4,CHISELED_STONE_BRICKS);
                    put(x,5,z,LANTERN);
                    put(x+2,1,z,ANVIL);
                }
                case ARCHIVE -> {
                    for(int a=-1;a<=1;a++) for(int b=-1;b<=1;b++)
                        put(x+a,1,z+b,CALCITE);
                    column(x,z,2,4,QUARTZ_PILLAR);
                    put(x,5,z,SEA_LANTERN);
                    put(x-2,1,z,LECTERN);
                }
            }
            for(int side:new int[]{-1,1}) {
                put(x+side*2,1,z,OAK_STAIRS);
                put(x,1,z+side*2,style==Style.ORCHARD?COMPOSTER:BARREL);
            }
        }

        void place() {
            int radius=boundingBox.getXSpan()/2;
            for(int x=-radius;x<=radius;x++) for(int z=-radius;z<=radius;z++) {
                if(!clip.isInside(pos(x,0,z))) continue;
                for(int y=-1;y>=-6;y--) {
                    var p=pos(x,y,z);
                    if(world.getBlockState(p).isSolidRender(world,p)) break;
                    put(x,y,z,COBBLESTONE);
                }
                boolean road=Math.abs(z)<=2 || Math.abs(x)<=1 || Math.abs(x)<=5 && Math.abs(z)<=5;
                put(x,0,z,road?style.road:GRASS_BLOCK);
                var surface=pos(x,0,z);
                int canopy=layoutVersion>=4?Math.max(27,world.getHeight(
                    net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING,surface.getX(),surface.getZ())-surface.getY()):27;
                column(x,z,1,14,AIR);
                if(layoutVersion>=3) for(int y=15;y<=canopy;y++) {
                    var p=pos(x,y,z);
                    if(!clip.isInside(p)) continue;
                    var state=world.getBlockState(p);
                    if(state.is(BlockTags.LOGS) || state.is(BlockTags.LEAVES)) put(x,y,z,AIR);
                }
            }
            if(net.minecraft.core.registries.BuiltInRegistries.ITEM.containsKey(TownsModule.MONEY)) {
                booth(-1,LIME_WOOL);
                booth(1,BLUE_WOOL);
            }
            if(layoutVersion>=5) {
                organicQuarter(radius);
                approaches(radius);
                return;
            }
            boolean busy=(variant&8)!=0;
            boolean tall=(variant&16)!=0;
            switch(style) {
                case ORCHARD -> {
                    house(-9,-9,3,3,true);
                    house(busy?10:7,-10,4,tall?4:3,false);
                    house(-8,9,3,3,false);
                    for(int x=4;x<=12;x++) for(int z=6;z<=14;z++) {
                        put(x,0,z,x==8 && z==10?WATER:FARMLAND);
                        if(x!=8 || z!=10) put(x,1,z,tall?CARROTS:WHEAT);
                    }
                    for(int a:new int[]{-2,2}) for(int b:new int[]{-1,1}) column(a,b,1,3,OAK_FENCE);
                    for(int a=-3;a<=3;a++) for(int b=-2;b<=2;b++) put(a,4,b,a%2==0?(busy?YELLOW_WOOL:RED_WOOL):WHITE_WOOL);
                    put(0,1,1,COMPOSTER);
                    put(1,1,1,HAY_BLOCK);
                }
                case TIMBER -> {
                    house(-10,8,3,4,true);
                    house(busy?6:3,-9,5,tall?5:4,false);
                    house(10,11,3,3,false);
                    if(busy) house(0,11,3,3,false);
                    for(int x=-13;x<=-8;x++) for(int z=-12;z<=-6;z+=2) column(x,z,1,1+(x&1),SPRUCE_LOG);
                    for(int x:new int[]{-2,2}) for(int z:new int[]{-2,2}) put(x,1,z,SPRUCE_LOG);
                    put(0,1,0,CAMPFIRE);
                }
                case FORGE -> {
                    for(int x:new int[]{-10,10}) for(int z:new int[]{-10,10}) house(x,z,4,tall && x>0?6:5,x<0);
                    for(int x:new int[]{-2,2}) {
                        column(x,0,1,9,POLISHED_BLACKSTONE_BRICKS);
                        put(x,10,0,CAMPFIRE);
                        put(x,1,1,BLAST_FURNACE);
                    }
                    put(0,1,0,ANVIL);
                    if(busy) for(int x:new int[]{-5,5}) put(x,1,-3,SMITHING_TABLE);
                    for(int x=-15;x<=15;x++) for(int z:new int[]{-16,16})
                        if(Math.abs(x)>2) column(x,z,1,3+(x&1),STONE_BRICKS);
                }
                case ARCHIVE -> {
                    house(0,-10,6,tall?6:5,true);
                    house(-11,9,4,4,true);
                    house(10,9,4,4,false);
                    for(int a:new int[]{-3,3}) for(int b:new int[]{-3,3}) column(a,b,1,6,QUARTZ_PILLAR);
                    for(int x=-4;x<=4;x++) for(int z=-4;z<=4;z++) {
                        int r=Math.max(Math.abs(x),Math.abs(z));
                        put(x,7+(4-r),z,r==0?SEA_LANTERN:OXIDIZED_CUT_COPPER);
                    }
                    put(0,1,0,ENCHANTING_TABLE);
                    for(int x:new int[]{-13,13}) {
                        column(x,-9,1,tall?9:7,CHISELED_STONE_BRICKS);
                        put(x,tall?10:8,-9,SEA_LANTERN);
                        if(busy) for(int a=-2;a<=2;a++) put(x+a,1,-12,BOOKSHELF);
                    }
                }
            }
            // Preserve the footprint of partially generated legacy districts.
            if(radius<22) return;
            for(int side:new int[]{-1,1}) {
                int x=19*side;
                for(int z=-19;z<=19;z++)
                    for(int a=-1;a<=1;a++) put(x+a,0,z,style.road);
                house(x,-8,2,4,false);
                house(x,8,2,3,false);
                for(int z:new int[]{-19,19}) {
                    for(int u=-20;u<=20;u++) put(u,0,z,style.road);
                    column(side*4,z,1,4,style.post);
                    put(side*4,5,z,SEA_LANTERN);
                    for(int u=6;u<=14;u++) {
                        put(side*u,1,z+Integer.signum(z),OAK_FENCE);
                        put(side*u,1,z-Integer.signum(z),u%2==0?POPPY:DANDELION);
                    }
                }
                // Covered freight stalls face the ring road.
                for(int u=8;u<=12;u++) for(int v=13;v<=17;v++) {
                    int a=side*(u+8);
                    put(a,0,v,style.road);
                    if((u==8 || u==12) && (v==13 || v==17))
                        column(a,v,1,3,style.post);
                    put(a,4,v,u%2==0?style.roof:WHITE_WOOL);
                }
                put(x,1,14,BARREL);
                put(x-side,1,14,side<0?STONECUTTER:CARTOGRAPHY_TABLE);
                put(x,2,14,LANTERN);
            }
            if(radius<30) return;
            // Outer streets connect four residential blocks to the market ring.
            for(int x=-28;x<=28;x++) for(int z=-28;z<=28;z++) {
                if(Math.abs(x)>=27 && Math.abs(x)<=29 && Math.abs(z)>=27 && Math.abs(z)<=29) continue;
                boolean eastWest=Math.abs(z)>=27 && Math.abs(z)<=29;
                boolean northSouth=Math.abs(x)>=27 && Math.abs(x)<=29;
                if(eastWest || northSouth) {
                    boolean edge=Math.abs(z)==29 || Math.abs(x)==29;
                    put(x,0,z,edge?POLISHED_ANDESITE:style.road);
                }
            }
            for(int side:new int[]{-1,1}) {
                // The short connector makes each street accessible from the original loop.
                for(int lane=-2;lane<=2;lane++) for(int step=21;step<=28;step++) {
                    put(lane,0,side*step,style.road);
                    put(side*step,0,lane,style.road);
                }
                house(0,side*22,3,4,false);
                house(side*22,0,3,4,false);
                for(int corner:new int[]{-20,20}) {
                    column(corner,side*28,1,4,style.post);
                    put(corner,5,side*26,LANTERN);
                    column(side*28,corner,1,4,style.post);
                    put(side*28,5,corner,LANTERN);
                }
            }
            approaches(radius);
            // Existing districts have no LayoutVersion tag and retain their plan.
            if(layoutVersion<2) return;
            int plan=(variant>>>5)&3;
            for(int side:new int[]{-1,1}) {
                shop((plan&1)==0?-11:11,side*23,2,side>0);
                shop((plan&1)==0?11:-11,side*23,2,side<0);
                for(int x=-17;x<=17;x++) {
                    if(Math.abs(x)>14) continue;
                    put(x,0,side*21,x%5==0?POLISHED_ANDESITE:style.road);
                }
                square(side*21,side*21);
                for(int x:new int[]{-15,15}) {
                    column(x,side*26,1,3,OAK_FENCE);
                    put(x,4,side*26,LANTERN);
                    for(int z=side*23;z!=side*26;z+=side)
                        put(x,1,z,style==Style.FORGE?STONE_BRICK_WALL:OAK_LEAVES);
                }
            }
            if(layoutVersion>=4 && radius>=48) largeQuarter();
        }

        void approaches(int radius) {
            if(layoutVersion>=3 && approaches.length==4) for(int direction=0;direction<4;direction++) {
                int delta=approaches[direction];
                int sx=direction==1?1:direction==3?-1:0;
                int sz=direction==2?1:direction==0?-1:0;
                var origin=pos(0,0,0);
                var outside=pos(sx,0,sz);
                var facing=Direction.getNearest(outside.getX()-origin.getX(),0,outside.getZ()-origin.getZ());
                if(delta<0) facing=facing.getOpposite();
                for(int step=radius-4;step<=radius;step++) {
                    int rise=Math.round(delta*(step-radius+5)/5.0f);
                    int previous=Math.round(delta*(step-radius+4)/5.0f);
                    for(int lane=-2;lane<=2;lane++) {
                        int x=sx*step+sz*lane, z=sz*step+sx*lane;
                        for(int y=-1;y<rise;y++) put(x,y,z,COBBLESTONE);
                        putState(x,rise,z,rise!=previous?
                            (style==Style.FORGE?STONE_BRICK_STAIRS:style==Style.ARCHIVE?QUARTZ_STAIRS:OAK_STAIRS)
                                .defaultBlockState().setValue(StairBlock.FACING,facing):style.road.defaultBlockState());
                        for(int y=rise+1;y<=Math.max(14,rise+2);y++) put(x,y,z,AIR);
                    }
                }
            }
        }

        void organicQuarter(int radius) {
            var c=boundingBox.getCenter();
            var plan=TownPlan.create(c.getX(),c.getZ(),variant,radius);
            // A paved main street, central marketplace and asymmetric residential lanes.
            for(int x=-radius+2;x<=radius-2;x++) for(int a=-2;a<=2;a++) {
                put(x,0,a,a==-2 || a==2?SMOOTH_STONE:style.road);
                put(a,0,x,a==-2 || a==2?SMOOTH_STONE:style.road);
            }
            for(var lane:plan.lanes()) {
                int side=Integer.signum(lane.end());
                for(int x=0;x!=lane.end()+side;x+=side) {
                    for(int a=-2;a<=2;a++) put(x,0,lane.z()+a,Math.abs(a)==2?SMOOTH_STONE:style.road);
                    if(Math.abs(x)%10==5) {
                        column(x,lane.z()+2,1,3,style.post);
                        put(x,4,lane.z()+2,LANTERN);
                    }
                }
            }
            for(var lot:plan.lots()) {
                if(lot.shop()) shop(lot.x(),lot.z(),lot.width(),lot.height()>=5,lot.lane());
                else house(lot.x(),lot.z(),lot.width(),lot.height(),lot.cache(),lot.lane());
                int front=Integer.signum(lot.lane()-lot.z());
                // Small garden border or planters around each entrance.
                for(int a:new int[]{-2,2}) {
                    put(lot.x()+a,0,lot.z()+front*5,COARSE_DIRT);
                    put(lot.x()+a,1,lot.z()+front*5,lot.shop()?FLOWER_POT:DANDELION);
                }
            }
            square(-6,-5);
            square(6,5);
            // Central market stays open between the two vendor booths.
            for(int x=-9;x<=9;x++) for(int z=-2;z<=2;z++)
                put(x,0,z,Math.abs(z)==2?SMOOTH_STONE:style.road);
        }

        void largeQuarter() {
            // Broad, connected avenues and sidewalks, with small landscaped blocks between them.
            for(int x=-45;x<=45;x++) for(int z=-45;z<=45;z++) {
                int a=Math.abs(x),b=Math.abs(z);
                if(a<=30 && b<=30) continue;
                boolean avenue=a<=3 || b<=3;
                boolean cross=Math.abs(a-24)<=2 || Math.abs(b-30)<=2;
                boolean ring=Math.abs(a-44)<=2 || Math.abs(b-44)<=2;
                if(avenue || cross || ring) {
                    boolean curb=a==3 || b==3 || a==22 || a==26 || b==28 || b==32 || a==42 || a==46 || b==42 || b==46;
                    put(x,0,z,curb?SMOOTH_STONE:avenue?BRICKS:style.road);
                }
            }
            for(int side:new int[]{-1,1}) {
                for(int x:new int[]{-35,-13,13,35}) {
                    house(x,side*37,4,4+Math.floorMod(x+variant+side,3),false,side*30);
                    // Front gardens with low edging and individual door lamps.
                    for(int a=-3;a<=3;a++) if(Math.abs(a)>1) {
                        put(x+a,0,side*33,COARSE_DIRT);
                        put(x+a,1,side*33,(a+variant)%2==0?POPPY:DANDELION);
                    }
                    column(x+5,side*33,1,3,OAK_FENCE);
                    put(x+5,4,side*33,LANTERN);
                }
                for(int z:new int[]{-15,15}) {
                    // Outer homes and shops front onto their own local lanes, not the central plaza.
                    house(side*35,z,4,5,false,0);
                    for(int x=side*31;Math.abs(x)<=39;x+=side) put(x,0,z/3,BRICKS);
                }
                for(int z:new int[]{-23,23}) {
                    int x=side*36;
                    for(int a=-4;a<=4;a++) for(int b=-3;b<=3;b++) {
                        put(x+a,0,z+b,a==0?WATER:FARMLAND);
                        if(a!=0) put(x+a,1,z+b,(variant&8)==0?WHEAT:CARROTS);
                    }
                    for(int a=-4;a<=4;a++) {
                        put(x+a,1,z-4,OAK_FENCE);
                        put(x+a,1,z+4,OAK_FENCE);
                    }
                }
                for(int z:new int[]{-44,44}) for(int x:new int[]{-20,20}) {
                    column(x,z,1,4,style.post);
                    put(x,5,z,LANTERN);
                }
            }
        }
    }
}

