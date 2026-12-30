package mccfk.entitysnapper.java.item;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import mccfk.entitysnapper.java.snapper_rod.SnapperRodManager;

public class CreativeSnapperRodItem extends Item {

    public CreativeSnapperRodItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return SnapperRodManager.use(level, player, hand);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        return SnapperRodManager.useOn(context);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        tooltip.add(Component.translatable("item.entitysnapper.creative_rod.tip").withStyle(ChatFormatting.GRAY));
    }
}
