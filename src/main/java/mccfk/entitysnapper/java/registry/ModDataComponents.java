package mccfk.entitysnapper.java.registry;

import com.mojang.serialization.Codec;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import mccfk.entitysnapper.java.EntitySnapper;
import mccfk.entitysnapper.java.capture.CapturedEntity;
import mccfk.entitysnapper.java.capture.SnapperRodConfig;

public final class ModDataComponents {

    public static final DeferredRegister.DataComponents DATA_COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, EntitySnapper.MODID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<CapturedEntity>> CAPTURED_ENTITY =
            DATA_COMPONENTS.registerComponentType("captured_entity", builder -> builder
                    .persistent(CapturedEntity.CODEC)
                    .networkSynchronized(CapturedEntity.STREAM_CODEC));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<SnapperRodConfig>> SNAPPER_ROD_CONFIG =
            DATA_COMPONENTS.registerComponentType("snapper_rod_config", builder -> builder
                    .persistent(SnapperRodConfig.CODEC)
                    .networkSynchronized(SnapperRodConfig.STREAM_CODEC));

    private ModDataComponents() {
    }

    public static void register(IEventBus modBus) {
        DATA_COMPONENTS.register(modBus);
    }
}