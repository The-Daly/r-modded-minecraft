package com.rmodded;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("rmodded")
@PrefixGameTestTemplate(false)
public class CreepsSpawnAudit {
    @GameTest(template="empty",templateNamespace="rmodded")
    public static void spawnCoverage(GameTestHelper h) {
        var biomes=h.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        var counts=new java.util.TreeMap<String,Integer>();
        var types=new java.util.TreeSet<String>();
        for(var id:biomes.keySet()) {
            var spawns=biomes.get(id).getMobSettings();
            int entries=0;
            for(var category:MobCategory.values()) {
                for(var row:spawns.getMobs(category).unwrap()) {
                    var key=BuiltInRegistries.ENTITY_TYPE.getKey(row.type);
                    if(!key.getNamespace().equals("morecreeps")) continue;
                    types.add(category+"="+key.getPath());
                    entries++;
                }
            }
            if(id.toString().equals("biomesoplenty:grassland") || id.toString().equals("terralith:steppe"))
                h.assertTrue(entries>=6,"Missing countryside mobs in "+id);
            counts.merge(id.getNamespace()+"/"+(entries==0?"empty":"present"),1,Integer::sum);
            if(entries==0 && id.getNamespace().equals("biomesoplenty") || id.getPath().equals("plains"))
                System.out.println("CREEPS_CHECK "+id+" entries="+entries);
        }
        for(String ns:new String[]{"biomesoplenty","terralith"})
            if(counts.containsKey(ns+"/empty")) h.assertTrue(counts.getOrDefault(ns+"/present",0)>0,"No spawn coverage in "+ns);
        System.out.println("CREEPS_CHECK "+counts+" types="+types);
        h.assertTrue(!biomes.keySet().isEmpty(),"Missing biome registry");
        h.succeed();
    }
}
