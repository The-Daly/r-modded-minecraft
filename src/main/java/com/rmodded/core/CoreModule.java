package com.rmodded.core;

import com.rmodded.RModded;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Shared pieces every module may use: the creative tab lists every item in the rmodded namespace. */
public final class CoreModule {
    private CoreModule() {}

    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, RModded.MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.rmodded"))
            .icon(() -> {
                var icon = BuiltInRegistries.ITEM.get(RModded.id("ghost_pepper"));
                return new ItemStack(icon == Items.AIR ? Items.MAGMA_BLOCK : icon);
            })
            .displayItems((params, output) -> BuiltInRegistries.ITEM.entrySet().stream()
                    .filter(e -> e.getKey().location().getNamespace().equals(RModded.MODID))
                    .sorted(java.util.Comparator.comparing(e -> e.getKey().location().getPath()))
                    .forEach(e -> output.accept(e.getValue())))
            .build());

    public static void init(IEventBus modBus, ModContainer container) {
        TABS.register(modBus);
    }
}
