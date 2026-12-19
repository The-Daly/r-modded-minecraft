package com.rmodded.creatures;

import com.rmodded.RModded;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.MobSpawnType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;

/** Keep the external scientist rare without removing eggs, commands or existing mobs. */
@EventBusSubscriber(modid=RModded.MODID)
public final class CreepTuning {
    private CreepTuning() {}
    public static boolean rejectScientist(String id,MobSpawnType reason,int roll) {
        return id.equals("morecreeps:evil_scientist") &&
            (reason==MobSpawnType.NATURAL || reason==MobSpawnType.CHUNK_GENERATION) && roll!=0;
    }
    @SubscribeEvent public static void spawn(FinalizeSpawnEvent event) {
        String id=BuiltInRegistries.ENTITY_TYPE.getKey(event.getEntity().getType()).toString();
        if(id.equals("morecreeps:evil_scientist") &&
            rejectScientist(id,event.getSpawnType(),event.getEntity().getRandom().nextInt(12)))
            event.setSpawnCancelled(true);
    }
}
