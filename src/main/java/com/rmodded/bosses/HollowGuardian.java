package com.rmodded.bosses;

import com.rmodded.creatures.CreaturesModule;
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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootTable;

/** Early-tier boss of the forest temple: a hollow, moss-grown guardian.
 * Root Slam is telegraphed for a second before it lands. At half health it calls
 * forest gnomes (bounded), at a quarter it enrages.
 */
public final class HollowGuardian extends LegendBoss {
    public static final int SLAM_EVERY=140, SLAM_WINDUP=24, SLAM_RADIUS=6, MAX_ADDS=4;
    public static final float SLAM_DAMAGE=7;
    static final net.minecraft.resources.ResourceLocation ENRAGE=com.rmodded.RModded.id("hollow_enrage");
    private int slamTimer=SLAM_EVERY;
    private final List<UUID> adds=new ArrayList<>();

    public HollowGuardian(EntityType<? extends HollowGuardian> type,Level level) {
        super(type,level,BossEvent.BossBarColor.GREEN);
        xpReward=120;
    }
    @Override protected int leash() { return 20; }
    @Override protected ResourceKey<LootTable> rewardTable() { return table("bosses/hollow_guardian"); }
    @Override protected int[] money() { return new int[]{5,15}; }

    @Override protected void registerGoals() {
        goalSelector.addGoal(0,new FloatGoal(this));
        goalSelector.addGoal(1,new MeleeAttackGoal(this,1.0,true));
        goalSelector.addGoal(2,new LookAtPlayerGoal(this,Player.class,16));
        targetSelector.addGoal(1,new HurtByTargetGoal(this));
        targetSelector.addGoal(2,new NearestAttackableTargetGoal<>(this,Player.class,true));
    }

    public int slamTimer() { return slamTimer; }
    public int liveAdds() {
        if(!(level() instanceof ServerLevel level)) return 0;
        adds.removeIf(id->{ var e=level.getEntity(id); return e==null || !e.isAlive(); });
        return adds.size();
    }

    @Override protected void customServerAiStep() {
        super.customServerAiStep();
        if(!(level() instanceof ServerLevel level) || getTarget()==null) return;
        slamTimer--;
        if(slamTimer==SLAM_WINDUP) telegraph(level);
        if(slamTimer<=0) { slam(level); slamTimer=phase()>=2?SLAM_EVERY*2/3:SLAM_EVERY; }
    }

    /** Visible and audible warning a second before the slam. */
    void telegraph(ServerLevel level) {
        level.playSound(null,blockPosition(),SoundEvents.WARDEN_DIG,SoundSource.HOSTILE,2F,0.6F);
        for(int i=0;i<24;i++) {
            double a=i*Math.PI/12;
            level.sendParticles(ParticleTypes.COMPOSTER,getX()+Math.cos(a)*SLAM_RADIUS,getY()+0.2,getZ()+Math.sin(a)*SLAM_RADIUS,2,0.1,0,0.1,0);
        }
    }

    /** Damages and roots every player within the radius. Returns how many were hit. */
    public int slam(ServerLevel level) {
        return slam(level,level.getEntitiesOfClass(Player.class,getBoundingBox().inflate(SLAM_RADIUS)));
    }
    public int slam(ServerLevel level,List<? extends Player> candidates) {
        int hit=0;
        level.playSound(null,blockPosition(),SoundEvents.GENERIC_EXPLODE.value(),SoundSource.HOSTILE,1.5F,0.5F);
        level.sendParticles(ParticleTypes.EXPLOSION,getX(),getY(),getZ(),6,SLAM_RADIUS/2.0,0.3,SLAM_RADIUS/2.0,0);
        for(var p:candidates) {
            if(p.isSpectator() || p.isCreative() || p.distanceToSqr(this)>SLAM_RADIUS*SLAM_RADIUS) continue;
            p.hurt(damageSources().mobAttack(this),SLAM_DAMAGE);
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,60,2));
            hit++;
        }
        return hit;
    }

    @Override protected void enterPhase(int phase) {
        if(!(level() instanceof ServerLevel level)) return;
        if(phase==1) callAdds(level,3);
        if(phase==2) {
            var speed=getAttribute(Attributes.MOVEMENT_SPEED);
            if(speed!=null && !speed.hasModifier(ENRAGE))
                speed.addPermanentModifier(new AttributeModifier(ENRAGE,0.3,AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
            level.playSound(null,blockPosition(),SoundEvents.RAVAGER_ROAR,SoundSource.HOSTILE,2F,0.7F);
        }
    }

    /** Summons forest gnomes around the boss, never exceeding MAX_ADDS alive. */
    public int callAdds(ServerLevel level,int count) {
        int made=0;
        for(int i=0;i<count && liveAdds()<MAX_ADDS;i++) {
            var gnome=CreaturesModule.FOREST.get().create(level);
            if(gnome==null) break;
            double a=random.nextDouble()*Math.PI*2;
            gnome.moveTo(getX()+Math.cos(a)*3,getY(),getZ()+Math.sin(a)*3,0,0);
            gnome.setPersistenceRequired();
            if(getTarget()!=null) gnome.setTarget(getTarget());
            if(level.addFreshEntity(gnome)) { adds.add(gnome.getUUID()); made++; }
        }
        return made;
    }

    @Override protected void onReset() {
        if(level() instanceof ServerLevel level) for(var id:adds) { var e=level.getEntity(id); if(e!=null) e.discard(); }
        adds.clear();
        slamTimer=SLAM_EVERY;
        var speed=getAttribute(Attributes.MOVEMENT_SPEED);
        if(speed!=null) speed.removeModifier(ENRAGE);
    }

    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("SlamTimer",slamTimer);
    }
    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        slamTimer=tag.contains("SlamTimer")?tag.getInt("SlamTimer"):SLAM_EVERY;
    }
}
