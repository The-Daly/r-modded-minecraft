package com.rmodded.creatures;

import net.minecraft.network.syncher.*;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public final class SkyHunter extends Monster {
    private static final EntityDataAccessor<Boolean> STONE =
            SynchedEntityData.defineId(SkyHunter.class,EntityDataSerializers.BOOLEAN);
    private int cooldown;

    public SkyHunter(EntityType<? extends SkyHunter> type,Level world) {
        super(type,world);
        moveControl=new FlyingMoveControl(this,30,true);
        setNoGravity(true);
        xpReward=8;
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(STONE,false);
    }
    public boolean statue() { return entityData.get(STONE); }
    @Override protected PathNavigation createNavigation(Level world) {
        return new FlyingPathNavigation(this,world);
    }
    @Override protected void registerGoals() {
        goalSelector.addGoal(2,new WaterAvoidingRandomFlyingGoal(this,0.8));
        targetSelector.addGoal(1,new NearestAttackableTargetGoal<>(this,Player.class,true));
    }
    @Override public boolean causeFallDamage(float distance,float multiplier,net.minecraft.world.damagesource.DamageSource source) {
        return false;
    }
    @Override public void tick() {
        if(!level().isClientSide) updateStone(level().isDay() && level().canSeeSky(blockPosition()));
        super.tick();
    }
    void updateStone(boolean exposedDaylight) {
        boolean stone=getType()==CreaturesModule.GARGOYLE.get() && exposedDaylight;
        if(stone!=statue()) {
            entityData.set(STONE,stone);
            getNavigation().stop();
            setTarget(null);
            setDeltaMovement(0,0,0);
        }
        setNoGravity(!stone);
    }
    @Override protected boolean isImmobile() { return statue() || super.isImmobile(); }
    @Override protected void customServerAiStep() {
        super.customServerAiStep();
        if(cooldown>0) cooldown--;
        var target=getTarget();
        if(statue() || target==null || !target.isAlive()) return;
        getLookControl().setLookAt(target,30,30);
        boolean wisp=getType()==CreaturesModule.WISP.get();
        double range=distanceToSqr(target);
        if(tickCount%10==0) {
            if(wisp && range<110 && hasLineOfSight(target)) getNavigation().stop();
            else getNavigation().moveTo(target.getX(),target.getY()+(wisp?2:0),target.getZ(),1.1);
        }
        if(cooldown>0 || !hasLineOfSight(target)) return;
        if(wisp && range<196) {
            var shot=new Pebble(this,true);
            shot.shoot(target.getX()-getX(),target.getY(0.5)-shot.getY()+Math.sqrt(range)*0.12,
                    target.getZ()-getZ(),1.4F,3F);
            level().addFreshEntity(shot);
            playSound(SoundEvents.BLAZE_SHOOT,0.6F,1.5F);
            cooldown=50;
        } else if(!wisp && range<4) {
            doHurtTarget(target);
            cooldown=30;
        }
    }
}
