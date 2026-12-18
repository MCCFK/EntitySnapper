package mccfk.entitysnapper.java.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import mccfk.entitysnapper.java.EntitySnapper;
import mccfk.entitysnapper.java.capture.SnapperRodConfig;

public record SnapperRodConfigPayload(InteractionHand hand, int action, SnapperRodConfig config)
        implements CustomPacketPayload {

    public static final int ACTION_SAVE = 0;
    public static final int ACTION_GRANT_SINGLE_BOXES = 1;
    public static final int ACTION_GRANT_NESTED_BOX = 2;

    public static final Type<SnapperRodConfigPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(EntitySnapper.MODID, "snapper_rod_config"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SnapperRodConfigPayload> STREAM_CODEC =
            StreamCodec.of(
                    (buf, payload) -> {
                        buf.writeVarInt(payload.hand().ordinal());
                        buf.writeVarInt(payload.action());
                        buf.writeBoolean(payload.config().grantSupportingEntities());
                        SnapperRodConfig.STREAM_CODEC.encode(buf, payload.config());
                    },
                    buf -> {
                        InteractionHand hand = buf.readVarInt() == InteractionHand.OFF_HAND.ordinal()
                                ? InteractionHand.OFF_HAND
                                : InteractionHand.MAIN_HAND;
                        int action = buf.readVarInt();
                        boolean grant = buf.readBoolean();
                        return new SnapperRodConfigPayload(hand, action,
                                SnapperRodConfig.STREAM_CODEC.decode(buf).withGrantSupportingEntities(grant));
                    });

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}