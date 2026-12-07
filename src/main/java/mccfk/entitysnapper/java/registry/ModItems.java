package mccfk.entitysnapper.java.registry;

import java.util.function.Supplier;

import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import mccfk.entitysnapper.java.EntitySnapper;
import mccfk.entitysnapper.java.item.EntitySnapperItem;

public final class ModItems {

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EntitySnapper.MODID);

    public static final DeferredItem<EntitySnapperItem> ENTITY_SNAPPER =
            ITEMS.register("entity_snapper", () -> new EntitySnapperItem(new Item.Properties(), false));

    public static final DeferredItem<EntitySnapperItem> CREATIVE_ENTITY_SNAPPER =
            ITEMS.register("creative_entity_snapper", () -> new EntitySnapperItem(new Item.Properties().stacksTo(1), true));

    private ModItems() {
    }

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
        modBus.addListener(ModItems::addToCreativeTabs);
    }

    private static void addToCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(ENTITY_SNAPPER.get());
            event.accept(CREATIVE_ENTITY_SNAPPER.get());
        }
    }

    public static Supplier<EntitySnapperItem> get(boolean creative) {
        return creative ? CREATIVE_ENTITY_SNAPPER : ENTITY_SNAPPER;
    }
}