package com.example.createeconomy;

import java.util.List;
import java.util.function.Supplier;

import com.mojang.serialization.Codec;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Spieler-Daten: Geld, Lagerwerte, Freischaltungen. Der Client bekommt Geld/Lager per eigenem Sync-Paket. */
public class ModAttachments {
    public static final DeferredRegister<AttachmentType<?>> REG =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, CreateEconomy.MODID);

    public static final Supplier<AttachmentType<Long>> MONEY = REG.register("money",
            () -> AttachmentType.builder(() -> 0L)
                    .serialize(Codec.LONG)
                    .copyOnDeath()
                    .build());

    public static final Supplier<AttachmentType<List<StorageEntry>>> STORAGE = REG.register("storage",
            () -> AttachmentType.<List<StorageEntry>>builder(() -> List.of())
                    .serialize(StorageEntry.CODEC.listOf())
                    .build());

    public static final Supplier<AttachmentType<List<String>>> UNLOCKS = REG.register("unlocks",
            () -> AttachmentType.<List<String>>builder(() -> List.of())
                    .serialize(Codec.STRING.listOf())
                    .copyOnDeath()
                    .build());

    public static final Supplier<AttachmentType<Integer>> BOOST = REG.register("boost",
            () -> AttachmentType.builder(() -> 0)
                    .serialize(Codec.INT)
                    .copyOnDeath()
                    .build());
}
