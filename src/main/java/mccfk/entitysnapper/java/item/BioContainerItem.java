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
import mccfk.entitysnapper.java.bio_container.BioContainerManager;
import mccfk.entitysnapper.java.bio_container.BioContainerStorage;
import mccfk.entitysnapper.java.capture.CapturedEntity;

public class BioContainerItem extends Item {

    public BioContainerItem(Properties properties) {
        super(properties);
        BioContainerManager.registerBehavior(this);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return BioContainerManager.use(level, player, hand);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        CapturedEntity captured = BioContainerStorage.get(stack);
        EntityType<?> type = captured == null ? null : captured.resolveType();
        Component name = type == null
                ? Component.translatable("item.entitysnapper.unknown")
                : type.getDescription();
        tooltip.add(Component.translatable("item.entitysnapper.contains", name).withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("item.entitysnapper.bio_container.static").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.entitysnapper.bio_container.launch").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.entitysnapper.bio_container.config_hint").withStyle(ChatFormatting.DARK_GRAY));
    }
}
