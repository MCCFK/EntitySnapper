package mccfk.entitysnapper.java.network;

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
import mccfk.entitysnapper.java.capture.CaptureEvents;
import mccfk.entitysnapper.java.capture.CapturedEntity;
import mccfk.entitysnapper.java.capture.EntityGrantService;
import mccfk.entitysnapper.java.capture.SnapperRodConfig;
import mccfk.entitysnapper.java.item.BioContainerItem;
import mccfk.entitysnapper.java.item.EntitySnapperItem;
import mccfk.entitysnapper.java.registry.ModDataComponents;
import mccfk.entitysnapper.java.registry.ModItems;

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
    }

    private static void handleRodConfig(SnapperRodConfigPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) return;
        context.enqueueWork(() -> applyRodConfig(player, payload));
    }

    private static void applyRodConfig(ServerPlayer player, SnapperRodConfigPayload payload) {
        InteractionHand hand = payload.hand();
        ItemStack stack = player.getItemInHand(hand);
        if (!isConfigurableRod(stack)) {
            InteractionHand other = hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
            ItemStack otherStack = player.getItemInHand(other);
            if (isConfigurableRod(otherStack)) {
                hand = other;
                stack = otherStack;
            }
        }
        if (!isConfigurableRod(stack)) return;
        SnapperRodConfig config = payload.config().normalized();
        if (payload.action() == SnapperRodConfigPayload.ACTION_SAVE) {
            stack.set(ModDataComponents.SNAPPER_ROD_CONFIG.get(), config);
            player.containerMenu.broadcastChanges();
            player.getInventory().setChanged();
            return;
        }
        EntityGrantService.GrantStyle style = payload.action() == SnapperRodConfigPayload.ACTION_GRANT_NESTED_BOX
                ? EntityGrantService.GrantStyle.NESTED_ONE_BOX
                : EntityGrantService.GrantStyle.SINGLE_BOXES;
        EntityGrantService.grant(player, config.containerDefaults(), style);
    }

    private static void handleSettingsClient(BioContainerSettingsSyncPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof Player player)) {
                return;
            }
            ItemStack stack = player.getItemInHand(payload.hand());
            if (!stack.is(ModItems.BIO_CONTAINER.get())) {
                return;
            }
            CapturedEntity captured = BioContainerItem.getEntity(stack);
            if (captured == null) return;
            stack.set(ModDataComponents.CAPTURED_ENTITY.get(), captured.withSettings(payload.settings()));
        });
    }

    private static void handleSettings(BioContainerSettingsPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            applySettings(player, payload);
        });
    }

    private static void applySettings(ServerPlayer player, BioContainerSettingsPayload payload) {
        InteractionHand hand = payload.hand();
        ItemStack stack = player.getItemInHand(hand);
        if (!stack.is(ModItems.BIO_CONTAINER.get()) || BioContainerItem.getEntity(stack) == null) {
            InteractionHand other = hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
            ItemStack otherStack = player.getItemInHand(other);
            if (otherStack.is(ModItems.BIO_CONTAINER.get()) && BioContainerItem.getEntity(otherStack) != null) {
                hand = other;
                stack = otherStack;
            }
        }
        if (!stack.is(ModItems.BIO_CONTAINER.get())) return;
        CapturedEntity captured = BioContainerItem.getEntity(stack);
        if (captured == null) return;
        CapturedEntity.CaptureSettings settings = payload.settings().normalized();
        stack.set(ModDataComponents.CAPTURED_ENTITY.get(), captured.withSettings(settings));
        player.containerMenu.broadcastChanges();
        player.getInventory().setChanged();
        player.inventoryMenu.broadcastChanges();
        PacketDistributor.sendToPlayer(player, new BioContainerSettingsSyncPayload(hand, settings));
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

    private static void handleAction(SnapperActionPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) return;
        context.enqueueWork(() -> apply(player, payload));
    }

    private static void apply(ServerPlayer player, SnapperActionPayload payload) {
        InteractionHand hand;
        boolean rod;
        if (CaptureEvents.isSnapperRod(player.getMainHandItem())) {
            hand = InteractionHand.MAIN_HAND;
            rod = true;
        } else if (CaptureEvents.isSnapperRod(player.getOffhandItem())) {
            hand = InteractionHand.OFF_HAND;
            rod = true;
        } else if (isSnapper(player.getMainHandItem())) {
            hand = InteractionHand.MAIN_HAND;
            rod = false;
        } else if (isSnapper(player.getOffhandItem())) {
            hand = InteractionHand.OFF_HAND;
            rod = false;
        } else {
            return;
        }
        ItemStack stack = player.getItemInHand(hand);

        if (rod) {
            if (payload.action() == SnapperActionPayload.Action.RELEASE) {
                return;
            }
            Entity rodTarget = payload.entityId() >= 0 ? player.level().getEntity(payload.entityId()) : null;
            if (rodTarget != null) {
                CaptureEvents.captureTargetWithRod(player, stack, rodTarget);
            } else {
                CaptureEvents.tryRaycastCapture(player, hand);
            }
            return;
        }

        if (payload.action() == SnapperActionPayload.Action.RELEASE) {
            return;
        }

        if (EntitySnapperItem.getCaptured(stack) != null) return;

        Entity target = payload.entityId() >= 0 ? player.level().getEntity(payload.entityId()) : null;
        if (target != null) {
            if (!((EntitySnapperItem) stack.getItem()).isCreative() && !withinRange(player, target)) {
                return;
            }
            CaptureEvents.captureTarget(player, hand, stack, (EntitySnapperItem) stack.getItem(), target);
            return;
        }
        CaptureEvents.tryRaycastCapture(player, hand);
    }

    private static boolean withinRange(ServerPlayer player, Entity target) {
        double reach = player.entityInteractionRange() + DISTANCE_SLACK;
        return target.getBoundingBox().distanceToSqr(player.getEyePosition()) < reach * reach;
    }

    private static boolean isSnapper(ItemStack stack) {
        return stack.is(ModItems.ENTITY_SNAPPER.get()) || stack.is(ModItems.CREATIVE_ENTITY_SNAPPER.get());
    }

    private static boolean isConfigurableRod(ItemStack stack) {
        return isSnapper(stack) || stack.is(ModItems.CREATIVE_SNAPPER_ROD.get());
    }
}