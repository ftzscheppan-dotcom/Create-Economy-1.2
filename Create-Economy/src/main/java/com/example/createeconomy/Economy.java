package com.example.createeconomy;

import net.minecraft.server.level.ServerPlayer;

public class Economy {
    public static void add(ServerPlayer p, long amount) {
        if (amount == 0) return;
        p.setData(ModAttachments.MONEY, Math.max(0, p.getData(ModAttachments.MONEY) + amount));
        Net.sync(p);
    }
}
