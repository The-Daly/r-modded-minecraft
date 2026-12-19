package com.rmodded.casino;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.RandomSource;

/** Pure casino game rules. Every method takes the random source so odds can be tested exactly. */
public final class Games {
    private Games() {}

    /** Outcome of one bet: total returned to the player (0 on a loss, stake included on a win) and a message key. */
    public record Result(long returned,String message,String detail) {
        public boolean won() { return returned>0; }
    }

    // ---------------------------------------------------------------- slots
    /** Reel symbols; BLANK stops pay nothing, as on real reels. */
    public enum Symbol { CHERRY("Cherry"), REDSTONE("Redstone"), BELL("Bell"), EMERALD("Emerald"), DIAMOND("Diamond"), SEVEN("Seven"), DRAGON("Dragon"), BLANK("-");
        public final String label; Symbol(String l) { label=l; } }
    /** Stops per symbol on each reel (34 stops); exact return 93.5%. */
    public static final int[] REDSTONE_WEIGHTS={4,6,5,3,2,1,0,13};
    /** Stops per symbol on each reel (36 stops); exact return 90.7% before the progressive jackpot. */
    public static final int[] DRAGON_WEIGHTS={4,6,5,3,2,1,1,14};

    public static Symbol spinReel(RandomSource r,int[] weights) {
        int total=0; for(int w:weights) total+=w;
        int roll=r.nextInt(total);
        for(int i=0;i<weights.length;i++) { roll-=weights[i]; if(roll<0) return Symbol.values()[i]; }
        throw new IllegalStateException();
    }

    /** Paytable: total returned per unit bet for a classic line, or 0. */
    public static int redstonePay(Symbol a,Symbol b,Symbol c) {
        if(a==b && b==c && a!=Symbol.BLANK) return switch(a) {
            case SEVEN -> 500; case DIAMOND -> 100; case EMERALD -> 50; case BELL -> 20; case REDSTONE -> 10; case CHERRY -> 10; default -> 0;
        };
        return cherries(a,b,c);
    }
    /** Dragon Luck: three dragons win the progressive jackpot (signalled by -1); other lines pay as listed. */
    public static int dragonPay(Symbol a,Symbol b,Symbol c) {
        if(a==Symbol.DRAGON && b==Symbol.DRAGON && c==Symbol.DRAGON) return -1;
        if(a==b && b==c && a!=Symbol.BLANK) return switch(a) {
            case SEVEN -> 500; case DIAMOND -> 200; case EMERALD -> 60; case BELL -> 25; case REDSTONE -> 12; case CHERRY -> 10; default -> 0;
        };
        return cherries(a,b,c);
    }
    private static int cherries(Symbol a,Symbol b,Symbol c) {
        int n=(a==Symbol.CHERRY?1:0)+(b==Symbol.CHERRY?1:0)+(c==Symbol.CHERRY?1:0);
        return n==2?5:n==1?2:0;
    }
    /** Exact return-to-player of a paytable over every reel stop combination (dragon jackpot counted as 0). */
    public static double slotReturn(int[] weights,boolean dragon) {
        int total=0; for(int w:weights) total+=w;
        double sum=0;
        var s=Symbol.values();
        for(int i=0;i<s.length;i++) for(int j=0;j<s.length;j++) for(int k=0;k<s.length;k++) {
            double p=(double)weights[i]*weights[j]*weights[k]/((double)total*total*total);
            if(p==0) continue;
            int pay=dragon?dragonPay(s[i],s[j],s[k]):redstonePay(s[i],s[j],s[k]);
            sum+=p*Math.max(0,pay);
        }
        return sum;
    }

    // ---------------------------------------------------------------- roulette
    public static final java.util.Set<Integer> RED=java.util.Set.of(1,3,5,7,9,12,14,16,18,19,21,23,25,27,30,32,34,36);
    public enum RouletteBet { RED, BLACK, ODD, EVEN, LOW, HIGH, DOZEN1, DOZEN2, DOZEN3, NUMBER }
    /** Total returned per unit for a European wheel pocket (0..36). */
    public static int roulettePay(RouletteBet bet,int number,int pocket) {
        if(pocket==0) return bet==RouletteBet.NUMBER && number==0?36:0;
        return switch(bet) {
            case RED -> RED.contains(pocket)?2:0;
            case BLACK -> RED.contains(pocket)?0:2;
            case ODD -> pocket%2==1?2:0;
            case EVEN -> pocket%2==0?2:0;
            case LOW -> pocket<=18?2:0;
            case HIGH -> pocket>=19?2:0;
            case DOZEN1 -> pocket<=12?3:0;
            case DOZEN2 -> pocket>=13 && pocket<=24?3:0;
            case DOZEN3 -> pocket>=25?3:0;
            case NUMBER -> pocket==number?36:0;
        };
    }

    // ---------------------------------------------------------------- dice (sic bo)
    public enum DiceBet { BIG, SMALL, ANY_TRIPLE, TRIPLE }
    public static int dicePay(DiceBet bet,int chosen,int a,int b,int c) {
        boolean triple=a==b && b==c;
        int sum=a+b+c;
        return switch(bet) {
            case BIG -> !triple && sum>=11?2:0;
            case SMALL -> !triple && sum<=10?2:0;
            case ANY_TRIPLE -> triple?31:0;
            case TRIPLE -> triple && a==chosen?181:0;
        };
    }

    // ---------------------------------------------------------------- big six wheel
    public enum Wheel { ONE(1,24), TWO(2,15), FIVE(5,7), TEN(10,4), TWENTY(20,2), VILLAGER(40,1), JACKPOT(40,1);
        public final int odds, segments; Wheel(int o,int s) { odds=o; segments=s; } }
    public static final int WHEEL_SEGMENTS=54;
    public static Wheel spinWheel(RandomSource r) {
        int roll=r.nextInt(WHEEL_SEGMENTS);
        for(var w:Wheel.values()) { roll-=w.segments; if(roll<0) return w; }
        throw new IllegalStateException();
    }

    // ---------------------------------------------------------------- cards
    /** Rank-only draws are used by baccarat. Blackjack uses a shuffled 52-card deck below. */
    public static int draw(RandomSource r) { return 1+r.nextInt(13); }
    public static String card(int rank) {
        return switch(rank) { case 1 -> "A"; case 11 -> "J"; case 12 -> "Q"; case 13 -> "K"; default -> Integer.toString(rank); };
    }

    public enum Suit {
        SPADES("♠"), HEARTS("♥"), DIAMONDS("♦"), CLUBS("♣");
        public final String symbol;
        Suit(String symbol) { this.symbol=symbol; }
    }
    public record PlayingCard(int rank,Suit suit) {
        public PlayingCard {
            if(rank<1 || rank>13 || suit==null) throw new IllegalArgumentException("Invalid playing card");
        }
        @Override public String toString() { return card(rank)+suit.symbol; }
    }
    /** A complete deck, shuffled once before each blackjack round and drawn without replacement. */
    public static final class BlackjackDeck {
        private final List<PlayingCard> cards=new ArrayList<>(52);
        private int next;
        public BlackjackDeck(RandomSource rng) {
            for(Suit suit:Suit.values()) for(int rank=1;rank<=13;rank++) cards.add(new PlayingCard(rank,suit));
            for(int i=cards.size()-1;i>0;i--) {
                int j=rng.nextInt(i+1);
                var temp=cards.get(i); cards.set(i,cards.get(j)); cards.set(j,temp);
            }
        }
        public PlayingCard draw() {
            if(next>=cards.size()) throw new IllegalStateException("Blackjack deck exhausted");
            return cards.get(next++);
        }
        public int remaining() { return cards.size()-next; }
    }

    // ---------------------------------------------------------------- blackjack
    public static int bjValue(int rank) { return rank==1?11:Math.min(10,rank); }
    /** Best hand total, counting aces as 1 where needed. */
    public static int bjTotal(List<PlayingCard> hand) {
        int total=0, aces=0;
        for(var c:hand) { total+=bjValue(c.rank()); if(c.rank()==1) aces++; }
        while(total>21 && aces-->0) total-=10;
        return total;
    }
    public static boolean blackjack(List<PlayingCard> hand) { return hand.size()==2 && bjTotal(hand)==21; }
    /** Dealer draws to 17 and stands on all 17s. */
    public static void dealerPlay(List<PlayingCard> dealer,BlackjackDeck deck) { while(bjTotal(dealer)<17) dealer.add(deck.draw()); }
    /** Returned per unit for a finished player hand against a finished dealer hand (natural handled by caller). */
    public static double bjSettle(List<PlayingCard> player,List<PlayingCard> dealer) {
        int p=bjTotal(player), d=bjTotal(dealer);
        if(p>21) return 0;
        if(d>21 || p>d) return 2;
        return p==d?1:0;
    }

    // ---------------------------------------------------------------- baccarat
    public enum BaccaratBet { PLAYER, BANKER, TIE }
    public record Coup(List<Integer> player,List<Integer> banker,int playerTotal,int bankerTotal) {}
    static int bacValue(int rank) { return rank>=10?0:rank; }
    static int bacTotal(List<Integer> hand) { int t=0; for(int c:hand) t+=bacValue(c); return t%10; }
    /** Deals one punto banco coup with the standard third-card rules. */
    public static Coup baccarat(RandomSource r) {
        var p=new ArrayList<Integer>(List.of(draw(r),draw(r)));
        var b=new ArrayList<Integer>(List.of(draw(r),draw(r)));
        int pt=bacTotal(p), bt=bacTotal(b);
        if(pt<8 && bt<8) {
            Integer third=null;
            if(pt<=5) { third=draw(r); p.add(third); }
            if(third==null) { if(bt<=5) b.add(draw(r)); }
            else {
                int t=bacValue(third);
                boolean draw=switch(bt) {
                    case 0,1,2 -> true;
                    case 3 -> t!=8;
                    case 4 -> t>=2 && t<=7;
                    case 5 -> t>=4 && t<=7;
                    case 6 -> t==6 || t==7;
                    default -> false;
                };
                if(draw) b.add(draw(r));
            }
        }
        return new Coup(p,b,bacTotal(p),bacTotal(b));
    }
    /** Returned per unit (banker wins pay 0.95 profit). Player/Banker push on a tie. */
    public static double baccaratPay(BaccaratBet bet,Coup c) {
        boolean tie=c.playerTotal()==c.bankerTotal();
        return switch(bet) {
            case TIE -> tie?9:0;
            case PLAYER -> tie?1:c.playerTotal()>c.bankerTotal()?2:0;
            case BANKER -> tie?1:c.bankerTotal()>c.playerTotal()?1.95:0;
        };
    }
}
