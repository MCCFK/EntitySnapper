package mccfk.entitysnapper.java.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import mccfk.entitysnapper.java.EntitySnapper;
import mccfk.entitysnapper.java.display.DisplayConfig;

public record DisplayStandSettingsPayload(BlockPos pos, DisplayConfig config) implements CustomPacketPayload {

    public static final Type<DisplayStandSettingsPayload> TYPE =
            new Type<>(EntitySnapper.id("display_stand_settings"));

    public static final StreamCodec<RegistryFriendlyByteBuf, DisplayStandSettingsPayload> STREAM_CODEC =
            StreamCodec.of(
                    (buf, payload) -> {
                        buf.writeBlockPos(payload.pos());
                        DisplayConfig.STREAM_CODEC.encode(buf, payload.config());
                    },
                    buf -> new DisplayStandSettingsPayload(buf.readBlockPos(), DisplayConfig.STREAM_CODEC.decode(buf)));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
