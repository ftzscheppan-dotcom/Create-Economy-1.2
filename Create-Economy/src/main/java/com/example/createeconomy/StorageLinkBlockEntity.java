package com.example.createeconomy;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Lager-Preis-Verbindung: liest angrenzende Lager (Item Vault, Fluid Tank, Truhe, Fass, Addon-Container ...)
 * per Capability aus. Die Werte erscheinen im HUD, der Inhalt in der Preis-UI.
 */
public class StorageLinkBlockEntity extends BlockEntity {
    private UUID owner;

    public StorageLinkBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistry.STORAGE_LINK_BE.get(), pos, state);
    }

    public void setOwner(UUID id) { owner = id; setChanged(); }

    private ServerPlayer owner() {
        if (owner == null || level == null || level.getServer() == null) return null;
        return level.getServer().getPlayerList().getPlayer(owner);
    }

    public record Scan(long items, long itemCap, long fluid, long fluidCap, ResourceLocation block,
                       Map<ResourceLocation, Long> itemMap, Map<ResourceLocation, Long> fluidMap) {}

    public Scan scan(ServerLevel sl) {
        long items = 0, itemCap = 0, fluid = 0, fluidCap = 0;
        ResourceLocation block = null;
        Map<ResourceLocation, Long> im = new TreeMap<>(), fm = new TreeMap<>();
        for (Direction d : Direction.values()) {
            BlockPos np = worldPosition.relative(d);
            BlockState bs = sl.getBlockState(np);
            if (bs.getBlock() instanceof FluidSellerBlock || bs.getBlock() instanceof SalesChestBlock || bs.getBlock() instanceof StorageLinkBlock) continue;
            IItemHandler ih = sl.getCapability(Capabilities.ItemHandler.BLOCK, np, d.getOpposite());
            IFluidHandler fh = sl.getCapability(Capabilities.FluidHandler.BLOCK, np, d.getOpposite());
            if ((ih != null || fh != null) && block == null) block = BuiltInRegistries.BLOCK.getKey(bs.getBlock());
            if (ih != null) {
                for (int i = 0; i < ih.getSlots(); i++) {
                    ItemStack s = ih.getStackInSlot(i);
                    items += s.getCount();
                    itemCap += s.isEmpty() ? ih.getSlotLimit(i) : Math.min(ih.getSlotLimit(i), s.getMaxStackSize());
                    if (!s.isEmpty()) im.merge(BuiltInRegistries.ITEM.getKey(s.getItem()), (long) s.getCount(), Long::sum);
                }
            }
            if (fh != null) {
                for (int i = 0; i < fh.getTanks(); i++) {
                    FluidStack fs = fh.getFluidInTank(i);
                    fluid += fs.getAmount();
                    fluidCap += fh.getTankCapacity(i);
                    if (!fs.isEmpty()) fm.merge(BuiltInRegistries.FLUID.getKey(fs.getFluid()), (long) fs.getAmount(), Long::sum);
                }
            }
        }
        if (block == null) block = BuiltInRegistries.BLOCK.getKey(getBlockState().getBlock());
        return new Scan(items, itemCap, fluid, fluidCap, block, im, fm);
    }

    /** Fuer die UIs: Inhalt + aktuelle Preise + Marktlage (market nur mit Marktanalyse). */
    public StorageInfo collect(ServerLevel sl, PriceData prices, boolean analysis) {
        Scan s = scan(sl);
        net.minecraft.server.MinecraftServer srv = sl.getServer();
        List<StorageInfo.ItemInfo> il = new ArrayList<>();
        s.itemMap().forEach((id, c) -> il.add(new StorageInfo.ItemInfo(id, c, prices.item(id),
                analysis ? Market.willing(srv, false, id) : -1, Market.trend(srv, false, id))));
        List<StorageInfo.FluidInfo> fl = new ArrayList<>();
        s.fluidMap().forEach((id, a) -> fl.add(new StorageInfo.FluidInfo(id, a, prices.fluid(id),
                analysis ? Market.willing(srv, true, id) : -1, Market.trend(srv, true, id))));
        return new StorageInfo(worldPosition.asLong(), s.block(), il, fl);
    }

    public void tick() {
        if (!(level instanceof ServerLevel sl) || sl.getGameTime() % 20 != 0) return;
        ServerPlayer o = owner();
        if (o == null) return;
        Scan s = scan(sl);
        update(o, new StorageEntry(worldPosition.asLong(), s.items(), s.itemCap(), s.fluid(), s.fluidCap()));
    }

    private void update(ServerPlayer o, StorageEntry e) {
        List<StorageEntry> old = o.getData(ModAttachments.STORAGE);
        List<StorageEntry> n = new ArrayList<>(old);
        int idx = -1;
        for (int i = 0; i < n.size(); i++) if (n.get(i).pos() == e.pos()) { idx = i; break; }
        if (idx >= 0) n.set(idx, e); else n.add(e);
        if (!n.equals(old)) { o.setData(ModAttachments.STORAGE, List.copyOf(n)); Net.sync(o); }
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        ServerPlayer o = owner();
        if (o != null) {
            List<StorageEntry> n = new ArrayList<>(o.getData(ModAttachments.STORAGE));
            if (n.removeIf(e -> e.pos() == worldPosition.asLong())) { o.setData(ModAttachments.STORAGE, List.copyOf(n)); Net.sync(o); }
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
        super.saveAdditional(tag, lookup);
        if (owner != null) tag.putUUID("owner", owner);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
        super.loadAdditional(tag, lookup);
        owner = tag.hasUUID("owner") ? tag.getUUID("owner") : null;
    }
}
