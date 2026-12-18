package mccfk.entitysnapper.java.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import mccfk.entitysnapper.java.EntitySnapper;
import mccfk.entitysnapper.java.capture.CapturedEntity;

public record BioContainerSettingsSyncPayload(InteractionHand hand,
        CapturedEntity.CaptureSettings settings) implements CustomPacketPayload {

    public static final Type<BioContainerSettingsSyncPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(EntitySnapper.MODID, "bio_container_settings_sync"));

    public static final StreamCodec<RegistryFriendlyByteBuf, BioContainerSettingsSyncPayload> STREAM_CODEC =
            StreamCodec.of(
                    (buf, payload) -> {
                        buf.writeVarInt(payload.hand().ordinal());
                        CapturedEntity.CaptureSettings.STREAM_CODEC.encode(buf, payload.settings());
                    },
                    buf -> new BioContainerSettingsSyncPayload(
                            buf.readVarInt() == InteractionHand.OFF_HAND.ordinal()
                                    ? InteractionHand.OFF_HAND
                                    : InteractionHand.MAIN_HAND,
                            CapturedEntity.CaptureSettings.STREAM_CODEC.decode(buf)));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}