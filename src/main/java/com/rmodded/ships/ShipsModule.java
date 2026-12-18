package com.rmodded.ships;

import com.rmodded.RModded;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.registries.*;

public final class ShipsModule {
    private ShipsModule() {}
    private static final DeferredRegister<EntityType<?>> TYPES=DeferredRegister.create(Registries.ENTITY_TYPE,RModded.MODID);
    private static final DeferredRegister.Items ITEMS=DeferredRegister.createItems(RModded.MODID);
    static final DeferredHolder<EntityType<?>,EntityType<Sloop>> SLOOP=TYPES.register("sloop",()->
        EntityType.Builder.<Sloop>of(Sloop::new,MobCategory.MISC).sized(1.85F,0.8F).clientTrackingRange(12).build("rmodded:sloop"));
    static final DeferredHolder<EntityType<?>,EntityType<Galleon>> GALLEON=TYPES.register("galleon",()->
        EntityType.Builder.<Galleon>of(Galleon::new,MobCategory.MISC).sized(2.55F,1F).clientTrackingRange(12).build("rmodded:galleon"));
    static final DeferredItem<ShipItem> SMALL=ITEMS.register("sloop",()->new ShipItem(SLOOP));
    static final DeferredItem<ShipItem> LARGE=ITEMS.register("galleon",()->new ShipItem(GALLEON));

    public static void init(IEventBus bus, ModContainer container) {
        TYPES.register(bus);
        ITEMS.register(bus);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(Equipment::fish);
    }

    private static double drag(Boat boat) { return 0.9+0.1*((Deck.Vessel)boat).deck().speed(); }
    static void sail(Boat boat,double boost) {
        if(!boat.isControlledByLocalInstance() || !boat.isInWater() ||
            !boat.getPaddleState(0) || !boat.getPaddleState(1)) return;
        var heading=Vec3.directionFromRotation(0,boat.getYRot());
        if(boat.getDeltaMovement().dot(heading)>0)
            boat.setDeltaMovement(boat.getDeltaMovement().add(heading.scale(boost)).multiply(drag(boat),1,drag(boat)));
    }
}
