package com.example.createeconomy.client;

import java.util.ArrayList;
import java.util.List;

import com.example.createeconomy.Net;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

/** Dorfbewohner-Angebote, bezahlt mit Geld statt Items. */
public class VillagerTradeScreen extends Screen {
    private static final int W = 300, H = 190, ROWS = 6, YELLOW = 0xFFFFC800;
    private int entityId;
    private List<Net.VOffer> offers;
    private int page = 0, left, top;
    private final List<TradeButton> buyButtons = new ArrayList<>();
    private final List<Net.VOffer> buyOffers = new ArrayList<>();

    public VillagerTradeScreen(Net.VillagerOffersPayload p) {
        super(Component.translatable("createeconomy.villager.title"));
        this.entityId = p.entityId();
        this.offers = p.offers();
    }

    public int entityId() { return entityId; }

    public void update(Net.VillagerOffersPayload p) {
        entityId = p.entityId();
        offers = p.offers();
        rebuildWidgets();
    }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H) / 2;
        buyButtons.clear();
        buyOffers.clear();
        for (int i = 0; i < ROWS && page * ROWS + i < offers.size(); i++) {
            final int idx = page * ROWS + i;
            Net.VOffer o = offers.get(idx);
            TradeButton b = new TradeButton(left + 226, top + 28 + i * 24, 66, 18,
                    Component.translatable("createeconomy.villager.buy"),
                    btn -> PacketDistributor.sendToServer(new Net.BuyOfferPayload(entityId, idx)));
            b.active = o.state() == 0 && ClientState.money >= o.price();
            addRenderableWidget(b);
            buyButtons.add(b);
            buyOffers.add(o);
        }
        int by = top + H - 26;
        addRenderableWidget(new TradeButton(left + 10, by, 20, 18, Component.literal("<"), b -> {
            if (page > 0) { page--; rebuildWidgets(); }
        }));
        addRenderableWidget(new TradeButton(left + 32, by, 20, 18, Component.literal(">"), b -> {
            if ((page + 1) * ROWS < offers.size()) { page++; rebuildWidgets(); }
        }));
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        g.fill(0, 0, width, height, 0xAA000000);
        g.fill(left, top, left + W, top + H, YELLOW);
        g.fill(left + 1, top + 1, left + W - 1, top + H - 1, 0xFF000000);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        // Aktiv-Status laufend an das aktuelle Geld anpassen
        for (int i = 0; i < buyButtons.size(); i++) {
            Net.VOffer o = buyOffers.get(i);
            buyButtons.get(i).active = o.state() == 0 && ClientState.money >= o.price();
        }
        super.render(g, mx, my, pt);
        g.drawString(font, title, left + 10, top + 8, YELLOW, false);
        g.drawString(font, "$ " + String.format("%,d", ClientState.money), left + 150, top + 8, 0xFFFFFFFF, false);
        for (int i = 0; i < ROWS && page * ROWS + i < offers.size(); i++) {
            Net.VOffer o = offers.get(page * ROWS + i);
            int y = top + 28 + i * 24;
            g.renderItem(o.result(), left + 10, y);
            g.renderItemDecorations(font, o.result(), left + 10, y);
            g.drawString(font, font.plainSubstrByWidth(o.result().getHoverName().getString(), 130), left + 32, y + 1, 0xFFFFFFFF, false);
            if (o.state() == 1) {
                g.drawString(font, Component.translatable("createeconomy.villager.soldout"), left + 32, y + 10, 0xFFFF5555, false);
            } else {
                boolean ok = ClientState.money >= o.price();
                g.drawString(font, "$ " + String.format("%,d", o.price()), left + 32, y + 10, ok ? 0xFF55FF55 : 0xFFFF5555, false);
            }
        }
        g.drawString(font, (page + 1) + "/" + Math.max(1, (offers.size() + ROWS - 1) / ROWS), left + 58, top + H - 22, 0xFF999999, false);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        int max = Math.max(0, (offers.size() - 1) / ROWS);
        page = Math.max(0, Math.min(max, page - (int) Math.signum(sy)));
        rebuildWidgets();
        return true;
    }

    @Override
    public void onClose() { minecraft.setScreen(null); }
}
