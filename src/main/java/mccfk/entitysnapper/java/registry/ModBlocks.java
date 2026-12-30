package mccfk.entitysnapper.java.registry;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import mccfk.entitysnapper.java.EntitySnapper;
import mccfk.entitysnapper.java.block.PhysicalDisplayStandBlock;

public final class ModBlocks {

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(EntitySnapper.MODID);
    public static final DeferredRegister.Items BLOCK_ITEMS = DeferredRegister.createItems(EntitySnapper.MODID);

    public static final DeferredBlock<PhysicalDisplayStandBlock> PHYSICAL_DISPLAY_STAND =
            BLOCKS.registerBlock("physical_display_stand", PhysicalDisplayStandBlock::new,
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.COLOR_GRAY)
                            .strength(1.5F)
                            .noOcclusion());

    public static final DeferredItem<BlockItem> PHYSICAL_DISPLAY_STAND_ITEM =
            BLOCK_ITEMS.registerItem("physical_display_stand",
                    properties -> new BlockItem(PHYSICAL_DISPLAY_STAND.get(), properties));

    private ModBlocks() {
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        BLOCK_ITEMS.register(modBus);
        modBus.addListener(ModBlocks::addToCreativeTabs);
    }

    private static void addToCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(PHYSICAL_DISPLAY_STAND_ITEM.get());
        }
    }
}
