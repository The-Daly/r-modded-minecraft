package com.rmodded;

import com.rmodded.towns.TownsModule;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.block.CropBlock;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("rmodded")
@PrefixGameTestTemplate(false)
public class EconomyTests {
    @GameTest(template="empty",templateNamespace="rmodded")
    public static void pepperMarket(GameTestHelper h) {
        var money = BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse("morecreeps:money")).orElseThrow();
        var trades = new MerchantOffers();
        TownsModule.addTrades(trades);
        trades.getFirst().increaseUses();
        TownsModule.addTrades(trades);
        h.assertTrue(trades.size()==10 && trades.getFirst().getUses()==1, "Refresh changed stock");
        int i=0;
        for (String name : new String[]{"bell","jalapeno","frost","ghost","volcano"}) {
            String id = name + "_pepper";
            var plant = (CropBlock)BuiltInRegistries.BLOCK.get(RModded.id(id+"_crop"));
            h.assertTrue(plant.getMaxAge()==3, "Missing growth stage");
            var sale = trades.get(i++);
            var buy = trades.get(i++);
            var fruit = sale.getCostA().copy();
            h.assertTrue(fruit.is(BuiltInRegistries.ITEM.get(RModded.id(id))), id);
            h.assertTrue(sale.take(fruit, ItemStack.EMPTY) && fruit.isEmpty(), "Wrong harvest cost");
            var payment = sale.assemble();
            h.assertTrue(payment.is(money) && payment.getCount()==1, "Not Revival Money");
            payment.setCount(buy.getCostA().getCount());
            h.assertTrue(buy.take(payment, ItemStack.EMPTY) && payment.isEmpty(), "Money rejected");
            h.assertTrue(buy.assemble().is(BuiltInRegistries.ITEM.get(RModded.id(id+"_seeds"))), "Wrong seed");
        }
        h.succeed();
    }

    @GameTest(template="empty",templateNamespace="rmodded")
    public static void fieldGuide(GameTestHelper h) {
        var book = BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse("patchouli:guide_book")).orElseThrow();
        for (String name : new String[]{"PlayerOne","PlayerTwo"}) {
            var profile = new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), name);
            var player = net.neoforged.neoforge.common.util.FakePlayerFactory.get(h.getLevel(), profile);
            for (int visit=0; visit<2; visit++) {
                net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(
                    new net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent(player));
            }
            h.assertTrue(player.getInventory().countItem(book)==1, "Expected one guide per player");
            var stack = player.getInventory().items.stream().filter(s->s.is(book)).findFirst().orElseThrow();
            h.assertTrue(stack.save(h.getLevel().registryAccess()).toString().contains("rmodded:guide"), "Wrong guide");
        }
        h.succeed();
    }

    @GameTest(template="empty",templateNamespace="rmodded")
    public static void breadAndBuffs(GameTestHelper h) {
        var player = net.neoforged.neoforge.common.util.FakePlayerFactory.get(h.getLevel(),
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "PepperTester"));
        var effects = java.util.List.of(net.minecraft.world.effect.MobEffects.REGENERATION,
                net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED, net.minecraft.world.effect.MobEffects.WATER_BREATHING,
                net.minecraft.world.effect.MobEffects.INVISIBILITY, net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE);
        int[] seconds = {6,25,30,15,30};
        int i=0;
        for (String name : new String[]{"bell","jalapeno","frost","ghost","volcano"}) {
            var food = player.getFoodData();
            food.setFoodLevel(10);
            food.setSaturation(0F);
            player.removeAllEffects();
            var stack = new ItemStack(BuiltInRegistries.ITEM.get(RModded.id(name+"_pepper")));
            var properties = stack.getFoodProperties(player);
            var bread = net.minecraft.world.food.Foods.BREAD;
            h.assertTrue(properties.nutrition()==bread.nutrition() && properties.saturation()==bread.saturation(), name);
            stack.finishUsingItem(h.getLevel(),player);
            h.assertTrue(food.getFoodLevel()==15 && food.getSaturationLevel()==6F, "Wrong food for "+name);
            var effect = player.getEffect(effects.get(i));
            h.assertTrue(effect!=null && effect.getDuration()==seconds[i]*20, "Wrong effect for "+name);
            i++;
        }
        h.succeed();
    }

    @GameTest(template="empty",templateNamespace="rmodded")
    public static void harvest(GameTestHelper h) {
        for (String name : new String[]{"bell","jalapeno","frost","ghost","volcano"}) {
            var id = name+"_pepper";
            var plant = (CropBlock)BuiltInRegistries.BLOCK.get(RModded.id(id+"_crop"));
            for (int age=0; age<=3; age++) {
                var drops = net.minecraft.world.level.block.Block.getDrops(plant.getStateForAge(age),
                    h.getLevel(), h.absolutePos(net.minecraft.core.BlockPos.ZERO), null);
                h.assertTrue(drops.size()==(age==3?2:1), "Unexpected drops "+id+" age "+age);
                h.assertTrue(drops.stream().anyMatch(s->s.is(BuiltInRegistries.ITEM.get(RModded.id(id+"_seeds")))), "No seeds");
                if (age==3) h.assertTrue(drops.stream().anyMatch(s->s.is(BuiltInRegistries.ITEM.get(RModded.id(id)))
                        || s.is(BuiltInRegistries.ITEM.get(RModded.id("lucky_pepper")))), "No pepper");
            }
        }
        h.succeed();
    }

    @GameTest(template="empty",templateNamespace="rmodded")
    public static void merchantEvents(GameTestHelper h) {
        var farmer = new net.minecraft.world.entity.npc.Villager(net.minecraft.world.entity.EntityType.VILLAGER,h.getLevel());
        farmer.setVillagerData(farmer.getVillagerData().setProfession(net.minecraft.world.entity.npc.VillagerProfession.FARMER));
        var trader = new net.minecraft.world.entity.npc.WanderingTrader(net.minecraft.world.entity.EntityType.WANDERING_TRADER,h.getLevel());
        var money = BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse("morecreeps:money")).orElseThrow();
        for (var npc : java.util.List.of(farmer,trader)) {
            for (String name : new String[]{"FarmerOne","FarmerTwo"}) {
                var player = net.neoforged.neoforge.common.util.FakePlayerFactory.get(h.getLevel(),
                    new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), name));
                net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(
                    new net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.EntityInteract(
                        player,net.minecraft.world.InteractionHand.MAIN_HAND,npc));
                h.assertTrue(npc.getOffers().stream().filter(o->o.getResult().is(money)).count()==5, "Wrong sales count");
                h.assertTrue(npc.getOffers().stream().filter(o->o.getCostA().is(money)).count()==5, "Wrong purchase count");
            }
        }
        h.succeed();
    }
    @GameTest(template="empty",templateNamespace="rmodded")
    public static void luckyPepper(GameTestHelper h) {
        var lucky = BuiltInRegistries.ITEM.getOptional(RModded.id("lucky_pepper")).orElseThrow();
        var player = net.neoforged.neoforge.common.util.FakePlayerFactory.get(h.getLevel(),
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "LuckyTester"));
        var stack = new ItemStack(lucky);
        h.assertTrue(stack.getFoodProperties(player).equals(net.minecraft.world.food.Foods.GOLDEN_APPLE), "Food mismatch");
        stack.finishUsingItem(h.getLevel(),player);
        var regen = player.getEffect(net.minecraft.world.effect.MobEffects.REGENERATION);
        var shield = player.getEffect(net.minecraft.world.effect.MobEffects.ABSORPTION);
        h.assertTrue(regen!=null && regen.getDuration()==100 && regen.getAmplifier()==1, "Wrong regen");
        h.assertTrue(shield!=null && shield.getDuration()==2400 && shield.getAmplifier()==0, "Wrong absorption");
        int total = 0;
        for (String name : new String[]{"bell","jalapeno","frost","ghost","volcano"}) {
            var id = name+"_pepper";
            var plant = (CropBlock)BuiltInRegistries.BLOCK.get(RModded.id(id+"_crop"));
            var seed = BuiltInRegistries.ITEM.get(RModded.id(id+"_seeds"));
            var fruit = BuiltInRegistries.ITEM.get(RModded.id(id));
            int count = 0;
            for (int i=0;i<2000;i++) {
                var drops = net.minecraft.world.level.block.Block.getDrops(plant.getStateForAge(3),
                        h.getLevel(), h.absolutePos(net.minecraft.core.BlockPos.ZERO), null);
                h.assertTrue(drops.size()==2 && drops.stream().anyMatch(s->s.is(seed)), "Seed missing");
                if (drops.stream().anyMatch(s->s.is(lucky))) count++;
                else h.assertTrue(drops.stream().anyMatch(s->s.is(fruit)), "Wrong ordinary fruit");
            }
            h.assertTrue(count>0 && count<2000, name+" needs both drops");
            total += count;
        }
        System.out.println("Lucky drops per 10000: "+total);
        h.succeed();
    }
}
