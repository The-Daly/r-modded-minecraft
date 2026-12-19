package com.rmodded.bosses;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.HitResult;

/** Intermediate-tier boss of the ice palace.
 * Ice Lance: a frost beam marks the target for a second, then strikes if she still has
 * line of sight, so breaking sight dodges it. Blizzard (telegraphed by swirling snow) slows
 * and freezes everyone near. At half health strays answer her call; at a quarter ice armor
 * halves melee damage, so ranged weapons are favoured.
 */
public final class FrostMatriarch extends LegendBoss {
    public static final int LANCE_EVERY=60, BLIZZARD_EVERY=200, WINDUP=20, LANCE_RANGE=24, BLIZZARD_RADIUS=12, MAX_ADDS=4;
    public static final float LANCE_DAMAGE=6, BLIZZARD_DAMAGE=4, ICE_ARMOR=0.5F;
    private int lance=LANCE_EVERY, blizzard=BLIZZARD_EVERY;
    private UUID marked;
    private final List<UUID> adds=new ArrayList<>();

    public FrostMatriarch(EntityType<? extends FrostMatriarch> type,Level level) {
        super(type,level,BossEvent.BossBarColor.BLUE);
        xpReward=190;
    }
    @Override protected int leash() { return 18; }
    @Override protected ResourceKey<LootTable> rewardTable() { return table("bosses/frost_matriarch"); }
    @Override public int[] money() { return new int[]{15,35}; }
    @Override public boolean canFreeze() { return false; }

    @Override protected void registerGoals() {
        goalSelector.addGoal(0,new FloatGoal(this));
        goalSelector.addGoal(1,new MeleeAttackGoal(this,0.9,true));
        goalSelector.addGoal(2,new LookAtPlayerGoal(this,Player.class,24));
        targetSelector.addGoal(1,new HurtByTargetGoal(this));
        targetSelector.addGoal(2,new NearestAttackableTargetGoal<>(this,Player.class,true));
    }

    public int liveAdds() {
        if(!(level() instanceof ServerLevel level)) return 0;
        adds.removeIf(id->{ var e=level.getEntity(id); return e==null || !e.isAlive(); });
        return adds.size();
    }
    public boolean iceArmor() { return phase()>=2; }

    @Override public boolean hurt(DamageSource source,float amount) {
        if(iceArmor() && source.getDirectEntity()==source.getEntity() && source.getEntity()!=null && !source.is(net.minecraft.tags.DamageTypeTags.IS_PROJECTILE)) {
            amount*=ICE_ARMOR;
            if(level() instanceof ServerLevel level) level.sendParticles(ParticleTypes.SNOWFLAKE,getX(),getY()+1.5,getZ(),8,0.5,0.6,0.5,0.02);
        }
        return super.hurt(source,amount);
    }

    public boolean canSee(LivingEntity target) {
        return target.distanceToSqr(this)<=LANCE_RANGE*LANCE_RANGE && level().clip(new ClipContext(getEyePosition(),target.getEyePosition(),
            ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,this)).getType()==HitResult.Type.MISS;
    }

    /** Marks a target with a visible frost beam. */
    public void markLance(ServerLevel level,LivingEntity target) {
        marked=target.getUUID();
        var from=getEyePosition();
        var to=target.getEyePosition();
        for(double t=0;t<=1;t+=0.08) {
            var p=from.lerp(to,t);
            level.sendParticles(ParticleTypes.SNOWFLAKE,p.x,p.y,p.z,1,0,0,0,0);
        }
        level.playSound(null,blockPosition(),SoundEvents.GLASS_BREAK,SoundSource.HOSTILE,1F,1.6F);
    }
    /** Fires at the marked target only if still in sight. Returns true on a hit. */
    public boolean releaseLance(ServerLevel level,LivingEntity target) {
        boolean ok=target!=null && target.getUUID().equals(marked) && target.isAlive() && canSee(target);
        marked=null;
        if(!ok) return false;
        target.hurt(damageSources().indirectMagic(this,this),LANCE_DAMAGE);
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,60,1));
        return true;
    }

    public int blizzard(ServerLevel level,List<? extends Player> candidates) {
        int hit=0;
        for(var p:candidates) {
            if(p.isSpectator() || p.isCreative() || p.distanceToSqr(this)>BLIZZARD_RADIUS*BLIZZARD_RADIUS) continue;
            p.hurt(level.damageSources().freeze(),BLIZZARD_DAMAGE);
            p.setTicksFrozen(Math.max(p.getTicksFrozen(),p.getTicksRequiredToFreeze()+40));
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,60,2));
            hit++;
        }
        return hit;
    }

    public int callStrays(ServerLevel level,int count) {
        int made=0;
        for(int i=0;i<count && liveAdds()<MAX_ADDS;i++) {
            var stray=EntityType.STRAY.create(level);
            if(stray==null) break;
            double a=random.nextDouble()*Math.PI*2;
            stray.moveTo(getX()+Math.cos(a)*4,getY(),getZ()+Math.sin(a)*4,0,0);
            stray.setPersistenceRequired();
            if(getTarget()!=null) stray.setTarget(getTarget());
            if(level.addFreshEntity(stray)) { adds.add(stray.getUUID()); made++; }
        }
        return made;
    }

    @Override protected void customServerAiStep() {
        super.customServerAiStep();
        if(!(level() instanceof ServerLevel level) || getTarget()==null) return;
        var target=getTarget();
        if(--lance==WINDUP && canSee(target)) markLance(level,target);
        if(lance<=0) { releaseLance(level,target); lance=LANCE_EVERY; }
        if(--blizzard==WINDUP) {
            level.sendParticles(ParticleTypes.SNOWFLAKE,getX(),getY()+2,getZ(),80,BLIZZARD_RADIUS/2.0,1.5,BLIZZARD_RADIUS/2.0,0.05);
            level.playSound(null,blockPosition(),SoundEvents.POWDER_SNOW_STEP,SoundSource.HOSTILE,2F,0.5F);
        }
        if(blizzard<=0) { blizzard(level,level.getEntitiesOfClass(Player.class,getBoundingBox().inflate(BLIZZARD_RADIUS))); blizzard=BLIZZARD_EVERY; }
    }

    @Override protected void enterPhase(int phase) {
        if(!(level() instanceof ServerLevel level)) return;
        if(phase==1) callStrays(level,3);
        if(phase==2) level.playSound(null,blockPosition(),SoundEvents.AMETHYST_BLOCK_RESONATE,SoundSource.HOSTILE,2F,0.5F);
    }

    @Override protected void onReset() {
        if(level() instanceof ServerLevel level) for(var id:adds) { var e=level.getEntity(id); if(e!=null) e.discard(); }
        adds.clear();
        lance=LANCE_EVERY; blizzard=BLIZZARD_EVERY; marked=null;
    }

    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        var list=new net.minecraft.nbt.ListTag();
        for(var id:adds) list.add(net.minecraft.nbt.NbtUtils.createUUID(id));
        tag.put("Adds",list);
    }
    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        adds.clear();
        for(var e:tag.getList("Adds",11)) adds.add(net.minecraft.nbt.NbtUtils.loadUUID(e));
    }
}
