package mccfk.entitysnapper.java.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import mccfk.entitysnapper.java.EntitySnapper;
import mccfk.entitysnapper.java.blockentity.PhysicalDisplayStandBlockEntity;

public final class ModBlockEntities {

    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, EntitySnapper.MODID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PhysicalDisplayStandBlockEntity>>
            PHYSICAL_DISPLAY_STAND = BLOCK_ENTITIES.register("physical_display_stand", () ->
                    BlockEntityType.Builder.of(PhysicalDisplayStandBlockEntity::new, ModBlocks.PHYSICAL_DISPLAY_STAND.get())
                            .build(null));

    private ModBlockEntities() {
    }

    public static void register(IEventBus modBus) {
        BLOCK_ENTITIES.register(modBus);
    }
}
