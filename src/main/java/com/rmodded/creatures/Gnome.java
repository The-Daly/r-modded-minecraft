package com.rmodded.creatures;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.*;
import net.minecraft.world.entity.monster.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public class Gnome extends Monster implements RangedAttackMob {
    public Gnome(EntityType<? extends Gnome> type, Level world) {
        super(type,world);
        xpReward=5;
    }
    boolean fiery() { return getType()!=CreaturesModule.FOREST.get(); }

    @Override protected void registerGoals() {
        goalSelector.addGoal(0,new FloatGoal(this));
        goalSelector.addGoal(1,new RangedAttackGoal(this,1.0,30,50,14F));
        goalSelector.addGoal(2,new WaterAvoidingRandomStrollGoal(this,0.8));
        goalSelector.addGoal(3,new LookAtPlayerGoal(this,Player.class,8));
        targetSelector.addGoal(1,new HurtByTargetGoal(this));
        if(fiery()) targetSelector.addGoal(2,new NearestAttackableTargetGoal<>(this,Player.class,true));
    }

    @Override public void performRangedAttack(LivingEntity target,float distance) {
        if(level().isClientSide || !hasLineOfSight(target)) return;
        var shot=new Pebble(this,fiery());
        double x=target.getX()-getX(), z=target.getZ()-getZ();
        shot.shoot(x,target.getY(0.45)-shot.getY()+Math.hypot(x,z)*0.14,z,1.25F,3F);
        level().addFreshEntity(shot);
        playSound(SoundEvents.SNOWBALL_THROW,0.8F,fiery()?0.75F:1.25F);
    }
}
