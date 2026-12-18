package com.rmodded.weather;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

final class Funnel extends Entity {
    Funnel(EntityType<? extends Funnel> type,Level level) {
        super(type,level);
        noPhysics=true;
    }
    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {}
    @Override protected void readAdditionalSaveData(CompoundTag tag) {}
    @Override protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override public void tick() {
        super.tick();
        if(!level().isClientSide && tickCount>=600) { discard(); return; }
        if(level().isClientSide) {
            boolean sea=getType()==WeatherModule.SPOUT.get();
            for(int i=0;i<16;i++) {
                double height=random.nextDouble()*14;
                double angle=tickCount*0.23+height*1.8+i*Math.PI;
                double r=0.6+height*0.28;
                level().addParticle(sea?ParticleTypes.CLOUD:ParticleTypes.SMOKE,
                    getX()+r*Math.cos(angle),getY()+height,getZ()+r*Math.sin(angle),
                    -0.1*Math.sin(angle),0.12,0.1*Math.cos(angle));
            }
        }
        for(var e:level().getEntities(this,getBoundingBox().inflate(7,1,7))) {
            if(e.isPassenger() || e.isSpectator() || !(e instanceof Boat || e instanceof LivingEntity)) continue;
            if(e instanceof Player p && p.getAbilities().flying) continue;
            var delta=position().subtract(e.position()).multiply(1,0,1);
            if(delta.lengthSqr()>49 || !level().canSeeSky(e.blockPosition().above())) continue;
            if(!level().isClientSide && e instanceof LivingEntity mob && tickCount%10==0)
                mob.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING,120,0,true,false));
            boolean local=e instanceof Player player?player.isLocalPlayer():e.isControlledByLocalInstance();
            if(!local) continue;
            e.fallDistance=0;
            e.setDeltaMovement(velocity(delta,e.getDeltaMovement(),e.getY()-getY(),e instanceof Boat));
        }
    }
    static Vec3 velocity(Vec3 toward,Vec3 motion,double height,boolean boat) {
        double limit=boat?2.4:9;
        double lift=Math.clamp((limit-height)*0.18,-0.12,boat?0.18:0.38);
        return new Vec3(motion.x*0.72+toward.x*0.035-toward.z*0.04,lift,
                        motion.z*0.72+toward.z*0.035+toward.x*0.04);
    }
}
