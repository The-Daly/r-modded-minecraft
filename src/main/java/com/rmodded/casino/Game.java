package com.rmodded.casino;

/** Every casino station. High-limit stations share rules but use the high betting ladder. */
public enum Game {
    REDSTONE_SLOTS("Redstone Slots"), DRAGON_LUCK("Dragon Luck"), ROULETTE("Creeper Roulette"), BLACKJACK("Ender Blackjack"),
    DICE("Diamond Dice"), FORTUNE("Villager Fortune"), BACCARAT("Bedrock Baccarat"), CASHIER("Cashier"), BAR("Skyline Bar"),
    NEON_ALLEY("Neon Alley"), STORM_CROWN("Storm Crown"), SUGAR_GARDEN("Sugar Garden"), GOLD_HEIST("Gold Heist"), HERBAL_TRAIL("Herbal Trail");
    public final String title;
    Game(String title) { this.title=title; }
    public static final long[] MAIN_LADDER={1,2,5,10,25,50,100};
    public static final long[] HIGH_LADDER={50,100,250,500,1000,2000};
    public static long[] ladder(boolean high) { return high?HIGH_LADDER:MAIN_LADDER; }
}
