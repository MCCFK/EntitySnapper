package mccfk.entitysnapper.java.item;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import mccfk.entitysnapper.java.capture.CapturedEntity;
import mccfk.entitysnapper.java.snapper.SnapperManager;
import mccfk.entitysnapper.java.snapper.SnapperStorage;

public class EntitySnapperItem extends Item {

    public EntitySnapperItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return SnapperManager.use(level, player, hand);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return SnapperStorage.get(stack) != null || super.isFoil(stack);
    }

    @Override
    public int getMaxStackSize(ItemStack stack) {
        return SnapperStorage.get(stack) == null ? 64 : 1;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        CapturedEntity captured = SnapperStorage.get(stack);
        if (captured != null) {
            EntityType<?> type = captured.resolveType();
            Component name = type == null
                    ? Component.translatable("item.entitysnapper.unknown")
                    : type.getDescription();
            tooltip.add(Component.translatable("item.entitysnapper.contains", name).withStyle(ChatFormatting.GOLD));
        } else {
            tooltip.add(Component.translatable("item.entitysnapper.empty").withStyle(ChatFormatting.GRAY));
        }
    }
}
