package com.rmodded.guide;

import com.rmodded.RModded;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

public final class GuideModule {
    private GuideModule() {}
    /** Actual lab placement piece for the opt-in Superflat inspection gallery. */
    public static net.minecraft.world.level.levelgen.structure.StructurePiece previewLaboratory(net.minecraft.core.BlockPos center,long seed) {
        return new LabSite(center,seed);
    }

    private static final net.neoforged.neoforge.registries.DeferredRegister<net.minecraft.world.level.levelgen.structure.StructureType<?>> SITES =
        net.neoforged.neoforge.registries.DeferredRegister.create(net.minecraft.core.registries.Registries.STRUCTURE_TYPE, RModded.MODID);
    private static final net.neoforged.neoforge.registries.DeferredRegister<net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType> PIECES =
        net.neoforged.neoforge.registries.DeferredRegister.create(net.minecraft.core.registries.Registries.STRUCTURE_PIECE, RModded.MODID);
    static final net.neoforged.neoforge.registries.DeferredHolder<net.minecraft.world.level.levelgen.structure.StructureType<?>, net.minecraft.world.level.levelgen.structure.StructureType<Laboratory>> LAB_TYPE =
        SITES.register("laboratory", () -> () -> Laboratory.CODEC);
    static final net.neoforged.neoforge.registries.DeferredHolder<net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType, net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType> LAB_PIECE =
        PIECES.register("lab_site", () -> (context, tag) -> new LabSite(tag));

    public static void init(IEventBus modBus, ModContainer container) {
        SITES.register(modBus);
        PIECES.register(modBus);
        NeoForge.EVENT_BUS.addListener(GuideModule::join);
    }

    private static void join(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        String item = "patchouli:guide_book";
        if (!BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse(item))) return;
        CompoundTag data = player.getPersistentData();
        CompoundTag saved = data.getCompound(Player.PERSISTED_NBT_TAG);
        if (saved.getBoolean("rmodded_guide")) return;
        CompoundTag tag = new CompoundTag(), components = new CompoundTag();
        tag.putString("id", item);
        tag.putInt("count", 1);
        components.putString("patchouli:book", "rmodded:guide");
        tag.put("components", components);
        ItemStack.parse(player.registryAccess(), tag).ifPresent(stack -> {
            if (!player.addItem(stack)) return; // retry next login if full
            saved.putBoolean("rmodded_guide", true);
            data.put(Player.PERSISTED_NBT_TAG, saved);
        });
    }
}
