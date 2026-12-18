package mccfk.entitysnapper.java.capture;

import mccfk.entitysnapper.java.config.LaunchMode;
import net.minecraft.world.phys.Vec3;

public interface LaunchProfile {

    int TICKS_PER_SECOND = 20;

    double MAX_AXIS_STEP = 3.0;

    LaunchMode mode();

    double initialSpeed(CapturedEntity.CaptureSettings settings);

    LaunchStep compute(LaunchTrack track);

    static boolean collided(LaunchStep step, Vec3 moved) {
        return blocked(step.vx(), moved.x) || blocked(step.vy(), moved.y) || blocked(step.vz(), moved.z);
    }

    static boolean blocked(double intended, double actual) {
        double want = Math.abs(intended);
        if (want < 1.0e-6) {
            return false;
        }
        return Math.abs(actual) < want * 0.999;
    }

    static LaunchProfile of(LaunchMode mode) {
        return switch (mode) {
            case INSTANT -> new InstantLaunch();
            case ACCELERATE -> new AccelerateLaunch();
            case FIXED -> new FixedLaunch();
        };
    }
}