package mccfk.entitysnapper.java.display;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

public record DisplayConfig(
        double offsetX, double offsetY, double offsetZ,
        double scaleX, double scaleY, double scaleZ,
        double rotX, double rotY, double rotZ,
        int lightLevel) {

    public static final DisplayConfig DEFAULT = new DisplayConfig(
            0.0, 0.0, 0.0,
            1.0, 1.0, 1.0,
            0.0, 0.0, 0.0,
            15);

    public static final double OFFSET_LIMIT = 512.0;
    public static final double SCALE_MIN = -512.0;
    public static final double SCALE_MAX = 512.0;
    public static final double ROTATION_LIMIT = 360.0;
    public static final int LIGHT_FOLLOW_ENVIRONMENT = -1;
    public static final int LIGHT_MAX = 15;

    public static final Codec<DisplayConfig> CODEC = RecordCodecBuilder.create(inst -> inst.group(
            Codec.DOUBLE.fieldOf("offset_x").forGetter(DisplayConfig::offsetX),
            Codec.DOUBLE.fieldOf("offset_y").forGetter(DisplayConfig::offsetY),
            Codec.DOUBLE.fieldOf("offset_z").forGetter(DisplayConfig::offsetZ),
            Codec.DOUBLE.fieldOf("scale_x").forGetter(DisplayConfig::scaleX),
            Codec.DOUBLE.fieldOf("scale_y").forGetter(DisplayConfig::scaleY),
            Codec.DOUBLE.fieldOf("scale_z").forGetter(DisplayConfig::scaleZ),
            Codec.DOUBLE.fieldOf("rot_x").forGetter(DisplayConfig::rotX),
            Codec.DOUBLE.fieldOf("rot_y").forGetter(DisplayConfig::rotY),
            Codec.DOUBLE.fieldOf("rot_z").forGetter(DisplayConfig::rotZ),
            Codec.INT.fieldOf("light_level").forGetter(DisplayConfig::lightLevel)
    ).apply(inst, DisplayConfig::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, DisplayConfig> STREAM_CODEC = StreamCodec.of(
            (buf, config) -> {
                buf.writeDouble(config.offsetX());
                buf.writeDouble(config.offsetY());
                buf.writeDouble(config.offsetZ());
                buf.writeDouble(config.scaleX());
                buf.writeDouble(config.scaleY());
                buf.writeDouble(config.scaleZ());
                buf.writeDouble(config.rotX());
                buf.writeDouble(config.rotY());
                buf.writeDouble(config.rotZ());
                buf.writeVarInt(config.lightLevel());
            },
            buf -> new DisplayConfig(
                    buf.readDouble(),
                    buf.readDouble(),
                    buf.readDouble(),
                    buf.readDouble(),
                    buf.readDouble(),
                    buf.readDouble(),
                    buf.readDouble(),
                    buf.readDouble(),
                    buf.readDouble(),
                    buf.readVarInt()));

    public DisplayConfig normalized() {
        return new DisplayConfig(
                clamp(offsetX, -OFFSET_LIMIT, OFFSET_LIMIT),
                clamp(offsetY, -OFFSET_LIMIT, OFFSET_LIMIT),
                clamp(offsetZ, -OFFSET_LIMIT, OFFSET_LIMIT),
                clamp(scaleX, SCALE_MIN, SCALE_MAX),
                clamp(scaleY, SCALE_MIN, SCALE_MAX),
                clamp(scaleZ, SCALE_MIN, SCALE_MAX),
                clamp(rotX, -ROTATION_LIMIT, ROTATION_LIMIT),
                clamp(rotY, -ROTATION_LIMIT, ROTATION_LIMIT),
                clamp(rotZ, -ROTATION_LIMIT, ROTATION_LIMIT),
                Math.max(LIGHT_FOLLOW_ENVIRONMENT, Math.min(LIGHT_MAX, lightLevel)));
    }

    private static double clamp(double value, double min, double max) {
        if (Double.isNaN(value) || Double.isInfinite(value)) {
            return min;
        }
        return Math.max(min, Math.min(max, value));
    }
}
