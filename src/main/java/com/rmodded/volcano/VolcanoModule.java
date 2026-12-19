package com.rmodded.volcano;

import com.rmodded.RModded;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.registries.*;

public final class VolcanoModule {
    private VolcanoModule() {}
    private static final DeferredRegister<net.minecraft.world.entity.EntityType<?>> ENTITIES =
        DeferredRegister.create(Registries.ENTITY_TYPE,RModded.MODID);
    static final DeferredHolder<net.minecraft.world.entity.EntityType<?>,net.minecraft.world.entity.EntityType<AshMarshal>> ASH_MARSHAL =
        ENTITIES.register("ash_marshal",()->net.minecraft.world.entity.EntityType.Builder
            .<AshMarshal>of(AshMarshal::new,net.minecraft.world.entity.MobCategory.MONSTER)
            .sized(0.8F,2.4F).fireImmune().clientTrackingRange(8).build("rmodded:ash_marshal"));
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(RModded.MODID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(RModded.MODID);
    private static final DeferredRegister<StructureType<?>> TYPES = DeferredRegister.create(Registries.STRUCTURE_TYPE, RModded.MODID);
    private static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, RModded.MODID);
    static final DeferredHolder<StructureType<?>, StructureType<Volcano>> TYPE =
            TYPES.register("volcano", () -> () -> Volcano.CODEC);
    static final DeferredHolder<StructurePieceType, StructurePieceType> PIECE =
            PIECES.register("cone", () -> (context, tag) -> new Cone(tag));
    static final DeferredBlock<Block> ORE = BLOCKS.register("cinderite_ore", () ->
            new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.DEEPSLATE_DIAMOND_ORE).lightLevel(state -> 5)));

    public static net.minecraft.world.level.levelgen.structure.StructurePiece preview(net.minecraft.core.BlockPos center) {
        return new Cone(center,66,0,0);
    }
    public static void init(IEventBus modBus, ModContainer container) {
        ENTITIES.register(modBus);
        modBus.addListener((net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent event)->
            event.put(ASH_MARSHAL.get(),net.minecraft.world.entity.monster.Zombie.createAttributes().build()));
        ITEMS.registerSimpleBlockItem(ORE);
        ITEMS.register("cinderite_ingot", () -> new Item(new Item.Properties().fireResistant()));
        ITEMS.register("cinderite_pickaxe", () -> new PickaxeItem(Tiers.DIAMOND, new Item.Properties()
                .fireResistant().attributes(PickaxeItem.createAttributes(Tiers.DIAMOND, 1F, -2.8F))));
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        TYPES.register(modBus);
        PIECES.register(modBus);
    }
}


