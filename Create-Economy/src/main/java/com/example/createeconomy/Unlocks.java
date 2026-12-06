package com.example.createeconomy;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.server.level.ServerPlayer;

/** Freischaltungen (Geld-Sink): neue Bloecke, Marktanalyse und Handelsgeschick-Stufen. */
public class Unlocks {
    public record Offer(String key, long cost) {}

    public static final List<Offer> OFFERS = List.of(
            new Offer("fluid_seller", 2000),
            new Offer("analysis", 1500));

    /** Kosten der Handelsgeschick-Stufen 1..5 (+10 % Erloes pro Stufe). */
    public static final long[] BOOST_COSTS = { 1000, 2500, 6000, 15000, 40000 };

    public static final long XP_COST = 750;
    public static final int XP_LEVELS = 5;

    public static boolean has(ServerPlayer p, String key) {
        if (key.equals("sales_chest") || p.isCreative()) return true;
        return p.getData(ModAttachments.UNLOCKS).contains(key);
    }

    public static int boost(ServerPlayer p) { return p.getData(ModAttachments.BOOST); }

    public static void buy(ServerPlayer p, String key) {
        long money = p.getData(ModAttachments.MONEY);
        if (key.equals("xp")) {
            if (money >= XP_COST) {
                Economy.add(p, -XP_COST);
                p.giveExperienceLevels(XP_LEVELS);
            }
        } else if (key.equals("boost")) {
            int level = boost(p);
            if (level < BOOST_COSTS.length && money >= BOOST_COSTS[level]) {
                Economy.add(p, -BOOST_COSTS[level]);
                p.setData(ModAttachments.BOOST, level + 1);
            }
        } else {
            for (Offer o : OFFERS) {
                if (o.key().equals(key) && !p.getData(ModAttachments.UNLOCKS).contains(key) && money >= o.cost()) {
                    Economy.add(p, -o.cost());
                    List<String> n = new ArrayList<>(p.getData(ModAttachments.UNLOCKS));
                    n.add(key);
                    p.setData(ModAttachments.UNLOCKS, List.copyOf(n));
                }
            }
        }
        Net.sendTablet(p);
    }
}
