package mccfk.entitysnapper.java.item;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseItemBehavior;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.phys.Vec3;
import mccfk.entitysnapper.java.capture.CaptureService;
import mccfk.entitysnapper.java.capture.CapturedEntity;
import mccfk.entitysnapper.java.capture.PlacementHelper;
import mccfk.entitysnapper.java.registry.ModDataComponents;
import mccfk.entitysnapper.java.registry.ModItems;

public class BioContainerItem extends Item {

    public BioContainerItem(Properties properties) {
        super(properties);
        DispenserBlock.registerBehavior(this, new BioContainerDispenseBehavior());
    }

    public static CapturedEntity getEntity(ItemStack stack) {
        return stack.get(ModDataComponents.CAPTURED_ENTITY.get());
    }

    public static ItemStack of(CapturedEntity captured) {
        ItemStack stack = new ItemStack(ModItems.BIO_CONTAINER.get());
        stack.set(ModDataComponents.CAPTURED_ENTITY.get(), captured);
        return stack;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        CapturedEntity captured = getEntity(stack);
        if (captured == null) {
            return InteractionResultHolder.pass(stack);
        }
        if (level.isClientSide) {
            return InteractionResultHolder.success(stack);
        }
        Entity entity = spawnByPlayer((ServerLevel) level, captured, player, player.isShiftKeyDown());
        if (entity == null) {
            player.displayClientMessage(Component.translatable("item.entitysnapper.release_failed")
                    .withStyle(ChatFormatting.RED), true);
            return InteractionResultHolder.fail(stack);
        }
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        return InteractionResultHolder.success(player.getItemInHand(hand));
    }

    private static Entity spawnByPlayer(ServerLevel level, CapturedEntity captured, Player player, boolean launched) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        if (!launched) {
            Vec3 pos = PlacementHelper.computePlacement(level, player, eye, look, captured.resolveType());
            return CaptureService.release(level, captured, pos, player.getYRot(), player.getXRot());
        }
        Vec3 pos = eye.add(look.scale(0.8));
        Vec3 initial = initialVelocity(captured, look);
        Entity entity = CaptureService.release(level, captured, pos, player.getYRot(), player.getXRot(), look, initial);
        if (entity == null) {
            return null;
        }
        entity.setYRot((float) (Math.atan2(look.x, look.z) * 180.0 / Math.PI) - 180.0F);
        entity.setXRot((float) (-Math.atan2(look.y, look.horizontalDistance()) * 180.0 / Math.PI));
        return entity;
    }

    private static Vec3 initialVelocity(CapturedEntity captured, Vec3 direction) {
        CapturedEntity.CaptureSettings settings = captured.settings();
        double speed = switch (settings.launchMode()) {
            case INSTANT -> settings.fixedSpeed();
            case ACCELERATE -> settings.startSpeed();
            case FIXED -> settings.fixedSpeed();
        };
        double length = direction.length();
        if (length < 1.0e-6) {
            return new Vec3(0.0, 0.0, speed);
        }
        return direction.scale(speed / length);
    }

    private static ItemStack releaseFromDispenser(BlockSource source, ItemStack stack) {
        CapturedEntity captured = getEntity(stack);
        if (captured == null) {
            return stack;
        }
        ServerLevel level = source.level();
        Direction dir = source.state().getValue(DispenserBlock.FACING);
        Vec3 direction = Vec3.atLowerCornerOf(dir.getNormal());
        Vec3 pos = Vec3.atCenterOf(source.pos()).add(direction.scale(0.7));
        Vec3 initial = initialVelocity(captured, direction);
        Entity entity = CaptureService.release(level, captured, pos, dir.toYRot(), rotationX(dir), direction, initial);
        if (entity == null) {
            return stack;
        }
        entity.setYRot(dir.toYRot());
        stack.shrink(1);
        return stack;
    }

    private static float rotationX(Direction dir) {
        return switch (dir) {
            case UP -> -90.0F;
            case DOWN -> 90.0F;
            default -> 0.0F;
        };
    }

    private static final class BioContainerDispenseBehavior implements DispenseItemBehavior {
        @Override
        public ItemStack dispense(BlockSource source, ItemStack stack) {
            return releaseFromDispenser(source, stack);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        CapturedEntity captured = getEntity(stack);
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