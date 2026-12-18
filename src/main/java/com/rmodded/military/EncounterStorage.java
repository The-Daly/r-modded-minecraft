package com.rmodded.military;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** World-backed encounter records; callers must use mutation methods to mark changes dirty. */
final class EncounterStorage extends SavedData {
    private final Map<UUID,EncounterRecord> records=new HashMap<>();

    static EncounterStorage get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(
            new SavedData.Factory<>(EncounterStorage::new,EncounterStorage::load,null),
            "rmodded_encounters");
    }

    boolean register(UUID id,UUID officer,int budget) {
        return register(id,officer,budget,false);
    }

    boolean register(UUID id,UUID officer,int budget,boolean permanent) {
        return register(id,officer,budget,permanent,0);
    }

    boolean register(UUID id,UUID officer,int budget,boolean permanent,long expiresAt) {
        if(records.containsKey(id)) return false;
        records.put(id,new EncounterRecord(id,officer,new EncounterBudget(budget),permanent,expiresAt));
        setDirty();
        return true;
    }

    /** Remove a transient roaming encounter only when its registered officer matches. */
    boolean removeRoaming(UUID id,UUID officer) {
        var record=records.get(id);
        if(record==null || record.permanent() || !record.officer().equals(officer)) return false;
        records.remove(id);
        setDirty();
        return true;
    }

    int pruneExpired(long now) {
        int before=records.size();
        records.values().removeIf(record->record.expired(now));
        int removed=before-records.size();
        if(removed>0) setDirty();
        return removed;
    }

    int reserve(UUID id,int requested) {
        var record=records.get(id);
        if(record==null) return 0;
        int granted=record.budget().reserve(requested);
        if(granted>0) setDirty();
        return granted;
    }

    // Preview only. Terrain checks and rejected spawns must not spend a wave.
    int roamingWave(UUID id,UUID officer,int requested,int slots,long now) {
        var record=records.get(id);
        if(record==null || record.permanent() || !record.officer().equals(officer)
            || record.expired(now)) return 0;
        return record.budget().availableWave(requested,slots,now);
    }

    int reserveWave(UUID id,UUID officer,int requested,int availableSlots,long now,int cooldownTicks) {
        var record=records.get(id);
        if(record==null || record.permanent() || !record.officer().equals(officer) || record.expired(now)) return 0;
        int granted=record.budget().reserveWave(requested,availableSlots,now,cooldownTicks);
        if(granted>0) setDirty();
        return granted;
    }

    boolean officerDefeated(UUID id,UUID officer) {
        var record=records.get(id);
        if(record==null || !record.officerDefeated(officer)) return false;
        setDirty();
        return true;
    }

    @Override
    public CompoundTag save(CompoundTag tag,HolderLookup.Provider registries) {
        var entries=new ListTag();
        records.values().forEach(record->entries.add(record.save()));
        tag.put("Encounters",entries);
        return tag;
    }

    static EncounterStorage load(CompoundTag tag,HolderLookup.Provider registries) {
        var storage=new EncounterStorage();
        var entries=tag.getList("Encounters",Tag.TAG_COMPOUND);
        for(int i=0;i<entries.size();i++) {
            var entry=entries.getCompound(i);
            if(!entry.hasUUID("Encounter") || !entry.hasUUID("Officer")) continue;
            var record=EncounterRecord.load(entry);
            storage.records.putIfAbsent(record.id(),record);
        }
        return storage;
    }
}
