package com.rmodded.casino;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** A casino station: right-click to sit and open its menu. Unbreakable in survival so the facility stays intact. */
public final class CasinoBlock extends Block {
    public final Game game;
    public final boolean high;
    public CasinoBlock(Game game,boolean high,Properties props) {
        super(props);
        this.game=game; this.high=high;
    }
    @Override protected MapCodec<? extends Block> codec() { return simpleCodec(p->new CasinoBlock(game,high,p)); }
    @Override protected InteractionResult useWithoutItem(BlockState state,Level level,BlockPos pos,Player player,BlockHitResult hit) {
        if(player instanceof ServerPlayer sp) Tables.sit(sp,pos.immutable(),game,high);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
