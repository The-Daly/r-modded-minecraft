package com.rmodded.ships;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.vehicle.ChestBoat;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public final class Galleon extends ChestBoat implements Deck.Vessel {
    private static final EntityDataAccessor<Integer> FLAGS=SynchedEntityData.defineId(Galleon.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<ItemStack> BANNER=SynchedEntityData.defineId(Galleon.class,EntityDataSerializers.ITEM_STACK);
    private final Deck deck=new Deck(this,FLAGS,BANNER);
    @Override public Deck deck() { return deck; }
    @Override protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(FLAGS,1);
        b.define(BANNER,ItemStack.EMPTY);
    }
    @Override protected void addAdditionalSaveData(CompoundTag tag) { super.addAdditionalSaveData(tag); deck.save(tag); }
    @Override protected void readAdditionalSaveData(CompoundTag tag) { super.readAdditionalSaveData(tag); deck.load(tag); }
    @Override public void remove(Entity.RemovalReason reason) {
        if(reason.shouldDestroy() && !isRemoved()) deck.release();
        super.remove(reason);
    }
    @Override public InteractionResult interact(Player p,InteractionHand hand) {
        var result=deck.use(p,hand);
        return result==InteractionResult.PASS?super.interact(p,hand):result;
    }
    @Override public InteractionResult interactAt(Player p,Vec3 at,InteractionHand hand) {
        return deck.target(p,hand);
    }
    private static final Vec3[] SEATS={new Vec3(0,1.8,2.14),new Vec3(-1.1,1.8,0.52),new Vec3(1.1,1.8,0.52),new Vec3(-1.1,1.8,-1.3),new Vec3(1.1,1.8,-1.3)};
    public Galleon(EntityType<? extends Galleon> type,Level level) { super(type,level); }
    @Override protected int getMaxPassengers() { return SEATS.length; }
    @Override protected Vec3 getPassengerAttachmentPoint(Entity rider, EntityDimensions size,float scale) {
        int index=getPassengers().indexOf(rider);
        return SEATS[Math.max(0,Math.min(index,SEATS.length-1))].yRot((float)-Math.toRadians(getYRot()));
    }
    @Override public Item getDropItem() { return ShipsModule.LARGE.get(); }
    @Override public boolean hurt(DamageSource source,float amount) { return super.hurt(source,amount*(deck.has(Deck.ARMOR)?0.25F:0.5F)); }
    @Override protected void checkFallDamage(double y,boolean landed,BlockState block,BlockPos pos) { fallDistance=0; }
    @Override public void tick() {
        super.tick();
        ShipsModule.floatHull(this);
        deck.tick();
        ShipsModule.sail(this,0.006);
    }
}

