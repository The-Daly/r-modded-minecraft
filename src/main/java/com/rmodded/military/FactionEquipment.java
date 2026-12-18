package com.rmodded.military;

import com.rmodded.guns.Arsenal;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;

/** Preview profile. Activation is deferred until spawning and visual integration are tested. */
final class FactionEquipment {
    private FactionEquipment() {}

    static Item primary(ResourceLocation faction, MarineRole role, Marine.Mood mood, int legacyKit) {
        if (!Marine.AMERICAN.equals(faction)) return Marine.loadout(mood,legacyKit);
        return switch (role) {
            case RIFLEMAN -> Arsenal.M16.get();
            case SCOUT -> Arsenal.UMP.get();
            case MARKSMAN -> Arsenal.M14.get();
            case SNIPER -> Arsenal.SNIPER.get();
            case HEAVY_GUNNER -> Arsenal.M249.get();
            case ELITE_GUARD -> Arsenal.RIFLE.get();
            case OFFICER -> Arsenal.GLOCK.get();
        };
    }
}
