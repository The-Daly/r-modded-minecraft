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
    /** Rockets fly straight and fast with a smoke trail, and burst on contact or after 4 seconds. */
    public static Charge rocket(ServerLevel level,LivingEntity owner,ItemStack rocket,Vec3 aim) {
        var shot=new Charge(owner);
        shot.setItem(rocket.copyWithCount(1));
        shot.setNoGravity(true);
        shot.shoot(aim.x,aim.y,aim.z,2.6F,0.15F);
        level.addFreshEntity(shot);
        return shot;
    }
    boolean isRocket() { return getItem().is(Arsenal.HE_ROCKET.get()) || getItem().is(Arsenal.FIRE_ROCKET.get()); }
    @Override public void tick() {
        super.tick();
        if(isRocket() && level() instanceof ServerLevel level && !isRemoved())
            level.sendParticles(ParticleTypes.LARGE_SMOKE,getX(),getY(),getZ(),1,0,0,0,0);
        if(!isRemoved() && tickCount>=(isRocket()?80:60)) burst(position());
    }
    @Override protected void onHit(HitResult hit) { burst(hit.getLocation()); }
    void burst(Vec3 point) {
        if(!(level() instanceof ServerLevel level) || isRemoved()) return;
        if(isRocket()) { rocketBurst(level,point); return; }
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

    /** HE: heavy blast damage with falloff and knockback. Incendiary: lighter blast that sets targets alight.
     * Neither breaks or ignites blocks. */
    static final float HE_DAMAGE=16, FIRE_DAMAGE=6;
    static final double HE_RADIUS=4.5, FIRE_RADIUS=4.0;
    static final int FIRE_SECONDS=7;
    void rocketBurst(ServerLevel level,Vec3 point) {
        boolean fire=getItem().is(Arsenal.FIRE_ROCKET.get());
        double radius=fire?FIRE_RADIUS:HE_RADIUS;
        level.sendParticles(fire?ParticleTypes.FLAME:ParticleTypes.EXPLOSION_EMITTER,point.x,point.y,point.z,fire?80:1,radius/2,0.6,radius/2,fire?0.06:0);
        if(fire) level.sendParticles(ParticleTypes.LAVA,point.x,point.y,point.z,20,1,0.4,1,0);
        level.playSound(null,blockPosition(),SoundEvents.GENERIC_EXPLODE.value(),SoundSource.PLAYERS,fire?1.2F:2.2F,fire?1.2F:0.7F);
        for(var victim:level.getEntitiesOfClass(LivingEntity.class,AABB.ofSize(point,radius*2,radius*2,radius*2))) {
            double dist=Math.sqrt(victim.distanceToSqr(point));
            if(victim.isSpectator() || dist>radius) continue;
            if(getOwner() instanceof Mob m && (!(victim instanceof Player p) || m.getTarget()!=p)) continue;
            if(getOwner() instanceof Player a && victim instanceof Player b && a!=b && !a.canHarmPlayer(b)) continue;
            if(level.clip(new net.minecraft.world.level.ClipContext(point.lerp(victim.getEyePosition(),0.01),victim.getEyePosition(),
                    net.minecraft.world.level.ClipContext.Block.COLLIDER,net.minecraft.world.level.ClipContext.Fluid.NONE,this)).getType()!=HitResult.Type.MISS) continue;
            float scale=(float)Math.max(0.25,1-dist/radius)*(getOwner() instanceof Mob?0.5F:1F)*(victim==getOwner()?0.5F:1F);
            victim.hurt(damageSources().explosion(this,getOwner()),(fire?FIRE_DAMAGE:HE_DAMAGE)*scale);
            if(fire) victim.igniteForSeconds(FIRE_SECONDS);
            else {
                var push=victim.position().subtract(point).normalize().scale(0.9*scale);
                victim.push(push.x,0.35*scale,push.z);
                victim.hurtMarked=true;
            }
        }
        discard();
    }
}
