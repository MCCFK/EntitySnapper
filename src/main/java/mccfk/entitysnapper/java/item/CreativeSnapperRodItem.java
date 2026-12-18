package mccfk.entitysnapper.java.item;

import java.util.List;
import java.util.Optional;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import mccfk.entitysnapper.java.capture.CaptureEvents;

public class CreativeSnapperRodItem extends Item {

    private static final double RANGE = 512.0;
    private static final double RAY_PADDING = 1.0;

    public CreativeSnapperRodItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide) {
            return InteractionResultHolder.success(player.getItemInHand(hand));
        }
        Entity target = findTarget(player);
        if (target == null) {
            return InteractionResultHolder.pass(player.getItemInHand(hand));
        }
        if (!CaptureEvents.tryCaptureWithRod(player, hand, player.getItemInHand(hand), target)) {
            return InteractionResultHolder.fail(player.getItemInHand(hand));
        }
        player.swing(hand, true);
        return InteractionResultHolder.success(player.getItemInHand(hand));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || context.getLevel().isClientSide) {
            return InteractionResult.PASS;
        }
        Entity target = findTarget(player);
        if (target != null && CaptureEvents.tryCaptureWithRod(player, context.getHand(), player.getItemInHand(context.getHand()), target)) {
            player.swing(context.getHand(), true);
        }
        return InteractionResult.SUCCESS;
    }

    private static Entity findTarget(Player player) {
        Vec3 eye = player.getEyePosition();
        Vec3 far = eye.add(player.getLookAngle().scale(RANGE));
        AABB area = new AABB(eye, far).inflate(RAY_PADDING);
        Entity closest = null;
        double closestDist = RANGE * RANGE;
        for (Entity candidate : player.level().getEntities(player, area, e -> e != player && !e.isRemoved())) {
            AABB box = candidate.getBoundingBox().inflate(Math.max(candidate.getPickRadius(), 0.5));
            Optional<Vec3> clip = box.clip(eye, far);
            if (clip.isEmpty()) {
                continue;
            }
            double dist = eye.distanceToSqr(clip.get());
            if (dist < closestDist) {
                closestDist = dist;
                closest = candidate;
            }
        }
        return closest;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        tooltip.add(Component.translatable("item.entitysnapper.creative_rod.tip").withStyle(ChatFormatting.GRAY));
    }
}