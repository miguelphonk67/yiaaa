package com.example.nieblafog;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Guarda en el mundo la niebla global y los ajustes por jugador (los de selector). */
public class FogSavedData extends SavedData {
    public FogState global = new FogState();
    public final Map<UUID, FogState> overrides = new HashMap<>();

    public FogState effective(UUID id) {
        return overrides.getOrDefault(id, global);
    }

    public static FogSavedData load(CompoundTag tag) {
        FogSavedData d = new FogSavedData();
        if (tag.contains("global")) d.global = FogState.load(tag.getCompound("global"));
        ListTag list = tag.getList("players", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag e = list.getCompound(i);
            d.overrides.put(e.getUUID("id"), FogState.load(e.getCompound("state")));
        }
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.put("global", global.save());
        ListTag list = new ListTag();
        for (Map.Entry<UUID, FogState> en : overrides.entrySet()) {
            CompoundTag e = new CompoundTag();
            e.putUUID("id", en.getKey());
            e.put("state", en.getValue().save());
            list.add(e);
        }
        tag.put("players", list);
        return tag;
    }
}
