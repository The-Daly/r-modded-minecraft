package com.rmodded.towns;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.*;
import net.neoforged.neoforge.gametest.*;
import net.neoforged.neoforge.common.*;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

@GameTestHolder("rmodded")
@PrefixGameTestTemplate(false)
public class MarketTests {
    private static void visit(GameTestHelper h,Villager npc,String name) {
        var player=FakePlayerFactory.get(h.getLevel(),new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),name));
        NeoForge.EVENT_BUS.post(new PlayerInteractEvent.EntityInteract(player,net.minecraft.world.InteractionHand.MAIN_HAND,npc));
    }

    @GameTest(template="empty",templateNamespace="rmodded")
    public static void pepperShopping(GameTestHelper h) {
        var money=BuiltInRegistries.ITEM.getOptional(TownsModule.MONEY).orElseThrow();
        for(var style:District.Style.values()) {
            var grower=EntityType.VILLAGER.create(h.getLevel());
            var shop=EntityType.VILLAGER.create(h.getLevel());
            Market.assign(grower,style,true);
            Market.assign(shop,style,false);
            visit(h,grower,"Seller");
            visit(h,shop,"Buyer");
            var sale=grower.getOffers().getFirst();
            var peppers=sale.getCostA().copy();
            h.assertTrue(sale.take(peppers,ItemStack.EMPTY) && peppers.isEmpty(),"Pepper sale failed");
            sale.increaseUses();
            int used=sale.getUses();
            visit(h,grower,"SecondSeller");
            h.assertTrue(grower.getOffers().getFirst().getUses()==used,"Second seller reset pepper stock");
            var growerCopy=EntityType.VILLAGER.create(h.getLevel());
            growerCopy.load(grower.saveWithoutId(new net.minecraft.nbt.CompoundTag()));
            visit(h,growerCopy,"ReturningSeller");
            h.assertTrue(growerCopy.getOffers().getFirst().getUses()==used,"Reload reset pepper stock");
            Market.refresh(growerCopy,h.getLevel().getDayTime()+24000);
            h.assertTrue(growerCopy.getOffers().getFirst().getUses()==0,"Pepper stock failed daily reset");
            var payment=sale.assemble();
            h.assertTrue(payment.is(money),"Wrong payout");
            var purchase=shop.getOffers().getFirst();
            h.assertTrue(purchase.take(payment,ItemStack.EMPTY) && payment.isEmpty(),"Payment failed "+style);
            h.assertTrue(!purchase.take(new ItemStack(Items.EMERALD),ItemStack.EMPTY),"Emerald accepted");
            var stock=shop.getOffers();
            h.assertTrue(stock.size()==11 && stock.stream().allMatch(o->o.getCostA().is(money)
                && o.getCostA().getCount()<=o.getCostA().getMaxStackSize()),"Unpayable price "+style);
            h.assertTrue(stock.stream().anyMatch(o->o.getResult().is(Items.ENCHANTED_BOOK)
                && !o.getResult().get(DataComponents.STORED_ENCHANTMENTS).isEmpty()),"Missing book");
            var special=stock.getLast();
            var gear=special.assemble();
            h.assertTrue(gear.isEnchanted() && gear.has(DataComponents.CUSTOM_NAME),"Missing special");
            special.increaseUses();
            visit(h,shop,"SecondBuyer");
            h.assertTrue(shop.getOffers().getLast().isOutOfStock(),"Second player reset stock");
            var copy=EntityType.VILLAGER.create(h.getLevel());
            copy.load(shop.saveWithoutId(new net.minecraft.nbt.CompoundTag()));
            visit(h,copy,"ReturningBuyer");
            h.assertTrue(copy.getOffers().getLast().isOutOfStock() && copy.getOffers().size()==11,"Reload reset stock");
            Market.refresh(copy,h.getLevel().getDayTime()+24000);
            var next=copy.getOffers().getLast();
            h.assertTrue(!next.isOutOfStock() && !next.getResult().is(gear.getItem()) && next.getResult().isEnchanted()
                && next.getCostA().getCount()<=next.getCostA().getMaxStackSize(),"Daily special "+style);
        }
        h.succeed();
    }
}
