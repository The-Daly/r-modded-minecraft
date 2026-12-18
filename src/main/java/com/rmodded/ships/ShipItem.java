package com.rmodded.ships;

import java.util.function.Supplier;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.*;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.phys.HitResult;

final class ShipItem extends Item {
    private final Supplier<? extends EntityType<? extends Boat>> type;
    ShipItem(Supplier<? extends EntityType<? extends Boat>> type) {
        super(new Properties().stacksTo(1));
        this.type=type;
    }
    @Override public InteractionResultHolder<ItemStack> use(Level level,Player player,InteractionHand hand) {
        var stack=player.getItemInHand(hand);
        var hit=getPlayerPOVHitResult(level,player,ClipContext.Fluid.SOURCE_ONLY);
        if(hit.getType()!=HitResult.Type.BLOCK || !level.getFluidState(hit.getBlockPos()).is(FluidTags.WATER))
            return InteractionResultHolder.pass(stack);
        var ship=type.get().create(level);
        if(ship==null || !level.mayInteract(player,hit.getBlockPos())) return InteractionResultHolder.fail(stack);
        ship.setPos(hit.getLocation());
        ship.setYRot(player.getYRot());
        if(!level.noCollision(ship,ship.getBoundingBox())) return InteractionResultHolder.fail(stack);
        if(!level.isClientSide) {
            if(!level.addFreshEntity(ship)) return InteractionResultHolder.fail(stack);
            stack.consume(1,player);
        }
        return InteractionResultHolder.sidedSuccess(stack,level.isClientSide);
    }
}
