package com.rmodded.creatures;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("rmodded")
@PrefixGameTestTemplate(false)
public class CreatureTests {
    @GameTest(template="empty",templateNamespace="rmodded")
    public static void safeBlast(GameTestHelper h) {
        var mob=h.spawn(CreaturesModule.BOOMLING.get(),1,1,1);
        var glass=new BlockPos(1,1,2);
        h.setBlock(glass,Blocks.GLASS);
        mob.detonate();
        h.assertTrue(mob.isRemoved(),"Boomling survived blast");
        h.assertBlockPresent(Blocks.GLASS,glass);
        h.succeed();
    }

    @GameTest(template="empty",templateNamespace="rmodded")
    public static void trollHealing(GameTestHelper h) {
        var troll=CreaturesModule.TROLL.get().create(h.getLevel());
        h.assertTrue(troll!=null && troll.getMaxHealth()==50F,"Troll health mismatch");
        troll.setHealth(32);
        troll.tickCount=40;
        troll.customServerAiStep();
        h.assertTrue(troll.getHealth()==32,"Troll healed too early");
        troll.tickCount=120;
        troll.customServerAiStep();
        h.assertTrue(troll.getHealth()==34,"Troll did not heal");
        troll.igniteForSeconds(3);
        troll.tickCount=160;
        troll.customServerAiStep();
        h.assertTrue(troll.getHealth()==34,"Burning troll regenerated");
        h.succeed();
    }

    @GameTest(template="empty",templateNamespace="rmodded")
    public static void stolenFood(GameTestHelper h) {
        var player=h.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        var bread=net.minecraft.world.item.Items.BREAD;
        player.getInventory().setItem(2,new net.minecraft.world.item.ItemStack(bread,4));
        var thief=h.spawn(CreaturesModule.GREMLIN.get(),1,1,1);
        thief.steal(player);
        thief.steal(player);
        h.assertTrue(player.getInventory().countItem(bread)==3 && thief.getMainHandItem().is(bread),"Incorrect theft count");
        var data=thief.saveWithoutId(new net.minecraft.nbt.CompoundTag());
        thief.discard();
        var restored=CreaturesModule.GREMLIN.get().create(h.getLevel());
        restored.load(data);
        h.getLevel().addFreshEntity(restored);
        h.assertTrue(restored.isPersistenceRequired(),"Thief could despawn");
        restored.hurt(restored.damageSources().genericKill(),100F);
        h.assertItemEntityCountIs(bread,new BlockPos(1,1,1),2,1);
        h.succeed();
    }

    @GameTest(template="empty",templateNamespace="rmodded")
    public static void pebbles(GameTestHelper h) {
        var forest=h.spawn(CreaturesModule.FOREST.get(),0,1,0);
        var magma=h.spawn(CreaturesModule.MAGMA.get(),1,1,0);
        var victim=h.spawn(net.minecraft.world.entity.EntityType.COW,1,1,1);
        h.assertTrue(!forest.fiery() && magma.fiery() && magma.fireImmune(),"Wrong gnome type");
        var first=new Pebble(forest,forest.fiery());
        first.onHit(new net.minecraft.world.phys.EntityHitResult(victim));
        h.assertTrue(victim.getHealth()==8 && !victim.isOnFire(),"Forest pebble damage");
        victim.invulnerableTime=0;
        new Pebble(magma,magma.fiery()).onHit(new net.minecraft.world.phys.EntityHitResult(victim));
        h.assertTrue(victim.getHealth()==4 && victim.isOnFire(),"Fiery pebble damage");
        var pos=new BlockPos(2,1,1);
        h.setBlock(pos,Blocks.OAK_PLANKS);
        var hit=h.absolutePos(pos);
        new Pebble(magma,true).onHit(new net.minecraft.world.phys.BlockHitResult(hit.getCenter(),
                net.minecraft.core.Direction.UP,hit,false));
        h.assertBlockPresent(Blocks.OAK_PLANKS,pos);
        h.assertBlockPresent(Blocks.AIR,pos.above());
        h.succeed();
    }

    @GameTest(template="empty",templateNamespace="rmodded")
    public static void skyHunters(GameTestHelper h) {
        var gargoyle=h.spawn(CreaturesModule.GARGOYLE.get(),0,1,0);
        var wisp=h.spawn(CreaturesModule.WISP.get(),2,1,0);
        gargoyle.updateStone(true);
        wisp.updateStone(true);
        h.assertTrue(gargoyle.statue() && !gargoyle.isNoGravity(),"Gargoyle did not land");
        h.assertTrue(!wisp.statue() && wisp.isNoGravity() && wisp.fireImmune(),"Wisp cannot hover");
        gargoyle.updateStone(false);
        h.assertTrue(!gargoyle.statue() && gargoyle.isNoGravity(),"Gargoyle did not wake");
        var target=h.spawn(net.minecraft.world.entity.EntityType.COW,2,1,2);
        wisp.setTarget(target);
        wisp.customServerAiStep();
        h.assertTrue(!h.getLevel().getEntitiesOfClass(Pebble.class,wisp.getBoundingBox().inflate(2),
                p->p.getOwner()==wisp).isEmpty(),"Wisp did not shoot");
        h.succeed();
    }
}
