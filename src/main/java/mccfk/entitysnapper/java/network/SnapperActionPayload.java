package mccfk.entitysnapper.java.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import mccfk.entitysnapper.java.EntitySnapper;

public record SnapperActionPayload(Action action, int entityId) implements CustomPacketPayload {

    public enum Action {
        CAPTURE(0),
        RELEASE(1);

        private final int id;

        Action(int id) {
            this.id = id;
        }

        public int id() {
            return id;
        }

        public static Action byId(int id) {
            return id == RELEASE.id ? RELEASE : CAPTURE;
        }
    }

    public static final Type<SnapperActionPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(EntitySnapper.MODID, "action"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SnapperActionPayload> STREAM_CODEC =
            StreamCodec.of(
                    (buf, payload) -> {
                        buf.writeVarInt(payload.action().id());
                        buf.writeVarInt(payload.entityId());
                    },
                    buf -> new SnapperActionPayload(Action.byId(buf.readVarInt()), buf.readVarInt()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}