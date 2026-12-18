package com.rmodded.military;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.RandomSource;

/** Preview roster generator; does not spawn entities. */
final class PatrolComposition {
    private PatrolComposition() {}

    static List<MarineRole> create(PatrolVariant variant, RandomSource random) {
        int count=variant.minimum+random.nextInt(variant.maximum-variant.minimum+1);
        var roles=new ArrayList<MarineRole>(count);
        if(variant.officer) roles.add(MarineRole.OFFICER);
        roles.add(MarineRole.RIFLEMAN);
        roles.add(MarineRole.SCOUT);
        var pool=new MarineRole[]{MarineRole.RIFLEMAN,MarineRole.RIFLEMAN,MarineRole.SCOUT,MarineRole.MARKSMAN};
        while(roles.size()<count) roles.add(pool[random.nextInt(pool.length)]);
        return List.copyOf(roles);
    }
}
