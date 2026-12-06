package com.example.createeconomy.client;

import java.util.List;

import com.example.createeconomy.Net;
import com.example.createeconomy.StorageEntry;
import com.example.createeconomy.StorageInfo;
import net.minecraft.client.Minecraft;

public class ClientHandlers {
    public static void onList(List<StorageInfo> list) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof PriceUiScreen s) s.update(list);
        else mc.setScreen(new PriceUiScreen(list));
    }

    public static void onSync(long money, List<StorageEntry> storage) {
        ClientState.money = money;
        ClientState.storage = storage;
    }

    public static void onTablet(Net.TabletDataPayload p) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof TabletScreen s) s.update(p);
        else mc.setScreen(new TabletScreen(p));
    }

    public static void openAtm() {
        Minecraft.getInstance().setScreen(new AtmScreen());
    }

    public static void onVillager(Net.VillagerOffersPayload p) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof VillagerTradeScreen s && s.entityId() == p.entityId()) s.update(p);
        else mc.setScreen(new VillagerTradeScreen(p));
    }
}
