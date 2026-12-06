package com.example.createeconomy;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** Merkt sich die "Saettigung" des Marktes: wer viel von einer Sorte verkauft, drueckt die Nachfrage. */
public class MarketData extends SavedData {
    private static final double HALF_LIFE_TICKS = 24000.0; // 1 Minecraft-Tag

    private final Map<String, double[]> sat = new HashMap<>(); // key -> {saturation, lastTick}

    public static MarketData get(MinecraftServer server) {
        return server.overworld().getDataStorage()
                .computeIfAbsent(new SavedData.Factory<>(MarketData::new, MarketData::load, null), "createeconomy_market");
    }

    public double saturation(String key, long now) {
        double[] e = sat.get(key);
        if (e == null) return 0;
        return e[0] * Math.pow(0.5, Math.max(0, now - e[1]) / HALF_LIFE_TICKS);
    }

    public void add(String key, double units, long now) {
        sat.put(key, new double[] { saturation(key, now) + units, now });
        setDirty();
    }

    static MarketData load(CompoundTag tag, HolderLookup.Provider lookup) {
        MarketData d = new MarketData();
        CompoundTag t = tag.getCompound("m");
        for (String k : t.getAllKeys()) {
            CompoundTag e = t.getCompound(k);
            d.sat.put(k, new double[] { e.getDouble("s"), e.getLong("t") });
        }
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
        CompoundTag t = new CompoundTag();
        sat.forEach((k, v) -> {
            if (v[0] < 0.01) return;
            CompoundTag e = new CompoundTag();
            e.putDouble("s", v[0]);
            e.putLong("t", (long) v[1]);
            t.put(k, e);
        });
        tag.put("m", t);
        return tag;
    }
}
