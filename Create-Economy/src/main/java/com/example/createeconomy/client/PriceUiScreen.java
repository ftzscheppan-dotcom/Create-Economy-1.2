package com.example.createeconomy.client;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.example.createeconomy.Net;
import com.example.createeconomy.StorageInfo;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Preis-UI: links die Lager mit Lager-Preis-Verbindung, rechts deren Inhalt mit Preisfeldern.
 * "Speichern" schickt die Preise an den Server -> alle Verkaeufer nutzen sie automatisch.
 */
public class PriceUiScreen extends Screen {
    private static final int W = 340, H = 210, ROWS = 6, TABS = 8, YELLOW = 0xFFFFC800;

    private record Row(ResourceLocation id, boolean fluid, long amount, long price) {
        String key() { return (fluid ? "f:" : "i:") + id; }
    }

    private List<StorageInfo> data;
    private int sel = 0, sOff = 0, page = 0;
    private String allValue = "";
    private final Map<String, String> edits = new HashMap<>();
    private int left, top;

    public PriceUiScreen(List<StorageInfo> data) {
        super(Component.translatable("createeconomy.ui.title"));
        this.data = data;
    }

    public void update(List<StorageInfo> d) {
        data = d;
        edits.clear();
        if (sel >= data.size()) sel = 0;
        page = 0;
        rebuildWidgets();
    }

    private static List<Row> rows(StorageInfo s) {
        List<Row> r = new ArrayList<>();
        for (StorageInfo.ItemInfo i : s.items()) r.add(new Row(i.id(), false, i.count(), i.price()));
        for (StorageInfo.FluidInfo f : s.fluids()) r.add(new Row(f.id(), true, f.amount(), f.price()));
        return r;
    }

    private List<Row> current() { return data.isEmpty() ? List.of() : rows(data.get(sel)); }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H) / 2;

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

        List<Row> rows = current();
        for (int i = 0; i < ROWS && page * ROWS + i < rows.size(); i++) {
            Row row = rows.get(page * ROWS + i);
            EditBox box = new EditBox(font, left + 276, top + 28 + i * 24, 58, 18, Component.empty());
            box.setFilter(s -> s.matches("\\d{0,9}"));
            box.setValue(edits.getOrDefault(row.key(), row.price() > 0 ? String.valueOf(row.price()) : ""));
            box.setResponder(s -> edits.put(row.key(), s));
            addRenderableWidget(box);
        }

        int by = top + H - 26;
        addRenderableWidget(new TradeButton(left + 104, by, 20, 18, Component.literal("<"), b -> {
            if (page > 0) { page--; rebuildWidgets(); }
        }));
        addRenderableWidget(new TradeButton(left + 126, by, 20, 18, Component.literal(">"), b -> {
            if ((page + 1) * ROWS < rows.size()) { page++; rebuildWidgets(); }
        }));
        EditBox all = new EditBox(font, left + 156, by, 50, 18, Component.empty());
        all.setFilter(s -> s.matches("\\d{0,9}"));
        all.setValue(allValue);
        all.setResponder(s -> allValue = s);
        addRenderableWidget(all);
        addRenderableWidget(new TradeButton(left + 208, by, 44, 18, Component.translatable("createeconomy.ui.apply"), b -> {
            for (Row r : current()) edits.put(r.key(), allValue);
            rebuildWidgets();
        }));
        addRenderableWidget(new TradeButton(left + 256, by, 78, 18, Component.translatable("createeconomy.ui.save"), b -> save()));
    }

    private void save() {
        Map<String, Net.PriceEntry> out = new HashMap<>();
        for (StorageInfo s : data) {
            for (Row r : rows(s)) {
                String v = edits.get(r.key());
                if (v == null) continue;
                long price = v.isEmpty() ? 0 : Long.parseLong(v);
                if (price != r.price()) out.put(r.key(), new Net.PriceEntry(r.id(), r.fluid(), price));
            }
        }
        if (!out.isEmpty()) PacketDistributor.sendToServer(new Net.SetPricesPayload(new ArrayList<>(out.values())));
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        g.fill(0, 0, width, height, 0xAA000000);
        g.fill(left, top, left + W, top + H, YELLOW);
        g.fill(left + 1, top + 1, left + W - 1, top + H - 1, 0xFF000000);
        g.fill(left + 100, top + 26, left + 101, top + H - 30, YELLOW);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        g.drawString(font, title, left + 8, top + 8, YELLOW, false);
        if (data.isEmpty()) {
            g.drawString(font, Component.translatable("createeconomy.ui.none"), left + 108, top + 40, 0xFFAAAAAA, false);
            return;
        }
        List<Row> rows = current();
        g.drawString(font, Component.translatable("createeconomy.ui.price"), left + 276, top + 14, YELLOW, false);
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
            g.drawString(font, font.plainSubstrByWidth(name.getString(), 100), left + 126, y + 2, 0xFFFFFFFF, false);
            String amt = r.fluid() ? String.format("%,d mB", r.amount()) : "x" + String.format("%,d", r.amount());
            g.drawString(font, amt, left + 126, y + 11, 0xFF999999, false);
        }
        g.drawString(font, (page + 1) + "/" + Math.max(1, (rows.size() + ROWS - 1) / ROWS), left + 106,
                top + H - 40, 0xFF999999, false);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if (mx < left + 100) {
            sOff = Math.max(0, Math.min(Math.max(0, data.size() - TABS), sOff - (int) Math.signum(sy)));
            rebuildWidgets();
        } else {
            int max = Math.max(0, (current().size() - 1) / ROWS);
            page = Math.max(0, Math.min(max, page - (int) Math.signum(sy)));
            rebuildWidgets();
        }
        return true;
    }

    @Override
    public void onClose() { minecraft.setScreen(null); }
}
