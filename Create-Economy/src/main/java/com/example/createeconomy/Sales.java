package com.example.createeconomy;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** Gemeinsame Verkaufslogik fuer Items und Bloecke (Verkaufstruhe). */
public class Sales {
    public static long earn(ServerPlayer o, long unitPrice, long count) {
        return Math.round(unitPrice * (double) count * (10 + Unlocks.boost(o)) / 10.0);
    }

    /** null = verkaufbar, sonst der Grund als Nachricht. */
    public static Component checkItem(ServerPlayer o, ItemStack stack) {
        if (stack.isEmpty()) return Component.translatable("createeconomy.msg.wrong_type");
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        long price = PriceData.get(o.getServer()).item(id);
        if (price <= 0) return Component.translatable("createeconomy.msg.no_price");
        long w = Market.willing(o.getServer(), false, id);
        if (price > w) {
            return Unlocks.has(o, "analysis")
                    ? Component.translatable("createeconomy.msg.too_high_n", w)
                    : Component.translatable("createeconomy.msg.too_high");
        }
        return null;
    }

    /** Verkauft den ganzen Stapel (checkItem muss vorher null ergeben haben). Gibt den Erloes zurueck. */
    public static long sellItem(ServerPlayer o, ItemStack stack) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        long price = PriceData.get(o.getServer()).item(id);
        long earned = earn(o, price, stack.getCount());
        Economy.add(o, earned);
        Market.sold(o.getServer(), false, id, stack.getCount());
        return earned;
    }
}
