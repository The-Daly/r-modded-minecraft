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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.Vec3;

/** Intermediate-tier boss of the ruined castle.
 * Shield Wall (telegraphed by a raised-shield clang) cuts damage for three seconds, so players
 * wait it out; Cleave (telegraphed by sweeping sparks) hits everyone close with knockback.
 * At half health fallen soldiers rise; at a quarter he fights faster and guards more often.
 */
public final class FallenKnight extends LegendBoss {
    public static final int GUARD_EVERY=180, GUARD_TICKS=60, CLEAVE_EVERY=70, WINDUP=22, MAX_ADDS=4;
    public static final float GUARDED=0.1F, CLEAVE_DAMAGE=9, CLEAVE_RADIUS=4.5F;
    static final net.minecraft.resources.ResourceLocation ENRAGE=com.rmodded.RModded.id("knight_enrage");
    private int guardTimer=GUARD_EVERY, guarding, cleave=CLEAVE_EVERY;
    private final List<UUID> adds=new ArrayList<>();

    public FallenKnight(EntityType<? extends FallenKnight> type,Level level) {
        super(type,level,BossEvent.BossBarColor.WHITE);
        xpReward=180;
        setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(Items.IRON_SWORD));
        setItemSlot(EquipmentSlot.OFFHAND,new ItemStack(Items.SHIELD));
        for(var slot:EquipmentSlot.values()) setDropChance(slot,0);
    }
    @Override protected int leash() { return 18; }
    @Override protected ResourceKey<LootTable> rewardTable() { return table("bosses/fallen_knight"); }
    @Override public int[] money() { return new int[]{15,35}; }

    @Override protected void registerGoals() {
        goalSelector.addGoal(0,new FloatGoal(this));
        goalSelector.addGoal(1,new MeleeAttackGoal(this,1.0,true));
        goalSelector.addGoal(2,new LookAtPlayerGoal(this,Player.class,16));
        targetSelector.addGoal(1,new HurtByTargetGoal(this));
        targetSelector.addGoal(2,new NearestAttackableTargetGoal<>(this,Player.class,true));
    }

    public boolean guarding() { return guarding>0; }
    public void raiseGuard() {
        guarding=GUARD_TICKS;
        if(level() instanceof ServerLevel level)
            level.playSound(null,blockPosition(),SoundEvents.SHIELD_BLOCK,SoundSource.HOSTILE,1.6F,0.7F);
    }
    public int liveAdds() {
        if(!(level() instanceof ServerLevel level)) return 0;
        adds.removeIf(id->{ var e=level.getEntity(id); return e==null || !e.isAlive(); });
        return adds.size();
    }

    @Override public boolean hurt(DamageSource source,float amount) {
        if(guarding() && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            amount*=GUARDED;
            if(level() instanceof ServerLevel level)
                level.sendParticles(ParticleTypes.ENCHANTED_HIT,getX(),getY()+1.4,getZ(),5,0.4,0.4,0.4,0.1);
        }
        return super.hurt(source,amount);
    }

    @Override protected void customServerAiStep() {
        super.customServerAiStep();
        if(guarding>0) guarding--;
        if(!(level() instanceof ServerLevel level) || getTarget()==null) return;
        if(--guardTimer==WINDUP) level.sendParticles(ParticleTypes.CRIT,getX(),getY()+1.6,getZ(),12,0.5,0.4,0.5,0.05);
        if(guardTimer<=0) { raiseGuard(); guardTimer=phase()>=2?GUARD_EVERY*2/3:GUARD_EVERY; }
        if(--cleave==WINDUP) level.sendParticles(ParticleTypes.SWEEP_ATTACK,getX(),getY()+1,getZ(),6,1.5,0.2,1.5,0);
        if(cleave<=0 && !guarding()) {
            cleave(level,level.getEntitiesOfClass(Player.class,getBoundingBox().inflate(CLEAVE_RADIUS)));
            cleave=phase()>=2?CLEAVE_EVERY*2/3:CLEAVE_EVERY;
        }
    }

    public int cleave(ServerLevel level,List<? extends Player> candidates) {
        int hit=0;
        level.playSound(null,blockPosition(),SoundEvents.PLAYER_ATTACK_SWEEP,SoundSource.HOSTILE,1.6F,0.6F);
        for(var p:candidates) {
            if(p.isSpectator() || p.isCreative() || p.distanceToSqr(this)>CLEAVE_RADIUS*CLEAVE_RADIUS) continue;
            p.hurt(damageSources().mobAttack(this),CLEAVE_DAMAGE);
            var away=new Vec3(p.getX()-getX(),0,p.getZ()-getZ());
            if(away.lengthSqr()>1e-4) p.knockback(1.0,-away.x,-away.z);
            hit++;
        }
        return hit;
    }

    public int raiseFallen(ServerLevel level,int count) {
        int made=0;
        for(int i=0;i<count && liveAdds()<MAX_ADDS;i++) {
            var skeleton=EntityType.SKELETON.create(level);
            if(skeleton==null) break;
            double a=random.nextDouble()*Math.PI*2;
            skeleton.moveTo(getX()+Math.cos(a)*3,getY(),getZ()+Math.sin(a)*3,0,0);
            skeleton.setItemSlot(EquipmentSlot.HEAD,new ItemStack(Items.IRON_HELMET));
            skeleton.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(Items.STONE_SWORD));
            for(var slot:EquipmentSlot.values()) skeleton.setDropChance(slot,0);
            skeleton.setPersistenceRequired();
            if(getTarget()!=null) skeleton.setTarget(getTarget());
            if(level.addFreshEntity(skeleton)) { adds.add(skeleton.getUUID()); made++; }
        }
        return made;
    }

    @Override protected void enterPhase(int phase) {
        if(!(level() instanceof ServerLevel level)) return;
        if(phase==1) { raiseFallen(level,3); raiseGuard(); }
        if(phase==2) {
            var speed=getAttribute(Attributes.MOVEMENT_SPEED);
            if(speed!=null && !speed.hasModifier(ENRAGE))
                speed.addPermanentModifier(new AttributeModifier(ENRAGE,0.25,AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        }
    }

    @Override protected void onReset() {
        if(level() instanceof ServerLevel level) for(var id:adds) { var e=level.getEntity(id); if(e!=null) e.discard(); }
        adds.clear();
        guardTimer=GUARD_EVERY; guarding=0; cleave=CLEAVE_EVERY;
        var speed=getAttribute(Attributes.MOVEMENT_SPEED);
        if(speed!=null) speed.removeModifier(ENRAGE);
    }

    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        var list=new net.minecraft.nbt.ListTag();
        for(var id:adds) list.add(net.minecraft.nbt.NbtUtils.createUUID(id));
        tag.put("Adds",list);
        tag.putInt("Guarding",guarding);
    }
    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        adds.clear();
        for(var e:tag.getList("Adds",11)) adds.add(net.minecraft.nbt.NbtUtils.loadUUID(e));
        guarding=tag.getInt("Guarding");
    }
}
