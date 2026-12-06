package com.example.createeconomy;

import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/** Nimmt Fluessigkeit aus Rohren an und verkauft sie (Preis pro Eimer, nur bis zum Marktpreis). */
public class FluidSellerBlockEntity extends BlockEntity {
    private UUID owner;
    private long fluidAcc; // Rest in (mB * Preis), 1000 = 1 Geld

    public FluidSellerBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistry.FLUID_SELLER_BE.get(), pos, state);
    }

    public void setOwner(UUID id) { owner = id; setChanged(); }

    private ServerPlayer owner() {
        if (owner == null || level == null || level.getServer() == null) return null;
        return level.getServer().getPlayerList().getPlayer(owner);
    }

    public final IFluidHandler fluids = new IFluidHandler() {
        @Override public int getTanks() { return 1; }
        @Override public FluidStack getFluidInTank(int tank) { return FluidStack.EMPTY; }
        @Override public int getTankCapacity(int tank) { return 4000; }
        @Override public FluidStack drain(FluidStack r, FluidAction a) { return FluidStack.EMPTY; }
        @Override public FluidStack drain(int max, FluidAction a) { return FluidStack.EMPTY; }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            ServerPlayer o = owner();
            if (o == null || stack.isEmpty() || !Unlocks.has(o, "fluid_seller")) return false;
            ResourceLocation id = BuiltInRegistries.FLUID.getKey(stack.getFluid());
            long price = PriceData.get(o.getServer()).fluid(id);
            return price > 0 && price <= Market.willing(o.getServer(), true, id);
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            if (resource.isEmpty() || !isFluidValid(0, resource)) return 0;
            if (action.execute()) {
                ServerPlayer o = owner();
                if (o == null) return 0;
                ResourceLocation id = BuiltInRegistries.FLUID.getKey(resource.getFluid());
                long price = PriceData.get(o.getServer()).fluid(id);
                fluidAcc += Math.round((double) resource.getAmount() * price * (10 + Unlocks.boost(o)) / 10.0);
                long pay = fluidAcc / 1000;
                fluidAcc %= 1000;
                Economy.add(o, pay);
                Market.sold(o.getServer(), true, id, resource.getAmount() / 1000.0);
                setChanged();
            }
            return resource.getAmount();
        }
    };

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
        super.saveAdditional(tag, lookup);
        if (owner != null) tag.putUUID("owner", owner);
        tag.putLong("acc", fluidAcc);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
        super.loadAdditional(tag, lookup);
        owner = tag.hasUUID("owner") ? tag.getUUID("owner") : null;
        fluidAcc = tag.getLong("acc");
    }
}
