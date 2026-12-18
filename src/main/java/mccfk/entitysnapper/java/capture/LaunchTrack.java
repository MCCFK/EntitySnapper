package mccfk.entitysnapper.java.capture;

public final class LaunchTrack {

    private final double directionX;
    private final double directionY;
    private final double directionZ;
    private final double startSpeed;
    private final double acceleration;
    private final double fixedSpeed;
    private final double maxSpeed;
    private final double elapsedTicks;
    private final double vx;
    private final double vy;
    private final double vz;

    LaunchTrack(double directionX, double directionY, double directionZ, double startSpeed, double acceleration,
            double fixedSpeed, double maxSpeed, double elapsedTicks, double vx, double vy, double vz) {
        this.directionX = directionX;
        this.directionY = directionY;
        this.directionZ = directionZ;
        this.startSpeed = startSpeed;
        this.acceleration = acceleration;
        this.fixedSpeed = fixedSpeed;
        this.maxSpeed = maxSpeed;
        this.elapsedTicks = elapsedTicks;
        this.vx = vx;
        this.vy = vy;
        this.vz = vz;
    }

    public double directionX() {
        return directionX;
    }

    public double directionY() {
        return directionY;
    }

    public double directionZ() {
        return directionZ;
    }

    public double startSpeed() {
        return startSpeed;
    }

    public double acceleration() {
        return acceleration;
    }

    public double fixedSpeed() {
        return fixedSpeed;
    }

    public double maxSpeed() {
        return maxSpeed;
    }

    public double elapsedTicks() {
        return elapsedTicks;
    }

    public double vx() {
        return vx;
    }

    public double vy() {
        return vy;
    }

    public double vz() {
        return vz;
    }
}