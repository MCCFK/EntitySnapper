package mccfk.entitysnapper.java.registry;

import java.util.function.Supplier;

import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import mccfk.entitysnapper.java.EntitySnapper;
import mccfk.entitysnapper.java.item.BioContainerItem;
import mccfk.entitysnapper.java.item.CreativeEntitySnapperItem;
import mccfk.entitysnapper.java.item.CreativeSnapperRodItem;
import mccfk.entitysnapper.java.item.EntitySnapperItem;

public final class ModItems {

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EntitySnapper.MODID);

    public static final DeferredItem<EntitySnapperItem> ENTITY_SNAPPER =
            ITEMS.register("entity_snapper", () -> new EntitySnapperItem(new Item.Properties()));

    public static final DeferredItem<CreativeEntitySnapperItem> CREATIVE_ENTITY_SNAPPER =
            ITEMS.register("creative_entity_snapper", () -> new CreativeEntitySnapperItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<CreativeSnapperRodItem> CREATIVE_SNAPPER_ROD =
            ITEMS.register("creative_snapper_rod", () -> new CreativeSnapperRodItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<BioContainerItem> BIO_CONTAINER =
            ITEMS.register("bio_container", () -> new BioContainerItem(new Item.Properties().stacksTo(64)));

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
            event.accept(CREATIVE_SNAPPER_ROD.get());
        }
    }

    public static Supplier<Item> get(boolean creative) {
        return () -> creative ? CREATIVE_ENTITY_SNAPPER.get() : ENTITY_SNAPPER.get();
    }
}