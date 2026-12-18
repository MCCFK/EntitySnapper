package mccfk.entitysnapper.java.capture;

import mccfk.entitysnapper.java.config.LaunchMode;

public final class AccelerateLaunch implements LaunchProfile {

    @Override
    public LaunchMode mode() {
        return LaunchMode.ACCELERATE;
    }

    @Override
    public double initialSpeed(CapturedEntity.CaptureSettings settings) {
        return Math.min(settings.startSpeed(), settings.maxSpeed());
    }

    @Override
    public LaunchStep compute(LaunchTrack track) {
        double elapsedTicks = track.elapsedTicks() + 1.0;
        double speed = Math.min(
                track.startSpeed() + track.acceleration() * elapsedTicks / TICKS_PER_SECOND,
                track.maxSpeed());
        double perTick = speed / TICKS_PER_SECOND;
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
        return LaunchStep.of(vx, vy, vz, vx, vy, vz, elapsedTicks);
    }
}