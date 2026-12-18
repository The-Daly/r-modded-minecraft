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
}
