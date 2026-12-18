package com.rmodded.weather;

import com.rmodded.RModded;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.*;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.registries.*;

public final class WeatherModule {
    private WeatherModule() {}
    private static final DeferredRegister<EntityType<?>> TYPES=DeferredRegister.create(Registries.ENTITY_TYPE,RModded.MODID);
    private static DeferredHolder<EntityType<?>,EntityType<Funnel>> register(String name) {
        return TYPES.register(name,()->EntityType.Builder.of(Funnel::new,MobCategory.MISC)
            .sized(1,14).noSave().clientTrackingRange(8).build("rmodded:"+name));
    }
    static final DeferredHolder<EntityType<?>,EntityType<Funnel>> TWISTER=register("twister"), SPOUT=register("waterspout");
    private static final ModConfigSpec.Builder CONFIG=new ModConfigSpec.Builder();
    private static final ModConfigSpec.DoubleValue LAND=CONFIG.defineInRange("twisterChancePerMinute",0.025,0,1);
    private static final ModConfigSpec.DoubleValue WATER=CONFIG.defineInRange("waterspoutChancePerMinute",0.035,0,1);
    public static void init(IEventBus modBus, ModContainer container) {
        TYPES.register(modBus);
        container.registerConfig(ModConfig.Type.SERVER,CONFIG.build(),"rmodded-weather-server.toml");
        NeoForge.EVENT_BUS.addListener(WeatherModule::storm);
    }
    private static void storm(LevelTickEvent.Post event) {
        if(!(event.getLevel() instanceof ServerLevel level) || level.dimension()!=Level.OVERWORLD ||
           level.getGameTime()%1200!=0 || !level.isRaining()) return;
        var rng=level.random;
        for(var p:level.players()) {
            if(p.isSpectator()) continue;
            double angle=rng.nextDouble()*Math.PI*2;
            var column=p.blockPosition().offset((int)(36*Math.cos(angle)),0,(int)(36*Math.sin(angle)));
            if(!level.hasChunkAt(column)) continue;
            BlockPos pos=level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,column);
            if(!level.isRainingAt(pos)) continue;
            boolean water=level.getFluidState(pos.below()).is(FluidTags.WATER);
            if(!water && !level.isThundering()) continue;
            if(rng.nextDouble()>=(water?WATER:LAND).get()) continue;
            if(!level.getEntitiesOfClass(Funnel.class,new AABB(pos).inflate(128)).isEmpty()) continue;
            var funnel=(water?SPOUT:TWISTER).get().create(level);
            funnel.setPos(pos.getBottomCenter());
            level.addFreshEntity(funnel);
        }
    }
}
