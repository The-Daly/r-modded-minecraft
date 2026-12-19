package com.rmodded.bosses;

import com.rmodded.guns.Arsenal;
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
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.Vec3;

/** Advanced-tier boss of the military bunker.
 * Fires M249 bursts through the shared gun code, so solid cover blocks them. Artillery: a red
 * flare marks a spot near the target and 1.5 seconds later shells land there; never breaks blocks.
 * At half health conscripts reinforce him; at a quarter artillery comes twice as often.
 */
public final class IronCommander extends LegendBoss {
    public static final int BURST_EVERY=80, BURST_SHOTS=5, ARTY_EVERY=140, ARTY_DELAY=30, MAX_ADDS=5;
    public static final float SHELL_RADIUS=4, SHELL_DAMAGE=12;
    private int burst=BURST_EVERY, shotsLeft, arty=ARTY_EVERY, fuse=-1;
    private Vec3 strike;
    private final List<UUID> adds=new ArrayList<>();

    public IronCommander(EntityType<? extends IronCommander> type,Level level) {
        super(type,level,BossEvent.BossBarColor.WHITE);
        xpReward=340;
        setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(Arsenal.M249.get()));
        setDropChance(EquipmentSlot.MAINHAND,0);
    }
    @Override protected int leash() { return 18; }
    @Override protected ResourceKey<LootTable> rewardTable() { return table("bosses/iron_commander"); }
    @Override public int[] money() { return new int[]{35,70}; }

    @Override protected void registerGoals() {
        goalSelector.addGoal(0,new FloatGoal(this));
        goalSelector.addGoal(1,new MeleeAttackGoal(this,0.9,true));
        goalSelector.addGoal(2,new LookAtPlayerGoal(this,Player.class,32));
        targetSelector.addGoal(1,new HurtByTargetGoal(this));
        targetSelector.addGoal(2,new NearestAttackableTargetGoal<>(this,Player.class,true));
    }

    public int liveAdds() {
        if(!(level() instanceof ServerLevel level)) return 0;
        adds.removeIf(id->{ var e=level.getEntity(id); return e==null || !e.isAlive(); });
        return adds.size();
    }
    public Vec3 strike() { return strike; }

    /** One machine-gun shot at the target through the shared arsenal (cover and ranges apply). */
    public void shoot(ServerLevel level,LivingEntity target) {
        var aim=target.getBoundingBox().getCenter().subtract(getEyePosition()).normalize();
        Arsenal.M249.get().fire(level,this,aim,target instanceof Player p?p:null);
    }

    /** Marks a strike point beside the target with a red flare. */
    public void callArtillery(ServerLevel level,LivingEntity target) {
        double a=random.nextDouble()*Math.PI*2;
        strike=target.position().add(Math.cos(a)*1.5,0,Math.sin(a)*1.5);
        level.sendParticles(ParticleTypes.CAMPFIRE_SIGNAL_SMOKE,strike.x,strike.y+0.2,strike.z,12,0.3,0.1,0.3,0.02);
        level.sendParticles(net.minecraft.core.particles.DustParticleOptions.REDSTONE,strike.x,strike.y+0.5,strike.z,30,1.5,0.2,1.5,0);
        level.playSound(null,net.minecraft.core.BlockPos.containing(strike),SoundEvents.FIREWORK_ROCKET_LAUNCH,SoundSource.HOSTILE,1.5F,0.5F);
        fuse=ARTY_DELAY;
    }
    /** Shells land on the marked point. Returns players hit. */
    public int shell(ServerLevel level,List<? extends Player> candidates) {
        if(strike==null) return 0;
        int hit=0;
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER,strike.x,strike.y+0.5,strike.z,1,0,0,0,0);
        level.playSound(null,net.minecraft.core.BlockPos.containing(strike),SoundEvents.GENERIC_EXPLODE.value(),SoundSource.HOSTILE,2.5F,0.7F);
        for(var p:candidates) {
            if(p.isSpectator() || p.isCreative()) continue;
            double d=p.position().distanceTo(strike);
            if(d>SHELL_RADIUS) continue;
            p.hurt(damageSources().explosion(this,this),SHELL_DAMAGE*(float)Math.max(0.35,1-d/SHELL_RADIUS));
            hit++;
        }
        strike=null;
        fuse=-1;
        return hit;
    }

    public int reinforce(ServerLevel level,int count) {
        int made=0;
        for(int i=0;i<count && liveAdds()<MAX_ADDS;i++) {
            var conscript=EntityType.PILLAGER.create(level);
            if(conscript==null) break;
            double a=random.nextDouble()*Math.PI*2;
            conscript.moveTo(getX()+Math.cos(a)*4,getY(),getZ()+Math.sin(a)*4,0,0);
            conscript.setPersistenceRequired();
            conscript.setCanJoinRaid(false);
            if(getTarget()!=null) conscript.setTarget(getTarget());
            if(level.addFreshEntity(conscript)) { adds.add(conscript.getUUID()); made++; }
        }
        return made;
    }

    @Override protected void customServerAiStep() {
        super.customServerAiStep();
        if(!(level() instanceof ServerLevel level)) return;
        if(fuse>0 && --fuse==0) shell(level,level.getEntitiesOfClass(Player.class,getBoundingBox().inflate(40)));
        var target=getTarget();
        if(target==null) return;
        if(shotsLeft>0 && tickCount%4==0) { shoot(level,target); shotsLeft--; }
        if(--burst<=0) { shotsLeft=BURST_SHOTS; burst=BURST_EVERY; }
        if(--arty<=0 && fuse<0) { callArtillery(level,target); arty=phase()>=2?ARTY_EVERY/2:ARTY_EVERY; }
    }

    @Override protected void enterPhase(int phase) {
        if(level() instanceof ServerLevel level && phase==1) reinforce(level,3);
        if(level() instanceof ServerLevel level && phase==2) reinforce(level,2);
    }

    @Override protected void onReset() {
        if(level() instanceof ServerLevel level) for(var id:adds) { var e=level.getEntity(id); if(e!=null) e.discard(); }
        adds.clear();
        burst=BURST_EVERY; shotsLeft=0; arty=ARTY_EVERY; fuse=-1; strike=null;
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
