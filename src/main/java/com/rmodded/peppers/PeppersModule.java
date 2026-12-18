package com.rmodded.peppers;

import com.rmodded.RModded;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.food.Foods;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.BeetrootBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class PeppersModule {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(RModded.MODID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(RModded.MODID);

    private PeppersModule() {}

    public static void init(IEventBus modBus, ModContainer container) {
        ITEMS.register("lucky_pepper", () -> new Item(new Item.Properties().rarity(Rarity.RARE).food(Foods.GOLDEN_APPLE)));
        pepper("bell", MobEffects.REGENERATION, 6);
        pepper("jalapeno", MobEffects.MOVEMENT_SPEED, 25);
        pepper("frost", MobEffects.WATER_BREATHING, 30);
        pepper("ghost", MobEffects.INVISIBILITY, 15);
        pepper("volcano", MobEffects.FIRE_RESISTANCE, 30);
        NeoForge.EVENT_BUS.addListener(PeppersModule::grass);
        NeoForge.EVENT_BUS.addListener(PeppersModule::mob);
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
    }

    private static ItemStack seeds(String variety) {
        return new ItemStack(BuiltInRegistries.ITEM.get(RModded.id(variety + "_pepper_seeds")));
    }

    private static void grass(BlockDropsEvent event) {
        if (!(event.getBreaker() instanceof Player) || event.getTool().is(Items.SHEARS)) return;
        if (!event.getState().is(Blocks.SHORT_GRASS) && !event.getState().is(Blocks.TALL_GRASS)) return;
        var random = event.getLevel().getRandom();
        if (random.nextInt(20) != 0) return;
        var pos = event.getPos();
        var seed = seeds(random.nextBoolean() ? "bell" : "jalapeno");
        event.getDrops().add(new ItemEntity(event.getLevel(), pos.getX()+0.5, pos.getY()+0.25, pos.getZ()+0.5, seed));
    }

    private static void mob(LivingDropsEvent event) {
        if (!(event.getSource().getEntity() instanceof Player)) return;
        var entity = event.getEntity();
        String variety = switch (BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString()) {
            case "minecraft:stray" -> "frost";
            case "minecraft:phantom" -> "ghost";
            case "minecraft:blaze" -> "volcano";
            default -> null;
        };
        if (variety != null && entity.getRandom().nextInt(8) == 0) {
            event.getDrops().add(new ItemEntity(entity.level(), entity.getX(), entity.getY(), entity.getZ(), seeds(variety)));
        }
    }

    private static void pepper(String variety, Holder<MobEffect> effect, int seconds) {
        String id = variety + "_pepper";
        ITEMS.register(id, () -> new Item(new Item.Properties().food(
                new FoodProperties.Builder().nutrition(5).saturationModifier(0.6F).alwaysEdible()
                        .effect(() -> new MobEffectInstance(effect, seconds * 20), 1F).build())));
        var crop = BLOCKS.register(id + "_crop", () -> new BeetrootBlock(
                BlockBehaviour.Properties.ofFullCopy(Blocks.BEETROOTS)) {
            @Override
            protected ItemLike getBaseSeedId() {
                return net.minecraft.core.registries.BuiltInRegistries.ITEM.get(RModded.id(id + "_seeds"));
            }
        });
        ITEMS.register(id + "_seeds", () -> new ItemNameBlockItem(crop.get(), new Item.Properties()));
    }
}
