package com.example.createeconomy.client;

import com.example.createeconomy.Net;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

/** Geldautomat: Bargeld aus- und einzahlen. */
public class AtmScreen extends Screen {
    private static final int W = 240, H = 130, YELLOW = 0xFFFFC800;
    private int left, top;

    public AtmScreen() {
        super(Component.translatable("createeconomy.atm.title"));
    }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H) / 2;
        String[] labels = { "$1", "$100", "$10.000" };
        for (int i = 0; i < 3; i++) {
            final int denom = i;
            addRenderableWidget(new TradeButton(left + 10 + i * 74, top + 48, 70, 20, Component.literal(labels[i]),
                    b -> PacketDistributor.sendToServer(new Net.AtmPayload(0, denom, hasShiftDown() ? 10 : 1))));
        }
        addRenderableWidget(new TradeButton(left + 10, top + 78, 220, 20,
                Component.translatable("createeconomy.atm.deposit"),
                b -> PacketDistributor.sendToServer(new Net.AtmPayload(1, 0, 0))));
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        g.fill(0, 0, width, height, 0xAA000000);
        g.fill(left, top, left + W, top + H, YELLOW);
        g.fill(left + 1, top + 1, left + W - 1, top + H - 1, 0xFF000000);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        g.drawString(font, title, left + 10, top + 10, YELLOW, false);
        g.drawString(font, Component.translatable("createeconomy.atm.balance", String.format("%,d", ClientState.money)),
                left + 10, top + 26, 0xFFFFFFFF, false);
        g.drawString(font, Component.translatable("createeconomy.atm.withdraw"), left + 10, top + 38, 0xFF999999, false);
        g.drawString(font, Component.translatable("createeconomy.atm.hint"), left + 10, top + 108, 0xFF999999, false);
    }

    @Override
    public void onClose() { minecraft.setScreen(null); }
}
