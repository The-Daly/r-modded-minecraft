package com.rmodded.ships;

import com.rmodded.RModded;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.*;
import java.util.HashSet;

@GameTestHolder("rmodded")
@PrefixGameTestTemplate(false)
public class ShipTests {
    private static void seats(GameTestHelper h,Boat ship,int count) {
        var positions=new HashSet<Vec3>();
        for(int i=0;i<count;i++) {
            var rider=h.makeMockPlayer(GameType.SURVIVAL);
            h.assertTrue(rider.startRiding(ship),"Boarding failed for seat "+i);
            ship.positionRider(rider);
            h.assertTrue(positions.add(rider.position()),"Shared seat");
        }
        h.assertTrue(!h.makeMockPlayer(GameType.SURVIVAL).startRiding(ship),"Too many passengers");
        ship.ejectPassengers();
    }

    @GameTest(template="empty",templateNamespace="rmodded")
    public static void hulls(GameTestHelper h) {
        var small=ShipsModule.SLOOP.get().create(h.getLevel());
        var large=ShipsModule.GALLEON.get().create(h.getLevel());
        seats(h,small,3);
        seats(h,large,5);
        small.fallDistance=large.fallDistance=35;
        small.checkFallDamage(-35,true,Blocks.STONE.defaultBlockState(),BlockPos.ZERO);
        large.checkFallDamage(-35,true,Blocks.STONE.defaultBlockState(),BlockPos.ZERO);
        h.assertTrue(!small.isRemoved() && !large.isRemoved(),"Fall broke hull");
        h.assertTrue(small.getDropItem()==ShipsModule.SMALL.get() && large.getDropItem()==ShipsModule.LARGE.get(),"Wrong drops");
        h.succeed();
    }

    @GameTest(template="empty",templateNamespace="rmodded",timeoutTicks=100)
    public static void buoyancy(GameTestHelper h) {
        var level=h.getLevel();
        var center=h.absolutePos(new BlockPos(0,5,0)).offset(0,0,20);
        for(int x=-4;x<=4;x++) for(int z=-4;z<=4;z++)
            for(int y=-5;y<=0;y++) level.setBlock(center.offset(x,y,z),Blocks.WATER.defaultBlockState(),2);
        for(var type:java.util.List.of(ShipsModule.SLOOP.get(),ShipsModule.GALLEON.get())) {
            var ship=type.create(level);
            ship.setPos(center.getX()+0.5,center.getY()-3,center.getZ()+0.5);
            for(int i=0;i<60;i++) ship.tick();
            h.assertTrue(ship.getY()>center.getY()+0.2 && ship.getY()<center.getY()+1.4,
                "Hull failed to recover and float: "+ship.getY()+" surface "+center.getY());
            ship.discard();
        }
        h.succeed();
    }

    @GameTest(template="empty",templateNamespace="rmodded")
    public static void cargo(GameTestHelper h) {
        var ship=ShipsModule.GALLEON.get().create(h.getLevel());
        h.assertTrue(ship.getContainerSize()==27,"Wrong cargo capacity");
        ship.setItem(26,new ItemStack(Items.DIAMOND,7));
        var restored=ShipsModule.GALLEON.get().create(h.getLevel());
        restored.load(ship.saveWithoutId(new net.minecraft.nbt.CompoundTag()));
        h.assertTrue(restored.getItem(26).is(Items.DIAMOND) && restored.getItem(26).getCount()==7,"Cargo lost");
        for(String id:new String[]{"first_sail","shipwright","expedition"})
            h.assertTrue(h.getLevel().getServer().getAdvancements().get(RModded.id(id))!=null,"Missing advancement "+id);
        for(String name:new String[]{"sloop","galleon"})
            h.assertTrue(h.getLevel().getRecipeManager().byKey(RModded.id(name)).isPresent(),"Missing recipe "+name);
        h.succeed();
    }
    @GameTest(template="empty",templateNamespace="rmodded")
    public static void deckStorage(GameTestHelper h) {
        var player=h.makeMockPlayer(GameType.SURVIVAL);
        for(var type:java.util.List.of(ShipsModule.SLOOP.get(),ShipsModule.GALLEON.get())) {
            var boat=type.create(h.getLevel());
            var deck=((Deck.Vessel)boat).deck();
            int total=boat instanceof Sloop?2:6;
            var chests=new ItemStack(Items.CHEST,total+1);
            for(int i=deck.first;i<total;i++) h.assertTrue(deck.install(player,chests),"Rejected chest "+i);
            h.assertTrue(!deck.install(player,chests) && chests.getCount()==deck.first+1,"Wrong upgrade cost or limit");
            for(int i=0;i<total;i++) for(int slot=0;slot<27;slot++)
                deck.container(i).setItem(slot,new ItemStack(Items.EMERALD,i+slot+1));
            deck.tick();
            h.assertTrue(Math.abs(deck.speed()-0.8)<0.001,"Full load penalty");
            h.assertTrue(deck.install(player,new ItemStack(Items.LANTERN)),"Unable to install lantern");
            h.assertTrue(Math.abs(deck.speed()-0.8)<0.001,"Fitting reset cargo penalty");
            h.assertTrue(deck.remove(player,Deck.LIGHT),"Unable to remove lantern");
            h.assertTrue(Math.abs(deck.speed()-0.8)<0.001,"Removal reset cargo penalty");
            var copy=type.create(h.getLevel());
            copy.load(boat.saveWithoutId(new net.minecraft.nbt.CompoundTag()));
            var saved=((Deck.Vessel)copy).deck();
            for(int i=0;i<total;i++) {
                h.assertTrue(saved.has(i) && !saved.remove(player,i),"Removed loaded chest");
                for(int slot=0;slot<27;slot++)
                    h.assertTrue(saved.container(i).getItem(slot).getCount()==i+slot+1,"Lost or mixed cargo");
            }
            var hold=saved.holds[total-1];
            hold.clearContent();
            hold.startOpen(player);
            h.assertTrue(!saved.remove(player,total-1),"Removed open chest");
            hold.stopOpen(player);
            h.assertTrue(saved.remove(player,total-1),"Unable to detach chest");
        }
        h.succeed();
    }

    @GameTest(template="empty",templateNamespace="rmodded")
    public static void deckEquipment(GameTestHelper h) {
        var p=h.makeMockPlayer(GameType.SURVIVAL);
        var deck=ShipsModule.SLOOP.get().create(h.getLevel()).deck();
        for(int i=Deck.BENCH;i<Deck.GEAR.length;i++)
            h.assertTrue(deck.install(p,new ItemStack(i==Deck.FLAG?Items.BLUE_BANNER:Deck.GEAR[i])),"Missing fitting "+i);
        deck.furnace.setItem(0,new ItemStack(Items.RAW_IRON));
        deck.furnace.setItem(1,new ItemStack(Items.COAL));
        for(int i=0;i<100;i++) Equipment.cook(deck);
        var copy=ShipsModule.SLOOP.get().create(h.getLevel());
        copy.load(deck.ship.saveWithoutId(new net.minecraft.nbt.CompoundTag()));
        deck=copy.deck();
        h.assertTrue(deck.flag().is(Items.BLUE_BANNER),"Banner color lost");
        for(int i=0;i<100;i++) Equipment.cook(deck);
        h.assertTrue(deck.furnace.getItem(2).is(Items.IRON_INGOT) && deck.furnace.getItem(0).isEmpty(),"Smelt failed");
        deck.furnace.clearContent();
        h.assertTrue(!deck.remove(p,Deck.OVEN),"Detached hot furnace");
        deck.heat.set(0,0);
        deck.furnace.startOpen(p);
        h.assertTrue(!deck.remove(p,Deck.OVEN),"Detached open furnace");
        deck.furnace.stopOpen(p);
        h.assertTrue(deck.remove(p,Deck.OVEN),"Unable to detach empty cooled closed furnace");
        h.succeed();
    }
    @GameTest(template="empty",templateNamespace="rmodded")
    public static void wreck(GameTestHelper h) {
        var ship=ShipsModule.GALLEON.get().create(h.getLevel());
        ship.setPos(h.absoluteVec(new Vec3(1,1,1)));
        var deck=ship.deck();
        deck.install(h.makeMockPlayer(GameType.SURVIVAL),new ItemStack(Items.CHEST));
        ship.setItem(0,new ItemStack(Items.DIAMOND,2));
        deck.holds[1].setItem(26,new ItemStack(Items.DIAMOND,3));
        ship.discard();
        deck.release();
        var drops=h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,ship.getBoundingBox().inflate(2));
        h.assertTrue(drops.stream().filter(e->e.getItem().is(Items.DIAMOND)).mapToInt(e->e.getItem().getCount()).sum()==5,"Missing or duplicated loot");
        h.assertTrue(drops.stream().filter(e->e.getItem().is(Items.CHEST)).count()==1,"Incorrect chest drop");
        h.succeed();
    }
}
