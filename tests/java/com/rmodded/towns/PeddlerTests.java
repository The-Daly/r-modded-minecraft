package com.rmodded.towns;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("rmodded")
@PrefixGameTestTemplate(false)
public class PeddlerTests {
    @GameTest(template="empty",templateNamespace="rmodded",timeoutTicks=200)
    public static void peddlerVisit(GameTestHelper h) {
        var level=h.getLevel();
        var pos=h.absolutePos(new BlockPos(1,1,1));
        var trader=Peddler.arrive(level,pos);
        h.assertTrue(trader!=null,"Peddler failed to arrive");
        try {
            h.assertTrue(trader.getTags().contains(Peddler.TAG),"Peddler not tagged");
            h.assertTrue(trader.getDespawnDelay()==TownsModule.PEDDLER_STAY.get(),"Wrong stay length");
            h.assertTrue(Peddler.active(level),"Active peddler not detected");
            var offers=trader.getOffers();
            h.assertTrue(offers.size()>=6,"Too little stock "+offers.size());
            var currency=BuiltInRegistries.ITEM.getOptional(TownsModule.MONEY).orElse(Items.EMERALD);
            boolean ammo=false, seeds=false;
            for(var o:offers) {
                var result=o.getResult();
                var id=BuiltInRegistries.ITEM.getKey(result.getItem());
                h.assertTrue(id.getNamespace().equals("rmodded") || result.getItem() instanceof MapItem || result.is(currency),
                    "Unexpected vanilla stock "+id);
                h.assertTrue(o.getBaseCostA().getCount()<=64,"Price exceeds a stack");
                ammo|=id.getPath().endsWith("_round");
                seeds|=id.getPath().equals("ghost_pepper_seeds");
                h.assertTrue(!id.getPath().equals("lucky_pepper"),"Lucky Pepper must never be sold");
            }
            h.assertTrue(ammo && seeds,"Missing ammunition or rare seeds");
            // Charts only appear when a target exists; this test world has none.
            boolean charts=offers.stream().anyMatch(o->o.getResult().getItem() instanceof MapItem);
            h.assertTrue(!charts || level.findNearestMapStructure(Peddler.HQ_MAPS,pos,Peddler.MAP_RADIUS,false)!=null
                || level.findNearestMapStructure(Peddler.SHIP_MAPS,pos,Peddler.MAP_RADIUS,false)!=null,"Chart without a target");
            // Restocking the same trader must not duplicate the list.
            int before=offers.size();
            Peddler.stock(level,trader,pos);
            h.assertTrue(trader.getOffers().size()==before,"Restock duplicated offers");
            var copy=net.minecraft.world.entity.EntityType.WANDERING_TRADER.create(level);
            copy.load(trader.saveWithoutId(new net.minecraft.nbt.CompoundTag()));
            h.assertTrue(copy.getTags().contains(Peddler.TAG) && copy.getOffers().size()==before,"Peddler lost tag or stock on reload");
        } finally {
            trader.discard();
        }
        h.assertTrue(!Peddler.active(level),"Discarded peddler still counted");
        h.succeed();
    }

    @GameTest(template="empty",templateNamespace="rmodded")
    public static void peddlerSpot(GameTestHelper h) {
        var level=h.getLevel();
        var near=h.absolutePos(new BlockPos(1,1,1));
        for(int i=0;i<20;i++) {
            var spot=Peddler.spot(level,near);
            if(spot.isEmpty()) continue;
            var p=spot.get();
            double d=Math.sqrt(p.distSqr(new BlockPos(near.getX(),p.getY(),near.getZ())));
            h.assertTrue(d>=22 && d<=42,"Spot at wrong distance "+d);
            h.assertTrue(level.isEmptyBlock(p) && level.isEmptyBlock(p.above()),"Spot not clear");
            h.assertTrue(level.getBlockState(p.below()).getFluidState().isEmpty(),"Spot on water");
        }
        h.succeed();
    }
}
