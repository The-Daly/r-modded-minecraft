package com.rmodded.military;

import com.rmodded.guns.Arsenal;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;

/** Role loadouts per known faction. Unknown identities keep the legacy kit. */
final class FactionEquipment {
    private FactionEquipment() {}

    static Item primary(ResourceLocation faction, MarineRole role, Marine.Mood mood, int legacyKit) {
        if (MarineFaction.RUSSIAN.equals(faction)) return switch (role) {
            case RIFLEMAN -> Arsenal.AK47.get();
            case SCOUT -> Arsenal.AK74U.get();
            case MARKSMAN -> Arsenal.M14.get();
            case SNIPER -> Arsenal.SNIPER.get();
            case HEAVY_GUNNER -> Arsenal.M60.get();
            case ELITE_GUARD -> Arsenal.AK74U.get();
            case OFFICER -> Arsenal.DEAGLE.get();
        };
        if (MarineFaction.FREE_COMPANY.equals(faction)) return switch (role) {
            case RIFLEMAN -> Arsenal.AK47.get();
            case SCOUT -> Arsenal.UMP.get();
            case MARKSMAN -> Arsenal.RIFLE.get();
            case SNIPER -> Arsenal.SNIPER.get();
            case HEAVY_GUNNER -> Arsenal.SCATTER.get();
            case ELITE_GUARD -> Arsenal.M16.get();
            case OFFICER -> Arsenal.DEAGLE.get();
        };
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
