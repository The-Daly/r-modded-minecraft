package com.rmodded.casino;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;

/** A purchased casino drink. Food properties provide the timed gameplay effects. */
public final class CasinoDrink extends Item {
    public CasinoDrink(Properties properties) { super(properties); }
    @Override public UseAnim getUseAnimation(ItemStack stack) { return UseAnim.DRINK; }
}
