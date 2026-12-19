package com.rmodded.towns;

import java.util.UUID;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;

/** Stable cosmetic choice; no entity data, new profession, or save format. */
final class CivilianWardrobe {
    static int role(VillagerProfession p) {
        if (p == VillagerProfession.FARMER || p == VillagerProfession.FISHERMAN || p == VillagerProfession.SHEPHERD) return 0;
        if (p == VillagerProfession.ARMORER || p == VillagerProfession.TOOLSMITH ||
                p == VillagerProfession.WEAPONSMITH || p == VillagerProfession.MASON) return 1;
        if (p == VillagerProfession.CLERIC) return 3;
        if (p == VillagerProfession.NITWIT) return 4;
        if (p == VillagerProfession.NONE) return 5;
        return 2;
    }
    static int kit(VillagerProfession p, UUID id) {
        return role(p)*3 + Math.floorMod(id.hashCode(),3);
    }
    static int kit(Villager v) { return kit(v.getVillagerData().getProfession(),v.getUUID()); }
}
