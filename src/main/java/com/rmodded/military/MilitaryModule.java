package com.rmodded.military;

import com.rmodded.RModded;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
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
    private static final DeferredRegister<StructureType<?>> SITES = DeferredRegister.create(Registries.STRUCTURE_TYPE, RModded.MODID);
    private static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, RModded.MODID);
    static final DeferredHolder<StructureType<?>, StructureType<Outpost>> TYPE = SITES.register("outpost", () -> () -> Outpost.CODEC);
    static final DeferredHolder<StructurePieceType, StructurePieceType> PIECE = PIECES.register("camp", () -> (context,tag) -> new Camp(tag));
    static final DeferredHolder<StructureType<?>, StructureType<Headquarters>> HQ_TYPE = SITES.register("headquarters", () -> () -> Headquarters.CODEC);
    static final DeferredHolder<StructurePieceType, StructurePieceType> HQ_PIECE = PIECES.register("hq_compound", () -> (context,tag) -> new Compound(tag));

    private static final ModConfigSpec.Builder CONFIG=new ModConfigSpec.Builder();
    static final ModConfigSpec.DoubleValue WILD=CONFIG.defineInRange("wildernessChancePerMinute",0.08,0,1);
    static final ModConfigSpec.DoubleValue TOWN=CONFIG.defineInRange("townChancePerMinute",0.14,0,1);
    static final ModConfigSpec.IntValue PRICE=CONFIG.defineInRange("bribeMoney",3,1,64);

    // Opt-in until expanded encounter placement and multiplayer validation are complete.
    static final ModConfigSpec.BooleanValue EXPANDED_PATROLS=CONFIG.define("expandedPatrols",false);
    static final ModConfigSpec.IntValue COMMAND_PERCENT=CONFIG.defineInRange("commandPatrolPercent",10,0,100);

    // Only newly registered expanded hostile command patrols receive a budget.
    static final ModConfigSpec.BooleanValue REINFORCEMENTS=CONFIG.define("reinforcementsEnabled",false);
    static final ModConfigSpec.IntValue COMMAND_BUDGET=CONFIG.defineInRange("commandReinforcementBudget",8,0,40);
    static final ModConfigSpec.IntValue WAVE_SIZE=CONFIG.defineInRange("reinforcementWaveSize",4,1,8);
    static final ModConfigSpec.IntValue WAVE_COOLDOWN=CONFIG.defineInRange("reinforcementCooldownTicks",600,200,6000);
    static final ModConfigSpec.IntValue LOCAL_CAP=CONFIG.defineInRange("reinforcementLocalPopulationCap",24,8,64);

    public static net.minecraft.world.level.levelgen.structure.StructurePiece preview(net.minecraft.core.BlockPos center,boolean fort,long plan) {
        return new Camp(center,fort,plan);
    }
    public static net.minecraft.world.level.levelgen.structure.StructurePiece previewHeadquarters(net.minecraft.core.BlockPos center,long plan) {
        return new Compound(center,plan);
    }
    public static void init(IEventBus modBus,ModContainer container) {
        TYPES.register(modBus);
        com.rmodded.guns.Arsenal.init(modBus);
        SITES.register(modBus);
        PIECES.register(modBus);
        modBus.addListener(MilitaryModule::attributes);
        container.registerConfig(ModConfig.Type.SERVER,CONFIG.build(),"rmodded-military-server.toml");
        NeoForge.EVENT_BUS.addListener(Patrols::tick);
    }
    private static void attributes(EntityAttributeCreationEvent event) {
        event.put(MARINE.get(),Mob.createMobAttributes().add(Attributes.MAX_HEALTH,20).add(Attributes.ARMOR,7)
            .add(Attributes.MOVEMENT_SPEED,0.29).add(Attributes.FOLLOW_RANGE,24)
            .add(Attributes.ATTACK_DAMAGE,1).build());
    }
}

