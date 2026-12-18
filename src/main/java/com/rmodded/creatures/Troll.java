package com.rmodded.creatures;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public final class Troll extends Monster {
    public Troll(EntityType<? extends Troll> type, Level level) {
        super(type,level);
        xpReward=12;
    }
    @Override protected void registerGoals() {
        goalSelector.addGoal(0,new FloatGoal(this));
        goalSelector.addGoal(1,new MeleeAttackGoal(this,1.1,true));
        goalSelector.addGoal(2,new WaterAvoidingRandomStrollGoal(this,0.8));
        goalSelector.addGoal(3,new LookAtPlayerGoal(this,Player.class,10));
        targetSelector.addGoal(1,new HurtByTargetGoal(this));
        targetSelector.addGoal(2,new NearestAttackableTargetGoal<>(this,Player.class,true));
    }
    @Override protected void customServerAiStep() {
        super.customServerAiStep();
        if(tickCount%40==0 && tickCount-getLastHurtByMobTimestamp()>=100 && !isOnFire() && getHealth()<getMaxHealth())
            heal(2);
    }
}
