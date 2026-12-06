package com.example.createeconomy;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/** Dorfbewohner-Handel mit Geld und der Rohstoff-Einkauf im Tablet. */
public class Trading {
    public static final long EMERALD_VALUE = 40;

    // ---------- Dorfbewohner ----------
    private static long value(ItemStack s) {
        if (s.isEmpty()) return 0;
        if (s.is(Items.EMERALD)) return EMERALD_VALUE * s.getCount();
        return Market.baseValue(BuiltInRegistries.ITEM.getKey(s.getItem())) * s.getCount();
    }

    /** Preis eines Angebots in Geld (Wert der Kosten-Items + 25 % Komfortaufschlag). */
    public static long price(MerchantOffer o) {
        long v = value(o.getCostA()) + value(o.getCostB());
        return Math.max(1, Math.round(v * 1.25));
    }

    public static void buyOffer(ServerPlayer p, int entityId, int index) {
        Entity e = p.serverLevel().getEntity(entityId);
        if (!(e instanceof Villager v) || p.distanceToSqr(v) > 64) return;
        MerchantOffers offers = v.getOffers();
        if (index < 0 || index >= offers.size()) return;
        MerchantOffer o = offers.get(index);
        if (o.isOutOfStock()) return;
        long price = price(o);
        if (p.getData(ModAttachments.MONEY) < price) return;
        Economy.add(p, -price);
        ItemHandlerHelper.giveItemToPlayer(p, o.assemble());
        v.notifyTrade(o);
        Net.sendVillager(p, v);
    }

    // ---------- Rohstoff-Einkauf (Tablet, Tab "Kaufen") ----------
    private static final String[] BUYABLE = {
            "minecraft:iron_ingot", "minecraft:gold_ingot", "minecraft:copper_ingot", "minecraft:coal",
            "minecraft:redstone", "minecraft:lapis_lazuli", "minecraft:quartz", "minecraft:diamond",
            "minecraft:emerald", "minecraft:glass", "minecraft:oak_log", "minecraft:cobblestone",
            "minecraft:sand", "minecraft:gravel", "minecraft:string", "minecraft:leather",
            "minecraft:slime_ball", "minecraft:gunpowder", "minecraft:obsidian",
            // Create (nur wenn vorhanden)
            "create:andesite_alloy", "create:zinc_ingot", "create:brass_ingot", "create:copper_sheet",
            "create:iron_sheet", "create:golden_sheet", "create:cogwheel", "create:shaft",
            "create:precision_mechanism"
    };

    public static List<ResourceLocation> buyables() {
        List<ResourceLocation> out = new ArrayList<>();
        for (String s : BUYABLE) {
            ResourceLocation id = ResourceLocation.parse(s);
            if (BuiltInRegistries.ITEM.containsKey(id)) out.add(id);
        }
        return out;
    }

    /** Einkaufspreis = aktueller Marktpreis + 35 %. */
    public static long buyPrice(MinecraftServer s, ResourceLocation id) {
        return Math.max(1, Math.round(Market.willing(s, false, id) * 1.35));
    }

    public static void buyItem(ServerPlayer p, ResourceLocation id, int count) {
        if (!buyables().contains(id)) return;
        int n = Math.max(1, Math.min(count, 64));
        long cost = buyPrice(p.getServer(), id) * n;
        if (p.getData(ModAttachments.MONEY) < cost) return;
        Economy.add(p, -cost);
        ItemHandlerHelper.giveItemToPlayer(p, new ItemStack(BuiltInRegistries.ITEM.get(id), n));
        Net.sendTablet(p);
    }
}
