package com.rmodded.creatures;

import com.rmodded.RModded;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;

/** Filter the introductory announcement without muting creatures or unrelated mods. */
@EventBusSubscriber(modid=RModded.MODID,value=Dist.CLIENT)
public final class CreepAudio {
    private CreepAudio() {}
    @SubscribeEvent public static void sound(PlaySoundEvent event) {
        var sound=event.getSound();
        if(sound==null) return;
        var id=sound.getLocation();
        if(!id.getNamespace().equals("morecreeps")) return;
        var name=id.getPath();
        if(name.contains("welcome") || name.contains("intro") || name.contains("login"))
            event.setSound(null);
    }
}
