package com.rmodded.casino;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/** A casino novelty item: hand-to-mouth use pose and visible smoke, with game effects. */
public final class CasinoSmoke extends Item {
    public CasinoSmoke(Properties properties) { super(properties); }
    @Override public UseAnim getUseAnimation(ItemStack stack) { return UseAnim.DRINK; }
    @Override public int getUseDuration(ItemStack stack,LivingEntity entity) { return 32; }
    @Override public InteractionResultHolder<ItemStack> use(Level level,Player player,InteractionHand hand) {
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }
    @Override public void onUseTick(Level level,LivingEntity entity,ItemStack stack,int remaining) {
        if(level instanceof ServerLevel server && remaining%5==0) {
            var look=entity.getLookAngle();
            server.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE,
                entity.getX()+look.x*.4,entity.getEyeY()-.16+look.y*.4,entity.getZ()+look.z*.4,
                2,.07,.05,.07,.005);
        }
    }
    @Override public ItemStack finishUsingItem(ItemStack stack,Level level,LivingEntity entity) {
        if(!level.isClientSide) {
            entity.addEffect(new MobEffectInstance(MobEffects.CONFUSION,20*15));
            entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,20*5));
            if(!(entity instanceof Player p) || !p.getAbilities().instabuild) stack.shrink(1);
        }
        return stack;
    }
}
