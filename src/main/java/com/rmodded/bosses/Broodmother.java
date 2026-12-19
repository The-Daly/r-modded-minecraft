package com.rmodded.bosses;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ItemParticleOption;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootTable;

/** Intermediate-tier boss of the abandoned mine.
 * Web Snare (telegraphed by a hiss and drifting silk) drops temporary cobwebs on nearby players;
 * every web she places is removed again, never touching other blocks. Venom Spit poisons her target.
 * From half health cave spiderlings hatch; each living spiderling heals her, so kill them fast.
 */
public final class Broodmother extends LegendBoss {
    public static final int SNARE_EVERY=160, SPIT_EVERY=70, WINDUP=20, SNARE_RADIUS=10, WEB_TICKS=100, MAX_ADDS=6;
    public static final float HEAL_PER_ADD=1;
    private int snare=SNARE_EVERY, spit=SPIT_EVERY;
    private final List<UUID> adds=new ArrayList<>();
    /** Webs she placed, with the game time each must be cleared. */
    private final java.util.Map<BlockPos,Long> webs=new java.util.HashMap<>();

    public Broodmother(EntityType<? extends Broodmother> type,Level level) {
        super(type,level,BossEvent.BossBarColor.RED);
        xpReward=200;
    }
    @Override protected int leash() { return 16; }
    @Override protected ResourceKey<LootTable> rewardTable() { return table("bosses/broodmother"); }
    @Override public int[] money() { return new int[]{15,35}; }
    @Override public void makeStuckInBlock(net.minecraft.world.level.block.state.BlockState state,net.minecraft.world.phys.Vec3 motion) {
        if(!state.is(Blocks.COBWEB)) super.makeStuckInBlock(state,motion);
    }
    @Override public boolean canBeAffected(MobEffectInstance effect) {
        return !effect.is(MobEffects.POISON) && super.canBeAffected(effect);
    }

    @Override protected void registerGoals() {
        goalSelector.addGoal(0,new FloatGoal(this));
        goalSelector.addGoal(1,new MeleeAttackGoal(this,1.1,true));
        goalSelector.addGoal(2,new LookAtPlayerGoal(this,Player.class,16));
        targetSelector.addGoal(1,new HurtByTargetGoal(this));
        targetSelector.addGoal(2,new NearestAttackableTargetGoal<>(this,Player.class,true));
    }

    public int liveAdds() {
        if(!(level() instanceof ServerLevel level)) return 0;
        adds.removeIf(id->{ var e=level.getEntity(id); return e==null || !e.isAlive(); });
        return adds.size();
    }
    public int activeWebs() { return webs.size(); }

    public int webSnare(ServerLevel level,List<? extends Player> candidates) {
        int webbed=0;
        for(var p:candidates) {
            if(p.isSpectator() || p.isCreative() || p.distanceToSqr(this)>SNARE_RADIUS*SNARE_RADIUS) continue;
            var pos=p.blockPosition();
            if(level.getBlockState(pos).isAir()) {
                level.setBlock(pos,Blocks.COBWEB.defaultBlockState(),3);
                webs.put(pos.immutable(),level.getGameTime()+WEB_TICKS);
                webbed++;
            }
        }
        return webbed;
    }
    /** Removes her expired webs; only blocks that are still cobwebs are cleared. */
    public int clearWebs(ServerLevel level,boolean all) {
        int cleared=0;
        long now=level.getGameTime();
        var it=webs.entrySet().iterator();
        while(it.hasNext()) {
            var e=it.next();
            if(!all && e.getValue()>now) continue;
            if(level.isLoaded(e.getKey()) && level.getBlockState(e.getKey()).is(Blocks.COBWEB)) {
                level.setBlock(e.getKey(),Blocks.AIR.defaultBlockState(),3);
                cleared++;
            }
            it.remove();
        }
        return cleared;
    }

    public boolean venomSpit(LivingEntity target) {
        if(target.distanceToSqr(this)>16*16 || !hasLineOfSight(target)) return false;
        target.addEffect(new MobEffectInstance(MobEffects.POISON,100,1));
        target.hurt(damageSources().mobAttack(this),3);
        return true;
    }

    public int hatch(ServerLevel level,int count) {
        int made=0;
        for(int i=0;i<count && liveAdds()<MAX_ADDS;i++) {
            var spider=EntityType.CAVE_SPIDER.create(level);
            if(spider==null) break;
            double a=random.nextDouble()*Math.PI*2;
            spider.moveTo(getX()+Math.cos(a)*2.5,getY(),getZ()+Math.sin(a)*2.5,0,0);
            spider.setPersistenceRequired();
            if(getTarget()!=null) spider.setTarget(getTarget());
            if(level.addFreshEntity(spider)) { adds.add(spider.getUUID()); made++; }
        }
        return made;
    }

    @Override protected void customServerAiStep() {
        super.customServerAiStep();
        if(!(level() instanceof ServerLevel level)) return;
        if(!webs.isEmpty() && tickCount%10==0) clearWebs(level,false);
        if(phase()>=1 && tickCount%20==0) {
            int live=liveAdds();
            if(live>0 && getHealth()<getMaxHealth()) heal(live*HEAL_PER_ADD);
        }
        var target=getTarget();
        if(target==null) return;
        if(--snare==WINDUP) {
            level.playSound(null,blockPosition(),SoundEvents.SPIDER_AMBIENT,SoundSource.HOSTILE,2F,0.5F);
            level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM,new ItemStack(Items.STRING)),getX(),getY()+1,getZ(),30,SNARE_RADIUS/2.0,1,SNARE_RADIUS/2.0,0.02);
        }
        if(snare<=0) { webSnare(level,level.getEntitiesOfClass(Player.class,getBoundingBox().inflate(SNARE_RADIUS))); snare=SNARE_EVERY; }
        if(--spit<=0) { venomSpit(target); spit=phase()>=2?SPIT_EVERY/2:SPIT_EVERY; }
    }

    @Override protected void enterPhase(int phase) {
        if(level() instanceof ServerLevel level && phase==1) hatch(level,4);
        if(level() instanceof ServerLevel level && phase==2) hatch(level,2);
    }

    @Override protected void onReset() {
        if(level() instanceof ServerLevel level) {
            for(var id:adds) { var e=level.getEntity(id); if(e!=null) e.discard(); }
            clearWebs(level,true);
        }
        adds.clear();
        snare=SNARE_EVERY; spit=SPIT_EVERY;
    }

    @Override public void die(net.minecraft.world.damagesource.DamageSource source) {
        if(level() instanceof ServerLevel level) clearWebs(level,true);
        super.die(source);
    }

    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        var list=new net.minecraft.nbt.ListTag();
        for(var id:adds) list.add(net.minecraft.nbt.NbtUtils.createUUID(id));
        tag.put("Adds",list);
        var w=new net.minecraft.nbt.ListTag();
        for(var e:webs.entrySet()) { var c=new CompoundTag(); c.putLong("Pos",e.getKey().asLong()); c.putLong("Until",e.getValue()); w.add(c); }
        tag.put("Webs",w);
    }
    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        adds.clear();
        for(var e:tag.getList("Adds",11)) adds.add(net.minecraft.nbt.NbtUtils.loadUUID(e));
        webs.clear();
        for(var e:tag.getList("Webs",10)) { var c=(CompoundTag)e; webs.put(BlockPos.of(c.getLong("Pos")),c.getLong("Until")); }
    }
}
