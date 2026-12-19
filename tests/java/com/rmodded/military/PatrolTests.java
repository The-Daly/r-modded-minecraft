package com.rmodded.military;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder("rmodded")
@PrefixGameTestTemplate(false)
public class PatrolTests {
    static Marine guard(GameTestHelper h,UUID id,Marine.Mood mood) {
        var m=MilitaryModule.MARINE.get().create(h.getLevel());
        m.deploy(id,mood,BlockPos.ZERO,h.getLevel().getGameTime()+6000);
        return m;
    }

    @GameTest(template="empty",templateNamespace="rmodded")
    public static void sharedPassage(GameTestHelper h) {
        var id=UUID.randomUUID();
        var a=guard(h,id,Marine.Mood.TOLL);
        var b=guard(h,id,Marine.Mood.TOLL);
        var payer=h.makeMockPlayer(GameType.SURVIVAL);
        var friend=h.makeMockPlayer(GameType.SURVIVAL);
        var distant=h.makeMockPlayer(GameType.SURVIVAL);
        var party=List.of(payer,friend,distant);
        var hand=InteractionHand.MAIN_HAND;
        payer.setPos(0,75,0);
        friend.setPos(16,75,0);
        distant.setPos(17,75,0);
        var money=BuiltInRegistries.ITEM.getOptional(Marine.MONEY).orElseThrow();
        int price=MilitaryModule.PRICE.get();
        h.assertTrue(!a.challenge(payer) && !b.challenge(friend),"No grace period");
        payer.setItemInHand(hand,new ItemStack(Items.EMERALD,10));
        a.interactWithSquad(payer,hand,party);
        h.assertTrue(payer.getItemInHand(hand).getCount()==10 && a.state(payer)>0,"Emeralds accepted");
        payer.setItemInHand(hand,new ItemStack(money,price-1));
        a.interactWithSquad(payer,hand,party);
        h.assertTrue(payer.getItemInHand(hand).getCount()==price-1 && a.state(payer)>0,"Partial payment");
        payer.setItemInHand(hand,new ItemStack(money,price+1));
        b.interactWithSquad(payer,hand,party);
        h.assertTrue(payer.getItemInHand(hand).getCount()==1 && a.state(payer)==-1,"Wrong price");
        h.assertTrue(a.state(friend)==-1 && b.state(friend)==-1 && a.state(distant)==0,"Group radius");
        friend.setItemInHand(hand,new ItemStack(money,price));
        a.interactWithSquad(friend,hand,party);
        h.assertTrue(friend.getItemInHand(hand).getCount()==price,"Double charge");
        var restored=MilitaryModule.MARINE.get().create(h.getLevel());
        restored.load(a.saveWithoutId(new CompoundTag()));
        h.assertTrue(restored.state(friend)==-1 && !restored.challenge(friend),"Reload lost protection");
        h.assertTrue(guard(h,UUID.randomUUID(),Marine.Mood.TOLL).state(friend)==0,"Other squad covered");
        h.succeed();
    }

    @GameTest(template="empty",templateNamespace="rmodded")
    public static void patrolBehavior(GameTestHelper h) {
        var p=h.makeMockPlayer(GameType.SURVIVAL);
        int[] counts=new int[3];
        for(int i=0;i<100;i++) counts[Marine.choose(i,true).ordinal()]++;
        h.assertTrue(Arrays.equals(counts,new int[]{40,30,30}),"Squad weights");
        h.assertTrue(Marine.choose(99,false)==Marine.Mood.FRIENDLY,"Missing currency fallback");
        var friendly=guard(h,UUID.randomUUID(),Marine.Mood.FRIENDLY);
        var hostile=guard(h,UUID.randomUUID(),Marine.Mood.HOSTILE);
        h.assertTrue(!friendly.challenge(p) && hostile.challenge(p),"Incorrect aggression");
        h.assertTrue(!hostile.challenge(h.makeMockPlayer(GameType.CREATIVE)),"Creative player targeted");
        var toll=guard(h,UUID.randomUUID(),Marine.Mood.TOLL);
        h.assertTrue(!toll.challenge(p) && toll.state(p)==h.getLevel().getGameTime()+300,"Bad deadline");
        var record=p.getPersistentData().getCompound("rmodded:patrols");
        record.getCompound(record.getAllKeys().iterator().next()).putLong("State",Math.max(1,h.getLevel().getGameTime()-1));
        if(h.getLevel().getGameTime()>1) h.assertTrue(toll.challenge(p),"Expired demand ignored");
        h.succeed();
    }
    @GameTest(template="empty",templateNamespace="rmodded")
    public static void patrolMarch(GameTestHelper h) {
        var level=h.getLevel();
        var center=h.absolutePos(BlockPos.ZERO).offset(-44,0,0).atY(80);
        for(int i=-40;i<=52;i++) for(int j=-2;j<=2;j++)
            level.setBlock(center.offset(i,-1,j),net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(),2);
        h.assertTrue(Patrols.spawn(level,center,Direction.EAST,3),"Patrol failed to deploy");
        h.assertTrue(!Patrols.spawn(level,center,Direction.EAST,3),"Overlapping patrols");
        var squad=level.getEntitiesOfClass(Marine.class,new net.minecraft.world.phys.AABB(center).inflate(54));
        h.assertTrue(squad.size()==3,"Missing squad members, got "+squad.size());
        for(var member:squad) {
            member.setOnGround(true); // Simulate first physics tick on the stone test road.
            member.tickCount=20;
            member.customServerAiStep();
            var path=member.getNavigation().getPath();
            h.assertTrue(path!=null && path.getTarget().getX()<member.getX(),"No marching path");
            member.discard();
        }
        h.succeed();
    }

    @GameTest(template="empty",templateNamespace="rmodded")
    public static void partialWaveReload(GameTestHelper h) {
        var store=new EncounterStorage();
        var squad=UUID.randomUUID();
        var officer=UUID.randomUUID();
        store.register(squad,officer,5,false,1000);
        h.assertTrue(store.roamingWave(squad,officer,4,2,10)==2,"Ignored local slots");
        h.assertTrue(store.roamingWave(squad,officer,4,4,10)==4,"Preview spent budget");
        h.assertTrue(store.reserveWave(squad,officer,1,4,10,600)==1,"Partial arrival failed");
        var registries=h.getLevel().registryAccess();
        store=EncounterStorage.load(store.save(new CompoundTag(),registries),registries);
        h.assertTrue(store.roamingWave(squad,officer,8,8,609)==0,"Cooldown lost on reload");
        h.assertTrue(store.roamingWave(squad,officer,8,8,610)==4,"Incorrect remaining budget");
        store.officerDefeated(squad,officer);
        h.assertTrue(store.roamingWave(squad,officer,8,8,611)==0,"Defeated officer called backup");
        h.succeed();
    }

    @GameTest(template="empty",templateNamespace="rmodded")
    public static void roamingWaveIsolation(GameTestHelper h) {
        var store=new EncounterStorage();
        var squad=UUID.randomUUID();
        var officer=UUID.randomUUID();
        var hq=UUID.randomUUID();
        store.register(squad,officer,8,false,200);
        store.register(hq,officer,8,true,200);
        h.assertTrue(store.reserveWave(hq,officer,4,4,100,20)==0,"Roaming reservation spent HQ budget");
        h.assertTrue(store.roamingWave(hq,officer,4,4,100)==0,"HQ spent roaming budget");
        h.assertTrue(store.roamingWave(squad,UUID.randomUUID(),4,4,100)==0,"Wrong officer");
        h.assertTrue(store.roamingWave(squad,officer,4,0,100)==0,"Full population");
        h.assertTrue(store.roamingWave(squad,officer,4,4,200)==0,"Expired patrol");
        h.assertTrue(store.pruneExpired(200)==1 && store.reserve(hq,8)==8,"HQ budget lost");
        h.succeed();
    }

    @GameTest(template="empty",templateNamespace="rmodded")
    public static void liveReinforcementWave(GameTestHelper h) {
        var level=h.getLevel();
        var origin=h.absolutePos(BlockPos.ZERO).atY(level.getMaxBuildHeight()-12);
        var exit=origin.west(38);
        var box=new net.minecraft.world.phys.AABB(origin).inflate(64);
        var squad=UUID.randomUUID();
        var officer=MilitaryModule.MARINE.get().create(level);
        long now=level.getGameTime(), until=now+6000;
        officer.setPos(origin.getBottomCenter());
        officer.deployClass(squad,Marine.AMERICAN,Marine.Mood.HOSTILE,exit,until,MarineRole.OFFICER,0);
        var store=new EncounterStorage();
        store.register(squad,officer.getUUID(),5,false,until);
        var floor=List.of(origin.east(26).below(),origin.east(28).below());
        for(var pos:floor) level.getChunkAt(pos); // Fixture columns must be loaded for surface checks.
        var previous=floor.stream().map(level::getBlockState).toList();
        var before=new HashSet<>(level.getEntitiesOfClass(Marine.class,box));
        try {
            h.assertTrue(level.addFreshEntity(officer),"Officer spawn failed");
            int cap=before.size()+2;
            Patrols.deployWave(level,officer,squad,exit,until,store,cap,4,600);
            h.assertTrue(store.roamingWave(squad,officer.getUUID(),5,5,now)==5,"Empty sky spent a wave");
            for(var pos:floor)
                level.setBlock(pos,net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(),2);
            Patrols.deployWave(level,officer,squad,exit,until,store,cap,4,600);
            var arrivals=level.getEntitiesOfClass(Marine.class,box,m->m!=officer && !before.contains(m));
            h.assertTrue(arrivals.size()==1,"Expected one free slot, got "+arrivals.size());
            var arrival=arrivals.getFirst();
            h.assertTrue(arrival.role()==MarineRole.RIFLEMAN && floor.contains(arrival.blockPosition().below()),
                "Wrong role or unsupported arrival");
            store=EncounterStorage.load(store.save(new CompoundTag(),level.registryAccess()),level.registryAccess());
            Patrols.deployWave(level,officer,squad,exit,until,store,cap+1,4,600);
            h.assertTrue(level.getEntitiesOfClass(Marine.class,box).size()==cap,"Reload duplicated wave");
            h.assertTrue(store.roamingWave(squad,officer.getUUID(),5,5,now+600)==4,"Charged for missing units");
        } finally {
            for(var m:level.getEntitiesOfClass(Marine.class,box)) if(!before.contains(m)) m.discard();
            for(int i=0;i<floor.size();i++) level.setBlock(floor.get(i),previous.get(i),2);
        }
        h.succeed();
    }
}

