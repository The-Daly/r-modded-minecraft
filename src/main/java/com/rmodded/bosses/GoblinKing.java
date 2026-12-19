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
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.Vec3;

/** Early-tier boss of the underground stronghold.
 * War Cry (telegraphed by a horn) calls gremlins; Treasure Dash (telegraphed by a crouch)
 * charges the target. From half health he hides behind his gremlins: while any are alive
 * he takes greatly reduced damage, so players must clear the court first.
 */
public final class GoblinKing extends LegendBoss {
    public static final int CRY_EVERY=200, DASH_EVERY=90, WINDUP=22, MAX_ADDS=6;
    public static final float DASH_DAMAGE=6, GUARDED=0.25F;
    static final net.minecraft.resources.ResourceLocation ENRAGE=com.rmodded.RModded.id("goblin_enrage");
    private int cry=CRY_EVERY/2, dash=DASH_EVERY;
    private final List<UUID> adds=new ArrayList<>();

    public GoblinKing(EntityType<? extends GoblinKing> type,Level level) {
        super(type,level,BossEvent.BossBarColor.YELLOW);
        xpReward=110;
    }
    @Override protected int leash() { return 14; }
    @Override protected ResourceKey<LootTable> rewardTable() { return table("bosses/goblin_king"); }
    @Override protected int[] money() { return new int[]{5,15}; }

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
    /** True while the king hides behind living gremlins (phase 1 onwards). */
    public boolean guarded() { return phase()>=1 && liveAdds()>0; }

    @Override public boolean hurt(DamageSource source,float amount) {
        if(guarded() && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            amount*=GUARDED;
            if(level() instanceof ServerLevel level)
                level.sendParticles(ParticleTypes.WAX_ON,getX(),getY()+1.5,getZ(),6,0.5,0.6,0.5,0);
        }
        return super.hurt(source,amount);
    }

    @Override protected void customServerAiStep() {
        super.customServerAiStep();
        if(!(level() instanceof ServerLevel level) || getTarget()==null) return;
        if(--cry==WINDUP) level.playSound(null,blockPosition(),SoundEvents.RAID_HORN.value(),SoundSource.HOSTILE,1.6F,1.3F);
        if(cry<=0) { warCry(level,2); cry=CRY_EVERY; }
        if(--dash==WINDUP) {
            level.sendParticles(ParticleTypes.ANGRY_VILLAGER,getX(),getY()+2,getZ(),4,0.4,0.2,0.4,0);
            level.playSound(null,blockPosition(),SoundEvents.PIGLIN_BRUTE_ANGRY,SoundSource.HOSTILE,1.4F,0.8F);
        }
        if(dash<=0) { treasureDash(getTarget()); dash=phase()>=2?DASH_EVERY*2/3:DASH_EVERY; }
    }

    /** Calls gremlins around the throne, never more than MAX_ADDS alive. */
    public int warCry(ServerLevel level,int count) {
        int made=0;
        for(int i=0;i<count && liveAdds()<MAX_ADDS;i++) {
            var gremlin=CreaturesModule.GREMLIN.get().create(level);
            if(gremlin==null) break;
            double a=random.nextDouble()*Math.PI*2;
            gremlin.moveTo(getX()+Math.cos(a)*3,getY(),getZ()+Math.sin(a)*3,0,0);
            gremlin.setPersistenceRequired();
            if(getTarget()!=null) gremlin.setTarget(getTarget());
            if(level.addFreshEntity(gremlin)) { adds.add(gremlin.getUUID()); made++; }
        }
        return made;
    }

    /** Lunges at the target; on contact range deals damage and knocks them back. Returns true if it connected. */
    public boolean treasureDash(LivingEntity target) {
        var to=target.position().subtract(position());
        var flat=new Vec3(to.x,0,to.z);
        if(flat.lengthSqr()<1e-4) return false;
        setDeltaMovement(flat.normalize().scale(1.4).add(0,0.25,0));
        hurtMarked=true;
        if(distanceToSqr(target)<=4.5*4.5) {
            target.hurt(damageSources().mobAttack(this),DASH_DAMAGE);
            target.knockback(1.2,-flat.x,-flat.z);
            return true;
        }
        return false;
    }

    @Override protected void enterPhase(int phase) {
        if(!(level() instanceof ServerLevel level)) return;
        if(phase==1) warCry(level,4);
        if(phase==2) {
            var speed=getAttribute(Attributes.MOVEMENT_SPEED);
            if(speed!=null && !speed.hasModifier(ENRAGE))
                speed.addPermanentModifier(new AttributeModifier(ENRAGE,0.35,AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        }
    }

    @Override protected void onReset() {
        if(level() instanceof ServerLevel level) for(var id:adds) { var e=level.getEntity(id); if(e!=null) e.discard(); }
        adds.clear();
        cry=CRY_EVERY/2; dash=DASH_EVERY;
        var speed=getAttribute(Attributes.MOVEMENT_SPEED);
        if(speed!=null) speed.removeModifier(ENRAGE);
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
