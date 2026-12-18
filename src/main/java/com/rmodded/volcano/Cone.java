package com.rmodded.volcano;

import com.rmodded.RModded;
import net.minecraft.core.BlockPos;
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
    private final int west, east;
    Cone(BlockPos p, int height, int west, int east) {
        super(VolcanoModule.PIECE.get(),0,new BoundingBox(p.getX()-53,p.getY()-12,p.getZ()-50,
                p.getX()+53,p.getY()+height+2,p.getZ()+50));
        this.west=west;
        this.east=east;
    }
    Cone(CompoundTag tag) {
        super(VolcanoModule.PIECE.get(),tag);
        west=tag.getInt("West");
        east=tag.getInt("East");
    }
    @Override protected void addAdditionalSaveData(StructurePieceSerializationContext ctx,CompoundTag tag) {
        tag.putInt("West",west);
        tag.putInt("East",east);
    }

    @Override public void postProcess(WorldGenLevel world, StructureManager manager, ChunkGenerator generator,
            RandomSource random, BoundingBox clip, ChunkPos chunk, BlockPos origin) {
        int cx=boundingBox.minX()+53, cz=boundingBox.minZ()+50, base=boundingBox.minY()+12;
        int height=boundingBox.maxY()-base-2;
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
                    if(r<18 && y>=-2) block=Blocks.LAVA;
                } else {
                    // Two layers per step, with a four-block-wide route along the wall.
                    block=r>=inner-4 && Math.floorMod(step-y,22)<2 ? Blocks.POLISHED_BLACKSTONE : Blocks.AIR;
                }
                pos.set(x,base+y,z);
                if(block==Blocks.AIR && world.isEmptyBlock(pos)) continue;
                world.setBlock(pos,block.defaultBlockState(),2);
            }
        }
    }
}
