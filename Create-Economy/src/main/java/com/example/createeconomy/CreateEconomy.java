package com.example.createeconomy;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;

@Mod(CreateEconomy.MODID)
public class CreateEconomy {
    public static final String MODID = "createeconomy";

    public CreateEconomy(IEventBus bus, ModContainer container) {
        ModRegistry.register(bus);
        ModAttachments.REG.register(bus);
        bus.addListener(Net::register);
        container.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
    }
}
