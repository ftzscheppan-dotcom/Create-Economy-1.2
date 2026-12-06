package com.example.createeconomy;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.npc.Villager;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** Schickt Geld/Lagerwerte beim Login, Respawn und Dimensionswechsel; Tablet-Rechtsklick auf Dorfbewohner. */
@EventBusSubscriber(modid = CreateEconomy.MODID)
public class ServerEvents {
    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) Net.sync(p);
    }

    @SubscribeEvent
    public static void respawn(PlayerEvent.PlayerRespawnEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) Net.sync(p);
    }

    @SubscribeEvent
    public static void dimension(PlayerEvent.PlayerChangedDimensionEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) Net.sync(p);
    }

    /** Tablet in der Hand + Rechtsklick auf einen Dorfbewohner = mit Geld handeln. */
    @SubscribeEvent
    public static void villager(PlayerInteractEvent.EntityInteract e) {
        if (e.getLevel().isClientSide()) return;
        if (!(e.getTarget() instanceof Villager v) || !(e.getEntity() instanceof ServerPlayer sp)) return;
        if (!sp.getItemInHand(e.getHand()).is(ModRegistry.TABLET.get())) return;
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.SUCCESS);
        if (v.isBaby() || v.getOffers().isEmpty()) {
            sp.displayClientMessage(Component.translatable("createeconomy.msg.no_offers"), true);
            return;
        }
        Net.sendVillager(sp, v);
    }
}
