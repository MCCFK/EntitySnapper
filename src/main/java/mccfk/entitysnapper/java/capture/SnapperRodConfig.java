package mccfk.entitysnapper.java.capture;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import mccfk.entitysnapper.java.capture.CapturedEntity.CaptureSettings;
import mccfk.entitysnapper.java.config.LaunchMode;

public record SnapperRodConfig(CaptureMode captureMode, boolean grantSupportingEntities,
        CaptureSettings containerDefaults) {

    public enum CaptureMode {
        CONTAINER,
        SNAPPER,
        CREATIVE_SNAPPER;

        public static final Codec<CaptureMode> CODEC = Codec.STRING.xmap(
                name -> switch (name) {
                    case "snapper" -> SNAPPER;
                    case "creative_snapper" -> CREATIVE_SNAPPER;
                    default -> CONTAINER;
                },
                mode -> switch (mode) {
                    case CONTAINER -> "container";
                    case SNAPPER -> "snapper";
                    case CREATIVE_SNAPPER -> "creative_snapper";
                });
    }

    public static final CaptureSettings DEFAULT_CONTAINER_SETTINGS = new CaptureSettings(
            true, LaunchMode.INSTANT, 5.0, 5.0, 5.0, CapturedEntity.MAX_LAUNCH_SPEED_LIMIT,
            CapturedEntity.DEFAULT_DESPAWN_SECONDS);

    public static final SnapperRodConfig DEFAULT = new SnapperRodConfig(CaptureMode.CONTAINER, false,
            DEFAULT_CONTAINER_SETTINGS);

    public static final Codec<SnapperRodConfig> CODEC = RecordCodecBuilder.create(inst -> inst.group(
            CaptureMode.CODEC.optionalFieldOf("capture_mode", CaptureMode.CONTAINER)
                    .forGetter(SnapperRodConfig::captureMode),
            Codec.BOOL.optionalFieldOf("grant_supporting_entities", false)
                    .forGetter(SnapperRodConfig::grantSupportingEntities),
            CaptureSettings.CODEC.optionalFieldOf("container_defaults", DEFAULT_CONTAINER_SETTINGS)
                    .forGetter(SnapperRodConfig::containerDefaults)
    ).apply(inst, SnapperRodConfig::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, SnapperRodConfig> STREAM_CODEC = StreamCodec.of(
            (buf, config) -> {
                buf.writeVarInt(config.captureMode().ordinal());
                buf.writeBoolean(config.grantSupportingEntities());
                CaptureSettings.STREAM_CODEC.encode(buf, config.containerDefaults());
            },
            buf -> new SnapperRodConfig(
                    CaptureMode.values()[buf.readVarInt()],
                    buf.readBoolean(),
                    CaptureSettings.STREAM_CODEC.decode(buf)));

    public SnapperRodConfig withMode(CaptureMode mode) {
        return new SnapperRodConfig(mode, grantSupportingEntities, containerDefaults);
    }

    public SnapperRodConfig withGrantSupportingEntities(boolean grant) {
        return new SnapperRodConfig(captureMode, grant, containerDefaults);
    }

    public SnapperRodConfig withContainerDefaults(CaptureSettings settings) {
        return new SnapperRodConfig(captureMode, grantSupportingEntities, settings.normalized());
    }

    public SnapperRodConfig normalized() {
        return new SnapperRodConfig(captureMode, grantSupportingEntities, containerDefaults.normalized());
    }
}