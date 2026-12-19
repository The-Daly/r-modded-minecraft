package com.rmodded.casino;

import com.rmodded.RModded;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.WanderingTrader;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** A wandering trader can chart the nearest casino and sell a real exploration map. */
final class CasinoMaps {
    private static final TagKey<Structure> CASINOS=TagKey.create(Registries.STRUCTURE,RModded.id("on_casino_maps"));
    private static final ResourceLocation MONEY=ResourceLocation.parse("morecreeps:money");
    private CasinoMaps() {}

    static void trader(PlayerInteractEvent.EntityInteract event) {
        if(!(event.getLevel() instanceof ServerLevel level) || level.dimension()!=Level.OVERWORLD ||
                !(event.getTarget() instanceof WanderingTrader trader) || event.getEntity().isSecondaryUseActive()) return;
        if(trader.getPersistentData().getBoolean("rmoddedCasinoMapChecked")) return;
        trader.getPersistentData().putBoolean("rmoddedCasinoMapChecked",true);
        var money=net.minecraft.core.registries.BuiltInRegistries.ITEM.getOptional(MONEY);
        if(money.isEmpty()) return;
        var pos=level.findNearestMapStructure(CASINOS,trader.blockPosition(),256,false);
        if(pos==null) return;
        var map=MapItem.create(level,pos.getX(),pos.getZ(),(byte)2,true,true);
        MapItem.renderBiomePreviewMap(level,map);
        MapItemSavedData.addTargetDecoration(map,pos,"+",MapDecorationTypes.RED_X);
        map.set(DataComponents.ITEM_NAME,Component.translatable("item.rmodded.casino_map"));
        trader.getOffers().add(new MerchantOffer(new ItemCost(money.get(),24),map,8,4,0.1F));
        trader.setCustomName(Component.translatable("staff.rmodded.map_seller"));
        trader.setCustomNameVisible(true);
    }
}
