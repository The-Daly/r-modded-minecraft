package com.rmodded.bosses;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.particles.BlockParticleOption;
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
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootTable;

/** Early-tier boss of the desert pyramid.
 * Sand Curse (telegraphed by swirling sand) blinds and slows nearby players. At half health
 * husk servants rise; at a quarter a life-drain aura punishes anyone standing close,
 * healing the pharaoh, so ranged weapons and spacing win the fight.
 */
public final class ForgottenPharaoh extends LegendBoss {
    public static final int CURSE_EVERY=160, WINDUP=24, CURSE_RADIUS=10, DRAIN_EVERY=40, DRAIN_RADIUS=5, MAX_ADDS=4;
    public static final float DRAIN=2;
    private int curse=CURSE_EVERY, drain=DRAIN_EVERY;
    private final List<UUID> adds=new ArrayList<>();

    public ForgottenPharaoh(EntityType<? extends ForgottenPharaoh> type,Level level) {
        super(type,level,BossEvent.BossBarColor.YELLOW);
        xpReward=115;
    }
    @Override protected int leash() { return 12; }
    @Override protected ResourceKey<LootTable> rewardTable() { return table("bosses/forgotten_pharaoh"); }
    @Override protected int[] money() { return new int[]{5,15}; }

    @Override protected void registerGoals() {
        goalSelector.addGoal(0,new FloatGoal(this));
        goalSelector.addGoal(1,new MeleeAttackGoal(this,0.95,true));
        goalSelector.addGoal(2,new LookAtPlayerGoal(this,Player.class,16));
        targetSelector.addGoal(1,new HurtByTargetGoal(this));
        targetSelector.addGoal(2,new NearestAttackableTargetGoal<>(this,Player.class,true));
    }

    public int liveAdds() {
        if(!(level() instanceof ServerLevel level)) return 0;
        adds.removeIf(id->{ var e=level.getEntity(id); return e==null || !e.isAlive(); });
        return adds.size();
    }

    @Override protected void customServerAiStep() {
        super.customServerAiStep();
        if(!(level() instanceof ServerLevel level) || getTarget()==null) return;
        if(--curse==WINDUP) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.FALLING_DUST,Blocks.SAND.defaultBlockState()),
                getX(),getY()+1,getZ(),60,CURSE_RADIUS/2.0,1,CURSE_RADIUS/2.0,0);
            level.playSound(null,blockPosition(),SoundEvents.HUSK_AMBIENT,SoundSource.HOSTILE,2F,0.5F);
        }
        if(curse<=0) { sandCurse(level,level.getEntitiesOfClass(Player.class,getBoundingBox().inflate(CURSE_RADIUS))); curse=CURSE_EVERY; }
        if(phase()>=2 && --drain<=0) { lifeDrain(level,level.getEntitiesOfClass(Player.class,getBoundingBox().inflate(DRAIN_RADIUS))); drain=DRAIN_EVERY; }
    }

    public int sandCurse(ServerLevel level,List<? extends Player> candidates) {
        int hit=0;
        for(var p:candidates) {
            if(p.isSpectator() || p.isCreative() || p.distanceToSqr(this)>CURSE_RADIUS*CURSE_RADIUS) continue;
            p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS,60));
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,80,1));
            hit++;
        }
        return hit;
    }

    /** Drains every player within reach; the pharaoh heals by the amount drained. Returns players drained. */
    public int lifeDrain(ServerLevel level,List<? extends Player> candidates) {
        int hit=0;
        for(var p:candidates) {
            if(p.isSpectator() || p.isCreative() || p.distanceToSqr(this)>DRAIN_RADIUS*DRAIN_RADIUS) continue;
            if(p.hurt(damageSources().indirectMagic(this,this),DRAIN)) { heal(DRAIN); hit++; }
            level.sendParticles(ParticleTypes.SOUL,p.getX(),p.getY()+1,p.getZ(),4,0.2,0.4,0.2,0.01);
        }
        return hit;
    }

    public int raiseServants(ServerLevel level,int count) {
        int made=0;
        for(int i=0;i<count && liveAdds()<MAX_ADDS;i++) {
            var husk=EntityType.HUSK.create(level);
            if(husk==null) break;
            double a=random.nextDouble()*Math.PI*2;
            husk.moveTo(getX()+Math.cos(a)*3,getY(),getZ()+Math.sin(a)*3,0,0);
            husk.setPersistenceRequired();
            husk.addTag("rmodded:pharaoh_servant");
            if(getTarget()!=null) husk.setTarget(getTarget());
            if(level.addFreshEntity(husk)) { adds.add(husk.getUUID()); made++; }
        }
        return made;
    }

    @Override protected void enterPhase(int phase) {
        if(!(level() instanceof ServerLevel level)) return;
        if(phase==1) raiseServants(level,3);
        if(phase==2) level.playSound(null,blockPosition(),SoundEvents.WITHER_AMBIENT,SoundSource.HOSTILE,1.5F,0.6F);
    }

    @Override protected void onReset() {
        if(level() instanceof ServerLevel level) for(var id:adds) { var e=level.getEntity(id); if(e!=null) e.discard(); }
        adds.clear();
        curse=CURSE_EVERY; drain=DRAIN_EVERY;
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
