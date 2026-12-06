package com.example.createeconomy;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;

/**
 * Angebot & Nachfrage.
 *
 * Kaeufer zahlen hoechstens "Zahlungsbereitschaft" W = Referenzpreis * Trend * Saettigung.
 *  - Referenzpreis: fest pro Item/Fluid (aus Seltenheit, Stapelgroesse und einem Zufallsfaktor) -> geht mit jedem Addon.
 *  - Trend: schwingt langsam (ca. 2-9 Tage) zwischen etwa 0.55 und 1.45.
 *  - Saettigung: je mehr du verkaufst, desto weniger wollen die Kaeufer (erholt sich mit der Zeit).
 * Ist dein Preis hoeher als W, wird nichts gekauft. Ist er niedriger, verschenkst du Geld.
 */
public class Market {
    private static final double TAU = Math.PI * 2;

    private static String key(boolean fluid, ResourceLocation id) { return (fluid ? "fluid:" : "item:") + id; }

    private static long mix(long x) {
        x ^= x >>> 33; x *= 0xff51afd7ed558ccdL;
        x ^= x >>> 33; x *= 0xc4ceb9fe1a85ec53L;
        x ^= x >>> 33;
        return x;
    }

    private static double u(long h, int shift) { return ((h >>> shift) & 0xFFFF) / 65535.0; }

    private static double drift(String key, double t) {
        long h = mix(key.hashCode());
        double p1 = 4 + u(h, 0) * 5, p2 = 1.5 + u(h, 16) * 2.5;
        double f1 = u(h, 32) * TAU, f2 = u(h, 48) * TAU;
        return 1 + 0.30 * Math.sin(TAU * t / p1 + f1) + 0.15 * Math.sin(TAU * t / p2 + f2);
    }

    /** Referenzpreis pro Item bzw. pro Eimer (1000 mB) Fluid. */
    private static double ref(boolean fluid, ResourceLocation id) {
        long h = mix(key(fluid, id).hashCode());
        double rnd = 0.6 + u(h, 8) * 1.2;
        if (fluid) return 40 * rnd;
        Item item = BuiltInRegistries.ITEM.get(id);
        Rarity r = new ItemStack(item).getRarity();
        double base = switch (r) {
            case COMMON -> 4;
            case UNCOMMON -> 20;
            case RARE -> 80;
            default -> 250;
        };
        int stack = item.getDefaultMaxStackSize();
        double stackFactor = stack >= 64 ? 1.0 : stack >= 16 ? 2.0 : 5.0;
        return base * stackFactor * rnd;
    }

    /** Fester Grundwert (ohne Trend/Saettigung), z.B. fuer Dorfbewohner-Preise. */
    public static long baseValue(ResourceLocation id) {
        return Math.max(1, Math.round(ref(false, id)));
    }

    private static double days(MinecraftServer s) { return s.overworld().getGameTime() / 24000.0; }

    private static double satCap(boolean fluid) { return fluid ? 100 : 400; }

    /** Aktuelle Zahlungsbereitschaft (mindestens 1). */
    public static long willing(MinecraftServer s, boolean fluid, ResourceLocation id) {
        String k = key(fluid, id);
        long now = s.overworld().getGameTime();
        double sat = MarketData.get(s).saturation(k, now);
        double satFactor = Math.max(0.25, 1.0 / (1.0 + sat / satCap(fluid)));
        return Math.max(1, Math.round(ref(fluid, id) * drift(k, days(s)) * satFactor));
    }

    /** Ausblick: +1 = Nachfrage steigt bald, -1 = sinkt bald, 0 = stabil. */
    public static int trend(MinecraftServer s, boolean fluid, ResourceLocation id) {
        String k = key(fluid, id);
        double t = days(s);
        double now = drift(k, t), later = drift(k, t + 0.75);
        if (later > now * 1.04) return 1;
        if (later < now * 0.96) return -1;
        return 0;
    }

    /** Verkauf melden (units = Items bzw. Eimer). */
    public static void sold(MinecraftServer s, boolean fluid, ResourceLocation id, double units) {
        MarketData.get(s).add(key(fluid, id), units, s.overworld().getGameTime());
    }
}
