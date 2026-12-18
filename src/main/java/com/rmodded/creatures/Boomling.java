package com.rmodded.creatures;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public final class Boomling extends Monster {
    private int fuse;
    public Boomling(EntityType<? extends Boomling> type, Level level) {
        super(type,level);
        xpReward=4;
    }
    @Override protected void registerGoals() {
        goalSelector.addGoal(0,new FloatGoal(this));
        goalSelector.addGoal(2,new WaterAvoidingRandomStrollGoal(this,0.8));
        goalSelector.addGoal(3,new LookAtPlayerGoal(this,Player.class,8));
        targetSelector.addGoal(1,new NearestAttackableTargetGoal<>(this,Player.class,true));
    }
    @Override protected void customServerAiStep() {
        super.customServerAiStep();
        var target=getTarget();
        if(target==null || !target.isAlive() || !hasLineOfSight(target)) {
            fuse=0;
            return;
        }
        getLookControl().setLookAt(target);
        if(distanceToSqr(target)>6.25) {
            fuse=0;
            if(tickCount%5==0) getNavigation().moveTo(target,1.2);
            return;
        }
        getNavigation().stop();
        if(fuse++==0) playSound(SoundEvents.TNT_PRIMED,0.9F,1.4F);
        ((ServerLevel)level()).sendParticles(ParticleTypes.SMOKE,getX(),getY()+1.2,getZ(),2,0.05,0.05,0.05,0);
        if(fuse>=30) detonate();
    }
    void detonate() {
        if(level().isClientSide || isRemoved()) return;
        level().explode(this,getX(),getY(),getZ(),1.6F,Level.ExplosionInteraction.NONE);
        discard();
    }
}
