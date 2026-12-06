package com.example.createeconomy;

import java.util.List;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

/**
 * Inhalt eines Lagers an einer Lager-Preis-Verbindung (Server -> Client).
 * market = aktuelle Zahlungsbereitschaft (-1 = Marktanalyse nicht freigeschaltet), trend = -1/0/+1.
 */
public record StorageInfo(long pos, ResourceLocation block, List<ItemInfo> items, List<FluidInfo> fluids) {

    public record ItemInfo(ResourceLocation id, long count, long price, long market, int trend) {
        public static final StreamCodec<ByteBuf, ItemInfo> STREAM = StreamCodec.composite(
                ResourceLocation.STREAM_CODEC, ItemInfo::id,
                ByteBufCodecs.VAR_LONG, ItemInfo::count,
                ByteBufCodecs.VAR_LONG, ItemInfo::price,
                ByteBufCodecs.VAR_LONG, ItemInfo::market,
                ByteBufCodecs.VAR_INT, ItemInfo::trend,
                ItemInfo::new);
    }

    public record FluidInfo(ResourceLocation id, long amount, long price, long market, int trend) {
        public static final StreamCodec<ByteBuf, FluidInfo> STREAM = StreamCodec.composite(
                ResourceLocation.STREAM_CODEC, FluidInfo::id,
                ByteBufCodecs.VAR_LONG, FluidInfo::amount,
                ByteBufCodecs.VAR_LONG, FluidInfo::price,
                ByteBufCodecs.VAR_LONG, FluidInfo::market,
                ByteBufCodecs.VAR_INT, FluidInfo::trend,
                FluidInfo::new);
    }

    public static final StreamCodec<ByteBuf, StorageInfo> STREAM = StreamCodec.composite(
            ByteBufCodecs.VAR_LONG, StorageInfo::pos,
            ResourceLocation.STREAM_CODEC, StorageInfo::block,
            ItemInfo.STREAM.apply(ByteBufCodecs.list()), StorageInfo::items,
            FluidInfo.STREAM.apply(ByteBufCodecs.list()), StorageInfo::fluids,
            StorageInfo::new);
}
