package mccfk.entitysnapper.java.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import org.jetbrains.annotations.Nullable;
import mccfk.entitysnapper.java.EntitySnapper;

public class CustomBakedModelWrapper extends BakedModelWrapper<BakedModel> {

    public CustomBakedModelWrapper(BakedModel originalModel) {
        super(originalModel);
    }

    @Override
    public boolean isCustomRenderer() {
        return true;
    }

    @Override
    public BakedModel applyTransform(ItemDisplayContext cameraTransformType, PoseStack poseStack, boolean applyLeftHandTransform) {
        originalModel.applyTransform(cameraTransformType, poseStack, applyLeftHandTransform);
        return this;
    }

    @Override
    public ItemOverrides getOverrides() {
        return new WrappedItemOverrides(originalModel.getOverrides());
    }

    public BakedModel getWrapped() {
        return originalModel;
    }

    public static BakedModel unwrap(BakedModel model) {
        while (model instanceof CustomBakedModelWrapper cbmw) {
            model = cbmw.getWrapped();
        }
        return model;
    }

    private static class WrappedItemOverrides extends ItemOverrides {
        private final ItemOverrides delegate;

        WrappedItemOverrides(ItemOverrides delegate) {
            super();
            this.delegate = delegate;
        }

        @Nullable
        @Override
        public BakedModel resolve(BakedModel originalModel, ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity entity, int seed) {
            BakedModel result = delegate.resolve(originalModel, stack, level, entity, seed);
            if (result != null && result != originalModel && !(result instanceof CustomBakedModelWrapper)) {
                EntitySnapper.LOGGER.debug("WrappedItemOverrides: wrapping resolved child model {}", result.getClass().getSimpleName());
                return new CustomBakedModelWrapper(result);
            }
            return result;
        }
    }
}