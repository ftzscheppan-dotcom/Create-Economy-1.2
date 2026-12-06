package com.example.createeconomy;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/** Serverseitige Logik des Geldautomaten. */
public class Atm {
    public static final long[] VALUES = { 1, 100, 10_000 };

    /** action 0 = auszahlen (denom = Index, count = Anzahl), action 1 = alles Bargeld einzahlen. */
    public static void handle(ServerPlayer p, int action, int denom, int count) {
        if (action == 0) {
            if (denom < 0 || denom >= VALUES.length) return;
            int n = Math.max(1, Math.min(count, 64));
            long cost = VALUES[denom] * n;
            if (p.getData(ModAttachments.MONEY) < cost) return;
            Economy.add(p, -cost);
            ItemHandlerHelper.giveItemToPlayer(p, new ItemStack(ModRegistry.currency(denom), n));
        } else if (action == 1) {
            long sum = 0;
            Inventory inv = p.getInventory();
            for (int i = 0; i < inv.getContainerSize(); i++) {
                ItemStack s = inv.getItem(i);
                if (s.getItem() instanceof CurrencyItem c) {
                    sum += c.value * s.getCount();
                    inv.setItem(i, ItemStack.EMPTY);
                }
            }
            if (sum > 0) Economy.add(p, sum);
        }
    }
}
