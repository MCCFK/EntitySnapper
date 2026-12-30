package mccfk.entitysnapper.java.bio_container;

import net.minecraft.core.Direction;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import mccfk.entitysnapper.java.capture.CaptureService;
import mccfk.entitysnapper.java.capture.CapturedEntity;
import mccfk.entitysnapper.java.capture.PlacementHelper;

public final class BioContainerRelease {

    private BioContainerRelease() {
    }

    public static Entity spawnByPlayer(ServerLevel level, CapturedEntity captured, Player player, boolean launched) {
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

    public static ItemStack releaseFromDispenser(BlockSource source, ItemStack stack) {
        CapturedEntity captured = BioContainerStorage.get(stack);
        if (captured == null) {
            return stack;
        }
        ServerLevel level = source.level();
        Direction dir = source.state().getValue(net.minecraft.world.level.block.DispenserBlock.FACING);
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

    private static float rotationX(Direction dir) {
        return switch (dir) {
            case UP -> -90.0F;
            case DOWN -> 90.0F;
            default -> 0.0F;
        };
    }
}
