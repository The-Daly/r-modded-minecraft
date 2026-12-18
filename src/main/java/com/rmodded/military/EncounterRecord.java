package com.rmodded.military;

import java.util.UUID;
import java.util.Objects;
import net.minecraft.nbt.CompoundTag;

/** Persistent record format; world storage and event integration are separate. */
record EncounterRecord(UUID id, UUID officer, EncounterBudget budget) {
    EncounterRecord {
        Objects.requireNonNull(id);
        Objects.requireNonNull(officer);
        Objects.requireNonNull(budget);
    }

    boolean officerDefeated(UUID entity) {
        if(!officer.equals(entity)) return false;
        budget.complete();
        return true;
    }

    CompoundTag save() {
        var tag=new CompoundTag();
        tag.putUUID("Encounter",id);
        tag.putUUID("Officer",officer);
        tag.put("Budget",budget.save());
        return tag;
    }

    static EncounterRecord load(CompoundTag tag) {
        return new EncounterRecord(tag.getUUID("Encounter"),tag.getUUID("Officer"),
            EncounterBudget.load(tag.getCompound("Budget")));
    }
}
