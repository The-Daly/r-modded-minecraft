package com.rmodded.towns;

import com.rmodded.RModded;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.npc.WanderingTrader;
import net.minecraft.world.item.*;
import net.minecraft.world.item.trading.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/** The Pepper Peddler: a travelling merchant that visits players with REMMY stock,
 * ammunition and charts to the nearest headquarters and battleship.
 */
final class Peddler {
    private Peddler() {}
    static final String TAG="rmodded:peddler";
    static final TagKey<Structure> HQ_MAPS=TagKey.create(Registries.STRUCTURE,RModded.id("on_peddler_hq_maps"));
    static final TagKey<Structure> SHIP_MAPS=TagKey.create(Registries.STRUCTURE,RModded.id("on_peddler_ship_maps"));
    /** Search radius for charts, in chunks; bounded to keep the one-off lookup cheap. */
    static final int MAP_RADIUS=64;

    static void tick(LevelTickEvent.Post event) {
        if(!(event.getLevel() instanceof ServerLevel level) || level.dimension()!=Level.OVERWORLD) return;
        if(!TownsModule.PEDDLER_ENABLED.get()) return;
        int interval=TownsModule.PEDDLER_INTERVAL.get();
        if(level.getGameTime()%interval!=0 || level.players().isEmpty()) return;
        if(level.random.nextDouble()>=TownsModule.PEDDLER_CHANCE.get() || active(level)) return;
        var players=level.players();
        var host=players.get(level.random.nextInt(players.size()));
        if(host.isSpectator()) return;
        spot(level,host.blockPosition()).ifPresent(pos->arrive(level,pos));
    }

    /** At most one peddler is loaded in the world at a time. */
    static boolean active(ServerLevel level) {
        for(var e:level.getAllEntities()) if(e instanceof WanderingTrader t && t.isAlive() && t.getTags().contains(TAG)) return true;
        return false;
    }

    /** Dry, open ground 24-40 blocks from the player, so the peddler walks in rather than appearing on top of them. */
    static Optional<BlockPos> spot(ServerLevel level,BlockPos near) {
        for(int attempt=0;attempt<12;attempt++) {
            double angle=level.random.nextDouble()*Math.PI*2;
            int distance=24+level.random.nextInt(17);
            int x=near.getX()+(int)Math.round(Math.cos(angle)*distance);
            int z=near.getZ()+(int)Math.round(Math.sin(angle)*distance);
            if(!level.hasChunkAt(new BlockPos(x,near.getY(),z))) continue;
            var pos=new BlockPos(x,level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,x,z),z);
            var ground=level.getBlockState(pos.below());
            if(!ground.getFluidState().isEmpty() || !ground.isFaceSturdy(level,pos.below(),net.minecraft.core.Direction.UP)) continue;
            if(!level.isEmptyBlock(pos) || !level.isEmptyBlock(pos.above())) continue;
            if(!level.getWorldBorder().isWithinBounds(pos)) continue;
            return Optional.of(pos);
        }
        return Optional.empty();
    }

    static WanderingTrader arrive(ServerLevel level,BlockPos pos) {
        var trader=EntityType.WANDERING_TRADER.create(level);
        if(trader==null) return null;
        trader.moveTo(pos.getBottomCenter());
        trader.finalizeSpawn(level,level.getCurrentDifficultyAt(pos),MobSpawnType.EVENT,null);
        trader.addTag(TAG);
        trader.setDespawnDelay(TownsModule.PEDDLER_STAY.get());
        trader.setWanderTarget(pos);
        trader.setCustomName(Component.translatable("entity.rmodded.peddler"));
        trader.setCustomNameVisible(true);
        stock(level,trader,pos);
        if(!level.addFreshEntity(trader)) return null;
        var notice=Component.translatable("peddler.rmodded.arrived");
        for(ServerPlayer p:level.players()) if(p.blockPosition().closerThan(pos,160)) p.displayClientMessage(notice,false);
        return trader;
    }

    /** Replace the vanilla wanderer list with peddler stock; pepper trades are added by TownsModule on interaction. */
    static void stock(ServerLevel level,WanderingTrader trader,BlockPos from) {
        var offers=trader.getOffers();
        offers.clear();
        var money=BuiltInRegistries.ITEM.getOptional(TownsModule.MONEY);
        Item currency=money.orElse(Items.EMERALD);
        int scale=money.isPresent()?1:2;
        chart(level,from,HQ_MAPS,"item.rmodded.hq_chart").ifPresent(map->offers.add(sale(currency,12*scale,map,1)));
        chart(level,from,SHIP_MAPS,"item.rmodded.battleship_chart").ifPresent(map->offers.add(sale(currency,8*scale,map,1)));
        item("light_round").ifPresent(i->offers.add(sale(currency,2*scale,new ItemStack(i,16),6)));
        item("medium_round").ifPresent(i->offers.add(sale(currency,3*scale,new ItemStack(i,12),6)));
        item("heavy_round").ifPresent(i->offers.add(sale(currency,5*scale,new ItemStack(i,8),4)));
        item("ghost_pepper_seeds").ifPresent(i->offers.add(sale(currency,10*scale,new ItemStack(i,4),3)));
        item("volcano_pepper_seeds").ifPresent(i->offers.add(sale(currency,14*scale,new ItemStack(i,4),3)));
        item("cinderite_ingot").ifPresent(i->offers.add(sale(currency,6*scale,new ItemStack(i,2),4)));
        item("smoke_bomb").ifPresent(i->offers.add(sale(currency,3*scale,new ItemStack(i,2),4)));
        // Buys surplus so a visit is worth it even without Money.
        item("volcano_pepper").ifPresent(i->offers.add(new MerchantOffer(new ItemCost(i,2),new ItemStack(currency,scale),12,2,0F)));
    }

    private static Optional<Item> item(String id) {
        return BuiltInRegistries.ITEM.getOptional(RModded.id(id));
    }

    private static MerchantOffer sale(Item currency,int price,ItemStack result,int uses) {
        return new MerchantOffer(new ItemCost(currency,Math.min(64,price)),result,uses,5,0.05F);
    }

    /** Explorer-style map to the nearest structure in the tag, or empty if none is within range. */
    static Optional<ItemStack> chart(ServerLevel level,BlockPos from,TagKey<Structure> tag,String name) {
        var registry=level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        if(registry.getTag(tag).map(t->t.size()==0).orElse(true)) return Optional.empty();
        var target=level.findNearestMapStructure(tag,from,MAP_RADIUS,false);
        if(target==null) return Optional.empty();
        var map=MapItem.create(level,target.getX(),target.getZ(),(byte)2,true,true);
        MapItem.renderBiomePreviewMap(level,map);
        MapItemSavedData.addTargetDecoration(map,target,"+",MapDecorationTypes.RED_X);
        map.set(DataComponents.ITEM_NAME,Component.translatable(name));
        return Optional.of(map);
    }
}
