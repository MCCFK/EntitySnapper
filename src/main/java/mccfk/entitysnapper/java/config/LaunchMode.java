package mccfk.entitysnapper.java.config;

import com.mojang.serialization.Codec;

public enum LaunchMode {

    INSTANT(0),
    ACCELERATE(1),
    FIXED(2);

    public static final Codec<LaunchMode> CODEC = Codec.INT.xmap(LaunchMode::byOrdinal, LaunchMode::ordinal);

    private final int id;

    LaunchMode(int id) {
        this.id = id;
    }

    public int id() {
        return id;
    }

    public static LaunchMode byOrdinal(int value) {
        LaunchMode[] values = values();
        return value >= 0 && value < values.length ? values[value] : INSTANT;
    }
}