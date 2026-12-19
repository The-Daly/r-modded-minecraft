package com.rmodded.towns;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.gossip.GossipType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("rmodded")
@PrefixGameTestTemplate(false)
public class RequestTests {
    private static boolean sneakUse(net.minecraft.world.entity.player.Player p,net.minecraft.world.entity.npc.Villager v) {
        p.setShiftKeyDown(true);
        var event=NeoForge.EVENT_BUS.post(new PlayerInteractEvent.EntityInteract(p,net.minecraft.world.InteractionHand.MAIN_HAND,v));
        p.setShiftKeyDown(false);
        return event.isCanceled();
    }

    @GameTest(template="empty",templateNamespace="rmodded")
    public static void requestsAndFriendship(GameTestHelper h) {
        var level=h.getLevel();
        for(var style:District.Style.values()) for(boolean grower:new boolean[]{true,false}) {
            var vendor=EntityType.VILLAGER.create(level);
            Market.assign(vendor,style,grower);
            var role=vendor.getPersistentData().getString("rmodded:stall");
            var player=FakePlayerFactory.get(level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"Courier"));
            player.getInventory().clearContent();
            long time=level.getDayTime();
            long day=Math.floorDiv(time,24000L);
            var task=Requests.today(vendor,role,day).orElseThrow();
            h.assertTrue(Requests.today(vendor,role,day).equals(Requests.today(vendor,role,day)),"Request not stable within a day");
            var item=BuiltInRegistries.ITEM.get(task.item());
            h.assertTrue(sneakUse(player,vendor),"Vendor ignored a sneak-use ("+role+")");
            h.assertTrue(Requests.friendship(vendor,player.getUUID())==0,"Asking changed friendship");
            player.getInventory().add(new ItemStack(item,task.count()-1));
            sneakUse(player,vendor);
            h.assertTrue(Requests.count(player,item)==task.count()-1,"Partial delivery consumed items");
            player.getInventory().add(new ItemStack(item,3));
            sneakUse(player,vendor);
            h.assertTrue(Requests.count(player,item)==2,"Wrong amount taken");
            var money=BuiltInRegistries.ITEM.getOptional(TownsModule.MONEY).orElse(Items.EMERALD);
            h.assertTrue(Requests.count(player,money)>=task.reward(),"Missing reward");
            h.assertTrue(Requests.friendship(vendor,player.getUUID())==Requests.POINTS_PER_REQUEST,"Friendship not raised");
            h.assertTrue(vendor.getGossips().getReputation(player.getUUID(),t->t==GossipType.MAJOR_POSITIVE)>0,"No vanilla reputation");
            // Only one delivery per day.
            player.getInventory().add(new ItemStack(item,task.count()));
            sneakUse(player,vendor);
            h.assertTrue(Requests.friendship(vendor,player.getUUID())==Requests.POINTS_PER_REQUEST,"Delivered twice in a day");
            // Friendship survives a reload.
            var copy=EntityType.VILLAGER.create(level);
            copy.load(vendor.saveWithoutId(new net.minecraft.nbt.CompoundTag()));
            h.assertTrue(Requests.friendship(copy,player.getUUID())==Requests.POINTS_PER_REQUEST,"Friendship lost on reload");
            // Another player starts from zero.
            var other=FakePlayerFactory.get(level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"Other"));
            h.assertTrue(Requests.friendship(vendor,other.getUUID())==0,"Friendship leaked between players");
            vendor.discard(); copy.discard();
        }
        h.assertTrue(Requests.rank(0).equals("stranger") && Requests.rank(Requests.FRIEND).equals("friend")
            && Requests.rank(Requests.ALLY).equals("ally"),"Wrong ranks");
        h.succeed();
    }

    @GameTest(template="empty",templateNamespace="rmodded")
    public static void allyDailyGift(GameTestHelper h) {
        var level=h.getLevel();
        var vendor=EntityType.VILLAGER.create(level);
        Market.assign(vendor,District.Style.FORGE,false);
        var player=FakePlayerFactory.get(level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"Ally"));
        player.getInventory().clearContent();
        var data=vendor.getPersistentData();
        var all=new net.minecraft.nbt.CompoundTag();
        var rec=new net.minecraft.nbt.CompoundTag();
        rec.putInt("Friendship",Requests.ALLY);
        all.put(player.getUUID().toString(),rec);
        data.put(Requests.DATA,all);
        var gift=Requests.gift("forge");
        sneakUse(player,vendor);
        h.assertTrue(Requests.count(player,gift.getItem())==gift.getCount(),"Ally gift missing");
        sneakUse(player,vendor);
        h.assertTrue(Requests.count(player,gift.getItem())==gift.getCount(),"Gift given twice in a day");
        var stranger=EntityType.VILLAGER.create(level);
        Market.assign(stranger,District.Style.FORGE,false);
        var p2=FakePlayerFactory.get(level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"Stranger"));
        p2.getInventory().clearContent();
        sneakUse(p2,stranger);
        h.assertTrue(Requests.count(p2,gift.getItem())==0,"Stranger received an ally gift");
        vendor.discard(); stranger.discard();
        h.succeed();
    }
}
