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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.Vec3;

/** Advanced-tier boss of the volcanic fortress.
 * Eruption marks the ground under every nearby player with dripping lava; 1.2 seconds later each
 * mark bursts, so moving off it dodges the blast. At half health ember wisps join; at a quarter
 * a shockwave hurls close players away. Never sets blocks alight.
 */
public final class CinderTitan extends LegendBoss {
    public static final int ERUPT_EVERY=120, ERUPT_DELAY=24, ERUPT_RANGE=16, WAVE_EVERY=100, WAVE_RADIUS=7, MAX_ADDS=4;
    public static final float ERUPT_RADIUS=2.5F, ERUPT_DAMAGE=10, WAVE_DAMAGE=6;
    private int erupt=ERUPT_EVERY, wave=WAVE_EVERY, fuse=-1;
    private final List<Vec3> marks=new ArrayList<>();
    private final List<UUID> adds=new ArrayList<>();

    public CinderTitan(EntityType<? extends CinderTitan> type,Level level) {
        super(type,level,BossEvent.BossBarColor.RED);
        xpReward=300;
    }
    @Override protected int leash() { return 18; }
    @Override protected ResourceKey<LootTable> rewardTable() { return table("bosses/cinder_titan"); }
    @Override public int[] money() { return new int[]{35,70}; }

    @Override protected void registerGoals() {
        goalSelector.addGoal(0,new FloatGoal(this));
        goalSelector.addGoal(1,new MeleeAttackGoal(this,0.9,true));
        goalSelector.addGoal(2,new LookAtPlayerGoal(this,Player.class,20));
        targetSelector.addGoal(1,new HurtByTargetGoal(this));
        targetSelector.addGoal(2,new NearestAttackableTargetGoal<>(this,Player.class,true));
    }

    public int liveAdds() {
        if(!(level() instanceof ServerLevel level)) return 0;
        adds.removeIf(id->{ var e=level.getEntity(id); return e==null || !e.isAlive(); });
        return adds.size();
    }
    public List<Vec3> marks() { return marks; }

    /** Marks the ground under each player in range. Returns how many marks were set. */
    public int markEruption(ServerLevel level,List<? extends Player> candidates) {
        marks.clear();
        for(var p:candidates) {
            if(p.isSpectator() || p.isCreative() || p.distanceToSqr(this)>ERUPT_RANGE*ERUPT_RANGE) continue;
            var at=p.position();
            marks.add(at);
            level.sendParticles(ParticleTypes.DRIPPING_LAVA,at.x,at.y+0.2,at.z,20,ERUPT_RADIUS/2,0.1,ERUPT_RADIUS/2,0);
        }
        if(!marks.isEmpty()) level.playSound(null,blockPosition(),SoundEvents.LAVA_AMBIENT,SoundSource.HOSTILE,2F,0.5F);
        fuse=marks.isEmpty()?-1:ERUPT_DELAY;
        return marks.size();
    }
    /** Bursts every mark; only players still within a mark are hurt. Returns players hit. */
    public int detonate(ServerLevel level,List<? extends Player> candidates) {
        int hit=0;
        for(var m:marks) {
            level.sendParticles(ParticleTypes.LAVA,m.x,m.y,m.z,14,0.8,0.2,0.8,0);
            level.sendParticles(ParticleTypes.EXPLOSION,m.x,m.y+0.5,m.z,1,0,0,0,0);
        }
        for(var p:candidates) {
            if(p.isSpectator() || p.isCreative()) continue;
            for(var m:marks) if(p.position().distanceToSqr(m)<=ERUPT_RADIUS*ERUPT_RADIUS) {
                p.hurt(damageSources().mobAttack(this),ERUPT_DAMAGE);
                p.igniteForSeconds(4);
                hit++;
                break;
            }
        }
        if(!marks.isEmpty()) level.playSound(null,blockPosition(),SoundEvents.GENERIC_EXPLODE.value(),SoundSource.HOSTILE,1.6F,0.6F);
        marks.clear();
        fuse=-1;
        return hit;
    }

    public int shockwave(ServerLevel level,List<? extends Player> candidates) {
        int hit=0;
        level.sendParticles(ParticleTypes.FLAME,getX(),getY()+0.2,getZ(),60,WAVE_RADIUS/2.0,0.1,WAVE_RADIUS/2.0,0.05);
        for(var p:candidates) {
            if(p.isSpectator() || p.isCreative() || p.distanceToSqr(this)>WAVE_RADIUS*WAVE_RADIUS) continue;
            p.hurt(damageSources().mobAttack(this),WAVE_DAMAGE);
            var away=new Vec3(p.getX()-getX(),0,p.getZ()-getZ());
            if(away.lengthSqr()>1e-4) { var v=away.normalize().scale(1.6); p.push(v.x,0.6,v.z); p.hurtMarked=true; }
            hit++;
        }
        return hit;
    }

    public int callWisps(ServerLevel level,int count) {
        int made=0;
        for(int i=0;i<count && liveAdds()<MAX_ADDS;i++) {
            var wisp=CreaturesModule.WISP.get().create(level);
            if(wisp==null) break;
            double a=random.nextDouble()*Math.PI*2;
            wisp.moveTo(getX()+Math.cos(a)*3,getY()+2,getZ()+Math.sin(a)*3,0,0);
            wisp.setPersistenceRequired();
            if(getTarget()!=null) wisp.setTarget(getTarget());
            if(level.addFreshEntity(wisp)) { adds.add(wisp.getUUID()); made++; }
        }
        return made;
    }

    @Override protected void customServerAiStep() {
        super.customServerAiStep();
        if(!(level() instanceof ServerLevel level)) return;
        var near=level.getEntitiesOfClass(Player.class,getBoundingBox().inflate(ERUPT_RANGE+ERUPT_RADIUS));
        if(fuse>0 && --fuse==0) detonate(level,near);
        if(getTarget()==null) return;
        if(--erupt<=0) { markEruption(level,near); erupt=phase()>=2?ERUPT_EVERY*2/3:ERUPT_EVERY; }
        if(phase()>=2 && --wave<=0) { shockwave(level,near); wave=WAVE_EVERY; }
    }

    @Override protected void enterPhase(int phase) {
        if(level() instanceof ServerLevel level && phase==1) callWisps(level,3);
    }

    @Override protected void onReset() {
        if(level() instanceof ServerLevel level) for(var id:adds) { var e=level.getEntity(id); if(e!=null) e.discard(); }
        adds.clear();
        marks.clear();
        erupt=ERUPT_EVERY; wave=WAVE_EVERY; fuse=-1;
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
