package com.rmodded.casino;

import com.rmodded.RModded;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterLists;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("rmodded")
@PrefixGameTestTemplate(false)
public class CasinoTests {
    static void near(GameTestHelper h,double actual,double expected,double tol,String what) {
        h.assertTrue(Math.abs(actual-expected)<=tol,what+": expected "+expected+" got "+actual);
    }

    @GameTest(template="empty",templateNamespace="rmodded")
    public static void slotOdds(GameTestHelper h) {
        near(h,Games.slotReturn(Games.REDSTONE_WEIGHTS,false),0.935,0.002,"Redstone Slots return");
        near(h,Games.slotReturn(Games.DRAGON_WEIGHTS,true),0.907,0.002,"Dragon Luck base return");
        var r=RandomSource.create(1);
        int dragons=0;
        for(int i=0;i<36000;i++) if(Games.spinReel(r,Games.DRAGON_WEIGHTS)==Games.Symbol.DRAGON) dragons++;
        near(h,dragons/36000.0,1/36.0,0.004,"Dragon stop frequency");
        h.assertTrue(Games.dragonPay(Games.Symbol.DRAGON,Games.Symbol.DRAGON,Games.Symbol.DRAGON)==-1,"Three dragons must hit the jackpot");
        h.assertTrue(Games.redstonePay(Games.Symbol.BLANK,Games.Symbol.BLANK,Games.Symbol.BLANK)==0,"Blanks must not pay");
        h.succeed();
    }

    @GameTest(template="empty",templateNamespace="rmodded")
    public static void featureSlots(GameTestHelper h) {
        var rng=RandomSource.create(20261219);
        for(var kind:FeatureSlots.Kind.values()) {
            long total=0;int wins=0;
            for(int i=0;i<3000;i++) {
                var spin=FeatureSlots.spin(kind,rng);
                h.assertTrue(spin.display().size()==kind.rows,"Wrong row count for "+kind);
                h.assertTrue(spin.display().stream().allMatch(row->row.length()==kind.columns*2-1),"Wrong grid width for "+kind);
                h.assertTrue(spin.multiplier()>=0 && spin.multiplier()<=250,"Invalid payout for "+kind);
                total+=spin.multiplier();if(spin.multiplier()>0)wins++;
            }
            h.assertTrue(wins>0 && wins<3000,"Slot outcomes must include wins and losses: "+kind);
            h.assertTrue(total>0,"Slot never pays: "+kind);
        }
        h.succeed();
    }

    @GameTest(template="empty",templateNamespace="rmodded")
    public static void tableOdds(GameTestHelper h) {
        // European roulette: every bet returns 36/37.
        for(var bet:Games.RouletteBet.values()) {
            double ret=0;
            for(int pocket=0;pocket<37;pocket++) ret+=Games.roulettePay(bet,17,pocket)/37.0;
            near(h,ret,36/37.0,1e-9,"Roulette "+bet);
        }
        // Sic bo, exact over 216 rolls.
        double big=0, any=0, six=0;
        for(int a=1;a<=6;a++) for(int b=1;b<=6;b++) for(int c=1;c<=6;c++) {
            big+=Games.dicePay(Games.DiceBet.BIG,0,a,b,c)/216.0;
            any+=Games.dicePay(Games.DiceBet.ANY_TRIPLE,0,a,b,c)/216.0;
            six+=Games.dicePay(Games.DiceBet.TRIPLE,6,a,b,c)/216.0;
        }
        near(h,big,1-0.0278,0.0005,"Dice big");
        near(h,any,31*6/216.0,1e-9,"Dice any triple");
        near(h,six,181/216.0,1e-9,"Dice triple six");
        // Big six wheel: 54 segments, standard layout.
        int segs=0; for(var w:Games.Wheel.values()) segs+=w.segments;
        h.assertTrue(segs==Games.WHEEL_SEGMENTS,"Wheel must have 54 segments");
        near(h,(Games.Wheel.ONE.odds+1)*Games.Wheel.ONE.segments/54.0,0.8889,0.001,"Wheel $1 return");
        near(h,(Games.Wheel.JACKPOT.odds+1)/54.0,0.7593,0.001,"Wheel jackpot return");
        h.succeed();
    }

    @GameTest(template="empty",templateNamespace="rmodded",timeoutTicks=400)
    public static void baccaratOdds(GameTestHelper h) {
        var r=RandomSource.create(2026);
        int n=300000;
        double player=0, banker=0, tie=0;
        for(int i=0;i<n;i++) {
            var c=Games.baccarat(r);
            h.assertTrue(c.player().size()<=3 && c.banker().size()<=3,"Too many cards");
            player+=Games.baccaratPay(Games.BaccaratBet.PLAYER,c);
            banker+=Games.baccaratPay(Games.BaccaratBet.BANKER,c);
            tie+=Games.baccaratPay(Games.BaccaratBet.TIE,c);
        }
        near(h,player/n,0.9876,0.006,"Baccarat player return");
        near(h,banker/n,0.9894,0.006,"Baccarat banker return");
        near(h,tie/n,0.8564,0.03,"Baccarat tie return");
        h.succeed();
    }

    @GameTest(template="empty",templateNamespace="rmodded")
    public static void blackjackRules(GameTestHelper h) {
        var deck=new Games.BlackjackDeck(RandomSource.create(42));
        var unique=new java.util.HashSet<Games.PlayingCard>();
        for(int i=0;i<52;i++) h.assertTrue(unique.add(deck.draw()),"A deck must not repeat a card");
        h.assertTrue(deck.remaining()==0 && unique.size()==52,"A deck contains all 52 cards");
        h.assertTrue(Games.bjTotal(bjHand(1,13))==21 && Games.blackjack(bjHand(1,13)),"Ace-king is blackjack");
        h.assertTrue(Games.bjTotal(bjHand(1,1,9))==21,"Aces must count low when needed");
        h.assertTrue(Games.bjTotal(bjHand(10,9,5))==24,"Bust total");
        var soft17=new ArrayList<>(bjHand(1,6));
        Games.dealerPlay(soft17,new Games.BlackjackDeck(RandomSource.create(3)));
        h.assertTrue(soft17.size()==2,"Dealer must stand on soft 17");
        var sixteen=new ArrayList<>(bjHand(10,6));
        Games.dealerPlay(sixteen,new Games.BlackjackDeck(RandomSource.create(3)));
        h.assertTrue(Games.bjTotal(sixteen)>=17,"Dealer must draw to 17");
        near(h,Games.bjSettle(bjHand(10,9),bjHand(10,8)),2,0,"Win pays even money");
        near(h,Games.bjSettle(bjHand(10,8),bjHand(10,8)),1,0,"Push returns stake");
        near(h,Games.bjSettle(bjHand(10,9,5),bjHand(10,6,9)),0,0,"Player bust loses even if dealer busts");
        near(h,Games.bjSettle(bjHand(10,7),bjHand(10,6,9)),2,0,"Dealer bust pays");
        h.succeed();
    }

    private static List<Games.PlayingCard> bjHand(int... ranks) {
        var cards=new ArrayList<Games.PlayingCard>();
        for(int rank:ranks) cards.add(new Games.PlayingCard(rank,Games.Suit.SPADES));
        return cards;
    }

    @GameTest(template="empty",templateNamespace="rmodded")
    public static void bankLedger(GameTestHelper h) {
        var bank=new Bank();
        var id=java.util.UUID.randomUUID();
        bank.deposit(id,500);
        h.assertTrue(!bank.stake(id,600) && bank.balance(id)==500,"Over-stake must fail cleanly");
        h.assertTrue(bank.stake(id,100) && bank.balance(id)==400 && bank.escrow(id)==100,"Stake into escrow");
        bank.settle(id,100,250);
        h.assertTrue(bank.escrow(id)==0 && bank.tray(id)==250,"Settle moves payout to tray");
        h.assertTrue(bank.collect(id)==250 && bank.balance(id)==650,"Collect tray");
        h.assertTrue(bank.stake(id,100) && bank.refund(id)==100 && bank.balance(id)==650,"Refund escrow");
        h.assertTrue(bank.wagered(id)==100,"Refunded stake must not count as wagered");
        for(int i=0;i<9;i++) { h.assertTrue(bank.stake(id,100),"Stake "+i); bank.settle(id,100,100); bank.collect(id); }
        h.assertTrue(bank.comps(id)==Bank.COMP_REWARD,"1,000 wagered should earn one reward: "+bank.comps(id)+" wagered "+bank.wagered(id));
        long c=bank.claimComps(id);
        h.assertTrue(c==Bank.COMP_REWARD && bank.comps(id)==0,"Claim comps");
        bank.stake(id,100);
        h.assertTrue(bank.comps(id)==0,"Claimed comps must not be re-earned");
        bank.feedJackpot(50);
        var copy=Bank.load(bank.save(new net.minecraft.nbt.CompoundTag(),h.getLevel().registryAccess()),h.getLevel().registryAccess());
        h.assertTrue(copy.balance(id)==bank.balance(id) && copy.escrow(id)==bank.escrow(id) && copy.jackpot()==Bank.JACKPOT_SEED+50,"Ledger lost on save");
        h.assertTrue(copy.winJackpot()==Bank.JACKPOT_SEED+50 && copy.jackpot()==Bank.JACKPOT_SEED,"Jackpot must reseed after a win");
        h.succeed();
    }

    @GameTest(template="empty",templateNamespace="rmodded",timeoutTicks=200)
    public static void tableSession(GameTestHelper h) {
        var level=h.getLevel();
        var player=FakePlayerFactory.get(level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"HighRoller"));
        var pos=h.absolutePos(new BlockPos(1,1,1));
        player.moveTo(pos.offset(1,0,0).getBottomCenter());
        player.getInventory().clearContent();
        var bank=Bank.get(level.getServer());
        var id=player.getUUID();
        if(!Tables.moneyInstalled()) { h.succeed(); return; }
        var money=BuiltInRegistries.ITEM.get(Tables.MONEY);
        player.getInventory().add(new ItemStack(money,64));
        player.getInventory().add(new ItemStack(money,36));
        level.setBlock(pos,CasinoModule.CASHIER.get().defaultBlockState(),3);
        Tables.sit(player,pos,Game.CASHIER,false);
        Tables.act(player,"deposit","all");
        h.assertTrue(bank.balance(id)==100 && Tables.carried(player)==0,"Deposit all failed: "+bank.balance(id));
        Tables.act(player,"withdraw","10");
        h.assertTrue(bank.balance(id)==90 && Tables.carried(player)==10,"Withdraw failed");
        Tables.act(player,"withdraw","1000");
        h.assertTrue(bank.balance(id)==90,"Over-withdraw must fail");
        Tables.act(player,"leave","");
        // Blackjack: a full round leaves nothing in escrow, whatever the cards.
        level.setBlock(pos,CasinoModule.BLACKJACK.get().defaultBlockState(),3);
        Tables.sit(player,pos,Game.BLACKJACK,false);
        Tables.act(player,"more","");
        h.assertTrue(Tables.seat(player).wager()==2,"Wager ladder");
        long before=bank.balance(id);
        Tables.act(player,"bet","");
        h.assertTrue(bank.balance(id)==before-2,"Stake not taken");
        if(Tables.seat(player).inRound()) {
            Tables.act(player,"more","");
            h.assertTrue(Tables.seat(player).wager()==2,"Wager changed while betting is closed");
            Tables.act(player,"stand","");
        }
        h.assertTrue(!Tables.seat(player).inRound() && bank.escrow(id)==0,"Round left escrow behind");
        // Every other game settles in one action.
        for(var game:new Game[]{Game.ROULETTE,Game.DICE,Game.FORTUNE,Game.BACCARAT,Game.REDSTONE_SLOTS}) {
            Tables.act(player,"leave","");
            var block=switch(game) { case ROULETTE -> CasinoModule.ROULETTE; case DICE -> CasinoModule.DICE; case FORTUNE -> CasinoModule.FORTUNE;
                case BACCARAT -> CasinoModule.BACCARAT; default -> CasinoModule.REDSTONE_SLOTS; };
            level.setBlock(pos,block.get().defaultBlockState(),3);
            Tables.sit(player,pos,game,false);
            Tables.act(player,"bet","");
            Tables.act(player,"repeat","");
            h.assertTrue(bank.escrow(id)==0,game+" left escrow behind");
        }
        // Mid-round leave plays the hand out instead of refunding it.
        Tables.act(player,"leave","");
        level.setBlock(pos,CasinoModule.BLACKJACK.get().defaultBlockState(),3);
        Tables.sit(player,pos,Game.BLACKJACK,false);
        Tables.act(player,"bet","");
        Tables.leave(player,false);
        h.assertTrue(bank.escrow(id)==0 && bank.tray(id)==0 && Tables.seat(player)==null,"Leave must settle and collect");
        // Walking away invalidates the seat.
        Tables.sit(player,pos,Game.BLACKJACK,false);
        player.moveTo(pos.offset(20,0,0).getBottomCenter());
        long bal=bank.balance(id);
        Tables.act(player,"bet","");
        h.assertTrue(bank.balance(id)==bal && Tables.seat(player)==null,"Bets from across the room must be refused");
        // Insufficient funds.
        player.moveTo(pos.offset(1,0,0).getBottomCenter());
        Tables.sit(player,pos,Game.BLACKJACK,false);
        bank.withdraw(id,bank.balance(id));
        Tables.act(player,"bet","");
        h.assertTrue(bank.escrow(id)==0 && !Tables.seat(player).inRound(),"Bet with no funds must be refused");
        Tables.leave(player,false);
        level.setBlock(pos,Blocks.AIR.defaultBlockState(),3);
        h.succeed();
    }

    @GameTest(template="empty",templateNamespace="rmodded",timeoutTicks=600)
    public static void slotHouseBuilding(GameTestHelper h) {
        var level=h.getLevel();
        var site=level.registryAccess().registryOrThrow(Registries.STRUCTURE).get(RModded.id("slot_house"));
        h.assertTrue(site!=null,"Slot house not registered");
        var origin=new ChunkPos(h.absolutePos(BlockPos.ZERO));
        var chunk=new ChunkPos(origin.x+20,origin.z+20);
        var center=new BlockPos(chunk.getMiddleBlockX(),80,chunk.getMiddleBlockZ());
        var piece=new CasinoPiece(center,0xca51L<<2);
        var ctx=StructurePieceSerializationContext.fromLevel(level);
        var start=new StructureStart(site,chunk,0,new PiecesContainer(List.of(piece)));
        var saved=StructureStart.loadStaticStart(ctx,start.createTag(ctx,chunk),level.getSeed());
        h.assertTrue(saved!=null && saved.isValid(),"Slot house did not survive save");
        for(int x=-2;x<=2;x++) for(int z=-2;z<=2;z++) level.getChunk(chunk.x+x,chunk.z+z);
        for(int x=-2;x<=2;x++) for(int z=-2;z<=2;z++) {
            var pos=new ChunkPos(chunk.x+x,chunk.z+z);
            saved.placeInChunk(level,level.structureManager(),level.getChunkSource().getGenerator(),level.random,
                new BoundingBox(pos.getMinBlockX(),-64,pos.getMinBlockZ(),pos.getMaxBlockX(),319,pos.getMaxBlockZ()),pos);
        }
        var counts=new java.util.HashMap<String,Integer>();
        int ground=0, upper=0, water=0, stairs=0;
        int r=CasinoPiece.HALF;
        for(var p:BlockPos.betweenClosed(center.offset(-r,0,-r),center.offset(r,CasinoPiece.TOP,r))) {
            var state=level.getBlockState(p);
            if(state.getBlock() instanceof CasinoBlock b) {
                counts.merge(BuiltInRegistries.BLOCK.getKey(b).getPath(),1,Integer::sum);
                if(p.getY()==center.getY()+1) ground++;
                if(p.getY()==center.getY()+CasinoPiece.UPPER+1) upper++;
            }
            if(level.getFluidState(p).isSource()) water++;
            if(state.is(Blocks.QUARTZ_STAIRS)) stairs++;
        }
        h.assertTrue(counts.getOrDefault("redstone_slots",0)==13,"Original row of Redstone machines: "+counts);
        h.assertTrue(counts.getOrDefault("dragon_luck_slots",0)==12,"High-limit slots: "+counts);
        h.assertTrue(counts.getOrDefault("cashier_window",0)==4 && counts.getOrDefault("fortune_wheel",0)==2,"Cashier or wheel: "+counts);
        for(var id:CasinoModule.STATIONS.keySet()) h.assertTrue(counts.getOrDefault(id,0)>0,"Missing station "+id);
        h.assertTrue(ground>20 && upper>10,"Both floors need games: ground "+ground+" upper "+upper);
        h.assertTrue(water>=9,"Fountain water missing: "+water);
        h.assertTrue(stairs==18,"Staircase incomplete: "+stairs);
        h.assertTrue(counts.getOrDefault("skyline_bar",0)==2,"Both bar stations are required: "+counts);
        h.assertTrue(level.getBlockState(piece.at(7,CasinoPiece.UPPER,CasinoPiece.HALF+2)).is(Blocks.SMOOTH_QUARTZ),"Upper portico floor missing");
        h.assertTrue(level.isEmptyBlock(piece.at(0,CasinoPiece.UPPER,2)) && level.getBlockState(piece.at(0,CasinoPiece.TOP,0)).is(Blocks.GLASS),"Atrium must be open to the skylight");
        h.assertTrue(level.isEmptyBlock(piece.at(0,2,CasinoPiece.HALF)),"Entrance blocked");
        var staff=java.util.stream.StreamSupport.stream(level.getAllEntities().spliterator(),false)
            .filter(e->e instanceof Staff st && st.distanceToSqr(center.getCenter())<40*40).map(e->(Staff)e).toList();
        h.assertTrue(staff.stream().filter(st->st.role()==Staff.Role.BOUNCER).count()==2,"Two bouncers expected");
        h.assertTrue(staff.stream().filter(st->st.role()==Staff.Role.HOSTESS).count()==1,"One hostess expected");
        h.assertTrue(staff.stream().filter(st->st.role()==Staff.Role.SINGER).count()==1,"One lounge singer expected");
        h.assertTrue(staff.stream().filter(st->st.role()==Staff.Role.DANCER).count()==5,"Five VIP dancers expected");
        h.assertTrue(staff.stream().filter(st->st.role()==Staff.Role.DANCER).map(Staff::variant).distinct().count()==5,"Dancers need distinct skins");
        h.assertTrue(staff.stream().filter(st->st.role()==Staff.Role.CARD_HOST).count()==1,"Upstairs card host expected");
        h.assertTrue(staff.stream().filter(st->st.role()==Staff.Role.BLACKJACK_DEALER).count()==1,"Mara must be at blackjack");
        h.assertTrue(staff.stream().filter(st->st.role()==Staff.Role.ROULETTE_HOST).count()==1,"Vesper must be at roulette");
        h.assertTrue(staff.stream().filter(st->st.role()==Staff.Role.BAR_ATTENDANT).count()==2,"Both bars need attendants");
        h.assertTrue(staff.stream().filter(st->st.role()==Staff.Role.BAR_ATTENDANT).map(Staff::variant).distinct().count()==2,"Bars need distinct attendants");
        h.assertTrue(staff.stream().allMatch(st->st.home()!=null),"Every staff member needs a home post");
        h.assertTrue(level.getBlockState(piece.at(10,CasinoPiece.UPPER+2,7)).is(Blocks.SMOOTH_QUARTZ),"Private room partition missing");
        h.assertTrue(level.isEmptyBlock(piece.at(13,CasinoPiece.UPPER+2,7)),"Private room entrance blocked");
        for(var st:staff) {
            h.assertTrue(!st.hurt(level.damageSources().generic(),10) && !st.removeWhenFarAway(100000),"Staff must be safe and persistent");
            var copy=CasinoModule.STAFF.get().create(level);
            copy.load(st.saveWithoutId(new net.minecraft.nbt.CompoundTag()));
            h.assertTrue(copy.role()==st.role() && copy.variant()==st.variant(),"Staff appearance lost on reload");
            st.discard();
        }
        var sign=piece.at(-1,5,CasinoPiece.HALF+2);
        h.assertTrue(level.getBlockEntity(sign) instanceof net.minecraft.world.level.block.entity.SignBlockEntity s
            && s.getFrontText().getMessage(1,false).getString().equals("REMY'S"),"Marquee sign missing");
        h.succeed();
    }

    @GameTest(template="empty",templateNamespace="rmodded",timeoutTicks=600)
    public static void slotHouseSite(GameTestHelper h) {
        var level=h.getLevel();
        var registry=level.registryAccess();
        var house=registry.registryOrThrow(Registries.STRUCTURE).get(RModded.id("slot_house"));
        var spread=(RandomSpreadStructurePlacement)registry.registryOrThrow(Registries.STRUCTURE_SET).get(RModded.id("slot_houses")).placement();
        h.assertTrue(spread.spacing()>=96,"The casino must stay stronghold-rare");
        var biomes=MultiNoiseBiomeSource.createFromPreset(registry.registryOrThrow(
                Registries.MULTI_NOISE_BIOME_SOURCE_PARAMETER_LIST).getHolderOrThrow(MultiNoiseBiomeSourceParameterLists.OVERWORLD));
        var settings=registry.registryOrThrow(Registries.NOISE_SETTINGS).getHolderOrThrow(NoiseGeneratorSettings.OVERWORLD);
        var generator=new NoiseBasedChunkGenerator(biomes,settings);
        for(long seed:new long[]{170126L,824913L,419207L}) {
            boolean found=false;
            var random=RandomState.create(settings.value(),registry.lookupOrThrow(Registries.NOISE),seed);
            for(int x=-7;x<=7 && !found;x++) for(int z=-7;z<=7 && !found;z++) {
                var chunk=spread.getPotentialStructureChunk(seed,x*spread.spacing(),z*spread.spacing());
                var start=house.generate(registry,generator,biomes,random,level.getStructureManager(),seed,chunk,0,level,house.biomes()::contains);
                if(start.isValid()) {
                    System.out.println("Slot house natural candidate, seed "+seed+" at "+chunk.getMiddleBlockX()+", "+chunk.getMiddleBlockZ());
                    found=true;
                }
            }
            h.assertTrue(found,"No slot house candidate for seed "+seed);
        }
        h.succeed();
    }
}
