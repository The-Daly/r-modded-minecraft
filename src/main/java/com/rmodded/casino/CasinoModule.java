package com.rmodded.casino;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.rmodded.RModded;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.registries.*;

/** Remy's Big Slot House: stations, the casino building, the bank and the /casino menu command. */
public final class CasinoModule {
    private CasinoModule() {}
    /** Actual casino piece used by the opt-in inspection gallery. */
    public static net.minecraft.world.level.levelgen.structure.StructurePiece preview(net.minecraft.core.BlockPos center,long seed) {
        return new CasinoPiece(center,seed);
    }
    private static final DeferredRegister.Blocks BLOCKS=DeferredRegister.createBlocks(RModded.MODID);
    private static final DeferredRegister.Items ITEMS=DeferredRegister.createItems(RModded.MODID);
    private static final DeferredRegister<StructureType<?>> SITES=DeferredRegister.create(Registries.STRUCTURE_TYPE,RModded.MODID);
    private static final DeferredRegister<StructurePieceType> PIECES=DeferredRegister.create(Registries.STRUCTURE_PIECE,RModded.MODID);
    private static final DeferredRegister<net.minecraft.world.entity.EntityType<?>> TYPES=DeferredRegister.create(Registries.ENTITY_TYPE,RModded.MODID);
    public static final DeferredHolder<net.minecraft.world.entity.EntityType<?>,net.minecraft.world.entity.EntityType<Staff>> STAFF=TYPES.register("casino_staff",()->
        net.minecraft.world.entity.EntityType.Builder.of(Staff::new,net.minecraft.world.entity.MobCategory.MISC).sized(0.6F,1.95F).clientTrackingRange(8).build("rmodded:casino_staff"));

    /** Station id -> block. */
    public static final Map<String,DeferredBlock<CasinoBlock>> STATIONS=new LinkedHashMap<>();
    static DeferredBlock<CasinoBlock> station(String id,Game game,boolean high) {
        var block=BLOCKS.register(id,()->new CasinoBlock(game,high,BlockBehaviour.Properties.of()
            .strength(-1F,3600000F).sound(SoundType.WOOD).lightLevel(s->game==Game.REDSTONE_SLOTS || game==Game.DRAGON_LUCK || game==Game.FORTUNE?10:0).noOcclusion()));
        ITEMS.registerSimpleBlockItem(id,block);
        STATIONS.put(id,block);
        return block;
    }
    public static final DeferredBlock<CasinoBlock> REDSTONE_SLOTS=station("redstone_slots",Game.REDSTONE_SLOTS,false);
    public static final DeferredBlock<CasinoBlock> DRAGON_LUCK=station("dragon_luck_slots",Game.DRAGON_LUCK,true);
    public static final DeferredBlock<CasinoBlock> ROULETTE=station("roulette_table",Game.ROULETTE,false);
    public static final DeferredBlock<CasinoBlock> HIGH_ROULETTE=station("high_limit_roulette_table",Game.ROULETTE,true);
    public static final DeferredBlock<CasinoBlock> BLACKJACK=station("blackjack_table",Game.BLACKJACK,false);
    public static final DeferredBlock<CasinoBlock> HIGH_BLACKJACK=station("high_limit_blackjack_table",Game.BLACKJACK,true);
    public static final DeferredBlock<CasinoBlock> DICE=station("dice_table",Game.DICE,false);
    public static final DeferredBlock<CasinoBlock> FORTUNE=station("fortune_wheel",Game.FORTUNE,false);
    public static final DeferredBlock<CasinoBlock> BACCARAT=station("baccarat_table",Game.BACCARAT,false);
    public static final DeferredBlock<CasinoBlock> HIGH_BACCARAT=station("high_limit_baccarat_table",Game.BACCARAT,true);
    public static final DeferredBlock<CasinoBlock> CASHIER=station("cashier_window",Game.CASHIER,false);
    public static final DeferredBlock<CasinoBlock> BAR=station("skyline_bar",Game.BAR,false);
    public static final DeferredBlock<CasinoBlock> NEON_ALLEY=station("neon_alley_slots",Game.NEON_ALLEY,false);
    public static final DeferredBlock<CasinoBlock> STORM_CROWN=station("storm_crown_slots",Game.STORM_CROWN,false);
    public static final DeferredBlock<CasinoBlock> SUGAR_GARDEN=station("sugar_garden_slots",Game.SUGAR_GARDEN,false);
    public static final DeferredBlock<CasinoBlock> GOLD_HEIST=station("gold_heist_slots",Game.GOLD_HEIST,false);
    public static final DeferredBlock<CasinoBlock> HERBAL_TRAIL=station("herbal_trail_slots",Game.HERBAL_TRAIL,false);
    public static final DeferredItem<CasinoDrink> HOUSE_COCKTAIL=ITEMS.register("house_cocktail",()->new CasinoDrink(new Item.Properties().stacksTo(16).food(
        new FoodProperties.Builder().nutrition(0).saturationModifier(0).alwaysEdible()
            .effect(()->new MobEffectInstance(MobEffects.CONFUSION,20*15),1F).build())));
    public static final DeferredItem<CasinoDrink> VIP_COCKTAIL=ITEMS.register("vip_cocktail",()->new CasinoDrink(new Item.Properties().stacksTo(16).food(
        new FoodProperties.Builder().nutrition(0).saturationModifier(0).alwaysEdible()
            .effect(()->new MobEffectInstance(MobEffects.CONFUSION,20*25),1F)
            .effect(()->new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,20*10),1F).build())));
    public static final DeferredItem<CasinoDrink> BEER=ITEMS.register("casino_beer",()->new CasinoDrink(new Item.Properties().stacksTo(16).food(
        new FoodProperties.Builder().nutrition(0).saturationModifier(0).alwaysEdible()
            .effect(()->new MobEffectInstance(MobEffects.CONFUSION,20*10),1F)
            .effect(()->new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,20*3),1F).build())));
    public static final DeferredItem<CasinoSmoke> HERBAL_ROLL=ITEMS.register("herbal_roll",()->new CasinoSmoke(new Item.Properties().stacksTo(16)));
    public static final DeferredItem<CasinoTestEgg> TEST_EGG=ITEMS.register("casino_test_egg",()->new CasinoTestEgg(new Item.Properties().stacksTo(1)));

    static final DeferredHolder<StructureType<?>,StructureType<Casino>> CASINO_TYPE=SITES.register("slot_house",()->()->Casino.CODEC);
    static final DeferredHolder<StructurePieceType,StructurePieceType> CASINO_PIECE=PIECES.register("slot_house_piece",()->(ctx,tag)->new CasinoPiece(tag));

    public static void init(IEventBus modBus,ModContainer container) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        TYPES.register(modBus);
        modBus.addListener(BlackjackView::register);
        modBus.addListener((net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent e)->e.put(STAFF.get(),
            net.minecraft.world.entity.Mob.createMobAttributes().add(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH,40)
                .add(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED,0.16).add(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE,1.0).build()));
        SITES.register(modBus);
        PIECES.register(modBus);
        NeoForge.EVENT_BUS.addListener(CasinoModule::commands);
        NeoForge.EVENT_BUS.addListener(CasinoModule::logout);
        NeoForge.EVENT_BUS.addListener(CasinoModule::started);
        NeoForge.EVENT_BUS.addListener(CasinoMaps::trader);
    }

    private static void commands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("casino")
            .then(Commands.argument("action",StringArgumentType.word())
                .executes(c->run(c.getSource().getPlayer(),StringArgumentType.getString(c,"action"),""))
                .then(Commands.argument("arg",StringArgumentType.word())
                    .executes(c->run(c.getSource().getPlayer(),StringArgumentType.getString(c,"action"),StringArgumentType.getString(c,"arg"))))));
    }
    private static int run(ServerPlayer p,String action,String arg) {
        if(p==null) return 0;
        Tables.act(p,action,arg);
        return 1;
    }
    /** Leaving mid-round plays the hand out (no free refunds), then the tray is collected. */
    private static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if(event.getEntity() instanceof ServerPlayer p) Tables.leave(p,false);
    }
    /** Rounds cannot survive a restart: return any escrow and tray to balances. */
    private static void started(ServerStartedEvent event) {
        Bank.get(event.getServer()).refundAll();
    }
}
