package com.example.createeconomy;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** Messwerte eines Lager-Verbindungsblocks (pos = BlockPos.asLong()). */
public record StorageEntry(long pos, long items, long itemCap, long fluid, long fluidCap) {
    public static final Codec<StorageEntry> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.LONG.fieldOf("pos").forGetter(StorageEntry::pos),
            Codec.LONG.fieldOf("items").forGetter(StorageEntry::items),
            Codec.LONG.fieldOf("itemCap").forGetter(StorageEntry::itemCap),
            Codec.LONG.fieldOf("fluid").forGetter(StorageEntry::fluid),
            Codec.LONG.fieldOf("fluidCap").forGetter(StorageEntry::fluidCap)
    ).apply(i, StorageEntry::new));

    public static final StreamCodec<ByteBuf, StorageEntry> STREAM = StreamCodec.composite(
            ByteBufCodecs.VAR_LONG, StorageEntry::pos,
            ByteBufCodecs.VAR_LONG, StorageEntry::items,
            ByteBufCodecs.VAR_LONG, StorageEntry::itemCap,
            ByteBufCodecs.VAR_LONG, StorageEntry::fluid,
            ByteBufCodecs.VAR_LONG, StorageEntry::fluidCap,
            StorageEntry::new);
}
