package mccfk.entitysnapper.java.capture;

public final class LaunchStep {

    private final double vx;
    private final double vy;
    private final double vz;
    private final double nextVx;
    private final double nextVy;
    private final double nextVz;
    private final double elapsedTicks;

    private LaunchStep(double vx, double vy, double vz, double nextVx, double nextVy, double nextVz,
            double elapsedTicks) {
        this.vx = vx;
        this.vy = vy;
        this.vz = vz;
        this.nextVx = nextVx;
        this.nextVy = nextVy;
        this.nextVz = nextVz;
        this.elapsedTicks = elapsedTicks;
    }

    static LaunchStep of(double vx, double vy, double vz, double nextVx, double nextVy, double nextVz,
            double elapsedTicks) {
        return new LaunchStep(vx, vy, vz, nextVx, nextVy, nextVz, elapsedTicks);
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

    public double nextVx() {
        return nextVx;
    }

    public double nextVy() {
        return nextVy;
    }

    public double nextVz() {
        return nextVz;
    }

    public double elapsedTicks() {
        return elapsedTicks;
    }
}