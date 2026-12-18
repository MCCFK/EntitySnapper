package mccfk.entitysnapper.java.capture;

import mccfk.entitysnapper.java.config.LaunchMode;

public final class InstantLaunch implements LaunchProfile {

    private static final double DRAG = 0.99;

    private static final double GRAVITY_PER_TICK = 0.05;

    @Override
    public LaunchMode mode() {
        return LaunchMode.INSTANT;
    }

    @Override
    public double initialSpeed(CapturedEntity.CaptureSettings settings) {
        return Math.min(settings.fixedSpeed(), settings.maxSpeed());
    }

    @Override
    public LaunchStep compute(LaunchTrack track) {
        double vx = track.vx();
        double vy = track.vy();
        double vz = track.vz();
        double perTickMax = track.maxSpeed() / TICKS_PER_SECOND;
        double speed = Math.sqrt(vx * vx + vy * vy + vz * vz);
        if (speed > perTickMax && speed > 1.0e-6) {
            double scale = perTickMax / speed;
            vx *= scale;
            vy *= scale;
            vz *= scale;
        }
        double axis = Math.max(Math.abs(vx), Math.max(Math.abs(vy), Math.abs(vz)));
        if (axis > MAX_AXIS_STEP && axis > 1.0e-6) {
            double scale = MAX_AXIS_STEP / axis;
            vx *= scale;
            vy *= scale;
            vz *= scale;
        }
        double nextVx = vx * DRAG;
        double nextVy = (vy - GRAVITY_PER_TICK) * DRAG;
        double nextVz = vz * DRAG;
        return LaunchStep.of(vx, vy, vz, nextVx, nextVy, nextVz, track.elapsedTicks());
    }
}