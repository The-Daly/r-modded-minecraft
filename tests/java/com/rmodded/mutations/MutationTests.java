package com.rmodded.mutations;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("rmodded")
@PrefixGameTestTemplate(false)
public class MutationTests {
    @GameTest(template="empty",templateNamespace="rmodded")
    public static void contaminatedRegions(GameTestHelper h) {
        int contaminated=0, cells=0;
        for(int cx=-40;cx<40;cx++) for(int cz=-40;cz<40;cz++) {
            int x=cx*MutationsModule.CELL, z=cz*MutationsModule.CELL;
            boolean c=MutationsModule.contaminated(42L,x,z,8);
            h.assertTrue(c==MutationsModule.contaminated(42L,x+MutationsModule.CELL-1,z+17,8),"Region not uniform within a cell");
            h.assertTrue(c==MutationsModule.contaminated(42L,x,z,8),"Region not deterministic");
            if(c) contaminated++;
            cells++;
        }
        double share=contaminated/(double)cells;
        h.assertTrue(share>0.05 && share<0.11,"Contaminated share off: "+share);
        h.assertTrue(!MutationsModule.contaminated(42L,0,0,0) && MutationsModule.contaminated(42L,0,0,100),"Percent bounds ignored");
        h.succeed();
    }

    @GameTest(template="empty",templateNamespace="rmodded")
    public static void mutatedCreature(GameTestHelper h) {
        var level=h.getLevel();
        var zombie=EntityType.ZOMBIE.create(level);
        zombie.moveTo(h.absolutePos(new BlockPos(1,2,1)).getBottomCenter());
        h.assertTrue(MutationsModule.eligible(zombie),"Zombie should be eligible");
        float health=zombie.getMaxHealth();
        double scale=zombie.getAttributeValue(Attributes.SCALE);
        MutationsModule.mutate(zombie);
        MutationsModule.mutate(zombie);
        h.assertTrue(zombie.getTags().contains(MutationsModule.TAG),"Not tagged");
        h.assertTrue(Math.abs(zombie.getMaxHealth()-health*2)<0.01,"Health not doubled exactly once: "+zombie.getMaxHealth());
        h.assertTrue(zombie.getHealth()==zombie.getMaxHealth(),"Not healed to full");
        h.assertTrue(zombie.getAttributeValue(Attributes.SCALE)>scale*1.3,"Not larger");
        h.assertTrue(zombie.getCustomName()!=null,"Not named");
        h.assertTrue(!MutationsModule.eligible(zombie),"Mutated twice");
        var copy=EntityType.ZOMBIE.create(level);
        copy.load(zombie.saveWithoutId(new net.minecraft.nbt.CompoundTag()));
        h.assertTrue(copy.getTags().contains(MutationsModule.TAG) && Math.abs(copy.getMaxHealth()-zombie.getMaxHealth())<0.01,"Mutation lost on reload");
        var villager=EntityType.VILLAGER.create(level);
        h.assertTrue(!MutationsModule.eligible(villager),"Villagers must not mutate");
        var troll=com.rmodded.creatures.CreaturesModule.TROLL.get().create(level);
        h.assertTrue(troll==null || !MutationsModule.eligible(troll),"Modded creatures must not mutate");
        int peppers=0;
        var random=RandomSource.create(5L);
        for(int i=0;i<500;i++) for(var stack:MutationsModule.loot(random))
            if(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().endsWith("_pepper")) peppers++;
        h.assertTrue(peppers>230 && peppers<370,"Pepper drop rate off: "+peppers);
        h.succeed();
    }

    @GameTest(template="empty",templateNamespace="rmodded")
    public static void naturalSpawnHook(GameTestHelper h) {
        var level=h.getLevel();
        var pos=h.absolutePos(new BlockPos(1,2,1));
        double p=MutationsModule.chance(level,pos,true);
        h.assertTrue(p>=0 && p<=1,"Chance out of range");
        boolean region=MutationsModule.contaminated(level.getSeed(),pos.getX(),pos.getZ(),MutationsModule.REGION_PERCENT.get());
        h.assertTrue(p==(region?MutationsModule.REGION_CHANCE.get():MutationsModule.WILD_CHANCE.get()),"Wrong regional chance");
        // Spawner and command spawns are never mutated.
        var cow=EntityType.COW.create(level);
        cow.moveTo(pos.getBottomCenter());
        var event=new net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent(cow,level,pos.getX(),pos.getY(),pos.getZ(),
            level.getCurrentDifficultyAt(pos),MobSpawnType.SPAWNER,null,null);
        for(int i=0;i<50;i++) net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(event);
        h.assertTrue(!cow.getTags().contains(MutationsModule.TAG),"Spawner spawn mutated");
        h.succeed();
    }
}
