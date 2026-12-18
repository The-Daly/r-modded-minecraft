package com.rmodded.ships;

import net.minecraft.core.BlockPos;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.vehicle.ChestBoat;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public final class Galleon extends ChestBoat {
    private static final Vec3[] SEATS={new Vec3(0,0.4,1.07),new Vec3(-0.55,0.4,0.26),new Vec3(0.55,0.4,0.26),new Vec3(-0.55,0.4,-0.65),new Vec3(0.55,0.4,-0.65)};
    public Galleon(EntityType<? extends Galleon> type,Level level) { super(type,level); }
    @Override protected int getMaxPassengers() { return SEATS.length; }
    @Override protected Vec3 getPassengerAttachmentPoint(Entity rider, EntityDimensions size,float scale) {
        int index=getPassengers().indexOf(rider);
        return SEATS[Math.max(0,Math.min(index,SEATS.length-1))].yRot((float)-Math.toRadians(getYRot()));
    }
    @Override public Item getDropItem() { return ShipsModule.LARGE.get(); }
    @Override public boolean hurt(DamageSource source,float amount) { return super.hurt(source,amount*0.5F); }
    @Override protected void checkFallDamage(double y,boolean landed,BlockState block,BlockPos pos) { fallDistance=0; }
    @Override public void tick() {
        super.tick();
        ShipsModule.sail(this,0.006);
    }
}
