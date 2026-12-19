package com.rmodded.casino;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Seats, wagers and rounds at casino stations. All state changes run on the server and go through {@link Bank}. */
public final class Tables {
    private Tables() {}
    public static final ResourceLocation MONEY=ResourceLocation.parse("morecreeps:money");
    public static final double REACH=6;
    public static final double JACKPOT_SHARE=0.02;

    /** One player's seat. Blackjack keeps its round here while it is in play. */
    public static final class Seat {
        final BlockPos pos; final Game game; final boolean high;
        long wager; String bet; int number;
        String lastBet; int lastNumber; long lastWager;
        // blackjack round
        final List<List<Games.PlayingCard>> hands=new ArrayList<>();
        final List<Long> stakes=new ArrayList<>();
        final List<Games.PlayingCard> dealer=new ArrayList<>();
        Games.BlackjackDeck deck;
        int current=-1;
        boolean splitDone;
        Seat(BlockPos pos,Game game,boolean high) {
            this.pos=pos; this.game=game; this.high=high;
            wager=Game.ladder(high)[0];
            bet=defaultBet(game);
        }
        public boolean inRound() { return current>=0; }
        public long wager() { return wager; }
        public String bet() { return bet; }
        public List<List<Games.PlayingCard>> hands() { return hands; }
        public List<Games.PlayingCard> dealer() { return dealer; }
    }
    private static final Map<UUID,Seat> SEATS=new HashMap<>();
    public static Seat seat(ServerPlayer p) { return SEATS.get(p.getUUID()); }

    static String defaultBet(Game g) {
        return switch(g) { case ROULETTE -> "RED"; case DICE -> "BIG"; case FORTUNE -> "ONE"; case BACCARAT -> "BANKER"; default -> ""; };
    }

    // ------------------------------------------------------------------ money helpers
    public static boolean moneyInstalled() { return BuiltInRegistries.ITEM.containsKey(MONEY); }
    static Item money() { return BuiltInRegistries.ITEM.get(MONEY); }
    static int carried(ServerPlayer p) {
        int n=0; for(var s:p.getInventory().items) if(s.is(money())) n+=s.getCount(); return n;
    }

    // ------------------------------------------------------------------ seating
    public static void sit(ServerPlayer p,BlockPos pos,Game game,boolean high) {
        var old=SEATS.get(p.getUUID());
        if(old!=null && !(old.pos.equals(pos))) leave(p,false);
        if(!moneyInstalled()) { say(p,Component.translatable("casino.rmodded.no_money").withStyle(ChatFormatting.RED)); return; }
        var seat=SEATS.computeIfAbsent(p.getUUID(),k->new Seat(pos,game,high));
        menu(p,seat);
    }

    /** True if the player is still at their station. */
    static boolean present(ServerPlayer p,Seat s) {
        return s!=null && p.level().isLoaded(s.pos) && p.position().closerThan(s.pos.getCenter(),REACH)
            && p.level().getBlockState(s.pos).getBlock() instanceof CasinoBlock b && b.game==s.game;
    }

    /** Leaves the station: an unfinished blackjack round is played out as a stand, then the tray is collected. */
    public static void leave(ServerPlayer p,boolean announce) {
        var s=SEATS.remove(p.getUUID());
        var bank=Bank.get(p.server);
        if(s!=null && s.inRound()) { s.current=s.hands.size(); finishBlackjack(p,s,bank,p.getRandom()); }
        long got=bank.collect(p.getUUID());
        if(announce) say(p,Component.translatable("casino.rmodded.left",got,bank.balance(p.getUUID())).withStyle(ChatFormatting.GRAY));
    }

    // ------------------------------------------------------------------ actions (from the clickable menu)
    public static void act(ServerPlayer p,String action,String arg) {
        var s=SEATS.get(p.getUUID());
        if(s==null || !present(p,s)) {
            if(s!=null) leave(p,false);
            say(p,Component.translatable("casino.rmodded.not_seated").withStyle(ChatFormatting.RED));
            return;
        }
        var bank=Bank.get(p.server);
        var id=p.getUUID();
        var rng=p.getRandom();
        boolean locked=s.inRound();
        switch(action) {
            case "more","less" -> {
                if(locked) { closed(p); return; }
                var ladder=Game.ladder(s.high);
                int i=java.util.Arrays.binarySearch(ladder,s.wager);
                if(i<0) i=0;
                i=Math.max(0,Math.min(ladder.length-1,i+(action.equals("more")?1:-1)));
                s.wager=ladder[i];
            }
            case "type" -> {
                if(locked) { closed(p); return; }
                setBet(s,arg);
            }
            case "bet" -> play(p,s,bank,rng);
            case "repeat" -> {
                if(locked) { closed(p); return; }
                if(s.lastBet==null) { say(p,Component.translatable("casino.rmodded.place_bet").withStyle(ChatFormatting.YELLOW)); break; }
                s.bet=s.lastBet; s.number=s.lastNumber; s.wager=s.lastWager;
                play(p,s,bank,rng);
            }
            case "hit" -> hit(p,s,bank,rng);
            case "stand" -> stand(p,s,bank,rng);
            case "double" -> doubleDown(p,s,bank,rng);
            case "split" -> split(p,s,bank,rng);
            case "collect" -> say(p,Component.translatable("casino.rmodded.collected",bank.collect(id),bank.balance(id)).withStyle(ChatFormatting.GREEN));
            case "claim" -> {
                long c=bank.claimComps(id);
                say(p,c>0?Component.translatable("casino.rmodded.comps",c).withStyle(ChatFormatting.GOLD)
                    :Component.translatable("casino.rmodded.no_comps",Bank.COMP_EVERY-bank.wagered(id)%Bank.COMP_EVERY).withStyle(ChatFormatting.GRAY));
            }
            case "balance" -> {}
            case "deposit" -> deposit(p,bank,arg.equals("all")?Integer.MAX_VALUE:64);
            case "withdraw" -> withdraw(p,bank,parse(arg,1));
            case "buy" -> buyDrink(p,s,bank,arg);
            case "leave" -> { leave(p,true); return; }
            default -> {}
        }
        if(SEATS.containsKey(id)) menu(p,s);
    }

    static void setBet(Seat s,String arg) {
        var parts=arg.split(":");
        s.bet=parts[0];
        s.number=parts.length>1?parse(parts[1],0):0;
    }
    static int parse(String v,int fallback) { try { return Integer.parseInt(v); } catch(NumberFormatException e) { return fallback; } }

    static void deposit(ServerPlayer p,Bank bank,int max) {
        int moved=0;
        for(var s:p.getInventory().items) {
            if(moved>=max) break;
            if(!s.is(money())) continue;
            int take=Math.min(s.getCount(),max-moved);
            s.shrink(take);
            moved+=take;
        }
        p.getInventory().setChanged();
        bank.deposit(p.getUUID(),moved);
        say(p,Component.translatable("casino.rmodded.deposited",moved,bank.balance(p.getUUID())).withStyle(ChatFormatting.GREEN));
    }
    static void withdraw(ServerPlayer p,Bank bank,int amount) {
        if(bank.balance(p.getUUID())<amount) { insufficient(p); return; }
        long got=bank.withdraw(p.getUUID(),amount);
        int max=money().getDefaultMaxStackSize();
        for(long left=got;left>0;) {
            int n=(int)Math.min(max,left);
            var stack=new ItemStack(money(),n);
            if(!p.getInventory().add(stack)) p.drop(stack,false);
            left-=n;
        }
        say(p,Component.translatable("casino.rmodded.withdrew",got,bank.balance(p.getUUID())).withStyle(ChatFormatting.GREEN));
    }

    static void buyDrink(ServerPlayer p,Seat s,Bank bank,String choice) {
        if(s.game!=Game.BAR) return;
        int price=switch(choice) { case "beer" -> 6; case "house" -> 10; case "vip" -> 25; case "herbal" -> 20; default -> 0; };
        if(price==0) return;
        Item item=switch(choice) {
            case "beer" -> CasinoModule.BEER.get();
            case "house" -> CasinoModule.HOUSE_COCKTAIL.get();
            case "vip" -> CasinoModule.VIP_COCKTAIL.get();
            default -> CasinoModule.HERBAL_ROLL.get();
        };
        if(bank.balance(p.getUUID())<price) { insufficient(p); return; }
        bank.withdraw(p.getUUID(),price);
        var drink=new ItemStack(item);
        if(!p.getInventory().add(drink)) p.drop(drink,false);
        say(p,Component.translatable("casino.rmodded.drink_bought",drink.getHoverName(),price).withStyle(ChatFormatting.GREEN));
    }

    // ------------------------------------------------------------------ rounds
    static void play(ServerPlayer p,Seat s,Bank bank,RandomSource rng) {
        if(s.game==Game.CASHIER || s.game==Game.BAR) return;
        if(s.inRound()) { closed(p); return; }
        var id=p.getUUID();
        if(!bank.stake(id,s.wager)) { insufficient(p); return; }
        s.lastBet=s.bet; s.lastNumber=s.number; s.lastWager=s.wager;
        say(p,Component.translatable("casino.rmodded.closed").withStyle(ChatFormatting.DARK_GRAY));
        long w=s.wager;
        switch(s.game) {
            case REDSTONE_SLOTS, DRAGON_LUCK -> {
                boolean dragon=s.game==Game.DRAGON_LUCK;
                var weights=dragon?Games.DRAGON_WEIGHTS:Games.REDSTONE_WEIGHTS;
                var a=Games.spinReel(rng,weights); var b=Games.spinReel(rng,weights); var c=Games.spinReel(rng,weights);
                say(p,Component.literal("[ "+a.label+" | "+b.label+" | "+c.label+" ]").withStyle(ChatFormatting.AQUA));
                if(dragon) bank.feedJackpot(Math.max(1,Math.round(w*JACKPOT_SHARE)));
                int mult=dragon?Games.dragonPay(a,b,c):Games.redstonePay(a,b,c);
                // Progressive pool, never less than 1,000x the stake so high-limit wins stay meaningful.
                if(mult<0) { long pot=bank.winJackpot(); payout(p,bank,w,Math.max(pot,w*1000),true,0); }
                else payout(p,bank,w,w*mult,mult>=500,mult);
            }
            case NEON_ALLEY, STORM_CROWN, SUGAR_GARDEN, GOLD_HEIST, HERBAL_TRAIL -> {
                var kind=FeatureSlots.Kind.valueOf(s.game.name());
                var spin=FeatureSlots.spin(kind,rng);
                say(p,Component.literal(kind.rules).withStyle(ChatFormatting.AQUA));
                for(String line:spin.display()) say(p,Component.literal("  "+line).withStyle(ChatFormatting.WHITE));
                say(p,Component.literal(spin.feature()+" · "+spin.multiplier()+"× return").withStyle(ChatFormatting.GOLD));
                payout(p,bank,w,w*spin.multiplier(),spin.multiplier()>=100,spin.multiplier());
            }
            case ROULETTE -> {
                var bet=parseEnum(Games.RouletteBet.class,s.bet,Games.RouletteBet.RED);
                int pocket=rng.nextInt(37);
                boolean red=Games.RED.contains(pocket);
                say(p,Component.translatable("casino.rmodded.roulette",pocket,pocket==0?"green":red?"red":"black").withStyle(ChatFormatting.AQUA));
                int mult=Games.roulettePay(bet,s.number,pocket);
                payout(p,bank,w,w*mult,false,mult);
            }
            case DICE -> {
                var bet=parseEnum(Games.DiceBet.class,s.bet,Games.DiceBet.BIG);
                int a=1+rng.nextInt(6), b=1+rng.nextInt(6), c=1+rng.nextInt(6);
                say(p,Component.translatable("casino.rmodded.dice",a,b,c,a+b+c).withStyle(ChatFormatting.AQUA));
                int mult=Games.dicePay(bet,Math.max(1,Math.min(6,s.number)),a,b,c);
                payout(p,bank,w,w*mult,mult>=181,mult);
            }
            case FORTUNE -> {
                var bet=parseEnum(Games.Wheel.class,s.bet,Games.Wheel.ONE);
                var landed=Games.spinWheel(rng);
                say(p,Component.translatable("casino.rmodded.wheel",landed.name()).withStyle(ChatFormatting.AQUA));
                int mult=landed==bet?bet.odds+1:0;
                payout(p,bank,w,w*mult,landed==bet && bet==Games.Wheel.JACKPOT,mult);
            }
            case BACCARAT -> {
                var bet=parseEnum(Games.BaccaratBet.class,s.bet,Games.BaccaratBet.BANKER);
                var coup=Games.baccarat(rng);
                say(p,Component.translatable("casino.rmodded.baccarat",cards(coup.player()),coup.playerTotal(),cards(coup.banker()),coup.bankerTotal()).withStyle(ChatFormatting.AQUA));
                double pay=Games.baccaratPay(bet,coup);
                payout(p,bank,w,(long)Math.floor(w*pay),false,(int)Math.floor(pay));
            }
            case BLACKJACK -> dealBlackjack(p,s,bank,rng);
            default -> bank.settle(id,w,w);
        }
    }

    static <E extends Enum<E>> E parseEnum(Class<E> type,String name,E fallback) {
        try { return Enum.valueOf(type,name); } catch(IllegalArgumentException e) { return fallback; }
    }

    /** Settles one stake and announces the result with the casino messages. */
    static void payout(ServerPlayer p,Bank bank,long stake,long returned,boolean jackpot,int multiplier) {
        bank.settle(p.getUUID(),stake,returned);
        if(returned>stake || (returned>0 && jackpot)) {
            if(jackpot) say(p,Component.translatable("casino.rmodded.jackpot").withStyle(ChatFormatting.GOLD,ChatFormatting.BOLD));
            say(p,Component.translatable("casino.rmodded.won",returned).withStyle(ChatFormatting.GREEN));
            if(multiplier>=5) say(p,Component.translatable("casino.rmodded.multiplied",multiplier).withStyle(ChatFormatting.LIGHT_PURPLE));
            say(p,Component.translatable("casino.rmodded.fortune").withStyle(ChatFormatting.GOLD));
            p.level().playSound(null,p.blockPosition(),jackpot?SoundEvents.UI_TOAST_CHALLENGE_COMPLETE:SoundEvents.PLAYER_LEVELUP,SoundSource.PLAYERS,0.8F,1.2F);
        } else if(returned==stake && returned>0) {
            say(p,Component.translatable("casino.rmodded.push").withStyle(ChatFormatting.GRAY));
        } else {
            say(p,Component.translatable("casino.rmodded.lost").withStyle(ChatFormatting.RED));
        }
    }

    // ------------------------------------------------------------------ blackjack
    static void dealBlackjack(ServerPlayer p,Seat s,Bank bank,RandomSource rng) {
        s.hands.clear(); s.stakes.clear(); s.dealer.clear(); s.splitDone=false;
        s.deck=new Games.BlackjackDeck(rng);
        var hand=new ArrayList<Games.PlayingCard>();
        hand.add(s.deck.draw());
        s.dealer.add(s.deck.draw());
        hand.add(s.deck.draw());
        s.dealer.add(s.deck.draw());
        s.hands.add(hand);
        s.stakes.add(s.wager);
        s.current=0;
        boolean playerBJ=Games.blackjack(hand), dealerBJ=Games.blackjack(s.dealer);
        if(playerBJ || dealerBJ) {
            showBlackjack(p,s,true);
            long w=s.wager;
            s.current=-1;
            s.deck=null;
            if(playerBJ && dealerBJ) payout(p,bank,w,w,false,1);
            else if(playerBJ) payout(p,bank,w,w+w*3/2,false,2);
            else payout(p,bank,w,0,false,0);
            return;
        }
        showBlackjack(p,s,false);
    }
    static void hit(ServerPlayer p,Seat s,Bank bank,RandomSource rng) {
        if(s.game!=Game.BLACKJACK || !s.inRound()) return;
        say(p,Component.translatable("casino.rmodded.host.hit").withStyle(ChatFormatting.LIGHT_PURPLE));
        var hand=s.hands.get(s.current);
        hand.add(s.deck.draw());
        if(Games.bjTotal(hand)>21) say(p,Component.translatable("casino.rmodded.host.bust").withStyle(ChatFormatting.LIGHT_PURPLE));
        if(Games.bjTotal(hand)>=21) advance(p,s,bank,rng); else showBlackjack(p,s,false);
    }
    static void stand(ServerPlayer p,Seat s,Bank bank,RandomSource rng) {
        if(s.game!=Game.BLACKJACK || !s.inRound()) return;
        say(p,Component.translatable("casino.rmodded.host.stand").withStyle(ChatFormatting.LIGHT_PURPLE));
        advance(p,s,bank,rng);
    }
    static void doubleDown(ServerPlayer p,Seat s,Bank bank,RandomSource rng) {
        if(s.game!=Game.BLACKJACK || !s.inRound()) return;
        var hand=s.hands.get(s.current);
        if(hand.size()!=2) { say(p,Component.translatable("casino.rmodded.cannot_double").withStyle(ChatFormatting.GRAY)); return; }
        long extra=s.stakes.get(s.current);
        if(!bank.stake(p.getUUID(),extra)) { insufficient(p); return; }
        say(p,Component.translatable("casino.rmodded.host.double").withStyle(ChatFormatting.LIGHT_PURPLE));
        s.stakes.set(s.current,extra*2);
        hand.add(s.deck.draw());
        advance(p,s,bank,rng);
    }
    static void split(ServerPlayer p,Seat s,Bank bank,RandomSource rng) {
        if(s.game!=Game.BLACKJACK || !s.inRound()) return;
        var hand=s.hands.get(s.current);
        if(s.splitDone || hand.size()!=2 || hand.get(0).rank()!=hand.get(1).rank()) {
            say(p,Component.translatable("casino.rmodded.cannot_split").withStyle(ChatFormatting.GRAY)); return;
        }
        long extra=s.stakes.get(s.current);
        if(!bank.stake(p.getUUID(),extra)) { insufficient(p); return; }
        s.splitDone=true;
        var splitCard=hand.get(1);
        hand.remove(1);
        hand.add(s.deck.draw());
        s.hands.add(new ArrayList<>(List.of(splitCard,s.deck.draw())));
        s.stakes.add(extra);
        if(splitCard.rank()==1) { s.current=s.hands.size(); finishBlackjack(p,s,bank,rng); return; } // split aces: one card each
        if(Games.bjTotal(hand)>=21) advance(p,s,bank,rng); else showBlackjack(p,s,false);
    }
    static void advance(ServerPlayer p,Seat s,Bank bank,RandomSource rng) {
        s.current++;
        while(s.current<s.hands.size() && Games.bjTotal(s.hands.get(s.current))>=21) s.current++;
        if(s.current>=s.hands.size()) finishBlackjack(p,s,bank,rng); else showBlackjack(p,s,false);
    }
    /** Dealer plays (only if a hand is still live) and every hand settles. */
    static void finishBlackjack(ServerPlayer p,Seat s,Bank bank,RandomSource rng) {
        boolean live=s.hands.stream().anyMatch(h->Games.bjTotal(h)<=21);
        if(live) Games.dealerPlay(s.dealer,s.deck);
        showBlackjack(p,s,true);
        for(int i=0;i<s.hands.size();i++) {
            long stake=s.stakes.get(i);
            long ret=(long)Math.floor(stake*Games.bjSettle(s.hands.get(i),s.dealer));
            payout(p,bank,stake,ret,false,ret>stake?2:0);
        }
        s.current=-1;
        s.deck=null;
    }
    static void showBlackjack(ServerPlayer p,Seat s,boolean reveal) {
        BlackjackView.send(p,s,reveal);
        var line=Component.literal("Dealer: ").withStyle(ChatFormatting.DARK_AQUA)
            .append(Component.literal(reveal?blackjackCards(s.dealer)+" ("+Games.bjTotal(s.dealer)+")":s.dealer.getFirst()+" [hidden]").withStyle(ChatFormatting.WHITE));
        say(p,line);
        for(int i=0;i<s.hands.size();i++) {
            var h=s.hands.get(i);
            say(p,Component.literal((i==s.current && !reveal?"> ":"  ")+"Hand "+(i+1)+": ").withStyle(ChatFormatting.DARK_AQUA)
                .append(Component.literal(blackjackCards(h)+" ("+Games.bjTotal(h)+")  stake "+s.stakes.get(i)).withStyle(ChatFormatting.WHITE)));
        }
    }
    static String blackjackCards(List<Games.PlayingCard> hand) {
        var b=new StringBuilder();
        for(var c:hand) { if(b.length()>0) b.append(' '); b.append(c); }
        return b.toString();
    }
    static String cards(List<Integer> hand) {
        var b=new StringBuilder();
        for(int c:hand) { if(b.length()>0) b.append(' '); b.append(Games.card(c)); }
        return b.toString();
    }

    // ------------------------------------------------------------------ messages and menu
    static void say(ServerPlayer p,Component c) { p.sendSystemMessage(c); }
    static void insufficient(ServerPlayer p) { say(p,Component.translatable("casino.rmodded.insufficient").withStyle(ChatFormatting.RED)); }
    static void closed(ServerPlayer p) { say(p,Component.translatable("casino.rmodded.closed").withStyle(ChatFormatting.DARK_GRAY)); }

    static MutableComponent button(String label,String command,String hover,ChatFormatting color) {
        return Component.literal("["+label+"]").withStyle(Style.EMPTY.withColor(color)
            .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND,"/casino "+command))
            .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT,Component.literal(hover))));
    }
    static void row(ServerPlayer p,MutableComponent... buttons) {
        var line=Component.literal("");
        for(var b:buttons) line.append(b).append(" ");
        say(p,line);
    }

    static void menu(ServerPlayer p,Seat s) {
        var bank=Bank.get(p.server);
        var id=p.getUUID();
        say(p,Component.literal("== "+s.game.title+(s.high?" (High Limit)":"")+" ==").withStyle(ChatFormatting.GOLD,ChatFormatting.BOLD));
        say(p,Component.translatable("casino.rmodded.status",bank.balance(id),bank.tray(id),bank.comps(id)).withStyle(ChatFormatting.GRAY));
        if(s.game==Game.CASHIER) {
            say(p,Component.translatable("casino.rmodded.carrying",carried(p)).withStyle(ChatFormatting.GRAY));
            row(p,button("Deposit all","deposit all","Move every Revival Money you carry into your balance",ChatFormatting.GREEN),
                button("Deposit 64","deposit 64","Deposit up to one stack",ChatFormatting.GREEN));
            row(p,button("Withdraw 1","withdraw 1","Take 1 Money out",ChatFormatting.YELLOW),
                button("Withdraw 10","withdraw 10","Take 10 Money out",ChatFormatting.YELLOW),
                button("Withdraw 64","withdraw 64","Take a stack out",ChatFormatting.YELLOW));
            row(p,button("View balance","balance","Refresh",ChatFormatting.GRAY),button("Leave","leave","Leave the window",ChatFormatting.RED));
            return;
        }
        if(s.game==Game.BAR) {
            say(p,Component.translatable("casino.rmodded.bar_menu").withStyle(ChatFormatting.AQUA));
            row(p,button("Beer · 6","buy beer","10 seconds of tipsy vision",ChatFormatting.GOLD),
                button("House Cocktail · 10","buy house","15 seconds of tipsy vision",ChatFormatting.AQUA));
            row(p,button("VIP Cocktail · 25","buy vip","25 seconds of tipsy vision and 10 seconds of slowness",ChatFormatting.LIGHT_PURPLE),
                button("Weed Joint · 20","buy herbal","Hold to smoke; visible smoke and 15 seconds of woozy vision",ChatFormatting.GREEN));
            row(p,button("Leave bar","leave","Leave the bar",ChatFormatting.RED));
            return;
        }
        if(s.game==Game.DRAGON_LUCK) say(p,Component.translatable("casino.rmodded.pot",bank.jackpot()).withStyle(ChatFormatting.LIGHT_PURPLE));
        if(s.game==Game.BLACKJACK && s.inRound()) {
            row(p,button("Hit","hit","Take a card",ChatFormatting.GREEN),button("Stand","stand","Keep this hand",ChatFormatting.YELLOW),
                button("Double down","double","Double the stake and take exactly one card",ChatFormatting.AQUA),
                button("Split","split","Split a pair into two hands (once)",ChatFormatting.AQUA));
            return;
        }
        say(p,Component.translatable("casino.rmodded.wager",s.wager,describe(s)).withStyle(ChatFormatting.WHITE));
        betTypes(p,s);
        row(p,button("Place bet","bet","Play a round at the current wager",ChatFormatting.GREEN),
            button("-","less","Decrease wager",ChatFormatting.YELLOW),button("+","more","Increase wager",ChatFormatting.YELLOW),
            button("Repeat last bet","repeat","Same bet and amount as last time",ChatFormatting.AQUA));
        row(p,button("Collect winnings","collect","Move the tray into your balance",ChatFormatting.GREEN),
            button("View balance","balance","Show balance, tray and comps",ChatFormatting.GRAY),
            button("Claim reward","claim","Claim comps: 10 Money for every 1,000 wagered",ChatFormatting.GOLD),
            button("Leave table","leave","Collect and stand up",ChatFormatting.RED));
    }
    static String describe(Seat s) {
        return switch(s.game) {
            case ROULETTE -> s.bet.equals("NUMBER")?"number "+s.number:s.bet.toLowerCase();
            case DICE -> s.bet.equals("TRIPLE")?"triple "+Math.max(1,s.number):s.bet.toLowerCase().replace('_',' ');
            case FORTUNE, BACCARAT -> s.bet.toLowerCase();
            default -> "spin";
        };
    }
    static void betTypes(ServerPlayer p,Seat s) {
        switch(s.game) {
            case ROULETTE -> {
                row(p,button("Red","type RED","1:1",ChatFormatting.RED),button("Black","type BLACK","1:1",ChatFormatting.DARK_GRAY),
                    button("Odd","type ODD","1:1",ChatFormatting.WHITE),button("Even","type EVEN","1:1",ChatFormatting.WHITE),
                    button("1-18","type LOW","1:1",ChatFormatting.WHITE),button("19-36","type HIGH","1:1",ChatFormatting.WHITE));
                row(p,button("1st 12","type DOZEN1","2:1",ChatFormatting.AQUA),button("2nd 12","type DOZEN2","2:1",ChatFormatting.AQUA),
                    button("3rd 12","type DOZEN3","2:1",ChatFormatting.AQUA),button("Zero","type NUMBER:0","35:1",ChatFormatting.GREEN),
                    button("Lucky 7","type NUMBER:7","35:1",ChatFormatting.GOLD),button("17","type NUMBER:17","35:1",ChatFormatting.GOLD));
            }
            case DICE -> row(p,button("Big","type BIG","11-17, 1:1, loses to triples",ChatFormatting.AQUA),
                button("Small","type SMALL","4-10, 1:1, loses to triples",ChatFormatting.AQUA),
                button("Any triple","type ANY_TRIPLE","30:1",ChatFormatting.GOLD),button("Triple 6","type TRIPLE:6","180:1",ChatFormatting.LIGHT_PURPLE));
            case FORTUNE -> row(p,button("1","type ONE","1:1",ChatFormatting.WHITE),button("2","type TWO","2:1",ChatFormatting.WHITE),
                button("5","type FIVE","5:1",ChatFormatting.AQUA),button("10","type TEN","10:1",ChatFormatting.AQUA),
                button("20","type TWENTY","20:1",ChatFormatting.LIGHT_PURPLE),button("Villager","type VILLAGER","40:1",ChatFormatting.GOLD),
                button("JACKPOT","type JACKPOT","40:1",ChatFormatting.GOLD));
            case BACCARAT -> row(p,button("Player","type PLAYER","1:1",ChatFormatting.AQUA),
                button("Banker","type BANKER","1:1 less 5%",ChatFormatting.RED),button("Tie","type TIE","8:1",ChatFormatting.GREEN));
            default -> {}
        }
    }
}
