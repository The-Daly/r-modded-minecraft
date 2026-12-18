package com.rmodded.military;

import net.minecraft.nbt.CompoundTag;

/** Encounter state only; no entity spawning or scheduling. */
final class EncounterBudget {
    private int remaining;
    private boolean completed;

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

    void complete() {
        completed=true;
        remaining=0;
    }

    CompoundTag save() {
        var tag=new CompoundTag();
        tag.putInt("Remaining",remaining);
        tag.putBoolean("Completed",completed);
        return tag;
    }

    static EncounterBudget load(CompoundTag tag) {
        var budget=new EncounterBudget(tag.getInt("Remaining"));
        if(tag.getBoolean("Completed")) budget.complete();
        return budget;
    }
}
