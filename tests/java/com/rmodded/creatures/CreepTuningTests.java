package com.rmodded.creatures;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.MobSpawnType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("rmodded")
@PrefixGameTestTemplate(false)
public class CreepTuningTests {
    @GameTest(template="empty",templateNamespace="rmodded")
    public static void scientistRarity(GameTestHelper h) {
        int accepted=0;
        for(int i=0;i<12;i++) {
            if(!CreepTuning.rejectScientist("morecreeps:evil_scientist",MobSpawnType.NATURAL,i)) accepted++;
            h.assertTrue(!CreepTuning.rejectScientist("morecreeps:evil_scientist",MobSpawnType.SPAWN_EGG,i),"Egg rejected");
            h.assertTrue(!CreepTuning.rejectScientist("morecreeps:hotdog",MobSpawnType.NATURAL,i),"Other mob rejected");
        }
        h.assertTrue(accepted==1,"Wrong rarity");
        System.out.println("Morecreeps sound events: "+BuiltInRegistries.SOUND_EVENT.keySet().stream()
            .filter(id->id.getNamespace().equals("morecreeps")).sorted().toList());
        h.succeed();
    }
}
