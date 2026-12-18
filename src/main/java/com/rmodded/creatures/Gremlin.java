package com.rmodded.creatures;

import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public final class Gremlin extends Monster {
    public Gremlin(EntityType<? extends Gremlin> type, Level world) {
        super(type,world);
        xpReward=5;
    }

    @Override protected void registerGoals() {
        goalSelector.addGoal(0,new FloatGoal(this));
        goalSelector.addGoal(1,new AvoidEntityGoal<>(this,Player.class,
                p -> !getMainHandItem().isEmpty(),10F,1.15,1.3,p -> true));
        goalSelector.addGoal(2,new MeleeAttackGoal(this,1.1,false));
        goalSelector.addGoal(3,new WaterAvoidingRandomStrollGoal(this,0.8));
        targetSelector.addGoal(1,new NearestAttackableTargetGoal<>(this,Player.class,10,true,false,
                p -> getMainHandItem().isEmpty()));
    }

    @Override public boolean doHurtTarget(Entity target) {
        if(!super.doHurtTarget(target)) return false;
        if(target instanceof Player player && player.isAlive()) steal(player);
        return true;
    }

    void steal(Player player) {
        if(level().isClientSide || player.isCreative() || player.isSpectator() || !getMainHandItem().isEmpty()) return;
        var inventory=player.getInventory();
        for(int slot=0;slot<inventory.items.size();slot++) {
            var food=inventory.getItem(slot);
            if(food.isEmpty() || food.getFoodProperties(player)==null) continue;
            // Vanilla equipment handles stack components, save/load and death drops.
            setItemSlot(EquipmentSlot.MAINHAND,inventory.removeItem(slot,1));
            setGuaranteedDrop(EquipmentSlot.MAINHAND);
            setPersistenceRequired();
            inventory.setChanged();
            setTarget(null);
            getNavigation().stop();
            break;
        }
    }
}
