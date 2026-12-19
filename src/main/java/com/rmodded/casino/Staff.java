package com.rmodded.casino;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.BlockPos;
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

/** Casino staff spawn at assigned posts and occasionally patrol a few blocks around them.
 * They never despawn or wander out of their casino area.
 */
public final class Staff extends PathfinderMob {
    public enum Role { BOUNCER, HOSTESS, SINGER, DANCER, CARD_HOST, BLACKJACK_DEALER, ROULETTE_HOST, BAR_ATTENDANT;
        static Role of(int i) { return values()[Math.floorMod(i,values().length)]; } }
    private static final net.minecraft.network.syncher.EntityDataAccessor<Integer> ROLE=
        net.minecraft.network.syncher.SynchedEntityData.defineId(Staff.class,net.minecraft.network.syncher.EntityDataSerializers.INT);
    private static final net.minecraft.network.syncher.EntityDataAccessor<Integer> VARIANT=
        net.minecraft.network.syncher.SynchedEntityData.defineId(Staff.class,net.minecraft.network.syncher.EntityDataSerializers.INT);
    private BlockPos home;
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
    public void setVariant(int variant) { entityData.set(VARIANT,Math.floorMod(variant,5)); updateName(); }
    public void setRole(Role role) {
        entityData.set(ROLE,role.ordinal());
        updateName();
        setCustomNameVisible(true);
    }
    private void updateName() {
        String key=role()==Role.BAR_ATTENDANT?(variant()==1?"staff.rmodded.ember":"staff.rmodded.azure"):
            "staff.rmodded."+role().name().toLowerCase(java.util.Locale.ROOT);
        setCustomName(Component.translatable(key));
    }
    public void setHome(BlockPos post) { home=post.immutable(); }
    BlockPos home() { return home; }

    @Override protected void registerGoals() {
        goalSelector.addGoal(1,new LookAtPlayerGoal(this,Player.class,8));
        goalSelector.addGoal(2,new RandomLookAroundGoal(this));
    }
    @Override public boolean isPushable() { return false; }
    @Override public boolean removeWhenFarAway(double d) { return false; }
    @Override public boolean hurt(DamageSource source,float amount) { return source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY) && super.hurt(source,amount); }

    @Override public void tick() {
        super.tick();
        if(level() instanceof ServerLevel && home!=null) {
            double distance=distanceToSqr(home.getX()+.5,home.getY(),home.getZ()+.5);
            if(distance>20) { getNavigation().stop(); moveTo(home.getX()+.5,home.getY(),home.getZ()+.5); }
            else if(tickCount%160==0 && random.nextInt(3)==0) {
                int dx=random.nextInt(5)-2,dz=random.nextInt(5)-2;
                getNavigation().moveTo(home.getX()+.5+dx,home.getY(),home.getZ()+.5+dz,.65);
            }
        }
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
                case BLACKJACK_DEALER -> sp.sendSystemMessage(Component.translatable("staff.rmodded.blackjack_dealer.line"));
                case ROULETTE_HOST -> sp.sendSystemMessage(Component.translatable("staff.rmodded.roulette_host.line"));
                case BAR_ATTENDANT -> sp.sendSystemMessage(Component.translatable("staff.rmodded.bar_attendant.line"));
            }
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag); tag.putString("Role",role().name()); tag.putInt("Variant",variant());
        if(home!=null) { tag.putInt("HomeX",home.getX()); tag.putInt("HomeY",home.getY()); tag.putInt("HomeZ",home.getZ()); }
    }
    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        try { setRole(Role.valueOf(tag.getString("Role"))); } catch(IllegalArgumentException e) { setRole(Role.BOUNCER); }
        setVariant(tag.getInt("Variant"));
        setHome(tag.contains("HomeX")?new BlockPos(tag.getInt("HomeX"),tag.getInt("HomeY"),tag.getInt("HomeZ")):blockPosition());
    }
}
