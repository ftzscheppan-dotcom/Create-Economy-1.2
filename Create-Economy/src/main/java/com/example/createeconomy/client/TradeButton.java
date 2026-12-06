package com.example.createeconomy.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

/** Schwarz-gelber Button. */
public class TradeButton extends Button {
    public boolean selected;

    public TradeButton(int x, int y, int w, int h, Component msg, OnPress onPress) {
        super(x, y, w, h, msg, onPress, DEFAULT_NARRATION);
    }

    @Override
    protected void renderWidget(GuiGraphics g, int mx, int my, float pt) {
        int x = getX(), y = getY(), x2 = x + width, y2 = y + height;
        g.fill(x, y, x2, y2, 0xFFFFC800);
        g.fill(x + 1, y + 1, x2 - 1, y2 - 1, selected ? 0xFF4A3B00 : isHoveredOrFocused() ? 0xFF2A2200 : 0xFF000000);
        String text = Minecraft.getInstance().font.plainSubstrByWidth(getMessage().getString(), width - 4);
        g.drawCenteredString(Minecraft.getInstance().font, text, x + width / 2, y + (height - 8) / 2, active ? 0xFFFFC800 : 0xFF6B5A1A);
    }
}
