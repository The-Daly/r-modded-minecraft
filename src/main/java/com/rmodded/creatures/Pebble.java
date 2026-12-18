package com.rmodded.creatures;

import net.minecraft.world.entity.*;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;

public final class Pebble extends ThrowableItemProjectile {
    public Pebble(EntityType<? extends Pebble> type, Level world) { super(type,world); }

    Pebble(LivingEntity owner, boolean fiery) {
        super(CreaturesModule.PEBBLE.get(),owner,owner.level());
        if(fiery) setItem(new ItemStack(Items.MAGMA_CREAM));
    }

    @Override protected Item getDefaultItem() { return Items.FLINT; }

    @Override protected void onHit(HitResult hit) {
        if(level().isClientSide) return;
        // Do not invoke block projectile hooks or ignite blocks on impact.
        if(hit instanceof EntityHitResult impact && impact.getEntity() instanceof LivingEntity victim) {
            boolean hot=getItem().is(Items.MAGMA_CREAM);
            if(victim.hurt(damageSources().thrown(this,getOwner()),hot?4F:2F) && hot)
                victim.igniteForSeconds(3);
        }
        discard();
    }
}
