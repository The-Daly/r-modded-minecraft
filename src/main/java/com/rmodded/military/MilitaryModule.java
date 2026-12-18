package com.rmodded.military;

import com.rmodded.RModded;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.*;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.*;

public final class MilitaryModule {
    private MilitaryModule() {}
    private static final DeferredRegister<EntityType<?>> TYPES=DeferredRegister.create(Registries.ENTITY_TYPE,RModded.MODID);
    static final DeferredHolder<EntityType<?>,EntityType<Marine>> MARINE=TYPES.register("marine",()->
        EntityType.Builder.of(Marine::new,MobCategory.MONSTER).sized(0.6F,1.95F).clientTrackingRange(8).build("rmodded:marine"));
    private static final ModConfigSpec.Builder CONFIG=new ModConfigSpec.Builder();
    static final ModConfigSpec.DoubleValue WILD=CONFIG.defineInRange("wildernessChancePerMinute",0.08,0,1);
    static final ModConfigSpec.DoubleValue TOWN=CONFIG.defineInRange("townChancePerMinute",0.14,0,1);
    static final ModConfigSpec.IntValue PRICE=CONFIG.defineInRange("bribeMoney",3,1,64);

    public static void init(IEventBus modBus,ModContainer container) {
        TYPES.register(modBus);
        modBus.addListener(MilitaryModule::attributes);
        container.registerConfig(ModConfig.Type.SERVER,CONFIG.build(),"rmodded-military-server.toml");
        NeoForge.EVENT_BUS.addListener(Patrols::tick);
    }
    private static void attributes(EntityAttributeCreationEvent event) {
        event.put(MARINE.get(),Mob.createMobAttributes().add(Attributes.MAX_HEALTH,20)
            .add(Attributes.MOVEMENT_SPEED,0.29).add(Attributes.FOLLOW_RANGE,24)
            .add(Attributes.ATTACK_DAMAGE,1).build());
    }
}
