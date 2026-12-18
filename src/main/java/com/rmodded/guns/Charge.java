package com.rmodded.guns;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;

public final class Charge extends ThrowableItemProjectile {
    Charge(EntityType<? extends Charge> type,Level level) { super(type,level); }
    private Charge(LivingEntity owner) { super(Arsenal.CHARGE.get(),owner,owner.level()); }
    @Override protected Item getDefaultItem() { return Arsenal.FRAG.get(); }
    public static void launch(ServerLevel level,LivingEntity owner,ItemStack stack,Vec3 aim) {
        var shot=new Charge(owner);
        shot.setItem(stack.copyWithCount(1));
        shot.shoot(aim.x,aim.y+0.12,aim.z,1.05F,0.5F);
        level.addFreshEntity(shot);
    }
    @Override public void tick() {
        super.tick();
        if(!isRemoved() && tickCount>=60) burst(position());
    }
    @Override protected void onHit(HitResult hit) { burst(hit.getLocation()); }
    void burst(Vec3 point) {
        if(!(level() instanceof ServerLevel level) || isRemoved()) return;
        boolean smoke=getItem().is(Arsenal.SMOKE.get());
        level.sendParticles(smoke?ParticleTypes.CAMPFIRE_COSY_SMOKE:ParticleTypes.EXPLOSION,
            point.x,point.y,point.z,smoke?100:6,1,0.6,1,0.025);
        level.playSound(null,blockPosition(),smoke?SoundEvents.FIRE_EXTINGUISH:SoundEvents.GENERIC_EXPLODE.value(),SoundSource.PLAYERS,1,1);
        for(var victim:level.getEntitiesOfClass(LivingEntity.class,AABB.ofSize(point,8,8,8))) {
            if(victim.isSpectator() || victim.distanceToSqr(point)>16 || victim==getOwner()) continue;
            if(getOwner() instanceof Mob m && (!(victim instanceof Player p) || m.getTarget()!=p)) continue;
            if(getOwner() instanceof Player a && victim instanceof Player b && !a.canHarmPlayer(b)) continue;
            if(level.clip(new net.minecraft.world.level.ClipContext(point.lerp(victim.getEyePosition(),0.01),victim.getEyePosition(),
                    net.minecraft.world.level.ClipContext.Block.COLLIDER,net.minecraft.world.level.ClipContext.Fluid.NONE,this)).getType()!=HitResult.Type.MISS) continue;
            if(smoke) victim.addEffect(new MobEffectInstance(MobEffects.BLINDNESS,80));
            else victim.hurt(damageSources().thrown(this,getOwner()),getOwner() instanceof Mob?5:10);
        }
        discard();
    }
}
