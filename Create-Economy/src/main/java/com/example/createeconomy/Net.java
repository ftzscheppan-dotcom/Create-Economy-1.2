package com.example.createeconomy;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public class Net {
    private static ResourceLocation rl(String p) { return ResourceLocation.fromNamespaceAndPath(CreateEconomy.MODID, p); }

    /** Inventar-Button "S". */
    public record SortPayload() implements CustomPacketPayload {
        public static final Type<SortPayload> TYPE = new Type<>(rl("sort"));
        public static final StreamCodec<ByteBuf, SortPayload> CODEC = StreamCodec.unit(new SortPayload());
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Inventar-Button "$": Preis-UI anfordern. */
    public record OpenPricesPayload() implements CustomPacketPayload {
        public static final Type<OpenPricesPayload> TYPE = new Type<>(rl("open_prices"));
        public static final StreamCodec<ByteBuf, OpenPricesPayload> CODEC = StreamCodec.unit(new OpenPricesPayload());
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Server -> Client: Lager + Inhalte + Preise (oeffnet bzw. aktualisiert die Preis-UI). */
    public record StorageListPayload(List<StorageInfo> storages) implements CustomPacketPayload {
        public static final Type<StorageListPayload> TYPE = new Type<>(rl("storage_list"));
        public static final StreamCodec<ByteBuf, StorageListPayload> CODEC = StreamCodec.composite(
                StorageInfo.STREAM.apply(ByteBufCodecs.list()), StorageListPayload::storages, StorageListPayload::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record PriceEntry(ResourceLocation id, boolean fluid, long price) {
        public static final StreamCodec<ByteBuf, PriceEntry> STREAM = StreamCodec.composite(
                ResourceLocation.STREAM_CODEC, PriceEntry::id,
                ByteBufCodecs.BOOL, PriceEntry::fluid,
                ByteBufCodecs.VAR_LONG, PriceEntry::price,
                PriceEntry::new);
    }

    /** Client -> Server: geaenderte Preise speichern. */
    public record SetPricesPayload(List<PriceEntry> entries) implements CustomPacketPayload {
        public static final Type<SetPricesPayload> TYPE = new Type<>(rl("set_prices"));
        public static final StreamCodec<ByteBuf, SetPricesPayload> CODEC = StreamCodec.composite(
                PriceEntry.STREAM.apply(ByteBufCodecs.list()), SetPricesPayload::entries, SetPricesPayload::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Server -> Client: Geld + Lagerwerte fuers HUD (eigener Sync, da Attachment-Sync hier nicht verfuegbar ist). */
    public record SyncPayload(long money, List<StorageEntry> storage) implements CustomPacketPayload {
        public static final Type<SyncPayload> TYPE = new Type<>(rl("sync"));
        public static final StreamCodec<ByteBuf, SyncPayload> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_LONG, SyncPayload::money,
                StorageEntry.STREAM.apply(ByteBufCodecs.list()), SyncPayload::storage,
                SyncPayload::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public static void sync(ServerPlayer p) {
        PacketDistributor.sendToPlayer(p, new SyncPayload(p.getData(ModAttachments.MONEY), p.getData(ModAttachments.STORAGE)));
    }

    /** Server -> Client: Tablet-Daten (Geld, Freischaltungen, Lager inkl. Marktlage). */
    /** Eintrag der Einkaufsliste im Tablet (Tab "Kaufen"). */
    public record BuyEntry(ResourceLocation id, long price) {
        public static final StreamCodec<ByteBuf, BuyEntry> STREAM = StreamCodec.composite(
                ResourceLocation.STREAM_CODEC, BuyEntry::id,
                ByteBufCodecs.VAR_LONG, BuyEntry::price,
                BuyEntry::new);
    }

    public record TabletDataPayload(long money, List<String> unlocked, int boost, List<StorageInfo> storages,
                                    List<BuyEntry> buy) implements CustomPacketPayload {
        public static final Type<TabletDataPayload> TYPE = new Type<>(rl("tablet_data"));
        public static final StreamCodec<ByteBuf, TabletDataPayload> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_LONG, TabletDataPayload::money,
                ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), TabletDataPayload::unlocked,
                ByteBufCodecs.VAR_INT, TabletDataPayload::boost,
                StorageInfo.STREAM.apply(ByteBufCodecs.list()), TabletDataPayload::storages,
                BuyEntry.STREAM.apply(ByteBufCodecs.list()), TabletDataPayload::buy,
                TabletDataPayload::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Client -> Server: Rohstoff im Tablet einkaufen. */
    public record BuyItemPayload(ResourceLocation id, int count) implements CustomPacketPayload {
        public static final Type<BuyItemPayload> TYPE = new Type<>(rl("buy_item"));
        public static final StreamCodec<ByteBuf, BuyItemPayload> CODEC = StreamCodec.composite(
                ResourceLocation.STREAM_CODEC, BuyItemPayload::id,
                ByteBufCodecs.VAR_INT, BuyItemPayload::count,
                BuyItemPayload::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Server -> Client: Geldautomat oeffnen. */
    public record OpenAtmPayload() implements CustomPacketPayload {
        public static final Type<OpenAtmPayload> TYPE = new Type<>(rl("open_atm"));
        public static final StreamCodec<ByteBuf, OpenAtmPayload> CODEC = StreamCodec.unit(new OpenAtmPayload());
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Client -> Server: Geldautomat-Aktion (0 = auszahlen, 1 = alles Bargeld einzahlen). */
    public record AtmPayload(int action, int denom, int count) implements CustomPacketPayload {
        public static final Type<AtmPayload> TYPE = new Type<>(rl("atm"));
        public static final StreamCodec<ByteBuf, AtmPayload> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, AtmPayload::action,
                ByteBufCodecs.VAR_INT, AtmPayload::denom,
                ByteBufCodecs.VAR_INT, AtmPayload::count,
                AtmPayload::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Ein Dorfbewohner-Angebot (state 0 = kaufbar, 1 = ausverkauft). */
    public record VOffer(ItemStack result, long price, int state) {
        public static final StreamCodec<RegistryFriendlyByteBuf, VOffer> STREAM = StreamCodec.composite(
                ItemStack.STREAM_CODEC, VOffer::result,
                ByteBufCodecs.VAR_LONG, VOffer::price,
                ByteBufCodecs.VAR_INT, VOffer::state,
                VOffer::new);
    }

    /** Server -> Client: Angebote eines Dorfbewohners. */
    public record VillagerOffersPayload(int entityId, List<VOffer> offers) implements CustomPacketPayload {
        public static final Type<VillagerOffersPayload> TYPE = new Type<>(rl("villager_offers"));
        public static final StreamCodec<RegistryFriendlyByteBuf, VillagerOffersPayload> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, VillagerOffersPayload::entityId,
                VOffer.STREAM.apply(ByteBufCodecs.list()), VillagerOffersPayload::offers,
                VillagerOffersPayload::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Client -> Server: Angebot mit Geld kaufen. */
    public record BuyOfferPayload(int entityId, int index) implements CustomPacketPayload {
        public static final Type<BuyOfferPayload> TYPE = new Type<>(rl("buy_offer"));
        public static final StreamCodec<ByteBuf, BuyOfferPayload> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, BuyOfferPayload::entityId,
                ByteBufCodecs.VAR_INT, BuyOfferPayload::index,
                BuyOfferPayload::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Client -> Server: etwas im Tablet-Shop kaufen. */
    public record BuyPayload(String key) implements CustomPacketPayload {
        public static final Type<BuyPayload> TYPE = new Type<>(rl("buy"));
        public static final StreamCodec<ByteBuf, BuyPayload> CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, BuyPayload::key, BuyPayload::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public static void register(RegisterPayloadHandlersEvent e) {
        PayloadRegistrar r = e.registrar("1");
        r.playToServer(SortPayload.TYPE, SortPayload.CODEC, (p, ctx) -> sort((ServerPlayer) ctx.player()));
        r.playToServer(OpenPricesPayload.TYPE, OpenPricesPayload.CODEC, (p, ctx) -> sendList((ServerPlayer) ctx.player()));
        r.playToServer(SetPricesPayload.TYPE, SetPricesPayload.CODEC, (p, ctx) -> setPrices((ServerPlayer) ctx.player(), p));
        r.playToServer(BuyPayload.TYPE, BuyPayload.CODEC, (p, ctx) -> Unlocks.buy((ServerPlayer) ctx.player(), p.key()));
        r.playToServer(BuyItemPayload.TYPE, BuyItemPayload.CODEC,
                (p, ctx) -> Trading.buyItem((ServerPlayer) ctx.player(), p.id(), p.count()));
        r.playToServer(AtmPayload.TYPE, AtmPayload.CODEC,
                (p, ctx) -> Atm.handle((ServerPlayer) ctx.player(), p.action(), p.denom(), p.count()));
        r.playToServer(BuyOfferPayload.TYPE, BuyOfferPayload.CODEC,
                (p, ctx) -> Trading.buyOffer((ServerPlayer) ctx.player(), p.entityId(), p.index()));
        r.playToClient(OpenAtmPayload.TYPE, OpenAtmPayload.CODEC,
                (p, ctx) -> com.example.createeconomy.client.ClientHandlers.openAtm());
        r.playToClient(VillagerOffersPayload.TYPE, VillagerOffersPayload.CODEC,
                (p, ctx) -> com.example.createeconomy.client.ClientHandlers.onVillager(p));
        r.playToClient(TabletDataPayload.TYPE, TabletDataPayload.CODEC,
                (p, ctx) -> com.example.createeconomy.client.ClientHandlers.onTablet(p));
        r.playToClient(SyncPayload.TYPE, SyncPayload.CODEC,
                (p, ctx) -> com.example.createeconomy.client.ClientHandlers.onSync(p.money(), p.storage()));
        r.playToClient(StorageListPayload.TYPE, StorageListPayload.CODEC,
                (p, ctx) -> com.example.createeconomy.client.ClientHandlers.onList(p.storages()));
    }

    private static List<StorageInfo> collectStorages(ServerPlayer player, boolean analysis) {
        ServerLevel level = player.serverLevel();
        PriceData prices = PriceData.get(player.getServer());
        List<StorageInfo> out = new ArrayList<>();
        for (StorageEntry e : player.getData(ModAttachments.STORAGE)) {
            BlockPos pos = BlockPos.of(e.pos());
            if (!level.isLoaded(pos)) continue;
            if (level.getBlockEntity(pos) instanceof StorageLinkBlockEntity be) out.add(be.collect(level, prices, analysis));
        }
        return out;
    }

    /** Preis-UI: alle Lager-Preis-Verbindungen des Spielers (aktuelle Dimension). */
    public static void sendList(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new StorageListPayload(collectStorages(player, false)));
    }

    /** Tablet: Lager inkl. Marktlage, Geld, Freischaltungen und Einkaufsliste. */
    public static void sendTablet(ServerPlayer player) {
        List<BuyEntry> buy = new ArrayList<>();
        for (ResourceLocation id : Trading.buyables()) buy.add(new BuyEntry(id, Trading.buyPrice(player.getServer(), id)));
        PacketDistributor.sendToPlayer(player, new TabletDataPayload(
                player.getData(ModAttachments.MONEY), player.getData(ModAttachments.UNLOCKS),
                player.getData(ModAttachments.BOOST), collectStorages(player, Unlocks.has(player, "analysis")), buy));
    }

    /** Dorfbewohner-Angebote mit Geld-Preisen an den Spieler schicken. */
    public static void sendVillager(ServerPlayer player, Villager v) {
        List<VOffer> out = new ArrayList<>();
        for (MerchantOffer o : v.getOffers()) {
            out.add(new VOffer(o.assemble(), Trading.price(o), o.isOutOfStock() ? 1 : 0));
        }
        PacketDistributor.sendToPlayer(player, new VillagerOffersPayload(v.getId(), out));
    }

    private static void setPrices(ServerPlayer player, SetPricesPayload p) {
        if (!Config.ALLOW_PLAYER_PRICES.get() && !player.hasPermissions(2)) {
            player.sendSystemMessage(Component.translatable("createeconomy.no_permission"));
            return;
        }
        PriceData data = PriceData.get(player.getServer());
        int n = 0;
        for (PriceEntry e : p.entries()) {
            if (++n > 512) break;
            if (e.price() < 0 || e.price() > 1_000_000_000L) continue;
            if (e.fluid()) {
                if (BuiltInRegistries.FLUID.containsKey(e.id())) data.setFluid(e.id(), e.price());
            } else if (BuiltInRegistries.ITEM.containsKey(e.id())) {
                data.setItem(e.id(), e.price());
            }
        }
        sendList(player);
    }

    /** Sortiert das Haupt-Inventar (ohne Hotbar): stapelt zusammen und ordnet nach Registry-ID. */
    private static void sort(ServerPlayer player) {
        Inventory inv = player.getInventory();
        List<ItemStack> merged = new ArrayList<>();
        for (int i = 9; i < 36; i++) {
            ItemStack s = inv.items.get(i).copy();
            inv.items.set(i, ItemStack.EMPTY);
            if (s.isEmpty()) continue;
            for (ItemStack m : merged) {
                if (ItemStack.isSameItemSameComponents(m, s)) {
                    int move = Math.min(s.getCount(), m.getMaxStackSize() - m.getCount());
                    m.grow(move);
                    s.shrink(move);
                    if (s.isEmpty()) break;
                }
            }
            if (!s.isEmpty()) merged.add(s);
        }
        merged.sort(Comparator.comparing((ItemStack s) -> BuiltInRegistries.ITEM.getKey(s.getItem()).toString()));
        for (int i = 0; i < merged.size(); i++) inv.items.set(9 + i, merged.get(i));
        player.containerMenu.broadcastChanges();
    }
}
