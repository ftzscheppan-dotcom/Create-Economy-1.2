package com.example.createeconomy.client;

import java.util.ArrayList;
import java.util.List;

import com.example.createeconomy.Net;
import com.example.createeconomy.StorageInfo;
import com.example.createeconomy.Unlocks;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/** Tablet: Tab "Lager" (Lager + Marktlage), Tab "Kaufen" (Rohstoffe einkaufen) und Tab "Shop" (Freischaltungen). */
public class TabletScreen extends Screen {
    private static final int W = 340, H = 210, ROWS = 6, TABS = 8, YELLOW = 0xFFFFC800;
    private static final int GREEN = 0xFF55FF55, RED = 0xFFFF5555, GRAY = 0xFF999999;

    private record Row(ResourceLocation id, boolean fluid, long amount, long price, long market, int trend) {}

    private long money;
    private List<String> unlocked = List.of();
    private int boost;
    private List<StorageInfo> data = List.of();
    private List<Net.BuyEntry> buy = List.of();
    private int tab = 0, sel = 0, sOff = 0, page = 0, bpage = 0;
    private int left, top;

    public TabletScreen(Net.TabletDataPayload p) {
        super(Component.translatable("createeconomy.tablet.title"));
        apply(p);
    }

    private void apply(Net.TabletDataPayload p) {
        money = p.money();
        unlocked = p.unlocked();
        boost = p.boost();
        data = p.storages();
        buy = p.buy();
    }

    public void update(Net.TabletDataPayload p) {
        apply(p);
        if (sel >= data.size()) sel = 0;
        rebuildWidgets();
    }

    private static List<Row> rows(StorageInfo s) {
        List<Row> r = new ArrayList<>();
        for (StorageInfo.ItemInfo i : s.items()) r.add(new Row(i.id(), false, i.count(), i.price(), i.market(), i.trend()));
        for (StorageInfo.FluidInfo f : s.fluids()) r.add(new Row(f.id(), true, f.amount(), f.price(), f.market(), f.trend()));
        return r;
    }

    private List<Row> current() { return data.isEmpty() ? List.of() : rows(data.get(sel)); }

    private void tabButton(int index, int x, String key) {
        TradeButton b = new TradeButton(left + x, top + 5, 50, 16, Component.translatable(key),
                btn -> { tab = index; rebuildWidgets(); });
        b.selected = tab == index;
        addRenderableWidget(b);
    }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H) / 2;
        tabButton(0, 176, "createeconomy.tablet.tab.storage");
        tabButton(1, 228, "createeconomy.tablet.tab.buy");
        tabButton(2, 280, "createeconomy.tablet.tab.shop");
        if (tab == 0) initStorage(); else if (tab == 1) initBuy(); else initShop();
    }

    // ---------------- Tab: Lager ----------------
    private void initStorage() {
        for (int i = 0; i < TABS && sOff + i < data.size(); i++) {
            int idx = sOff + i;
            StorageInfo s = data.get(idx);
            BlockPos p = BlockPos.of(s.pos());
            String name = BuiltInRegistries.BLOCK.get(s.block()).getName().getString();
            TradeButton b = new TradeButton(left + 6, top + 28 + i * 20, 92, 18,
                    Component.literal(name + " " + p.getX() + "," + p.getY() + "," + p.getZ()), btn -> {
                sel = idx; page = 0; rebuildWidgets();
            });
            b.selected = idx == sel;
            addRenderableWidget(b);
        }
        int by = top + H - 26;
        List<Row> rows = current();
        addRenderableWidget(new TradeButton(left + 104, by, 20, 18, Component.literal("<"), b -> {
            if (page > 0) { page--; rebuildWidgets(); }
        }));
        addRenderableWidget(new TradeButton(left + 126, by, 20, 18, Component.literal(">"), b -> {
            if ((page + 1) * ROWS < rows.size()) { page++; rebuildWidgets(); }
        }));
    }

    private void renderStorage(GuiGraphics g) {
        if (data.isEmpty()) {
            g.drawString(font, Component.translatable("createeconomy.ui.none"), left + 108, top + 40, GRAY, false);
            return;
        }
        List<Row> rows = current();
        for (int i = 0; i < ROWS && page * ROWS + i < rows.size(); i++) {
            Row r = rows.get(page * ROWS + i);
            int y = top + 28 + i * 24;
            Component name;
            ItemStack icon;
            if (r.fluid()) {
                var fl = BuiltInRegistries.FLUID.get(r.id());
                name = fl.getFluidType().getDescription();
                icon = new ItemStack(fl.getBucket());
            } else {
                var it = BuiltInRegistries.ITEM.get(r.id());
                name = it.getDescription();
                icon = new ItemStack(it);
            }
            g.renderItem(icon, left + 106, y);
            g.drawString(font, font.plainSubstrByWidth(name.getString(), 96), left + 126, y + 2, 0xFFFFFFFF, false);
            String amt = r.fluid() ? String.format("%,d mB", r.amount()) : "x" + String.format("%,d", r.amount());
            g.drawString(font, amt, left + 126, y + 11, GRAY, false);

            g.drawString(font, r.price() > 0 ? "$" + r.price() : "-", left + 228, y + 6, r.price() > 0 ? YELLOW : GRAY, false);
            if (r.market() >= 0) {
                int c = r.price() <= 0 ? GRAY : r.price() <= r.market() ? GREEN : RED;
                g.drawString(font, "M $" + r.market(), left + 268, y + 6, c, false);
            }
            String arrow = r.trend() > 0 ? "\u2191" : r.trend() < 0 ? "\u2193" : "\u2192";
            g.drawString(font, arrow, left + 322, y + 6, r.trend() > 0 ? GREEN : r.trend() < 0 ? RED : GRAY, false);
        }
        g.drawString(font, Component.translatable("createeconomy.tablet.col"), left + 228, top + 16, GRAY, false);
        g.drawString(font, (page + 1) + "/" + Math.max(1, (rows.size() + ROWS - 1) / ROWS), left + 150,
                top + H - 22, GRAY, false);
    }

    // ---------------- Tab: Kaufen ----------------
    private void initBuy() {
        for (int i = 0; i < ROWS && bpage * ROWS + i < buy.size(); i++) {
            Net.BuyEntry e = buy.get(bpage * ROWS + i);
            int y = top + 28 + i * 24;
            TradeButton b1 = new TradeButton(left + 256, y, 36, 18, Component.literal("x1"),
                    btn -> PacketDistributor.sendToServer(new Net.BuyItemPayload(e.id(), 1)));
            b1.active = money >= e.price();
            addRenderableWidget(b1);
            TradeButton b2 = new TradeButton(left + 296, y, 36, 18, Component.literal("x16"),
                    btn -> PacketDistributor.sendToServer(new Net.BuyItemPayload(e.id(), 16)));
            b2.active = money >= e.price() * 16;
            addRenderableWidget(b2);
        }
        int by = top + H - 26;
        addRenderableWidget(new TradeButton(left + 8, by, 20, 18, Component.literal("<"), b -> {
            if (bpage > 0) { bpage--; rebuildWidgets(); }
        }));
        addRenderableWidget(new TradeButton(left + 30, by, 20, 18, Component.literal(">"), b -> {
            if ((bpage + 1) * ROWS < buy.size()) { bpage++; rebuildWidgets(); }
        }));
    }

    private void renderBuy(GuiGraphics g) {
        g.drawString(font, Component.translatable("createeconomy.tablet.buy.hint"), left + 8, top + 16, GRAY, false);
        for (int i = 0; i < ROWS && bpage * ROWS + i < buy.size(); i++) {
            Net.BuyEntry e = buy.get(bpage * ROWS + i);
            int y = top + 28 + i * 24;
            var it = BuiltInRegistries.ITEM.get(e.id());
            g.renderItem(new ItemStack(it), left + 8, y);
            g.drawString(font, font.plainSubstrByWidth(it.getDescription().getString(), 150), left + 30, y + 1, 0xFFFFFFFF, false);
            g.drawString(font, "$" + String.format("%,d", e.price()) + " / " + Component.translatable("createeconomy.tablet.buy.each").getString(),
                    left + 30, y + 10, money >= e.price() ? YELLOW : RED, false);
        }
        g.drawString(font, (bpage + 1) + "/" + Math.max(1, (buy.size() + ROWS - 1) / ROWS), left + 56, top + H - 22, GRAY, false);
    }

    // ---------------- Tab: Shop ----------------
    private int boostCostIndex() { return Math.min(boost, Unlocks.BOOST_COSTS.length - 1); }

    private void initShop() {
        int i = 0;
        for (Unlocks.Offer o : Unlocks.OFFERS) {
            boolean owned = unlocked.contains(o.key());
            TradeButton b = new TradeButton(left + 256, top + 36 + i * 34, 78, 18,
                    Component.translatable(owned ? "createeconomy.shop.owned" : "createeconomy.shop.buy"),
                    btn -> PacketDistributor.sendToServer(new Net.BuyPayload(o.key())));
            b.active = !owned && money >= o.cost();
            addRenderableWidget(b);
            i++;
        }
        boolean max = boost >= Unlocks.BOOST_COSTS.length;
        TradeButton bb = new TradeButton(left + 256, top + 36 + i * 34, 78, 18,
                Component.translatable(max ? "createeconomy.shop.max" : "createeconomy.shop.buy"),
                btn -> PacketDistributor.sendToServer(new Net.BuyPayload("boost")));
        bb.active = !max && money >= Unlocks.BOOST_COSTS[boostCostIndex()];
        addRenderableWidget(bb);
        i++;
        TradeButton xp = new TradeButton(left + 256, top + 36 + i * 34, 78, 18,
                Component.translatable("createeconomy.shop.buy"),
                btn -> PacketDistributor.sendToServer(new Net.BuyPayload("xp")));
        xp.active = money >= Unlocks.XP_COST;
        addRenderableWidget(xp);
    }

    private void renderShop(GuiGraphics g) {
        int i = 0;
        for (Unlocks.Offer o : Unlocks.OFFERS) {
            drawOffer(g, i++, Component.translatable("createeconomy.shop." + o.key()),
                    Component.translatable("createeconomy.shop." + o.key() + ".desc"),
                    "$ " + String.format("%,d", o.cost()), unlocked.contains(o.key()));
        }
        boolean max = boost >= Unlocks.BOOST_COSTS.length;
        drawOffer(g, i++, Component.translatable("createeconomy.shop.boost", boost, Unlocks.BOOST_COSTS.length),
                Component.translatable("createeconomy.shop.boost.desc"),
                max ? "" : "$ " + String.format("%,d", Unlocks.BOOST_COSTS[boostCostIndex()]), max);
        drawOffer(g, i, Component.translatable("createeconomy.shop.xp"),
                Component.translatable("createeconomy.shop.xp.desc", Unlocks.XP_LEVELS),
                "$ " + String.format("%,d", Unlocks.XP_COST), false);
    }

    private void drawOffer(GuiGraphics g, int i, Component name, Component desc, String cost, boolean done) {
        int y = top + 32 + i * 34;
        g.drawString(font, name, left + 10, y + 2, done ? GREEN : YELLOW, false);
        g.drawString(font, font.plainSubstrByWidth(desc.getString(), 230), left + 10, y + 14, GRAY, false);
        g.drawString(font, cost, left + 200, y + 2, 0xFFFFFFFF, false);
    }

    // ---------------- gemeinsam ----------------
    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        g.fill(0, 0, width, height, 0xAA000000);
        g.fill(left, top, left + W, top + H, YELLOW);
        g.fill(left + 1, top + 1, left + W - 1, top + H - 1, 0xFF000000);
        if (tab == 0) g.fill(left + 100, top + 26, left + 101, top + H - 30, YELLOW);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        g.drawString(font, title, left + 8, top + 8, YELLOW, false);
        g.drawString(font, "$ " + String.format("%,d", money), left + 62, top + 8, 0xFFFFFFFF, false);
        if (tab == 0) renderStorage(g); else if (tab == 1) renderBuy(g); else renderShop(g);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if (tab == 0) {
            if (mx < left + 100) {
                sOff = Math.max(0, Math.min(Math.max(0, data.size() - TABS), sOff - (int) Math.signum(sy)));
            } else {
                int max = Math.max(0, (current().size() - 1) / ROWS);
                page = Math.max(0, Math.min(max, page - (int) Math.signum(sy)));
            }
        } else if (tab == 1) {
            int max = Math.max(0, (buy.size() - 1) / ROWS);
            bpage = Math.max(0, Math.min(max, bpage - (int) Math.signum(sy)));
        } else {
            return false;
        }
        rebuildWidgets();
        return true;
    }

    @Override
    public void onClose() { minecraft.setScreen(null); }
}
