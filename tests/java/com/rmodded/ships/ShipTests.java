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
}
