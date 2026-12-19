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
           level.getGameTime()%1200!=0) return;
        EncounterStorage.get(level).pruneExpired(level.getGameTime());
        if(level.getDifficulty()==Difficulty.PEACEFUL ||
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
            List<MarineRole> roster=MilitaryModule.EXPANDED_PATROLS.get()
                ? PatrolComposition.create(PatrolVariant.choose(rng.nextInt(100),MilitaryModule.COMMAND_PERCENT.get()),rng)
                : null;
            for(int attempt=0;attempt<4;attempt++) {
                int offset=urban?2:8+rng.nextInt(7);
                var crossing=center.relative(axis.getClockWise(),offset);
                if(roster==null ? spawn(level,crossing,axis,2+rng.nextInt(3)) : spawn(level,crossing,axis,roster.size(),roster)) break;
                axis=axis.getOpposite();
            }
        }
    }

    static void reinforce(ServerLevel level,Marine officer,UUID squad,BlockPos exit,long expires) {
        if(level.dimension()!=Level.OVERWORLD || level.getDifficulty()==Difficulty.PEACEFUL ||
           !level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING) ||
           !level.getGameRules().getBoolean(GameRules.RULE_DO_PATROL_SPAWNING)) return;
        deployWave(level,officer,squad,exit,expires,EncounterStorage.get(level),
            MilitaryModule.LOCAL_CAP.get(),MilitaryModule.WAVE_SIZE.get(),MilitaryModule.WAVE_COOLDOWN.get());
    }

    static void deployWave(ServerLevel level,Marine officer,UUID squad,BlockPos exit,long expires,
                           EncounterStorage storage,int cap,int requested,int cooldown) {
        long now=level.getGameTime();
        if(!officer.isAlive() || expires<=now || cooldown<=0) return;
        int wanted=storage.roamingWave(squad,officer.getUUID(),requested,cap,now);
        if(wanted==0) return;
        int nearby=level.getEntitiesOfClass(Marine.class,officer.getBoundingBox().inflate(64),Marine::isAlive).size();
        int limit=Math.min(wanted,cap-nearby);
        if(limit<=0) return;

        var added=new ArrayList<Marine>();
        int start=level.random.nextInt(4);
        var origin=officer.blockPosition();
        for(int side=0;side<4 && added.size()<limit;side++) {
            var axis=Direction.from2DDataValue((start+side)%4);
            var from=origin.relative(axis,26);
            for(int i=0;i<8 && added.size()<limit;i++) {
                var pos=surface(level,placementColumn(from,axis,i,true));
                if(pos==null || Math.abs(pos.getY()-origin.getY())>8 ||
                    level.players().stream().anyMatch(p->p.distanceToSqr(pos.getCenter())<24*24)) continue;
                var unit=MilitaryModule.MARINE.get().create(level);
                if(unit==null) continue;
                unit.setPos(pos.getBottomCenter());
                if(!level.noCollision(unit) || !level.getEntities(unit,unit.getBoundingBox()).isEmpty()) continue;
                unit.deployClass(squad,officer.faction(),Marine.Mood.HOSTILE,exit,expires,
                    added.size()==2?MarineRole.MARKSMAN:MarineRole.RIFLEMAN,level.random.nextInt(4));
                if(level.addFreshEntity(unit) && unit.isAlive()) added.add(unit);
                else unit.discard();
            }
        }
        // Join events can invalidate the commander. Recheck before charging successful arrivals.
        added.removeIf(unit->!unit.isAlive());
        int count=added.size();
        if(count==0) return;
        if(!officer.isAlive() ||
            level.getEntitiesOfClass(Marine.class,officer.getBoundingBox().inflate(64),Marine::isAlive).size()>cap ||
            storage.roamingWave(squad,officer.getUUID(),count,count,now)!=count ||
            storage.reserveWave(squad,officer.getUUID(),count,count,now,cooldown)!=count)
            added.forEach(Marine::discard);
    }

    static BlockPos surface(ServerLevel level,BlockPos col) {
        if(!level.hasChunkAt(col) || !level.getWorldBorder().isWithinBounds(col)) return null;
        var p=level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,col);
        if(!level.getBlockState(p.below()).isValidSpawn(level,p.below(),MilitaryModule.MARINE.get())
            || !level.isEmptyBlock(p) || !level.isEmptyBlock(p.above())) return null;
        return p;
    }

    static BlockPos placementColumn(BlockPos from,Direction axis,int index,boolean expanded) {
        return from.relative(axis,2*(expanded?index/3:index))
            .relative(axis.getClockWise(),expanded?2*(index%3-1):0);
    }

    static boolean spawn(ServerLevel level,BlockPos crossing,Direction axis,int count) {
        return spawn(level,crossing,axis,count,null);
    }

    private static boolean spawn(ServerLevel level,BlockPos crossing,Direction axis,int count,List<MarineRole> roster) {
        if(!level.getEntitiesOfClass(Marine.class,new AABB(crossing).inflate(112),m->!m.stationed()).isEmpty()) return false;
        var from=crossing.relative(axis,44);
        var exit=crossing.relative(axis,-38);
        if(!level.hasChunkAt(exit) || !level.getWorldBorder().isWithinBounds(exit)) return false;
        var positions=new ArrayList<BlockPos>();
        for(int i=0;i<count;i++) {
            var pos=surface(level,placementColumn(from,axis,i,roster!=null));
            if(pos==null || Math.abs(pos.getY()-crossing.getY())>10 ||
                (i>0 && Math.abs(pos.getY()-positions.getLast().getY())>1) ||
                level.players().stream().anyMatch(p->p.distanceToSqr(pos.getCenter())<24*24)) return false;
            positions.add(pos);
        }
        var id=UUID.randomUUID();
        var mood=Marine.choose(level.random.nextInt(100),BuiltInRegistries.ITEM.containsKey(Marine.MONEY));
        int kit=level.random.nextInt(4);
        // Expanded (opt-in) patrols draw a regional faction; legacy patrols stay American.
        var faction=roster==null?Marine.AMERICAN:MarineFaction.forRegion(level,crossing,level.random);
        var spawned=new ArrayList<Marine>();
        for(var pos:positions) {
            var marine=MilitaryModule.MARINE.get().create(level);
            if(marine==null) {
                spawned.forEach(Marine::discard);
                return false;
            }
            marine.setPos(pos.getBottomCenter());
            if(roster==null) marine.deploy(id,mood,exit,level.getGameTime()+6000,kit++%4);
            else marine.deployClass(id,faction,mood,exit,level.getGameTime()+6000,roster.get(spawned.size()),kit++%4);
            if(!level.addFreshEntity(marine)) {
                marine.discard();
                spawned.forEach(Marine::discard);
                return false;
            }
            spawned.add(marine);
        }
        if(roster!=null && mood==Marine.Mood.HOSTILE) {
            for(var marine:spawned) {
                if(marine.role()==MarineRole.OFFICER) {
                    EncounterStorage.get(level).register(id,marine.getUUID(),
                        MilitaryModule.REINFORCEMENTS.get()?MilitaryModule.COMMAND_BUDGET.get():0,false,level.getGameTime()+6000);
                    break;
                }
            }
        }
        return true;
    }
}
