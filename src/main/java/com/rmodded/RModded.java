package com.rmodded;

import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;

/**
 * Entry point.  Each feature lives in its own package with a {@code XxxModule.init(...)} method that
 * creates that module's own DeferredRegisters and configs.  Client code uses
 * {@code @EventBusSubscriber(value = Dist.CLIENT)} classes inside the module package.
 */
@Mod(RModded.MODID)
public final class RModded {
    public static final String MODID = "rmodded";
    public static final Logger LOGGER = LogUtils.getLogger();

    public RModded(IEventBus modBus, ModContainer container) {
        com.rmodded.core.CoreModule.init(modBus, container);
        com.rmodded.volcano.VolcanoModule.init(modBus, container);
        com.rmodded.creatures.CreaturesModule.init(modBus, container);
        com.rmodded.ships.ShipsModule.init(modBus, container);
        com.rmodded.weather.WeatherModule.init(modBus, container);
        com.rmodded.military.MilitaryModule.init(modBus, container);
        com.rmodded.peppers.PeppersModule.init(modBus, container);
        com.rmodded.towns.TownsModule.init(modBus, container);
        com.rmodded.guide.GuideModule.init(modBus, container);
        com.rmodded.casino.CasinoModule.init(modBus, container);
        com.rmodded.bosses.BossesModule.init(modBus, container);
        com.rmodded.mutations.MutationsModule.init(modBus, container);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }
}
