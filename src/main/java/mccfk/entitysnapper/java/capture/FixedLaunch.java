package mccfk.entitysnapper.java.capture;

import mccfk.entitysnapper.java.config.LaunchMode;

public final class FixedLaunch implements LaunchProfile {

    @Override
    public LaunchMode mode() {
        return LaunchMode.FIXED;
    }

    @Override
    public double initialSpeed(CapturedEntity.CaptureSettings settings) {
        return Math.min(settings.fixedSpeed(), settings.maxSpeed());
    }

    @Override
    public LaunchStep compute(LaunchTrack track) {
        double perTick = track.fixedSpeed() / TICKS_PER_SECOND;
        double vx = track.directionX() * perTick;
        double vy = track.directionY() * perTick;
        double vz = track.directionZ() * perTick;
        double axis = Math.max(Math.abs(vx), Math.max(Math.abs(vy), Math.abs(vz)));
        if (axis > MAX_AXIS_STEP && axis > 1.0e-6) {
            double scale = MAX_AXIS_STEP / axis;
            vx *= scale;
            vy *= scale;
            vz *= scale;
        }
        return LaunchStep.of(vx, vy, vz, vx, vy, vz, track.elapsedTicks());
    }
}