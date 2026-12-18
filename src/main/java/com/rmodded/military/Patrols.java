package com.rmodded.military;

import com.rmodded.RModded;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

final class Patrols {
    static void tick(LevelTickEvent.Post event) {
        if(!(event.getLevel() instanceof ServerLevel level) || level.dimension()!=Level.OVERWORLD ||
           level.getGameTime()%1200!=0 || level.getDifficulty()==Difficulty.PEACEFUL ||
           !level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING) ||
           !level.getGameRules().getBoolean(GameRules.RULE_DO_PATROL_SPAWNING)) return;
        var town=level.registryAccess().registryOrThrow(Registries.STRUCTURE).get(RModded.id("town"));
        var rng=level.random;
        var checked=new ArrayList<BlockPos>();
        for(var p:level.players()) {
            if(p.isSpectator() || p.isCreative() || !p.isAlive()) continue;
            var here=p.blockPosition();
            if(checked.stream().anyMatch(pos->pos.closerThan(here,96))) continue;
            var start=town==null?null:level.structureManager().getStructureAt(here,town);
            boolean urban=start!=null && start.isValid();
            if(!urban && !level.canSeeSky(here.above())) continue;
            checked.add(here);
            if(rng.nextDouble()>=(urban?MilitaryModule.TOWN:MilitaryModule.WILD).get()) continue;
            var center=urban?start.getBoundingBox().getCenter():here;
            Direction axis=Direction.from2DDataValue(rng.nextInt(4));
            if(urban) {
                // The two-block offset passes beside stalls and the central landmark.
                var road=center.atY(start.getBoundingBox().minY()+6);
                if(level.getBlockState(road.relative(axis,14).relative(axis.getClockWise(),2)).is(
                        net.minecraft.world.level.block.Blocks.GRASS_BLOCK)) axis=axis.getClockWise();
            }
            for(int attempt=0;attempt<4;attempt++) {
                int offset=urban?2:8+rng.nextInt(7);
                var crossing=center.relative(axis.getClockWise(),offset);
                if(spawn(level,crossing,axis,2+rng.nextInt(3))) break;
                axis=axis.getOpposite();
            }
        }
    }

    static BlockPos surface(ServerLevel level,BlockPos col) {
        if(!level.hasChunkAt(col) || !level.getWorldBorder().isWithinBounds(col)) return null;
        var p=level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,col);
        if(!level.getBlockState(p.below()).isValidSpawn(level,p.below(),MilitaryModule.MARINE.get())
            || !level.isEmptyBlock(p) || !level.isEmptyBlock(p.above())) return null;
        return p;
    }

    static boolean spawn(ServerLevel level,BlockPos crossing,Direction axis,int count) {
        if(!level.getEntitiesOfClass(Marine.class,new AABB(crossing).inflate(112),m->!m.stationed()).isEmpty()) return false;
        var from=crossing.relative(axis,44);
        var exit=crossing.relative(axis,-38);
        if(!level.hasChunkAt(exit) || !level.getWorldBorder().isWithinBounds(exit)) return false;
        var positions=new ArrayList<BlockPos>();
        for(int i=0;i<count;i++) {
            var pos=surface(level,from.relative(axis,2*i));
            if(pos==null || Math.abs(pos.getY()-crossing.getY())>10 ||
                (i>0 && Math.abs(pos.getY()-positions.getLast().getY())>1) ||
                level.players().stream().anyMatch(p->p.distanceToSqr(pos.getCenter())<24*24)) return false;
            positions.add(pos);
        }
        var id=UUID.randomUUID();
        var mood=Marine.choose(level.random.nextInt(100),BuiltInRegistries.ITEM.containsKey(Marine.MONEY));
        int kit=level.random.nextInt(4);
        var spawned=new ArrayList<Marine>();
        for(var pos:positions) {
            var marine=MilitaryModule.MARINE.get().create(level);
            if(marine==null) {
                spawned.forEach(Marine::discard);
                return false;
            }
            marine.setPos(pos.getBottomCenter());
            marine.deploy(id,mood,exit,level.getGameTime()+6000,kit++%4);
            if(!level.addFreshEntity(marine)) {
                marine.discard();
                spawned.forEach(Marine::discard);
                return false;
            }
            spawned.add(marine);
        }
        return true;
    }
}
