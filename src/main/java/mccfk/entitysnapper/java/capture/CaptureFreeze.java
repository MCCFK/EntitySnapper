package mccfk.entitysnapper.java.capture;

public final class CaptureFreeze {

    private static CapturedEntity.CaptureSettings pending;

    private CaptureFreeze() {
    }

    public static void freeze(CapturedEntity.CaptureSettings settings) {
        pending = settings;
    }

    public static CapturedEntity.CaptureSettings peek() {
        return pending;
    }

    public static CapturedEntity.CaptureSettings take() {
        CapturedEntity.CaptureSettings result = pending;
        pending = null;
        return result;
    }

    public static void clear() {
        pending = null;
    }
}