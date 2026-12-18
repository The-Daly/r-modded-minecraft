package com.rmodded.creatures;

import com.rmodded.RModded;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.event.entity.*;
import net.neoforged.neoforge.registries.*;

public final class CreaturesModule {
    private CreaturesModule() {}
    private static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(Registries.ENTITY_TYPE,RModded.MODID);
    public static final DeferredHolder<EntityType<?>,EntityType<Boomling>> BOOMLING = TYPES.register("boomling",
        () -> EntityType.Builder.of(Boomling::new,MobCategory.MONSTER).sized(0.56F,1.05F).build("rmodded:boomling"));
    public static final DeferredHolder<EntityType<?>,EntityType<Troll>> TROLL = TYPES.register("troll",
        () -> EntityType.Builder.of(Troll::new,MobCategory.MONSTER).sized(1.35F,2.35F).build("rmodded:troll"));

    public static final DeferredHolder<EntityType<?>,EntityType<Pebble>> PEBBLE = TYPES.register("pebble",
        () -> EntityType.Builder.<Pebble>of(Pebble::new,MobCategory.MISC).sized(0.25F,0.25F).clientTrackingRange(4).updateInterval(10).build("rmodded:pebble"));

    public static final DeferredHolder<EntityType<?>,EntityType<Gremlin>> GREMLIN = TYPES.register("gremlin",
        () -> EntityType.Builder.<Gremlin>of(Gremlin::new,MobCategory.MONSTER).sized(0.45F,0.95F).build("rmodded:gremlin"));

    public static final DeferredHolder<EntityType<?>,EntityType<Gnome>> FOREST = TYPES.register("forest_gnome",
        () -> EntityType.Builder.<Gnome>of(Gnome::new,MobCategory.MONSTER).sized(0.5F,1F).build("rmodded:forest_gnome"));

    public static final DeferredHolder<EntityType<?>,EntityType<Gnome>> MAGMA = TYPES.register("magma_gnome",
        () -> EntityType.Builder.<Gnome>of(Gnome::new,MobCategory.MONSTER).sized(0.5F,1F).fireImmune().build("rmodded:magma_gnome"));

    public static final DeferredHolder<EntityType<?>,EntityType<SkyHunter>> WISP = TYPES.register("ember_wisp",
        () -> EntityType.Builder.<SkyHunter>of(SkyHunter::new,MobCategory.MONSTER).sized(0.6F,0.75F).fireImmune().build("rmodded:ember_wisp"));

    public static final DeferredHolder<EntityType<?>,EntityType<SkyHunter>> GARGOYLE = TYPES.register("gargoyle",
        () -> EntityType.Builder.<SkyHunter>of(SkyHunter::new,MobCategory.MONSTER).sized(0.9F,1.6F).build("rmodded:gargoyle"));

    public static void init(IEventBus modBus, ModContainer container) {
        TYPES.register(modBus);
        modBus.addListener(CreaturesModule::attributes);
        modBus.addListener(CreaturesModule::spawns);
    }

    private static void attributes(EntityAttributeCreationEvent event) {
        event.put(GREMLIN.get(),Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH,12)
            .add(Attributes.MOVEMENT_SPEED,0.33).add(Attributes.ATTACK_DAMAGE,2).build());
        event.put(FOREST.get(),Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH,14)
            .add(Attributes.MOVEMENT_SPEED,0.22).add(Attributes.ATTACK_DAMAGE,2).build());
        event.put(MAGMA.get(),Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH,16)
            .add(Attributes.MOVEMENT_SPEED,0.23).add(Attributes.ATTACK_DAMAGE,3).build());
        event.put(WISP.get(),Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH,12)
            .add(Attributes.MOVEMENT_SPEED,0.24).add(Attributes.ATTACK_DAMAGE,3).add(Attributes.FLYING_SPEED,0.35).build());
        event.put(GARGOYLE.get(),Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH,30)
            .add(Attributes.MOVEMENT_SPEED,0.25).add(Attributes.ATTACK_DAMAGE,5).add(Attributes.FLYING_SPEED,0.35).build());
        event.put(BOOMLING.get(),Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH,10)
            .add(Attributes.MOVEMENT_SPEED,0.30).add(Attributes.ATTACK_DAMAGE,1).build());
        event.put(TROLL.get(),Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH,50)
            .add(Attributes.MOVEMENT_SPEED,0.19).add(Attributes.KNOCKBACK_RESISTANCE,0.7)
            .add(Attributes.ATTACK_DAMAGE,8).build());
    }

    private static void spawns(RegisterSpawnPlacementsEvent event) {
        volcanoSpawn(event,BOOMLING.get());
        volcanoSpawn(event,MAGMA.get());
        volcanoSpawn(event,WISP.get());
        for(var type : java.util.List.<EntityType<? extends Monster>>of(TROLL.get(),GREMLIN.get(),FOREST.get(),GARGOYLE.get()))
            event.register(type,SpawnPlacementTypes.ON_GROUND,Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Monster::checkMonsterSpawnRules,RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }

    private static <T extends Monster> void volcanoSpawn(RegisterSpawnPlacementsEvent event, EntityType<T> mobType) {
        event.register(mobType,SpawnPlacementTypes.ON_GROUND,Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
            (type,world,reason,pos,random)->{
                var volcano=world.registryAccess().registryOrThrow(Registries.STRUCTURE).get(RModded.id("volcano"));
                if(volcano!=null && world.getLevel().structureManager().getStructureAt(pos,volcano).isValid())
                    return Monster.checkAnyLightMonsterSpawnRules(type,world,reason,pos,random);
                return Monster.checkMonsterSpawnRules(type,world,reason,pos,random);
            },RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }
}
