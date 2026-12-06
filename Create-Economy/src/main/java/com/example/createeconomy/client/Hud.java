package com.example.createeconomy.client;

import java.util.ArrayList;
import java.util.List;

import com.example.createeconomy.StorageEntry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** Schwarz-gelbes HUD: Geld + Lager (Summe aller Lager-Verbindungsbloecke). */
public class Hud {
    private static final int YELLOW = 0xFFFFC800;

    public static void render(GuiGraphics g, DeltaTracker dt) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;

        long money = ClientState.money;
        long items = 0, itemCap = 0, fluid = 0, fluidCap = 0;
        for (StorageEntry e : ClientState.storage) {
            items += e.items(); itemCap += e.itemCap();
            fluid += e.fluid(); fluidCap += e.fluidCap();
        }

        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("createeconomy.hud.money", String.format("%,d", money)));
        if (itemCap > 0) lines.add(Component.translatable("createeconomy.hud.items",
                String.format("%,d", items), String.format("%,d", itemCap)));
        if (fluidCap > 0) lines.add(Component.translatable("createeconomy.hud.fluids",
                String.format("%,d", fluid), String.format("%,d", fluidCap)));

        int w = 0;
        for (Component c : lines) w = Math.max(w, mc.font.width(c));
        int x = 4, y = 4, pad = 4, h = lines.size() * 11 + pad * 2 - 2;
        g.fill(x, y, x + w + pad * 2, y + h, YELLOW);
        g.fill(x + 1, y + 1, x + w + pad * 2 - 1, y + h - 1, 0xDD000000);
        for (int i = 0; i < lines.size(); i++)
            g.drawString(mc.font, lines.get(i), x + pad, y + pad + i * 11, YELLOW, false);
    }
}
