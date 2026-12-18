package com.rmodded.towns;

import java.util.Locale;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.enchantment.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.item.*;
import net.minecraft.world.item.trading.*;

final class Market {
    private static final String ROLE="rmodded:stall", DAY="rmodded:stock_day";
    private static final String PEPPERS="peppers";

    static void assign(Villager vendor,District.Style style,boolean grower) {
        String role=grower?PEPPERS:style.name().toLowerCase(Locale.ROOT);
        vendor.getPersistentData().putString(ROLE,role);
        vendor.setVillagerData(vendor.getVillagerData()
            .setProfession(grower?VillagerProfession.FARMER:style.job).setLevel(5));
        vendor.setNoAi(true);
        vendor.setPersistenceRequired();
        vendor.setCustomName(Component.translatable("vendor.rmodded."+role));
        vendor.setCustomNameVisible(true);
    }

    // Build the stock on first interaction on the server thread, never during chunk generation.
    static boolean refresh(Villager vendor,long dayTime) {
        var data=vendor.getPersistentData();
        if(!data.contains(ROLE)) return false;
        if(vendor.isTrading()) return true;
        var offers=vendor.getOffers();
        var currency=BuiltInRegistries.ITEM.getOptional(TownsModule.MONEY);
        if(currency.isEmpty()) {
            offers.clear();
            data.remove(DAY);
            return true;
        }
        long today=Math.floorDiv(dayTime,24000L);
        String role=data.getString(ROLE);
        boolean newDay=today>data.getLong(DAY);
        if(!data.contains(DAY) || offers.isEmpty() || (newDay && !PEPPERS.equals(role))) {
            offers.clear();
            var money=currency.get();
            switch(role) {
                case PEPPERS -> TownsModule.addTrades(offers);
                case "orchard" -> {
                    stock(offers,money,1,Items.BREAD,4);
                    stock(offers,money,2,Items.HONEY_BOTTLE,2);
                    stock(offers,money,3,Items.GOLDEN_CARROT,3);
                    stock(offers,money,2,Items.PUMPKIN_PIE,4);
                    stock(offers,money,3,Items.MANGROVE_LOG,16);
                    stock(offers,money,2,Items.BAMBOO_MOSAIC,24);
                    stock(offers,money,4,Items.FLOWERING_AZALEA,4);
                    stock(offers,money,4,Items.PINK_PETALS,12);
                    stock(offers,money,6,Items.CAKE,1);
                    book(vendor,offers,money,10,Enchantments.FEATHER_FALLING,3);
                }
                case "timber" -> {
                    stock(offers,money,1,Items.ARROW,16);
                    stock(offers,money,3,Items.BOW,1);
                    stock(offers,money,5,Items.CROSSBOW,1);
                    stock(offers,money,2,Items.COOKED_RABBIT,4);
                    stock(offers,money,3,Items.CHERRY_LOG,16);
                    stock(offers,money,3,Items.JUNGLE_LOG,16);
                    stock(offers,money,2,Items.LANTERN,4);
                    stock(offers,money,5,Items.PAINTING,3);
                    stock(offers,money,6,Items.SCAFFOLDING,32);
                    book(vendor,offers,money,12,Enchantments.POWER,4);
                }
                case "forge" -> {
                    stock(offers,money,1,Items.IRON_NUGGET,9);
                    stock(offers,money,4,Items.SHIELD,1);
                    stock(offers,money,9,Items.IRON_CHESTPLATE,1);
                    stock(offers,money,3,Items.COOKED_BEEF,6);
                    stock(offers,money,4,Items.POLISHED_BLACKSTONE_BRICKS,32);
                    stock(offers,money,4,Items.RED_NETHER_BRICKS,24);
                    stock(offers,money,3,Items.CHAIN,8);
                    stock(offers,money,5,Items.SOUL_LANTERN,4);
                    stock(offers,money,10,Items.ANVIL,1);
                    book(vendor,offers,money,16,Enchantments.PROTECTION,4);
                }
                case "archive" -> {
                    stock(offers,money,1,Items.LAPIS_LAZULI,6);
                    stock(offers,money,3,Items.MAP,1);
                    stock(offers,money,6,Items.EXPERIENCE_BOTTLE,3);
                    stock(offers,money,4,Items.GOLDEN_CARROT,6);
                    stock(offers,money,5,Items.PRISMARINE_BRICKS,24);
                    stock(offers,money,5,Items.QUARTZ_PILLAR,16);
                    stock(offers,money,6,Items.SEA_LANTERN,4);
                    stock(offers,money,4,Items.BOOKSHELF,4);
                    book(vendor,offers,money,20,Enchantments.FORTUNE,3);
                    book(vendor,offers,money,32,Enchantments.MENDING,1);
                }
            }
            if(!PEPPERS.equals(role)) {
                int pick=Math.floorMod(vendor.getUUID().getLeastSignificantBits()+today,2);
                special(vendor,offers,money,role,pick);
            }
            data.putLong(DAY,today);
        } else if(newDay) {
            offers.forEach(MerchantOffer::resetUses);
            data.putLong(DAY,today);
        }
        return true;
    }

    private static void stock(MerchantOffers offers,Item money,int price,Item product,int amount) {
        offers.add(new MerchantOffer(new ItemCost(money,price),new ItemStack(product,amount),12,0,0F));
    }

    private static void book(Villager v,MerchantOffers offers,Item money,int price,ResourceKey<Enchantment> key,int rank) {
        var enchantment=v.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(key);
        var book=EnchantedBookItem.createForEnchantment(new EnchantmentInstance(enchantment,rank));
        offers.add(new MerchantOffer(new ItemCost(money,price),book,2,0,0F));
    }

    private static void special(Villager v,MerchantOffers offers,Item money,String role,int pick) {
        var registry=v.registryAccess().registryOrThrow(Registries.ENCHANTMENT);
        var gear=switch(role) {
            case "orchard" -> pick==0?Items.IRON_BOOTS:Items.IRON_AXE;
            case "timber" -> pick==0?Items.CROSSBOW:Items.BOW;
            case "forge" -> pick==0?Items.DIAMOND_SWORD:Items.DIAMOND_CHESTPLATE;
            case "archive" -> pick==0?Items.TRIDENT:Items.MACE;
            default -> throw new IllegalArgumentException(role);
        };
        var stack=new ItemStack(gear);
        String id=role+"_"+pick;
        stack.set(DataComponents.CUSTOM_NAME,Component.translatable("gear.rmodded."+id));
        stack.enchant(registry.getHolderOrThrow(Enchantments.UNBREAKING),3);
        int price=switch(id) {
            case "orchard_0" -> {
                stack.enchant(registry.getHolderOrThrow(Enchantments.FROST_WALKER),2);
                yield 18;
            }
            case "orchard_1" -> {
                stack.enchant(registry.getHolderOrThrow(Enchantments.EFFICIENCY),4);
                yield 16;
            }
            case "timber_0" -> {
                stack.enchant(registry.getHolderOrThrow(Enchantments.MULTISHOT),1);
                stack.enchant(registry.getHolderOrThrow(Enchantments.QUICK_CHARGE),3);
                yield 28;
            }
            case "timber_1" -> {
                stack.enchant(registry.getHolderOrThrow(Enchantments.POWER),4);
                stack.enchant(registry.getHolderOrThrow(Enchantments.FLAME),1);
                yield 24;
            }
            case "forge_0" -> {
                stack.enchant(registry.getHolderOrThrow(Enchantments.SHARPNESS),5);
                stack.enchant(registry.getHolderOrThrow(Enchantments.FIRE_ASPECT),2);
                yield 44;
            }
            case "forge_1" -> {
                stack.enchant(registry.getHolderOrThrow(Enchantments.PROTECTION),4);
                stack.enchant(registry.getHolderOrThrow(Enchantments.THORNS),2);
                yield 48;
            }
            case "archive_0" -> {
                stack.enchant(registry.getHolderOrThrow(Enchantments.LOYALTY),3);
                stack.enchant(registry.getHolderOrThrow(Enchantments.CHANNELING),1);
                yield 56;
            }
            case "archive_1" -> {
                stack.enchant(registry.getHolderOrThrow(Enchantments.DENSITY),5);
                stack.enchant(registry.getHolderOrThrow(Enchantments.WIND_BURST),2);
                yield 64;
            }
            default -> throw new IllegalArgumentException(id);
        };
        offers.add(new MerchantOffer(new ItemCost(money,price),stack,1,0,0F));
    }
}
