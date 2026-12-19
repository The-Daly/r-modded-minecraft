package com.rmodded.casino;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/** Creative test tool: lays out the playable casino stations in front of the player. */
public final class CasinoTestEgg extends Item {
    public CasinoTestEgg(Properties properties) { super(properties); }

    @Override public InteractionResult useOn(UseOnContext context) {
        var player=context.getPlayer();
        if(player==null || !player.getAbilities().instabuild) return InteractionResult.FAIL;
        Level level=context.getLevel();
        if(level.isClientSide()) return InteractionResult.SUCCESS;
        Direction front=player.getDirection();
        Direction right=front.getClockWise();
        BlockPos center=context.getClickedPos().relative(context.getClickedFace());
        Block[] games={
            CasinoModule.CASHIER.get(),CasinoModule.BLACKJACK.get(),
            CasinoModule.NEON_ALLEY.get(),CasinoModule.STORM_CROWN.get(),
            CasinoModule.SUGAR_GARDEN.get(),CasinoModule.GOLD_HEIST.get(),
            CasinoModule.HERBAL_TRAIL.get()
        };
        for(int i=0;i<games.length;i++) {
            BlockPos spot=center.relative(right,i-3);
            if(!level.getBlockState(spot).canBeReplaced()) {
                player.displayClientMessage(Component.literal("Clear a 7-block row before using the casino test egg."),true);
                return InteractionResult.FAIL;
            }
        }
        for(int i=0;i<games.length;i++) level.setBlock(center.relative(right,i-3),games[i].defaultBlockState(),3);
        player.displayClientMessage(Component.literal("Placed cashier, blackjack and all five feature slots."),true);
        return InteractionResult.CONSUME;
    }
}
