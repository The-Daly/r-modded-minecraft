package com.rmodded.towns;

import com.rmodded.RModded;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.neoforged.neoforge.registries.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.WanderingTrader;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

public final class TownsModule {
    static final ResourceLocation MONEY = ResourceLocation.parse("morecreeps:money");
    private TownsModule() {}
    private static final DeferredRegister<StructureType<?>> TYPES = DeferredRegister.create(Registries.STRUCTURE_TYPE, RModded.MODID);
    private static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, RModded.MODID);
    static final DeferredHolder<StructureType<?>, StructureType<Town>> TYPE = TYPES.register("town", () -> () -> Town.CODEC);
    static final DeferredHolder<StructurePieceType, StructurePieceType> PIECE = PIECES.register("district", () -> (context,tag) -> new District(tag));

    public static net.minecraft.world.level.levelgen.structure.StructurePiece preview(net.minecraft.core.BlockPos center,int style,int variant) {
        return new District(center,District.Style.values()[style],variant,new int[4],48);
    }
    public static void init(IEventBus modBus, ModContainer container) {
        TYPES.register(modBus);
        PIECES.register(modBus);
        NeoForge.EVENT_BUS.addListener(TownsModule::interact);
    }

    private static void interact(PlayerInteractEvent.EntityInteract event) {
        if (event.getLevel().isClientSide() || event.getEntity().isSecondaryUseActive()) return;
        if (event.getTarget() instanceof Villager vendor && Market.refresh(vendor, event.getLevel().getDayTime())) return;
        if (event.getTarget() instanceof Villager v && !v.isBaby()
                && v.getVillagerData().getProfession() == VillagerProfession.FARMER) {
            addTrades(v.getOffers());
        } else if (event.getTarget() instanceof WanderingTrader trader) {
            addTrades(trader.getOffers());
        }
    }

    public static void addTrades(MerchantOffers offers) {
        BuiltInRegistries.ITEM.getOptional(MONEY).ifPresent(money -> {
            crop(offers, money, "bell", 6, 2);
            crop(offers, money, "jalapeno", 5, 3);
            crop(offers, money, "frost", 4, 4);
            crop(offers, money, "ghost", 3, 6);
            crop(offers, money, "volcano", 2, 8);
        });
    }

    private static void crop(MerchantOffers offers, Item money, String variety, int quantity, int price) {
        String name = variety + "_pepper";
        offer(offers, BuiltInRegistries.ITEM.get(RModded.id(name)), quantity, money);
        offer(offers, money, price, BuiltInRegistries.ITEM.get(RModded.id(name + "_seeds")));
    }

    private static void offer(MerchantOffers offers, Item cost, int amount, Item result) {
        // Keep uses and restock state on repeat visits, including after a save.
        if (offers.stream().noneMatch(o -> o.getBaseCostA().is(cost) && o.getResult().is(result))) {
            offers.add(new MerchantOffer(new ItemCost(cost, amount), new ItemStack(result), 12, 2, 0F));
        }
    }
}

