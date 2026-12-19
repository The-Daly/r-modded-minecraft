package com.rmodded.volcano;

import com.rmodded.RModded;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

final class Cone extends StructurePiece {
    private static final TagKey<Block> COMMON = TagKey.create(Registries.BLOCK,RModded.id("volcano_common_ores"));
    private static final TagKey<Block> RARE = TagKey.create(Registries.BLOCK,RModded.id("volcano_rare_ores"));
    private final boolean ascent;
    private final int summitVersion;
    private final int west, east;
    Cone(BlockPos p, int height, int west, int east) {
        super(VolcanoModule.PIECE.get(),0,new BoundingBox(p.getX()-53,p.getY()-12,p.getZ()-50,
                p.getX()+53,p.getY()+height+12,p.getZ()+50));
        ascent=true;
        summitVersion=1;
        this.west=west;
        this.east=east;
    }
    Cone(CompoundTag tag) {
        super(VolcanoModule.PIECE.get(),tag);
        ascent=tag.getBoolean("Ascent");
        summitVersion=tag.getInt("SummitVersion");
        west=tag.getInt("West");
        east=tag.getInt("East");
    }
    @Override protected void addAdditionalSaveData(StructurePieceSerializationContext ctx,CompoundTag tag) {
        tag.putBoolean("Ascent",ascent);
        tag.putInt("SummitVersion",summitVersion);
        tag.putInt("West",west);
        tag.putInt("East",east);
    }

    @Override public void postProcess(WorldGenLevel world, StructureManager manager, ChunkGenerator generator,
            RandomSource random, BoundingBox clip, ChunkPos chunk, BlockPos origin) {
        int cx=boundingBox.minX()+53, cz=boundingBox.minZ()+50, base=boundingBox.minY()+12;
        int height=boundingBox.maxY()-base-(summitVersion==0?2:12);
        var pos=new BlockPos.MutableBlockPos();
        for(int x=Math.max(clip.minX(),cx-53);x<=Math.min(clip.maxX(),cx+53);x++)
        for(int z=Math.max(clip.minZ(),cz-50);z<=Math.min(clip.maxZ(),cz+50);z++) {
            int dx=x-cx, dz=z-cz, ax=Math.abs(dx);
            double r=Math.hypot(dx,dz);
            boolean tunnel=Math.abs(dz)<=2 && ax>=36;
            if(r>50 && !tunnel) continue;
            double angle=Math.atan2(dz,dx);
            int step = Math.floorMod((int)Math.floor(angle*22/(2*Math.PI)),22);
            int grade = tunnel ? (ax-36)*(dx<0?west:east)/17 : 0;
            boolean smoke=(ax==14 && dz==0)||(dx==0 && Math.abs(dz)==14);
            for(int y=-12;y<=height+2;y++) {
                if(base+y<clip.minY() || base+y>clip.maxY()) continue;
                double t=Math.max(0,y)/(double)height;
                double radius=17+33*(1-t)*(1-t);
                double inner=radius-9+4*t;
                Block block;
                if(tunnel && y<=grade+4) {
                    block=y<=grade?Blocks.POLISHED_BLACKSTONE:Blocks.AIR;
                } else if(y>height) {
                    if(!smoke) break;
                    block=y==height+1?Blocks.HAY_BLOCK:Blocks.CAMPFIRE;
                } else if(r>radius) {
                    if(tunnel && y<grade+8) continue;
                    break;
                } else if(y<=0 || r>=inner) {
                    long hash=Mth.getSeed(x,base+y,z)^world.getSeed();
                    block=Math.floorMod(hash,7)==0?Blocks.BASALT:Blocks.BLACKSTONE;
                    if(y>=-2 && y<=15 && r<inner+3 && Math.floorMod(hash,61)==0) {
                        var tag=Math.floorMod(hash,5)==0?RARE:COMMON;
                        var ores=world.registryAccess().registryOrThrow(Registries.BLOCK).getTag(tag);
                        if(ores.isPresent() && ores.get().size()>0)
                            block=ores.get().get(Math.floorMod(hash/61,ores.get().size())).value();
                    }
                    if(y>4 && r>radius-1.2 && Math.sin(11*angle+y*0.055)>0.96) block=Blocks.MAGMA_BLOCK;
                    // Lava sources only belong in the sealed three-layer basal basin.
                    if(r<18 && y>=-2 && y<=0) block=Blocks.LAVA;
                } else {
                    // Two layers per step, with a four-block-wide route along the wall.
                    block=r>=inner-4 && Math.floorMod(step-y,22)<2 ? Blocks.POLISHED_BLACKSTONE : Blocks.AIR;
                }
                pos.set(x,base+y,z);
                if(block==Blocks.AIR && world.isEmptyBlock(pos)) continue;
                world.setBlock(pos,block.defaultBlockState(),2);
            }
        }
        if(!ascent) return;
        BlockPos center=new BlockPos(cx,base,cz);
        long plan=world.getSeed()^center.asLong();
        for(int i=0;i<8;i++) {
            double a=(i+0.5)*Math.PI/4;
            BlockPos floor=center.offset((int)Math.round(28*Math.cos(a)),0,(int)Math.round(28*Math.sin(a)));
            tile(world,clip,floor,Blocks.SHROOMLIGHT);
            guard(world,clip,floor.above(),0);
            if((i&1)==0 && (i==2 || ((plan>>>i)&1)!=0))
                cache(world,clip,random,floor.offset(2,1,0),"village/village_plains_house");
        }
        // Match the existing spiral. Inset pads extend into the hollow, away from the wall.
        for(int y=9;y<height-8;y+=11) {
            double t=y/(double)height;
            double radius=8+33*(1-t)*(1-t)+4*t-5.5;
            double angle=(y+0.5)*2*Math.PI/22;
            BlockPos pad=center.offset((int)Math.round(radius*Math.cos(angle)),y,
                    (int)Math.round(radius*Math.sin(angle)));
            int tier=1+3*y/height;
            platform(world,clip,pad,2);
            guard(world,clip,pad.above(),tier);
            if(tier>=2) guard(world,clip,pad.offset(0,1,1),tier);
            if(((y-9)/11)%2==0)
                cache(world,clip,random,pad.offset(1,1,-1),switch(tier) {
                    case 1 -> "abandoned_mineshaft";
                    case 2 -> "simple_dungeon";
                    default -> "stronghold_corridor";
                });
        }
        // Anchor the arena on the northwest rim, leaving the skylight and smoke vents open.
        BlockPos crown=center.offset(-9,height,-9);
        if(summitVersion==0) platform(world,clip,crown,5);
        else citadel(world,clip,crown);
        guard(world,clip,crown.above(),4);
        cache(world,clip,random,crown.offset(-3,1,3),"end_city_treasure");
    }

    private void citadel(WorldGenLevel world,BoundingBox clip,BlockPos p) {
        // Octagonal open-air keep: no roof over the crater or blocked smoke vents.
        for(int x=-7;x<=7;x++) for(int z=-7;z<=7;z++) {
            int a=Math.abs(x),b=Math.abs(z);
            if(a+b>11) continue;
            boolean rim=a==7 || b==7 || a+b==11;
            tile(world,clip,p.offset(x,0,z),rim?Blocks.CHISELED_POLISHED_BLACKSTONE:
                ((a+b)%4==0?Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS:Blocks.POLISHED_BLACKSTONE_BRICKS));
            if(!rim) continue;
            boolean gate=(a<=1 && z==7)||(b<=1 && x==7);
            for(int y=1;y<=3;y++) {
                if(gate && y<3) continue;
                tile(world,clip,p.offset(x,y,z),y==3?Blocks.CHISELED_POLISHED_BLACKSTONE:Blocks.POLISHED_BLACKSTONE_BRICKS);
            }
            if((x+z)%2==0) tile(world,clip,p.offset(x,4,z),Blocks.POLISHED_BLACKSTONE_BRICK_WALL);
        }
        for(int x:new int[]{-5,5}) for(int z:new int[]{-5,5}) {
            for(int y=1;y<=6;y++) tile(world,clip,p.offset(x,y,z),y%3==0?Blocks.CHISELED_POLISHED_BLACKSTONE:Blocks.POLISHED_BLACKSTONE_BRICKS);
            tile(world,clip,p.offset(x,7,z),Blocks.SHROOMLIGHT);
            tile(world,clip,p.offset(x,8,z),Blocks.POLISHED_BLACKSTONE_BRICK_WALL);
        }
        // Short paved landing joins the south/east entrances to the summit rim.
        for(int lane=-1;lane<=1;lane++) for(int step=7;step<=9;step++) {
            tile(world,clip,p.offset(lane,0,step),Blocks.POLISHED_BLACKSTONE_BRICKS);
            tile(world,clip,p.offset(step,0,lane),Blocks.POLISHED_BLACKSTONE_BRICKS);
        }
        for(int x:new int[]{-3,3}) {
            tile(world,clip,p.offset(x,0,-3),Blocks.MAGMA_BLOCK);
            tile(world,clip,p.offset(x,1,-3),Blocks.SOUL_LANTERN);
        }
        // A throne-like altar at the northern edge, with a lava-colored focal point.
        for(int x=-2;x<=2;x++) for(int z=-5;z<=-4;z++)
            tile(world,clip,p.offset(x,1,z),Blocks.POLISHED_BLACKSTONE_BRICKS);
        for(int y=2;y<=4;y++) tile(world,clip,p.offset(0,y,-5),y==4?Blocks.SHROOMLIGHT:Blocks.CHISELED_POLISHED_BLACKSTONE);
    }

    private void tile(WorldGenLevel world,BoundingBox clip,BlockPos p,Block block) {
        if(clip.isInside(p)) world.setBlock(p,block.defaultBlockState(),2);
    }

    private void platform(WorldGenLevel world,BoundingBox clip,BlockPos p,int r) {
        for(int i=-r;i<=r;i++) for(int j=-r;j<=r;j++)
            tile(world,clip,p.offset(i,0,j),Math.abs(i)==r && Math.abs(j)==r
                    ?Blocks.SHROOMLIGHT:Blocks.POLISHED_BLACKSTONE_BRICKS);
    }

    private void cache(WorldGenLevel world,BoundingBox clip,RandomSource random,BlockPos p,String table) {
        if(clip.isInside(p)) createChest(world,clip,random,p,ResourceKey.create(Registries.LOOT_TABLE,
                ResourceLocation.withDefaultNamespace("chests/"+table)),null);
    }

    private void guard(WorldGenLevel world,BoundingBox clip,BlockPos p,int tier) {
        if(!clip.isInside(p) || world.getDifficulty()==Difficulty.PEACEFUL ||
                !world.getLevel().getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) return;
        var mob=tier==4 && summitVersion>=1?VolcanoModule.ASH_MARSHAL.get().create(world.getLevel()):EntityType.HUSK.create(world.getLevel());
        if(mob==null) return;
        mob.setPos(p.getBottomCenter());
        mob.setPersistenceRequired();
        mob.restrictTo(p,6);
        if(tier>0) {
            mob.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(switch(tier) {
                case 1 -> Items.STONE_SWORD;
                case 2 -> Items.IRON_SWORD;
                case 3 -> Items.IRON_AXE;
                default -> Items.DIAMOND_AXE;
            }));
            mob.setItemSlot(EquipmentSlot.CHEST,new ItemStack(switch(tier) {
                case 1 -> Items.LEATHER_CHESTPLATE;
                case 2 -> Items.CHAINMAIL_CHESTPLATE;
                case 3 -> Items.IRON_CHESTPLATE;
                default -> Items.DIAMOND_CHESTPLATE;
            }));
            mob.setDropChance(EquipmentSlot.MAINHAND,tier==4?1f:0.05f*tier);
            mob.setDropChance(EquipmentSlot.CHEST,0.04f*tier);
        }
        if(tier>=3) mob.setItemSlot(EquipmentSlot.HEAD,new ItemStack(Items.IRON_HELMET));
        if(tier==4) {
            mob.setCustomName(Component.literal("The Ash Marshal"));
            mob.setCustomNameVisible(true);
            mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(80);
            mob.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(0.75);
            mob.setHealth(80);
        }
        world.addFreshEntity(mob);
    }
}

