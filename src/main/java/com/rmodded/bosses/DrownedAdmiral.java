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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.Vec3;

/** Advanced-tier boss of the haunted warship.
 * Anchor Throw (telegraphed by rattling chains and a line of bubbles) drags a distant target
 * to him, so kiting from range is punished. At half health drowned crew climb aboard; at a
 * quarter a cursed fog brings Darkness and Weakness to everyone on deck.
 */
public final class DrownedAdmiral extends LegendBoss {
    public static final int ANCHOR_EVERY=110, WINDUP=22, ANCHOR_MIN=6, ANCHOR_MAX=22, FOG_EVERY=160, FOG_RADIUS=14, MAX_ADDS=5;
    public static final float ANCHOR_DAMAGE=6;
    private int anchor=ANCHOR_EVERY, fog=FOG_EVERY;
    private UUID hooked;
    private final List<UUID> adds=new ArrayList<>();

    public DrownedAdmiral(EntityType<? extends DrownedAdmiral> type,Level level) {
        super(type,level,BossEvent.BossBarColor.BLUE);
        xpReward=320;
        setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(Items.TRIDENT));
        setDropChance(EquipmentSlot.MAINHAND,0);
    }
    @Override protected int leash() { return 20; }
    @Override protected ResourceKey<LootTable> rewardTable() { return table("bosses/drowned_admiral"); }
    @Override public int[] money() { return new int[]{35,70}; }

    @Override protected void registerGoals() {
        goalSelector.addGoal(0,new MeleeAttackGoal(this,1.0,true));
        goalSelector.addGoal(1,new LookAtPlayerGoal(this,Player.class,24));
        targetSelector.addGoal(1,new HurtByTargetGoal(this));
        targetSelector.addGoal(2,new NearestAttackableTargetGoal<>(this,Player.class,true));
    }

    public int liveAdds() {
        if(!(level() instanceof ServerLevel level)) return 0;
        adds.removeIf(id->{ var e=level.getEntity(id); return e==null || !e.isAlive(); });
        return adds.size();
    }

    /** True if the target is far enough to be worth hooking and close enough to reach. */
    public boolean hookable(LivingEntity target) {
        double d=target.distanceToSqr(this);
        return d>=ANCHOR_MIN*ANCHOR_MIN && d<=ANCHOR_MAX*ANCHOR_MAX && hasLineOfSight(target);
    }
    public void readyAnchor(ServerLevel level,LivingEntity target) {
        hooked=target.getUUID();
        level.playSound(null,blockPosition(),SoundEvents.CHAIN_PLACE,SoundSource.HOSTILE,2F,0.6F);
        var from=getEyePosition();
        var to=target.getEyePosition();
        for(double t=0;t<=1;t+=0.1) { var p=from.lerp(to,t); level.sendParticles(ParticleTypes.BUBBLE,p.x,p.y,p.z,2,0.05,0.05,0.05,0); }
    }
    /** Throws at the readied target if it is still hookable; drags it most of the way in. */
    public boolean throwAnchor(LivingEntity target) {
        boolean ok=target!=null && target.getUUID().equals(hooked) && target.isAlive() && hookable(target);
        hooked=null;
        if(!ok) return false;
        var pull=position().subtract(target.position());
        var flat=new Vec3(pull.x,0,pull.z);
        double dist=flat.length();
        var land=target.position().add(flat.normalize().scale(Math.max(0,dist-2.5)));
        target.teleportTo(land.x,target.getY(),land.z);
        target.hurt(damageSources().mobAttack(this),ANCHOR_DAMAGE);
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,40,1));
        return true;
    }

    public int cursedFog(ServerLevel level,List<? extends Player> candidates) {
        int hit=0;
        level.sendParticles(ParticleTypes.SCULK_SOUL,getX(),getY()+1,getZ(),40,FOG_RADIUS/2.0,1,FOG_RADIUS/2.0,0.01);
        for(var p:candidates) {
            if(p.isSpectator() || p.isCreative() || p.distanceToSqr(this)>FOG_RADIUS*FOG_RADIUS) continue;
            p.addEffect(new MobEffectInstance(MobEffects.DARKNESS,80));
            p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS,100));
            hit++;
        }
        return hit;
    }

    public int callCrew(ServerLevel level,int count) {
        int made=0;
        for(int i=0;i<count && liveAdds()<MAX_ADDS;i++) {
            var drowned=EntityType.DROWNED.create(level);
            if(drowned==null) break;
            double a=random.nextDouble()*Math.PI*2;
            drowned.moveTo(getX()+Math.cos(a)*3,getY(),getZ()+Math.sin(a)*3,0,0);
            drowned.setPersistenceRequired();
            if(getTarget()!=null) drowned.setTarget(getTarget());
            if(level.addFreshEntity(drowned)) { adds.add(drowned.getUUID()); made++; }
        }
        return made;
    }

    @Override protected void customServerAiStep() {
        super.customServerAiStep();
        setAirSupply(getMaxAirSupply()); // never drowns
        if(!(level() instanceof ServerLevel level) || getTarget()==null) return;
        var target=getTarget();
        if(--anchor==WINDUP && hookable(target)) readyAnchor(level,target);
        if(anchor<=0) { throwAnchor(target); anchor=ANCHOR_EVERY; }
        if(phase()>=2 && --fog<=0) { cursedFog(level,level.getEntitiesOfClass(Player.class,getBoundingBox().inflate(FOG_RADIUS))); fog=FOG_EVERY; }
    }

    @Override protected void enterPhase(int phase) {
        if(level() instanceof ServerLevel level && phase==1) callCrew(level,3);
        if(level() instanceof ServerLevel level && phase==2) level.playSound(null,blockPosition(),SoundEvents.ELDER_GUARDIAN_CURSE,SoundSource.HOSTILE,1.5F,0.8F);
    }

    @Override protected void onReset() {
        if(level() instanceof ServerLevel level) for(var id:adds) { var e=level.getEntity(id); if(e!=null) e.discard(); }
        adds.clear();
        anchor=ANCHOR_EVERY; fog=FOG_EVERY; hooked=null;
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
