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
        EntityType.Builder.<Sloop>of(Sloop::new,MobCategory.MISC).sized(3.7F,1.6F).clientTrackingRange(12).build("rmodded:sloop"));
    static final DeferredHolder<EntityType<?>,EntityType<Galleon>> GALLEON=TYPES.register("galleon",()->
        EntityType.Builder.<Galleon>of(Galleon::new,MobCategory.MISC).sized(5.1F,2F).clientTrackingRange(12).build("rmodded:galleon"));
    static final DeferredItem<ShipItem> SMALL=ITEMS.register("sloop",()->new ShipItem(SLOOP));
    static final DeferredItem<ShipItem> LARGE=ITEMS.register("galleon",()->new ShipItem(GALLEON));

    public static void init(IEventBus bus, ModContainer container) {
        TYPES.register(bus);
        ITEMS.register(bus);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(Equipment::fish);
    }

    // Vanilla Boat buoyancy assumes a shallow vanilla hull. Our enlarged collision boxes
    // need a separate surface reference; do not let the hull height determine draft.
    static void floatHull(Boat boat) {
        if(!boat.isControlledByLocalInstance()) return;
        var level=boat.level();
        var pos=boat.blockPosition().mutable();
        int start=pos.getY();
        double surface=Double.NaN;
        for(int y=start-1;y<=Math.min(start+12,level.getMaxBuildHeight()-1);y++) {
            pos.setY(y);
            if(y<level.getMinBuildHeight()) continue;
            var fluid=level.getFluidState(pos);
            if(fluid.is(net.minecraft.tags.FluidTags.WATER)) {
                surface=y+fluid.getHeight(level,pos);
            } else if(!Double.isNaN(surface)) break;
            else if(y>=start) break;
        }
        if(Double.isNaN(surface)) return;
        double correction=net.minecraft.util.Mth.clamp(surface-0.18-boat.getY(),-0.30,0.40);
        boat.move(MoverType.SELF,new Vec3(0,correction,0));
        var velocity=boat.getDeltaMovement();
        boat.setDeltaMovement(velocity.x,0,velocity.z);
        boat.fallDistance=0;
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
