package com.example.createeconomy;

import net.neoforged.neoforge.common.ModConfigSpec;

public class Config {
    private static final ModConfigSpec.Builder B = new ModConfigSpec.Builder();
    public static final ModConfigSpec.BooleanValue ALLOW_PLAYER_PRICES = B
            .comment("Duerfen normale Spieler Preise setzen? Auf Servern besser false (dann nur OPs).")
            .define("allowPlayerPrices", true);
    public static final ModConfigSpec SPEC = B.build();
}
