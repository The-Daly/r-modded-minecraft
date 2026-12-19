package com.rmodded.towns;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.gossip.GossipType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Town requests and friendship for market stall vendors.
 * Sneak-use a vendor to get, check or hand in a delivery. Completed requests raise
 * friendship (saved per player on the vendor) and add vanilla villager reputation,
 * which gives real discounts. Close friends hand over a daily gift.
 */
final class Requests {
    private Requests() {}
    static final String DATA="rmodded:requests";
    static final int FRIEND=10, ALLY=25, POINTS_PER_REQUEST=5, REPUTATION_PER_REQUEST=10;

    record Task(ResourceLocation item,int count,int reward) {}

    /** Request pools per stall role; item, amount, reward in Money. Missing items are skipped. */
    static List<Task> pool(String role) {
        return switch(role) {
            case "peppers" -> List.of(task("rmodded:jalapeno_pepper",10,3),task("rmodded:frost_pepper",8,4),
                task("rmodded:ghost_pepper",6,6),task("rmodded:volcano_pepper",4,8),task("minecraft:bone_meal",24,2));
            case "orchard" -> List.of(task("minecraft:wheat",24,2),task("minecraft:carrot",20,2),
                task("minecraft:sugar_cane",24,2),task("rmodded:bell_pepper",12,3),task("minecraft:honeycomb",6,4));
            case "timber" -> List.of(task("minecraft:oak_log",32,3),task("minecraft:spruce_log",32,3),
                task("minecraft:leather",10,4),task("minecraft:string",16,3),task("minecraft:feather",16,2));
            case "forge" -> List.of(task("minecraft:iron_ingot",12,4),task("minecraft:coal",24,2),
                task("minecraft:copper_ingot",20,3),task("rmodded:cinderite_ingot",4,8),task("minecraft:gunpowder",12,4));
            case "archive" -> List.of(task("minecraft:paper",24,2),task("minecraft:book",6,3),
                task("minecraft:ink_sac",10,3),task("minecraft:amethyst_shard",8,4),task("minecraft:glow_ink_sac",4,5));
            default -> List.of();
        };
    }
    private static Task task(String id,int count,int reward) { return new Task(ResourceLocation.parse(id),count,reward); }

    /** The request on offer today, fixed per vendor and day so both players see the same one. */
    static Optional<Task> today(Villager vendor,String role,long day) {
        var tasks=pool(role).stream().filter(t->BuiltInRegistries.ITEM.containsKey(t.item())).toList();
        if(tasks.isEmpty()) return Optional.empty();
        long mix=vendor.getUUID().getLeastSignificantBits()^(day*0x9E3779B97F4A7C15L);
        return Optional.of(tasks.get((int)Math.floorMod(mix,(long)tasks.size())));
    }

    static int friendship(Villager vendor,UUID player) {
        return record(vendor,player).getInt("Friendship");
    }
    private static CompoundTag record(Villager vendor,UUID player) {
        return vendor.getPersistentData().getCompound(DATA).getCompound(player.toString());
    }
    private static void save(Villager vendor,UUID player,CompoundTag record) {
        var data=vendor.getPersistentData();
        var all=data.getCompound(DATA);
        all.put(player.toString(),record);
        data.put(DATA,all);
    }

    static String rank(int points) {
        return points>=ALLY?"ally":points>=FRIEND?"friend":"stranger";
    }

    /** Handles a sneak-use on a stall vendor. Returns true when the vendor responded. */
    static boolean handle(Villager vendor,Player player,long dayTime) {
        var role=vendor.getPersistentData().getString("rmodded:stall");
        if(role.isEmpty()) return false;
        long day=Math.floorDiv(dayTime,24000L);
        var id=player.getUUID();
        var rec=record(vendor,id);
        int points=rec.getInt("Friendship");
        var task=today(vendor,role,day);
        if(task.isEmpty()) return false;
        var t=task.get();
        Item wanted=BuiltInRegistries.ITEM.get(t.item());
        // Daily gift for allies, before anything else so it is never missed.
        if(points>=ALLY && rec.getLong("GiftDay")<day+1) {
            rec.putLong("GiftDay",day+1);
            give(player,gift(role));
            player.displayClientMessage(Component.translatable("request.rmodded.gift"),false);
        }
        if(rec.getLong("DoneDay")==day+1) {
            player.displayClientMessage(Component.translatable("request.rmodded.done_today",
                Component.translatable("request.rmodded.rank."+rank(points)),points),false);
            save(vendor,id,rec);
            return true;
        }
        int held=count(player,wanted);
        if(held>=t.count()) {
            remove(player,wanted,t.count());
            var money=BuiltInRegistries.ITEM.getOptional(TownsModule.MONEY);
            give(player,new ItemStack(money.orElse(Items.EMERALD),money.isPresent()?t.reward():t.reward()*2));
            int before=points;
            points+=POINTS_PER_REQUEST;
            rec.putInt("Friendship",points);
            rec.putLong("DoneDay",day+1);
            rec.putInt("Completed",rec.getInt("Completed")+1);
            vendor.getGossips().add(id,GossipType.MAJOR_POSITIVE,REPUTATION_PER_REQUEST);
            player.displayClientMessage(Component.translatable("request.rmodded.complete",t.count(),wanted.getDescription(),
                Component.translatable("request.rmodded.rank."+rank(points)),points),false);
            if(!rank(before).equals(rank(points)))
                player.displayClientMessage(Component.translatable("request.rmodded.promoted."+rank(points)),false);
            save(vendor,id,rec);
            return true;
        }
        save(vendor,id,rec);
        player.displayClientMessage(Component.translatable("request.rmodded.ask",t.count(),wanted.getDescription(),t.reward(),held,
            Component.translatable("request.rmodded.rank."+rank(points)),points),false);
        return true;
    }

    static ItemStack gift(String role) {
        return switch(role) {
            case "peppers" -> stack("rmodded:bell_pepper",6);
            case "orchard" -> new ItemStack(Items.BREAD,6);
            case "timber" -> new ItemStack(Items.ARROW,16);
            case "forge" -> stack("rmodded:medium_round",8);
            case "archive" -> new ItemStack(Items.EXPERIENCE_BOTTLE,4);
            default -> new ItemStack(Items.BREAD,3);
        };
    }
    private static ItemStack stack(String id,int n) {
        return BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(id)).map(i->new ItemStack(i,n)).orElse(new ItemStack(Items.BREAD,n));
    }

    static int count(Player p,Item item) {
        int n=0;
        for(var s:p.getInventory().items) if(s.is(item)) n+=s.getCount();
        return n;
    }
    private static void remove(Player p,Item item,int amount) {
        for(var s:p.getInventory().items) {
            if(amount<=0) break;
            if(!s.is(item)) continue;
            int take=Math.min(amount,s.getCount());
            s.shrink(take);
            amount-=take;
        }
        p.getInventory().setChanged();
    }
    private static void give(Player p,ItemStack stack) {
        if(!p.getInventory().add(stack)) p.drop(stack,false);
    }

}
