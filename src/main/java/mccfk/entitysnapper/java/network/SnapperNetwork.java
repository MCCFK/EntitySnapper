package mccfk.entitysnapper.java.network;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import mccfk.entitysnapper.java.bio_container.BioContainerSettingsSync;
import mccfk.entitysnapper.java.capture.CapturedEntity;
import mccfk.entitysnapper.java.capture.SnapperRodConfig;
import mccfk.entitysnapper.java.creative_snapper.CreativeSnapperCapture;
import mccfk.entitysnapper.java.creative_snapper.CreativeSnapperManager;
import mccfk.entitysnapper.java.creative_snapper.CreativeSnapperStorage;
import mccfk.entitysnapper.java.display.DisplayConfig;
import mccfk.entitysnapper.java.displaystand.DisplayStandManager;
import mccfk.entitysnapper.java.snapper.SnapperCapture;
import mccfk.entitysnapper.java.snapper.SnapperManager;
import mccfk.entitysnapper.java.snapper.SnapperStorage;
import mccfk.entitysnapper.java.snapper_rod.SnapperRodCapture;
import mccfk.entitysnapper.java.snapper_rod.SnapperRodConfigSync;
import mccfk.entitysnapper.java.snapper_rod.SnapperRodStorage;

public final class SnapperNetwork {

    private static final double DISTANCE_SLACK = 1.0;

    private SnapperNetwork() {
    }

    public static void register(IEventBus modBus) {
        modBus.addListener(SnapperNetwork::onRegisterPayloads);
    }

    private static void onRegisterPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToServer(SnapperActionPayload.TYPE, SnapperActionPayload.STREAM_CODEC,
                SnapperNetwork::handleAction);
        registrar.playToServer(BioContainerSettingsPayload.TYPE, BioContainerSettingsPayload.STREAM_CODEC,
                SnapperNetwork::handleSettings);
        registrar.playToClient(BioContainerSettingsSyncPayload.TYPE, BioContainerSettingsSyncPayload.STREAM_CODEC,
                SnapperNetwork::handleSettingsClient);
        registrar.playToServer(SnapperRodConfigPayload.TYPE, SnapperRodConfigPayload.STREAM_CODEC,
                SnapperNetwork::handleRodConfig);
        registrar.playToServer(DisplayStandSettingsPayload.TYPE, DisplayStandSettingsPayload.STREAM_CODEC,
                SnapperNetwork::handleDisplayStandSettings);
    }

    private static void handleDisplayStandSettings(DisplayStandSettingsPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) {
            return;
        }
        context.enqueueWork(() -> DisplayStandManager.applyConfig(player, payload.pos(), payload.config()));
    }

    private static void handleRodConfig(SnapperRodConfigPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) {
            return;
        }
        context.enqueueWork(() -> SnapperRodConfigSync.apply(player, payload));
    }

    private static void handleSettingsClient(BioContainerSettingsSyncPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof Player player) {
                BioContainerSettingsSync.applyClient(player, payload.hand(), payload.settings());
            }
        });
    }

    private static void handleSettings(BioContainerSettingsPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) {
            return;
        }
        context.enqueueWork(() -> BioContainerSettingsSync.apply(player, payload));
    }

    public static void sendToServer(SnapperActionPayload.Action action, int entityId) {
        PacketDistributor.sendToServer(new SnapperActionPayload(action, entityId));
    }

    public static void sendSettings(InteractionHand hand, CapturedEntity.CaptureSettings settings) {
        PacketDistributor.sendToServer(new BioContainerSettingsPayload(hand, settings));
    }

    public static void sendRodConfig(InteractionHand hand, int action, SnapperRodConfig config) {
        PacketDistributor.sendToServer(new SnapperRodConfigPayload(hand, action, config));
    }

    public static void sendDisplayStandSettings(BlockPos pos, DisplayConfig config) {
        PacketDistributor.sendToServer(new DisplayStandSettingsPayload(pos, config));
    }

    private static void handleAction(SnapperActionPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) {
            return;
        }
        context.enqueueWork(() -> apply(player, payload));
    }

    private static void apply(ServerPlayer player, SnapperActionPayload payload) {
        if (payload.action() == SnapperActionPayload.Action.RELEASE) {
            return;
        }
        Entity target = payload.entityId() >= 0 ? player.level().getEntity(payload.entityId()) : null;
        if (SnapperRodStorage.held(player.getMainHandItem())) {
            captureWithRod(player, InteractionHand.MAIN_HAND, target);
            return;
        }
        if (SnapperRodStorage.held(player.getOffhandItem())) {
            captureWithRod(player, InteractionHand.OFF_HAND, target);
            return;
        }
        if (SnapperManager.held(player.getMainHandItem())) {
            captureWithSnapper(player, InteractionHand.MAIN_HAND, target);
            return;
        }
        if (CreativeSnapperManager.held(player.getMainHandItem())) {
            captureWithCreativeSnapper(player, InteractionHand.MAIN_HAND, target);
            return;
        }
        if (SnapperManager.held(player.getOffhandItem())) {
            captureWithSnapper(player, InteractionHand.OFF_HAND, target);
            return;
        }
        if (CreativeSnapperManager.held(player.getOffhandItem())) {
            captureWithCreativeSnapper(player, InteractionHand.OFF_HAND, target);
        }
    }

    private static void captureWithRod(ServerPlayer player, InteractionHand hand, Entity target) {
        if (target != null) {
            SnapperRodCapture.capture(player, hand, player.getItemInHand(hand), target);
        } else {
            SnapperRodCapture.raycast(player, hand);
        }
    }

    private static void captureWithSnapper(ServerPlayer player, InteractionHand hand, Entity target) {
        ItemStack stack = player.getItemInHand(hand);
        if (SnapperStorage.get(stack) != null) {
            return;
        }
        if (target != null) {
            if (withinRange(player, target) && SnapperCapture.capture(player, hand, stack, target)) {
                player.swing(hand);
            }
        } else {
            SnapperCapture.raycast(player, hand);
        }
    }

    private static void captureWithCreativeSnapper(ServerPlayer player, InteractionHand hand, Entity target) {
        ItemStack stack = player.getItemInHand(hand);
        if (CreativeSnapperStorage.get(stack) != null) {
            return;
        }
        if (target != null) {
            if (CreativeSnapperCapture.capture(player, hand, stack, target)) {
                player.swing(hand);
            }
        } else {
            CreativeSnapperCapture.raycast(player, hand);
        }
    }

    private static boolean withinRange(ServerPlayer player, Entity target) {
        double reach = player.entityInteractionRange() + DISTANCE_SLACK;
        return target.getBoundingBox().distanceToSqr(player.getEyePosition()) < reach * reach;
    }
}
