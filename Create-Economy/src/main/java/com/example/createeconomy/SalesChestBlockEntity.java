package com.example.createeconomy;

import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

/**
 * Verkaufstruhe: Rechtsklick oeffnet 27 Slots. Alles mit gueltigem Preis (und Preis <= Marktpreis) wird
 * automatisch verkauft, Unverkaufbares bleibt liegen. Per Trichter/Laufband/Chute wird direkt verkauft.
 */
public class SalesChestBlockEntity extends BlockEntity implements MenuProvider {
    private UUID owner;
    public final ItemStackHandler inv = new ItemStackHandler(27) {
        @Override
        protected void onContentsChanged(int slot) { setChanged(); }
    };

    public SalesChestBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistry.SALES_CHEST_BE.get(), pos, state);
    }

    public void setOwner(UUID id) { owner = id; setChanged(); }

    private ServerPlayer owner() {
        if (owner == null || level == null || level.getServer() == null) return null;
        return level.getServer().getPlayerList().getPlayer(owner);
    }

    public void tick() {
        if (level == null || level.isClientSide || level.getGameTime() % 10 != 0) return;
        ServerPlayer o = owner();
        if (o == null) return;
        long total = 0;
        for (int i = 0; i < inv.getSlots(); i++) {
            ItemStack st = inv.getStackInSlot(i);
            if (st.isEmpty() || Sales.checkItem(o, st) != null) continue;
            total += Sales.sellItem(o, st);
            inv.setStackInSlot(i, ItemStack.EMPTY);
        }
        if (total > 0) o.displayClientMessage(Component.translatable("createeconomy.msg.sold", total), true);
    }

    /** Fuer Trichter, Laufbaender, Chutes: nimmt nur Verkaufbares an und verkauft es sofort. */
    public final IItemHandler automation = new IItemHandler() {
        @Override public int getSlots() { return 1; }
        @Override public ItemStack getStackInSlot(int slot) { return ItemStack.EMPTY; }
        @Override public int getSlotLimit(int slot) { return 64; }
        @Override public ItemStack extractItem(int slot, int amount, boolean simulate) { return ItemStack.EMPTY; }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            ServerPlayer o = owner();
            return o != null && Sales.checkItem(o, stack) == null;
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (!isItemValid(slot, stack)) return stack;
            if (!simulate) {
                ServerPlayer o = owner();
                if (o == null) return stack;
                Sales.sellItem(o, stack);
            }
            return ItemStack.EMPTY;
        }
    };

    public void dropAll(Level level, BlockPos pos) {
        for (int i = 0; i < inv.getSlots(); i++) {
            ItemStack st = inv.getStackInSlot(i);
            if (!st.isEmpty()) Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, st);
        }
    }

    @Override
    public Component getDisplayName() { return Component.translatable("block.createeconomy.sales_chest"); }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory playerInv, Player player) {
        return new SalesChestMenu(id, playerInv, inv, worldPosition);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
        super.saveAdditional(tag, lookup);
        if (owner != null) tag.putUUID("owner", owner);
        tag.put("inv", inv.serializeNBT(lookup));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
        super.loadAdditional(tag, lookup);
        owner = tag.hasUUID("owner") ? tag.getUUID("owner") : null;
        inv.deserializeNBT(lookup, tag.getCompound("inv"));
    }
}
