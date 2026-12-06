package com.example.createeconomy;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** Weltweite Preisliste. Schluessel sind Registry-IDs -> funktioniert mit jedem Addon-Item/-Fluid. */
public class PriceData extends SavedData {
    private final Map<String, Long> prices = new HashMap<>();

    public static PriceData get(MinecraftServer server) {
        return server.overworld().getDataStorage()
                .computeIfAbsent(new SavedData.Factory<>(PriceData::new, PriceData::load, null), "createeconomy_prices");
    }

    public long item(ResourceLocation id) { return prices.getOrDefault("item:" + id, 0L); }
    public long fluid(ResourceLocation id) { return prices.getOrDefault("fluid:" + id, 0L); }

    public void setItem(ResourceLocation id, long p) { put("item:" + id, p); }
    public void setFluid(ResourceLocation id, long p) { put("fluid:" + id, p); }

    private void put(String key, long p) {
        if (p <= 0) prices.remove(key); else prices.put(key, p);
        setDirty();
    }

    static PriceData load(CompoundTag tag, HolderLookup.Provider lookup) {
        PriceData d = new PriceData();
        CompoundTag t = tag.getCompound("p");
        for (String k : t.getAllKeys()) d.prices.put(k, t.getLong(k));
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
        CompoundTag t = new CompoundTag();
        prices.forEach(t::putLong);
        tag.put("p", t);
        return tag;
    }
}
