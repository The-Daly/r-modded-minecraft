package com.rmodded.military;

import net.minecraft.nbt.CompoundTag;

/** Encounter state only; no entity spawning or scheduling. */
final class EncounterBudget {
    private int remaining;
    private boolean completed;
    private long nextWaveAt;

    EncounterBudget(int remaining) {
        this.remaining=Math.max(0,Math.min(40,remaining));
    }

    int remaining() { return remaining; }
    boolean completed() { return completed; }

    int reserve(int requested) {
        if(completed || requested<=0) return 0;
        int granted=Math.min(requested,remaining);
        remaining-=granted;
        return granted;
    }

    int availableWave(int requested,int availableSlots,long now) {
        if(completed || now<0 || now<nextWaveAt) return 0;
        return Math.max(0,Math.min(remaining,Math.min(requested,availableSlots)));
    }

    /** Reserve a bounded game wave only when its persisted cooldown permits. */
    int reserveWave(int requested,int availableSlots,long now,int cooldownTicks) {
        if(cooldownTicks<=0) return 0;
        int granted=reserve(availableWave(requested,availableSlots,now));
        if(granted>0) nextWaveAt=now>Long.MAX_VALUE-cooldownTicks
            ? Long.MAX_VALUE : now+cooldownTicks;
        return granted;
    }

    void complete() {
        completed=true;
        remaining=0;
    }

    CompoundTag save() {
        var tag=new CompoundTag();
        tag.putInt("Remaining",remaining);
        tag.putBoolean("Completed",completed);
        tag.putLong("NextWaveAt",nextWaveAt);
        return tag;
    }

    static EncounterBudget load(CompoundTag tag) {
        var budget=new EncounterBudget(tag.getInt("Remaining"));
        budget.nextWaveAt=Math.max(0,tag.getLong("NextWaveAt"));
        if(tag.getBoolean("Completed")) budget.complete();
        return budget;
    }
}
