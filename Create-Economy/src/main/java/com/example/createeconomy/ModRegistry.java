package com.example.createeconomy;

import java.util.function.Supplier;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModRegistry {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(CreateEconomy.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(CreateEconomy.MODID);
    public static final DeferredRegister<BlockEntityType<?>> BES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, CreateEconomy.MODID);
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, CreateEconomy.MODID);

    private static BlockBehaviour.Properties props() {
        return BlockBehaviour.Properties.of().strength(3f).sound(SoundType.METAL).requiresCorrectToolForDrops();
    }

    public static final DeferredBlock<SalesChestBlock> SALES_CHEST =
            BLOCKS.registerBlock("sales_chest", SalesChestBlock::new, props());
    public static final DeferredBlock<FluidSellerBlock> FLUID_SELLER =
            BLOCKS.registerBlock("fluid_seller", FluidSellerBlock::new, props());
    public static final DeferredBlock<AtmBlock> ATM =
            BLOCKS.registerBlock("atm", AtmBlock::new, props());
    public static final DeferredBlock<StorageLinkBlock> STORAGE_LINK =
            BLOCKS.registerBlock("storage_link", StorageLinkBlock::new, props());

    public static final DeferredItem<BlockItem> SALES_CHEST_ITEM = ITEMS.registerSimpleBlockItem(SALES_CHEST);
    public static final DeferredItem<BlockItem> FLUID_SELLER_ITEM = ITEMS.registerSimpleBlockItem(FLUID_SELLER);
    public static final DeferredItem<BlockItem> STORAGE_LINK_ITEM = ITEMS.registerSimpleBlockItem(STORAGE_LINK);
    public static final DeferredItem<BlockItem> ATM_ITEM = ITEMS.registerSimpleBlockItem(ATM);
    public static final DeferredItem<CurrencyItem> COIN =
            ITEMS.registerItem("coin", p -> new CurrencyItem(p, 1L), new Item.Properties());
    public static final DeferredItem<CurrencyItem> NOTE =
            ITEMS.registerItem("banknote", p -> new CurrencyItem(p, 100L), new Item.Properties());
    public static final DeferredItem<CurrencyItem> BAR =
            ITEMS.registerItem("money_bar", p -> new CurrencyItem(p, 10_000L), new Item.Properties());
    public static final DeferredItem<TabletItem> TABLET =
            ITEMS.registerItem("tablet", TabletItem::new, new Item.Properties().stacksTo(1));

    public static final Supplier<BlockEntityType<SalesChestBlockEntity>> SALES_CHEST_BE = BES.register("sales_chest",
            () -> BlockEntityType.Builder.of(SalesChestBlockEntity::new, SALES_CHEST.get()).build(null));
    public static final Supplier<BlockEntityType<FluidSellerBlockEntity>> FLUID_SELLER_BE = BES.register("fluid_seller",
            () -> BlockEntityType.Builder.of(FluidSellerBlockEntity::new, FLUID_SELLER.get()).build(null));
    public static final Supplier<BlockEntityType<StorageLinkBlockEntity>> STORAGE_LINK_BE = BES.register("storage_link",
            () -> BlockEntityType.Builder.of(StorageLinkBlockEntity::new, STORAGE_LINK.get()).build(null));

    public static final Supplier<MenuType<SalesChestMenu>> SALES_MENU = MENUS.register("sales_chest",
            () -> IMenuTypeExtension.create(SalesChestMenu::new));

    public static Item currency(int i) {
        return switch (i) {
            case 0 -> COIN.get();
            case 1 -> NOTE.get();
            default -> BAR.get();
        };
    }

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        BES.register(bus);
        MENUS.register(bus);
        bus.addListener(ModRegistry::caps);
        bus.addListener(ModRegistry::tab);
    }

    private static void caps(RegisterCapabilitiesEvent e) {
        e.registerBlockEntity(Capabilities.ItemHandler.BLOCK, SALES_CHEST_BE.get(), (be, side) -> be.automation);
        e.registerBlockEntity(Capabilities.FluidHandler.BLOCK, FLUID_SELLER_BE.get(), (be, side) -> be.fluids);
    }

    private static void tab(BuildCreativeModeTabContentsEvent e) {
        if (e.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            e.accept(SALES_CHEST_ITEM.get());
            e.accept(FLUID_SELLER_ITEM.get());
            e.accept(STORAGE_LINK_ITEM.get());
            e.accept(ATM_ITEM.get());
            e.accept(TABLET.get());
            e.accept(COIN.get());
            e.accept(NOTE.get());
            e.accept(BAR.get());
        }
    }
}
