package com.rmodded.casino;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** World-saved casino ledger: per-player balance, tray, escrow and comps, plus the Dragon Luck jackpot.
 * All amounts are Revival Money. Every change marks the data dirty so it survives restarts.
 */
public final class Bank extends SavedData {
    public static final long JACKPOT_SEED=1000, COMP_EVERY=1000, COMP_REWARD=10;
    static final class Account {
        long balance, tray, escrow, wagered, comps, claimed;
        /** Comps credited so far, whether claimed yet or not. */
        long compsEarnedSoFar() { return comps+claimed; }
    }
    private final Map<UUID,Account> accounts=new HashMap<>();
    private long jackpot=JACKPOT_SEED;

    public static Bank get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new Factory<>(Bank::new,Bank::load,null),"rmodded_casino");
    }
    private Account acct(UUID id) { return accounts.computeIfAbsent(id,k->new Account()); }

    public long balance(UUID id) { return acct(id).balance; }
    public long tray(UUID id) { return acct(id).tray; }
    public long escrow(UUID id) { return acct(id).escrow; }
    public long comps(UUID id) { return acct(id).comps; }
    public long wagered(UUID id) { return acct(id).wagered; }
    public long jackpot() { return jackpot; }

    public void deposit(UUID id,long amount) { if(amount<=0) return; acct(id).balance+=amount; setDirty(); }
    /** Removes up to the requested amount from the balance; returns how much was withdrawn. */
    public long withdraw(UUID id,long amount) {
        var a=acct(id);
        long take=Math.max(0,Math.min(amount,a.balance));
        a.balance-=take;
        setDirty();
        return take;
    }
    /** Moves a wager from balance into escrow. False (and nothing changes) if funds are short. */
    public boolean stake(UUID id,long amount) {
        var a=acct(id);
        if(amount<=0 || a.balance<amount) return false;
        a.balance-=amount;
        a.escrow+=amount;
        a.wagered+=amount;
        long earned=(a.wagered/COMP_EVERY)*COMP_REWARD-a.compsEarnedSoFar();
        if(earned>0) a.comps+=earned;
        setDirty();
        return true;
    }
    /** Settles escrowed stake: the stake leaves escrow and the payout goes to the tray. */
    public void settle(UUID id,long stake,long payout) {
        var a=acct(id);
        long s=Math.min(stake,a.escrow);
        a.escrow-=s;
        a.tray+=Math.max(0,payout);
        setDirty();
    }
    public long collect(UUID id) {
        var a=acct(id);
        long t=a.tray;
        a.balance+=t;
        a.tray=0;
        setDirty();
        return t;
    }
    public long claimComps(UUID id) {
        var a=acct(id);
        long c=a.comps;
        a.balance+=c;
        a.claimed+=c;
        a.comps=0;
        setDirty();
        return c;
    }
    /** Returns any escrow and tray to the balance (disconnects, restarts, abandoned rounds). */
    public long refund(UUID id) {
        var a=accounts.get(id);
        if(a==null) return 0;
        long r=a.escrow+a.tray;
        a.wagered=Math.max(0,a.wagered-a.escrow);   // unplayed stakes do not count toward rewards
        a.balance+=r;
        a.escrow=0;
        a.tray=0;
        if(r>0) setDirty();
        return r;
    }
    public void refundAll() { for(var id:accounts.keySet()) refund(id); }

    /** Adds a share of a Dragon Luck bet to the jackpot. */
    public void feedJackpot(long amount) { jackpot+=Math.max(0,amount); setDirty(); }
    /** Pays out the jackpot and reseeds it. */
    public long winJackpot() { long j=jackpot; jackpot=JACKPOT_SEED; setDirty(); return j; }

    @Override public CompoundTag save(CompoundTag tag,HolderLookup.Provider registries) {
        var list=new ListTag();
        accounts.forEach((id,a)->{
            var c=new CompoundTag();
            c.putUUID("Player",id);
            c.putLong("Balance",a.balance); c.putLong("Tray",a.tray); c.putLong("Escrow",a.escrow);
            c.putLong("Wagered",a.wagered); c.putLong("Comps",a.comps); c.putLong("Claimed",a.claimed);
            list.add(c);
        });
        tag.put("Accounts",list);
        tag.putLong("Jackpot",jackpot);
        return tag;
    }
    static Bank load(CompoundTag tag,HolderLookup.Provider registries) {
        var bank=new Bank();
        for(var e:tag.getList("Accounts",10)) {
            var c=(CompoundTag)e;
            if(!c.hasUUID("Player")) continue;
            var a=bank.acct(c.getUUID("Player"));
            a.balance=c.getLong("Balance"); a.tray=c.getLong("Tray"); a.escrow=c.getLong("Escrow");
            a.wagered=c.getLong("Wagered"); a.comps=c.getLong("Comps"); a.claimed=c.getLong("Claimed");
        }
        bank.jackpot=tag.contains("Jackpot")?Math.max(JACKPOT_SEED,tag.getLong("Jackpot")):JACKPOT_SEED;
        return bank;
    }
}
