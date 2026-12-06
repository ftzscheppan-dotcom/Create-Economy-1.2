package com.example.createeconomy.client;

import com.example.createeconomy.CreateEconomy;
import com.example.createeconomy.Net;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.network.PacketDistributor;

public class ClientEvents {
    @EventBusSubscriber(modid = CreateEconomy.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class Mod {
        @SubscribeEvent
        public static void screens(RegisterMenuScreensEvent e) {
            e.register(com.example.createeconomy.ModRegistry.SALES_MENU.get(), SalesChestScreen::new);
        }

        @SubscribeEvent
        public static void layers(RegisterGuiLayersEvent e) {
            e.registerAboveAll(ResourceLocation.fromNamespaceAndPath(CreateEconomy.MODID, "hud"), Hud::render);
        }
    }

    @EventBusSubscriber(modid = CreateEconomy.MODID, value = Dist.CLIENT)
    public static class Game {
        @SubscribeEvent
        public static void inventoryButtons(ScreenEvent.Init.Post e) {
            if (!(e.getScreen() instanceof InventoryScreen s)) return;
            int l = s.getGuiLeft(), t = s.getGuiTop();

            TradeButton sort = new TradeButton(l + 128, t + 61, 20, 18, Component.literal("S"),
                    b -> PacketDistributor.sendToServer(new Net.SortPayload()));
            sort.setTooltip(Tooltip.create(Component.translatable("createeconomy.sort")));
            e.addListener(sort);

            TradeButton price = new TradeButton(l + 150, t + 61, 20, 18, Component.literal("$"),
                    b -> PacketDistributor.sendToServer(new Net.OpenPricesPayload()));
            price.setTooltip(Tooltip.create(Component.translatable("createeconomy.price.tooltip")));
            e.addListener(price);
        }
    }
}
