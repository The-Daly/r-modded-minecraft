package com.rmodded.casino;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Casino staff: bouncers at the door, the hostess at the front desk and the lounge singer on the VIP stage.
 * Staff stay at their post, never despawn and cannot be hurt, so the house always has its people.
 */
public final class Staff extends PathfinderMob {
    public enum Role { BOUNCER, HOSTESS, SINGER, DANCER, CARD_HOST;
        static Role of(int i) { return values()[Math.floorMod(i,values().length)]; } }
    private static final net.minecraft.network.syncher.EntityDataAccessor<Integer> ROLE=
        net.minecraft.network.syncher.SynchedEntityData.defineId(Staff.class,net.minecraft.network.syncher.EntityDataSerializers.INT);
    private static final net.minecraft.network.syncher.EntityDataAccessor<Integer> VARIANT=
        net.minecraft.network.syncher.SynchedEntityData.defineId(Staff.class,net.minecraft.network.syncher.EntityDataSerializers.INT);
    @Override protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(ROLE,0);
        b.define(VARIANT,0);
    }

    public Staff(EntityType<? extends Staff> type,Level level) {
        super(type,level);
        setPersistenceRequired();
        setInvulnerable(true);
    }
    public Role role() { return Role.of(entityData.get(ROLE)); }
    public int variant() { return entityData.get(VARIANT); }
    public void setVariant(int variant) { entityData.set(VARIANT,Math.floorMod(variant,5)); }
    public void setRole(Role role) {
        entityData.set(ROLE,role.ordinal());
        setCustomName(Component.translatable("staff.rmodded."+role.name().toLowerCase(java.util.Locale.ROOT)));
        setCustomNameVisible(true);
    }

    @Override protected void registerGoals() {
        goalSelector.addGoal(1,new LookAtPlayerGoal(this,Player.class,8));
        goalSelector.addGoal(2,new RandomLookAroundGoal(this));
    }
    @Override public boolean isPushable() { return false; }
    @Override public boolean removeWhenFarAway(double d) { return false; }
    @Override public boolean hurt(DamageSource source,float amount) { return source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY) && super.hurt(source,amount); }

    @Override public void tick() {
        super.tick();
        setDeltaMovement(0,getDeltaMovement().y,0);   // stays at the post
        if((role()==Role.SINGER || role()==Role.DANCER) && level() instanceof ServerLevel level && tickCount%12==0) {
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.NOTE,getX(),getY()+2.3,getZ(),1,0.4,0.1,0.4,1);
            if(tickCount%40==0) swing(InteractionHand.MAIN_HAND);
        }
    }

    @Override protected InteractionResult mobInteract(Player player,InteractionHand hand) {
        if(player instanceof ServerPlayer sp) {
            var bank=Bank.get(sp.server);
            switch(role()) {
                case BOUNCER -> sp.sendSystemMessage(Component.translatable("staff.rmodded.bouncer.line"));
                case HOSTESS -> sp.sendSystemMessage(Component.translatable("staff.rmodded.hostess.line",bank.balance(sp.getUUID())));
                case SINGER -> sp.sendSystemMessage(Component.translatable("staff.rmodded.singer.line"));
                case DANCER -> sp.sendSystemMessage(Component.translatable("staff.rmodded.dancer.line"));
                case CARD_HOST -> sp.sendSystemMessage(Component.translatable("staff.rmodded.card_host.line"));
            }
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override public void addAdditionalSaveData(CompoundTag tag) { super.addAdditionalSaveData(tag); tag.putString("Role",role().name()); tag.putInt("Variant",variant()); }
    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        try { setRole(Role.valueOf(tag.getString("Role"))); } catch(IllegalArgumentException e) { setRole(Role.BOUNCER); }
        setVariant(tag.getInt("Variant"));
    }
}
