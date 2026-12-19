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

    private static final java.util.List<String> ORDER=java.util.List.of(
        "glock","desert_eagle","harrier","flintlock","ump45","ak74u","ak47","m16",
        "sentinel","musket","blunderbuss","m14","longwatch","m249","m60",
        "light_round","medium_round","heavy_round","fleet_round",
        "bowie","brass_knuckles","burst_grenade","smoke_bomb",
        "bell_pepper","jalapeno_pepper","frost_pepper","ghost_pepper","volcano_pepper","lucky_pepper",
        "bell_pepper_seeds","jalapeno_pepper_seeds","frost_pepper_seeds","ghost_pepper_seeds","volcano_pepper_seeds",
        "cinderite_ore","cinderite_ingot","cinderite_pickaxe","sloop","galleon");
    private static int rank(String path) {
        int i=ORDER.indexOf(path);
        return i<0?ORDER.size():i;
    }
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, RModded.MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.rmodded"))
            .icon(() -> {
                var icon = BuiltInRegistries.ITEM.get(RModded.id("ghost_pepper"));
                return new ItemStack(icon == Items.AIR ? Items.MAGMA_BLOCK : icon);
            })
            .displayItems((params, output) -> BuiltInRegistries.ITEM.entrySet().stream()
                    .filter(e -> e.getKey().location().getNamespace().equals(RModded.MODID))
                    .sorted(java.util.Comparator.<java.util.Map.Entry<net.minecraft.resources.ResourceKey<net.minecraft.world.item.Item>,net.minecraft.world.item.Item>>comparingInt(e -> rank(e.getKey().location().getPath()))
                        .thenComparing(e -> e.getKey().location().getPath()))
                    .forEach(e -> output.accept(e.getValue())))
            .build());

    public static void init(IEventBus modBus, ModContainer container) {
        TABS.register(modBus);
    }
}

