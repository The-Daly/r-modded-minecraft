package com.rmodded.bosses;

import com.rmodded.RModded;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.*;

/** Legends & Dungeons: shared boss framework, arenas and rewards. */
public final class BossesModule {
    private BossesModule() {}
    private static final DeferredRegister<EntityType<?>> TYPES=DeferredRegister.create(Registries.ENTITY_TYPE,RModded.MODID);
    private static final DeferredRegister<StructureType<?>> SITES=DeferredRegister.create(Registries.STRUCTURE_TYPE,RModded.MODID);
    private static final DeferredRegister<StructurePieceType> PIECES=DeferredRegister.create(Registries.STRUCTURE_PIECE,RModded.MODID);
    private static final DeferredRegister.Items ITEMS=DeferredRegister.createItems(RModded.MODID);

    public static final DeferredHolder<EntityType<?>,EntityType<HollowGuardian>> HOLLOW_GUARDIAN=TYPES.register("hollow_guardian",()->
        EntityType.Builder.of(HollowGuardian::new,MobCategory.MONSTER).sized(1.3F,3.4F).clientTrackingRange(10).fireImmune().build("rmodded:hollow_guardian"));
    static final DeferredHolder<StructureType<?>,StructureType<Temple>> TEMPLE_TYPE=SITES.register("forest_temple",()->()->Temple.CODEC);
    static final DeferredHolder<StructurePieceType,StructurePieceType> TEMPLE_PIECE=PIECES.register("temple_piece",()->(ctx,tag)->new TemplePiece(tag));
    /** Signature trophy: no function, proof of the kill. */
    public static final DeferredItem<Item> HOLLOW_HEART=ITEMS.register("hollow_heartwood",()->new Item(new Item.Properties().rarity(Rarity.EPIC).stacksTo(16).fireResistant()));

    public static void init(IEventBus modBus,ModContainer container) {
        TYPES.register(modBus);
        SITES.register(modBus);
        PIECES.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener(BossesModule::attributes);
    }
    private static void attributes(EntityAttributeCreationEvent event) {
        event.put(HOLLOW_GUARDIAN.get(),Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH,300).add(Attributes.ARMOR,8)
            .add(Attributes.ATTACK_DAMAGE,8).add(Attributes.MOVEMENT_SPEED,0.24).add(Attributes.FOLLOW_RANGE,32)
            .add(Attributes.KNOCKBACK_RESISTANCE,0.85).add(Attributes.ATTACK_KNOCKBACK,1.2).build());
    }
}
