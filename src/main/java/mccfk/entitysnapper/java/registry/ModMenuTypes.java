package mccfk.entitysnapper.java.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import mccfk.entitysnapper.java.EntitySnapper;
import mccfk.entitysnapper.java.menu.DisplayStandMenu;

public final class ModMenuTypes {

    public static final DeferredRegister<MenuType<?>> MENU_TYPES =
            DeferredRegister.create(Registries.MENU, EntitySnapper.MODID);

    public static final DeferredHolder<MenuType<?>, MenuType<DisplayStandMenu>> DISPLAY_STAND =
            MENU_TYPES.register("physical_display_stand", () ->
                    IMenuTypeExtension.create((containerId, inventory, buf) ->
                            new DisplayStandMenu(containerId, inventory, buf.readBlockPos())));

    private ModMenuTypes() {
    }

    public static void register(IEventBus modBus) {
        MENU_TYPES.register(modBus);
    }
}
